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

import java.lang.invoke.MethodHandles;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import org.apache.commons.javaflow.api.Continuation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.tascalate.async.AsyncLambda;
import net.tascalate.async.InvalidCallContextException;
import net.tascalate.async.Scheduler;
import net.tascalate.async.SchedulingHint;
import net.tascalate.async.__AsyncLambda;
import net.tascalate.async.suspendable;
import net.tascalate.async.spi.MethodDefinition;

/**
 * 
 * @author Valery Silaev
 */
public class AsyncMethodExecutor {

    private static final Logger log = LoggerFactory.getLogger(AsyncMethodExecutor.class);

    private static final AsyncMethodExecutor INSTANCE = new AsyncMethodExecutor();

    /**
     * Execute the {@link AbstractAsyncMethod}.
     */
    public static void execute(AbstractAsyncMethod asyncMethod) {
        INSTANCE.executeTask(asyncMethod);
    }

    /**
     */
    protected void executeTask(AbstractAsyncMethod asyncMethod) {
        // Create the initial Continuation
        log.debug("Starting suspended Continuation");
        Continuation continuation = Continuation.startSuspendedWith(asyncMethod, true);
        // Start it
        ContinuationResumer<?, Throwable> originalInvoker = new ContinuationResumer<>(continuation, asyncMethod);
        originalInvoker.setup(null, null);
        asyncMethod.createResumeHandler(
            originalInvoker, 
            asyncMethod.isBlocking() ? BLOCKING_METHOD_START : NON_BLOCKING_METHOD_START
        ).run();
    }

    /**
     */
    protected boolean resume(Continuation initialContinuation, Object context) {
        // Continue Continuation
        log.debug("Continueing continuation");
        Continuation newContinuation = initialContinuation.resume(context);
        // Continuation finished or suspended

        if (newContinuation == null) {
            // Continuation finished
            log.debug("Continuation finished");
            return false;
        }

        // Continuation suspended
        log.debug("Continuation suspended");

        // Check if the Continuation was suspended in our way.
        if (!(newContinuation.value() instanceof SuspendParams)) {
            throw new InvalidCallContextException("Continuation was suspended incorrectly, use AsyncCall.await");
        }

        return setupContinuation(newContinuation);
    }

    protected <R, E extends Throwable> boolean setupContinuation(Continuation continuation) {
        @SuppressWarnings("unchecked")
        SuspendParams<R> suspendParams = (SuspendParams<R>)continuation.value();
        
        CompletionStage<R> future = suspendParams.future;
        AbstractAsyncMethod suspendedMethod = suspendParams.suspendedMethod;
        
        ContinuationResumer<? super R, Throwable> originalResumer = new ContinuationResumer<>(continuation, suspendedMethod);
        Runnable wrappedResumer = suspendedMethod.createResumeHandler(originalResumer, resumeMethodHints(suspendedMethod));
        // Setup future and give it a chance to continue the Continuation
        try {
            future.whenComplete((r, e) -> {
                originalResumer.setup(r, e);
                wrappedResumer.run();
            });
            return true;
        } catch (Throwable error) {
            return resume(continuation, FutureResult.failure(error));
        }
    }

    /**
     */
    public @suspendable static <R, E extends Throwable> R await(CompletionStage<R> future, AbstractAsyncMethod currentMethod) throws E {
        return INSTANCE.awaitTask(future, currentMethod);
    }
    
    public @suspendable static <R, E extends Throwable> R await(CompletionStage<R> future) throws E {
        return INSTANCE.awaitTask(future, null);
    }

    /**
     */
    protected @suspendable <R, E extends Throwable> R awaitTask(CompletionStage<R> future, AbstractAsyncMethod currentMethod) throws E {
        // Blocking is available - resume() method is being called
    	
        // If promise is already resolved don't suspend
        // at all but rather return directly
        FutureResult<R, E> earlyResult = getResolvedOutcome(future);
        if (earlyResult != null) {
            return earlyResult.done();
        }
        
        if (null == currentMethod) {
            currentMethod = InternalCallContext.asyncMethod();
        }
        
        // -------------
        // Never suspend on our own result future. Self-await is emitted only by the
        // `return async(v)` lowering (incl. try/finally, where javac routes the value
        // through a local): the real value was already registered by the first
        // complete(v), and the trailing complete(result) of the lowering loses the
        // commit CAS — so the awaited value is irrelevant, return null and let the
        // method run to its end.
        // Do NOT commit here: completion must stay in commit() AFTER run() unwinds,
        // otherwise a same-thread scheduler resumes the caller nested inside this
        // method, before its finally blocks / run() have finished.
        if (future == currentMethod.future) {
            return null;
        }
        // -------------

        // Register (and wrap) promise we are blocking on
        // to support cancellation from outside
        future = currentMethod.registerAwaitTarget(future);
    	
        // Let's sleep!
        log.debug("Suspending continuation");
        Object outcome = Continuation.suspend(
            // Save Runnable of the suspending continuation + future
            new SuspendParams<>(currentMethod, future),
            currentMethod
        );
        log.debug("Continuation continued");

        if (outcome instanceof FutureResult) {
            // Unwrap and return value
            @SuppressWarnings("unchecked")
            FutureResult<R, E> either = (FutureResult<R, E>) outcome;
            return either.done();
        } else {
            // Illegal wake-up
            throw new InvalidCallContextException(
                "Continuation was suspended incorrectly - are your classes instrumented for javaflow?"
            );
        }
    }
    
