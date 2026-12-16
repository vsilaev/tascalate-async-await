/**
 * Copyright 2015-2025 Valery Silaev (http://vsilaev.com)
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
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLongFieldUpdater;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;

import org.apache.commons.javaflow.core.StackOwner;
import org.apache.commons.javaflow.core.StackRecorder;

import net.tascalate.async.AsyncResult;
import net.tascalate.async.Scheduler;
import net.tascalate.async.SchedulingHint;
import net.tascalate.async.suspendable;

abstract public class AbstractAsyncMethod<T> extends StackOwner implements Runnable, Cloneable {
    
    @SuppressWarnings("rawtypes")
    private static final AtomicReferenceFieldUpdater<AbstractAsyncMethod, State> STATE_UPDATER = 
            AtomicReferenceFieldUpdater.newUpdater(AbstractAsyncMethod.class, State.class, "state");
    
    @SuppressWarnings("rawtypes")
    private static final AtomicLongFieldUpdater<AbstractAsyncMethod> BLOCKER_VERSION_UPDATER = 
            AtomicLongFieldUpdater.newUpdater(AbstractAsyncMethod.class, "blockerVersion");
    
    @SuppressWarnings("rawtypes")
    private static final AtomicReferenceFieldUpdater<AbstractAsyncMethod, Runnable> COMMIT_UPDATER = 
            AtomicReferenceFieldUpdater.newUpdater(AbstractAsyncMethod.class, Runnable.class, "commit");
    
    enum State {
        INITIAL, RUNNING, COMPLETED
    }
    
    // Effectively final, mutable only for cloning
    /*final*/ 
    ResultPromise<T> future;
    
    final Scheduler scheduler; 
    private final boolean isCancellable;
    
    private volatile State state = State.INITIAL;
    private volatile long blockerVersion = 0;

    private volatile PhaseCancellation<?> phaseCancellation;
    
    protected volatile Runnable commit;
    
    private StackRecorder stackRecorder;
    
    private Object extensionContext;
    
    protected AbstractAsyncMethod(Scheduler scheduler) {
        this.future = new ResultPromise<>(this);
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
        result.future = new ResultPromise<>(result);
        result.state = State.INITIAL;
        result.blockerVersion = 0;
        result.phaseCancellation = null;
        result.commit = null; 
        result.stackRecorder = null;
        result.extensionContext = null;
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
    
    final boolean isRunning() {
        return state == State.RUNNING;
    }
    
    protected boolean isBlocking() {
        return false;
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
    
    void cancelCurrentAwaitUnconditionally() {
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
    
    static abstract class Outcome<T> implements Runnable {
        protected final ResultPromise<T> future;
        protected Outcome(ResultPromise<T> future) {
            this.future = future;
        }
    }

    static final class SuccessCommit<T> extends Outcome<T> {
        final T value;
        
        SuccessCommit(ResultPromise<T> future, T value) {
            super(future);
            this.value = value; 
        }
        
        @Override public void run() { 
            future.internalSuccess(value); 
        }
    }

    static final class FailureCommit<T> extends Outcome<T> {
        final Throwable error;
        
        FailureCommit(ResultPromise<T> future, Throwable error) { 
            super(future);
            this.error = error; 
        }
        
        @Override 
        public void run() { 
            future.internalFailure(error); 
        }
    }

    static final class CancellationCommit<T> extends Outcome<T> {
        private final boolean mayInterruptIfRunning;
        
        CancellationCommit(ResultPromise<T> future, boolean mayInterruptIfRunning) { 
            super(future);
            this.mayInterruptIfRunning = mayInterruptIfRunning; 
        }
        
        @Override 
        public void run() { 
            future.internalCancel(mayInterruptIfRunning); 
        }
    }

    /** Slot marker: claimed for application, but retains the outcome kind + payload. */
    static final class Applied<T> implements Runnable {
        final Outcome<T> outcome;
        Applied(Outcome<T> outcome) { 
            this.outcome = outcome; 
        }
        
        @Override 
        public void run() { 
            outcome.run(); 
        }
    }

    @SuppressWarnings("unchecked")
    Outcome<T> outcome() {
        Runnable c = commit;
        if (c instanceof Applied) {
            return ((Applied<T>)c).outcome;
        }
        if (c instanceof Outcome) {
            return (Outcome<T>) c;
        }
        return null;
    }
    
    protected final boolean success(T value) {
        return COMMIT_UPDATER.compareAndSet(this, null, new SuccessCommit<T>(future, value));
    }

    protected final boolean failure(Throwable exception) {
        return COMMIT_UPDATER.compareAndSet(this, null, new FailureCommit<T>(future, exception));
    }

    protected final boolean cancellation(boolean mayInterruptIfRunning) {
        return COMMIT_UPDATER.compareAndSet(this, null, new CancellationCommit<T>(future, mayInterruptIfRunning));
    }

    protected final boolean interrupted() {
        return outcome() instanceof CancellationCommit || future.isActuallyCancelled();
    }
    
    final boolean commit(boolean mustBeCompleted) {
        if (future.isActuallyDone()) {
            // OK, already committed
            return false;
        }
        Runnable theCommit = commit;
        if (theCommit instanceof Outcome) {
            @SuppressWarnings("unchecked")
            Outcome<T> typedOutcome = (Outcome<T>) theCommit;
            if (COMMIT_UPDATER.compareAndSet(this, theCommit, new Applied<>(typedOutcome))) {
                theCommit.run();
                return true;
            }
            return false; // another thread claimed it
        }
        
        if (mustBeCompleted && null == theCommit) {
            throw new IllegalStateException("Method was not committed " + this);
        } else {
            return false; // already Applied (in progress) — not an error
        }
    }

    static final class ResultPromise<T> extends RestrictedCompletableFuture<T> 
                                        implements AsyncResult<T> {
        
        private final AbstractAsyncMethod<T> owner;
        
        ResultPromise(AbstractAsyncMethod<T> owner) {
            this.owner = owner;
        }
        
        @Override
        public Scheduler scheduler() {
            return owner.scheduler;
        }
        
        @Override 
        public boolean isDone() {
            return super.isDone() || owner.commit != null;
        }
        
        boolean isActuallyDone() { 
            return super.isDone(); 
        }

        @Override 
        public boolean isCancelled() {
            return super.isCancelled() || owner.outcome() instanceof CancellationCommit;
        }
        
        boolean isActuallyCancelled() { 
            return super.isCancelled(); 
        }

        @Override 
        public boolean isCompletedExceptionally() {
            Outcome<T> o = owner.outcome();
            return super.isCompletedExceptionally()
                || o instanceof FailureCommit
                || o instanceof CancellationCommit;   // cancellation is exceptional, per CF contract
        }

        private T decidedGet() throws ExecutionException {
            Outcome<T> o = owner.outcome();
            if (o instanceof SuccessCommit) {
                return ((SuccessCommit<T>) o).value;
            }
            if (o instanceof CancellationCommit) {
                throw new CancellationException();
            }
            throw new ExecutionException(((FailureCommit<?>)o).error);
        }

        private T decidedJoin() {
            Outcome<T> o = owner.outcome();
            if (o instanceof SuccessCommit) {
                return ((SuccessCommit<T>)o).value;
            }
            if (o instanceof CancellationCommit) {
                throw new CancellationException();
            }
            throw new CompletionException(((FailureCommit<?>) o).error);
        }

        @Override
        public T get() throws InterruptedException, ExecutionException {
            if (!super.isDone() && owner.commit != null) return decidedGet();
            return super.get();
        }

        @Override
        public T join() {
            if (!super.isDone() && owner.commit != null) return decidedJoin();
            return super.join();
        }

        @Override
        public T getNow(T valueIfAbsent) {
            if (super.isDone()) {
                return super.getNow(valueIfAbsent);
            }
            if (owner.commit != null) {
                return decidedJoin();
            }
            return valueIfAbsent;
        }

        @Override
        public T get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
            long deadline = System.nanoTime() + unit.toNanos(timeout);
            for (;;) {
                if (super.isDone()) {
                    return super.get();
                }
                if (owner.commit != null) {
                    return decidedGet();
                }
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    throw new TimeoutException();
                }
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                LockSupport.parkNanos(Math.min(remaining, 1_000_000L)); // 1ms granularity
            }
        }
        
        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            boolean doCancel = mayInterruptIfRunning || !owner.isRunning();
            if (!doCancel) {
                return false;
            }
            boolean justCompleted = !isDone() && owner.cancellation(true);
            if (justCompleted) { 
                owner.cancelCurrentAwaitUnconditionally();
                return true;
            } else {
                // This is a part of the finally phase: result is either set, or exception is thrown, or generator ran over
                return false;
            }
        }
        
        boolean internalCancel(boolean mayInterruptIfRunning) {
            return super.cancel(mayInterruptIfRunning);
        }
    }
}