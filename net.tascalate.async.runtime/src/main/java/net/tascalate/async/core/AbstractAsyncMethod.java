/**
 * Copyright 2015-2026 Valery Silaev (http://vsilaev.com)
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:

 * * Redistributions of source code must retain the above copyright notice, this
 *   list of conditions and the following disclaimer.

 * * Redistributions in binary form must reproduce the above copyright notice,
 *   this list of conditions and the following disclaimer in the documentation
 *   and/or other materials provided with the distribution.

 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.tascalate.async.core;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLongFieldUpdater;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.function.Function;

import org.apache.commons.javaflow.core.StackOwner;
import org.apache.commons.javaflow.core.StackRecorder;

import net.tascalate.async.Scheduler;
import net.tascalate.async.SchedulingHint;
import net.tascalate.async.suspendable;

abstract public class AbstractAsyncMethod<T> extends StackOwner 
                                             implements Runnable, Cloneable {
    
    @SuppressWarnings("rawtypes")
    private static final AtomicReferenceFieldUpdater<AbstractAsyncMethod, State> STATE_UPDATER = 
            AtomicReferenceFieldUpdater.newUpdater(AbstractAsyncMethod.class, State.class, "state");
    
    @SuppressWarnings("rawtypes")
    private static final AtomicLongFieldUpdater<AbstractAsyncMethod> BLOCKER_VERSION_UPDATER = 
            AtomicLongFieldUpdater.newUpdater(AbstractAsyncMethod.class, "blockerVersion");
    
    enum State {
        INITIAL, RUNNING, COMPLETED
    }
    
    // Effectively final, mutable only for cloning
    /*final*/ 
    ResultPromise<T> future;
    // Logically final -- used only for deffered cloning
    /*final*/
    private Object extensionContext;
    
    private final Scheduler scheduler; 
    private final boolean isCancellable;
    
    private volatile State state = State.INITIAL;
    private volatile PhaseCancellation<?> phaseCancellation;
    private volatile long blockerVersion = 0;
    
    private StackRecorder stackRecorder;
    
    protected AbstractAsyncMethod(Scheduler scheduler) {
        this.future = new ResultPromise<>(scheduler, this::cancelAwaitUnconditionally, this::isRunning);
        this.scheduler = scheduler != null ? scheduler : Scheduler.sameThreadContextless();
        this.isCancellable = this.scheduler.hasCharacteristic(Scheduler.Characteristic.CANCELLABLE);
    }

    @Override
    public AbstractAsyncMethod<T> clone() {
        AbstractAsyncMethod<T> result;
        try {
            @SuppressWarnings("unchecked")
            AbstractAsyncMethod<T> clone = (AbstractAsyncMethod<T>)super.clone(); 
            result = clone;
        } catch (CloneNotSupportedException ex) {
            throw new IllegalStateException(ex);
        }
        result.future = new ResultPromise<>(scheduler, result::cancelAwaitUnconditionally, result::isRunning);
        result.extensionContext = null;

        result.state = State.INITIAL;
        result.phaseCancellation = null;
        result.blockerVersion = 0;
        
        result.stackRecorder = null;
        
        return result;
    }
    
    public Function<Object, AbstractAsyncMethod<T>> deferred() {
        return scheduler().contextualize(this::startDeferredCopy);
    }
    
    final AbstractAsyncMethod<T> startDeferredCopy(Object reactiveContext) {
        return clone().executeDeferred(reactiveContext);
    }
    
    private AbstractAsyncMethod<T> executeDeferred(Object reactiveContext) {
        extensionContext = reactiveContext;
        AsyncMethodExecutor.execute(this);
        return this;
    }

    public final @suspendable void run() {
        if (!STATE_UPDATER.compareAndSet(this, State.INITIAL, State.RUNNING)) {
            throw new IllegalStateException(getClass().getName() + " should be in INITIAL state");
        }
        try {
            internalRun();
        } finally {
            if (!STATE_UPDATER.compareAndSet(this, State.RUNNING, State.COMPLETED)) {
                throw new IllegalStateException(getClass().getName() + " should be in RUNNING state");
            }   
        }
    }
    
    abstract protected @suspendable void internalRun();
    
    private boolean isRunning() {
        return state == State.RUNNING;
    }
    
    protected boolean isBlocking() {
        return false;
    }
    
    protected final Object extensionContext() {
        return extensionContext;
    }
    
    final protected String toString(String implementationName, String className, String methodSignature) {
        PhaseCancellation<?> currentPhaseCancellation = phaseCancellation;
        return String.format("%s[origin-class=%s, origin-method=%s, state=%s, scheduler=%s, blocker-version=%s, awaiting-on=%s]", 
            implementationName, className, methodSignature,
            state, scheduler, blockerVersion, currentPhaseCancellation == null ? null : currentPhaseCancellation.awaitingOn()
        );
    }

    final Runnable createResumeHandler(Runnable originalResumer) {
        return createResumeHandler(originalResumer, false);
    }
    
    final Runnable createResumeHandler(Runnable originalResumer, boolean commitCall) {
        long currentBlockerVersion = blockerVersion;
        // No need to attach context to the commit call while there is no user code to run
        Runnable contextualResumer = commitCall ? originalResumer : scheduler.contextualize(originalResumer);
        Set<SchedulingHint> hints = scheduleMethodHints();
        if (!commitCall && isCancellable) {
            return createCancellableResumeHandler(contextualResumer, hints, currentBlockerVersion);
        } else {
            return createSimplifiedResumeHandler(contextualResumer, hints, currentBlockerVersion);
        }        
    }
    
    private Runnable createCancellableResumeHandler(Runnable contextualResumer, Set<SchedulingHint> hints, long currentBlockerVersion) {
        return new Runnable() {
            @Override
            public void run() {
                CompletionStage<?> resumeFuture;
                try {
                    resumeFuture = scheduler.schedule(contextualResumer, hints);
                } catch (RejectedExecutionException ex) {
                    failure(ex);
                    return;
                }
                registerResumeTarget(resumeFuture, currentBlockerVersion);
            }
        };        
    }
    
    private Runnable createSimplifiedResumeHandler(Runnable contextualResumer, Set<SchedulingHint> hints, long currentBlockerVersion) {
        return new Runnable() {
            @Override
            public void run() {
                try {
                    scheduler.schedule(contextualResumer, hints);
                } catch (RejectedExecutionException ex) {
                    failure(ex);
                }
            }
        };        
    }
    
    private boolean registerResumeTarget(CompletionStage<?> resumePromise, long expectedBlockerVersion) {
        if (BLOCKER_VERSION_UPDATER.compareAndSet(this, expectedBlockerVersion, expectedBlockerVersion + 1)) {
           PhaseCancellation<?> resumePhaseCancellation = new PhaseCancellation<>(resumePromise, false);
            // Save references for outer promise cancellation
            this.phaseCancellation = resumePhaseCancellation;
            // Re-check for race with main future cancellation
            cancelAwaitIfNecessary(resumePhaseCancellation);

            return true;
        } else {
            return false;
        }
    }
    
    final <V> CompletionStage<V> registerAwaitTarget(CompletionStage<V> originalAwait) {
        BLOCKER_VERSION_UPDATER.incrementAndGet(this);
        PhaseCancellation<V> awaitPhaseCancellation = new PhaseCancellation<>(originalAwait, true);
        // Save references for outer promise cancellation
        this.phaseCancellation = awaitPhaseCancellation;
        // Re-check for race with main future cancellation
        cancelAwaitIfNecessary(awaitPhaseCancellation);
        return awaitPhaseCancellation.createGuardedAwait();
    }

    private void cancelAwaitIfNecessary(PhaseCancellation<?> phaseCancellation) {
        if (interrupted()) {
            cancelAwaitUnconditionally(phaseCancellation);
        }
    }
    
    private void cancelAwaitUnconditionally() {
        cancelAwaitUnconditionally(phaseCancellation);
    }
    
    private void cancelAwaitUnconditionally(PhaseCancellation<?> phaseCancellation) {
        // No longer need reference
        this.phaseCancellation = null;
        if (null != phaseCancellation) {
            phaseCancellation.proceed();
        }
    }

    static final class PhaseCancellation<V> {
        private final CompletionStage<V> originalAwait;
        private final CompletableFuture<V> terminateMethod;
        
        PhaseCancellation(CompletionStage<V> originalAwait, boolean terminateMethod) {
            this.originalAwait = originalAwait;
            this.terminateMethod = terminateMethod ? new CompletableFuture<>() : null;
        }
        
        void proceed() {
            // First terminate method to avoid exceptions in method
            if (null != terminateMethod) {
                terminateMethod.completeExceptionally(CloseSignal.INSTANCE);
            }
            // Then cancel promise we are waiting on
            if (null != originalAwait) {
                CompletionStageHelper.cancelCompletionStage(originalAwait, true);
            }            
        }
        
        CompletionStage<V> createGuardedAwait() {
            if (null == terminateMethod) {
                throw new IllegalStateException("Unnable to create guarded await for the phase without method termination");
            } else {
                return terminateMethod.applyToEither(originalAwait, Function.identity());
            }
        }
        
        CompletionStage<V> awaitingOn() {
            return originalAwait;
        }
    }
    
    // StackRecorder optimization contract.
    // StackRecorder already keeps a reference to this
    // However, if inverse link is set then it helps
    // to resolve StackRecorder faster in suspend scenario
    @Override
    protected final StackRecorder getStack() {
        return stackRecorder;
    }
    
    @Override
    protected final void setStack(StackRecorder value) {
        stackRecorder = value;
    }
    
    protected final boolean success(T value) {
        return future.success(value);
    }

    final boolean failure(Throwable exception) {
        return future.failure(exception);
    }

    final boolean cancellation(boolean mayInterruptIfRunning) {
        return future.cancellation(mayInterruptIfRunning);
    }

    protected final boolean interrupted() {
        return future.interrupted();
    }
    
    final boolean commit(boolean mustBeCompleted) {
        return future.commit(mustBeCompleted);
    }
    
    private Set<SchedulingHint> scheduleMethodHints() {
        switch (state) {
            case INITIAL:   return isBlocking() ? BLOCKING_METHOD_ENTER  : NON_BLOCKING_METHOD_ENTER;
            case RUNNING:   return isBlocking() ? BLOCKING_METHOD_RESUME : NON_BLOCKING_METHOD_RESUME;
            case COMPLETED: return isBlocking() ? BLOCKING_METHOD_EXIT   : NON_BLOCKING_METHOD_EXIT;
        }
        return Collections.emptySet();
    }
    
    private final static Set<SchedulingHint> NON_BLOCKING_METHOD_ENTER = 
        SchedulingHint.ByMethodCondition.METHOD_ENTER.self();
        
    private final static Set<SchedulingHint> BLOCKING_METHOD_ENTER = 
        SchedulingHint.ByMethodCondition.BLOCKING_CALL.and(
        SchedulingHint.ByMethodCondition.METHOD_ENTER);
    
    private final static Set<SchedulingHint> NON_BLOCKING_METHOD_RESUME = 
        Collections.emptySet();
    
    private final static Set<SchedulingHint> BLOCKING_METHOD_RESUME = 
        SchedulingHint.ByMethodCondition.BLOCKING_CALL.self();
    
    private final static Set<SchedulingHint> NON_BLOCKING_METHOD_EXIT = 
        SchedulingHint.ByMethodCondition.METHOD_EXIT.self();
            
    private final static Set<SchedulingHint> BLOCKING_METHOD_EXIT = 
        SchedulingHint.ByMethodCondition.BLOCKING_CALL.and(
        SchedulingHint.ByMethodCondition.METHOD_EXIT);
    
    protected final Scheduler scheduler() {
        return scheduler;
    }
}