    public static Scheduler currentScheduler(Scheduler explicitScheduler, 
                                             Object owner, 
                                             AsyncLambda.Call asyncLambdaCall,
                                             MethodHandles.Lookup ownerClassLookup, 
                                             MethodDefinition methodDef) {
        if (null != explicitScheduler) {
            return explicitScheduler;
        }
        if (null != asyncLambdaCall) {
            AbstractAsyncMethod outerMethod =__AsyncLambda.ownerOf(asyncLambdaCall);
            if (null != outerMethod) {
                return outerMethod.scheduler();
            } else {
                return InternalCallContext.scheduler(true);
            }
        }
        return SchedulerResolvers.currentScheduler(owner, ownerClassLookup, methodDef);
    }
    
    private static <R, E extends Throwable> FutureResult<R, E> getResolvedOutcome(CompletionStage<R> stage) {
        if (stage instanceof Future) {
            @SuppressWarnings("unchecked")
            Future<R> future = (Future<R>)stage;
            
            boolean done = future instanceof AbstractAsyncMethod.ResultPromise
                           ? ((AbstractAsyncMethod.ResultPromise<?>)future).isActuallyDone()
                           : future.isDone();
            
            if (done) {
                try {
                    return FutureResult.success(future.get());
                } catch (CancellationException ex) {
                    @SuppressWarnings("unchecked")
                    E error = (E)ex;
                    return FutureResult.failure(error);
                } catch (ExecutionException ex) {
                    @SuppressWarnings("unchecked")
                    E error = (E)Exceptions.unrollExecutionException(ex);
                    return FutureResult.failure(error);
                } catch (InterruptedException ex) {
                    throw new IllegalStateException("Completed future throws interrupted exception");
                }
            }
        }
        return null;
    }

    static class SuspendParams<R> {
        final AbstractAsyncMethod suspendedMethod;
        final CompletionStage<R> future;
        
        SuspendParams(AbstractAsyncMethod suspendedMethod, CompletionStage<R> future) {
            this.suspendedMethod = suspendedMethod;
            this.future = future;
        }
    }
    
    abstract static class FutureResult<R, E extends Throwable> {

        abstract R done() throws E;
        
        static class Success<R, E extends Throwable> extends FutureResult<R, E> {
            
            private final R result;
            
            Success(R result) {
                this.result = result;
            }
            
            @Override
            final R done() throws E {
                return result;
            }
        }
        
        static class Failure<R, E extends Throwable> extends FutureResult<R, E> {
            
            private final E error;
            
            Failure(E error) {
                this.error = error;
            }
            
            @Override
            final R done() throws E {
                throw error;
            }
            
        }

        static <R, E extends Throwable> FutureResult<R, E> success(R result) {
            return new Success<R, E>(result);
        }

        static <R, E extends Throwable> FutureResult<R, E> failure(E error) {
            return new Failure<R, E>(error);
        }
    }

    
    class ContinuationResumer<R, E extends Throwable> implements Runnable {
        private final Continuation continuation;
        private final AbstractAsyncMethod call;
        private final Runnable contextualRunnable;
        
        private R result;
        private E error;
        ContinuationResumer(Continuation continuation, AbstractAsyncMethod call) {
            this.continuation = continuation;
            this.call = call;
            this.contextualRunnable = this::doRun;
        }
        
        void setup(R result, E error) {
            this.result = result;
            this.error = error;
        }
        
        @Override
        public void run() {
            InternalCallContext.CURRENT_ASYNC_CALL.runWith(call, contextualRunnable);
        }
        
        void doRun() {
            boolean resumed;
            if (error == null) {
                resumed = resume(continuation, FutureResult.success(result));
            } else {
                Throwable ex = Exceptions.unrollCompletionException(error);
                if (CloseSignal.INSTANCE == ex) {
                    continuation.terminate();
                    resumed = false;
                } else {
                    resumed = resume(continuation, FutureResult.failure(ex));
                }
            }
            if (!resumed) {
                call.commit(true);
            }
        }
    }
    
    private static Set<SchedulingHint> resumeMethodHints(AbstractAsyncMethod method) {
        return method.isBlocking() ? BLOCKING_METHOD_RESUME : NON_BLOCKING_METHOD_RESUME;
    }
    
    private final static Set<SchedulingHint> NON_BLOCKING_METHOD_START = 
        SchedulingHint.ByMethodCondition.INITIAL_START.self();
    
    private final static Set<SchedulingHint> BLOCKING_METHOD_START = 
        SchedulingHint.ByMethodCondition.BLOCKING_CALL.and(
        SchedulingHint.ByMethodCondition.INITIAL_START);
    
    private final static Set<SchedulingHint> NON_BLOCKING_METHOD_RESUME = 
        Collections.emptySet();
    
    private final static Set<SchedulingHint> BLOCKING_METHOD_RESUME = 
        SchedulingHint.ByMethodCondition.BLOCKING_CALL.self();
}
