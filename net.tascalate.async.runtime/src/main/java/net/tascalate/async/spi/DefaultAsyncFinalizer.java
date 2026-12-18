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
package net.tascalate.async.spi;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BiFunction;

import net.tascalate.async.AsyncGenerator;
import net.tascalate.async.core.CompletionStageHelper;
import net.tascalate.async.core.AsyncGeneratorFinalizer;
import net.tascalate.async.core.RestrictedCompletableFuture;

public class DefaultAsyncFinalizer implements AsyncFinalizer<CompletionStage<?>, AsyncGenerator<?>> {
    
    private static final AsyncFinalizer<CompletionStage<?>, AsyncGenerator<?>> INSTANCE = new DefaultAsyncFinalizer();
    
    protected DefaultAsyncFinalizer() {
        
    }

    @Override
    public CompletionStage<?> finalizeSingle(CompletionStage<?> singleAsynResult, 
                                             boolean cancellationIsError,
                                             BiFunction<Throwable, Boolean, CompletionStage<Void>> cleanup) {
        return attachCleanup(singleAsynResult, cancellationIsError, cleanup);
    }

    @Override
    public AsyncGenerator<?> finalizeMultiple(AsyncGenerator<?> multipleAsynResults, 
                                              boolean cancellationIsError,
                                              BiFunction<Throwable, Boolean, CompletionStage<Void>> cleanup) {
        
        AsyncGeneratorFinalizer.updateCompletion(
            multipleAsynResults, done -> attachCleanup(done, cancellationIsError, cleanup)
        );
        return multipleAsynResults;
    }
    
    public static AsyncFinalizer<CompletionStage<?>, AsyncGenerator<?>> instance() {
        return INSTANCE;
    }
    
    static final class FinalizerFuture<T> extends RestrictedCompletableFuture<T> {
        
        private static final AtomicIntegerFieldUpdater<FinalizerFuture<?>> CANCEL_STATE_UPDATER =
                AtomicIntegerFieldUpdater.newUpdater(cast(FinalizerFuture.class), "cancelState");

        private static final int OPEN             = 0;
        private static final int CANCEL_REQUESTED = 1;
        private static final int CANCEL_APPLIED   = 2;

        private final CompletionStage<?> cancellationTarget;
        private volatile int cancelState = OPEN;

        private FinalizerFuture(CompletionStage<?> cancellationTarget) {
            this.cancellationTarget = cancellationTarget;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            if (super.isDone()) {
                return false;
            }
            if (CANCEL_STATE_UPDATER.compareAndSet(this, OPEN, CANCEL_REQUESTED)) {
                // deliver upstream NOW; only our own completion is deferred
                CompletionStageHelper.cancelCompletionStage(cancellationTarget, mayInterruptIfRunning);
                return true;
            }
            return false;
        }

        boolean delayedCancel(boolean mayInterruptIfRunning) {
            if (CANCEL_STATE_UPDATER.compareAndSet(this, CANCEL_REQUESTED, CANCEL_APPLIED)) {
                return super.cancel(mayInterruptIfRunning);
            }
            return false; // never requested, or already applied
        }

        @Override 
        public boolean isDone() {
            return super.isDone() || cancelState != OPEN;
        }

        @Override 
        public boolean isCancelled() {
            return super.isCancelled() || cancelState != OPEN;
        }
        
        @Override 
        public boolean isCompletedExceptionally() {
            return super.isCompletedExceptionally() || cancelState != OPEN;
        }

        @Override
        public T get() throws InterruptedException, ExecutionException {
            if (!super.isDone() && cancelState != OPEN) {
                throw new CancellationException();
            }
            return super.get();
        }

        @Override
        public T join() {
            if (!super.isDone() && cancelState != OPEN) {
                throw new CancellationException();
            }
            return super.join();
        }

        @Override
        public T getNow(T valueIfAbsent) {
            if (super.isDone())  {
                return super.getNow(valueIfAbsent);
            }
            
            if (cancelState != OPEN) {
                throw new CancellationException();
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
                if (cancelState != OPEN) {
                    throw new CancellationException();
                }
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    throw new TimeoutException();
                }
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                LockSupport.parkNanos(Math.min(remaining, 1_000_000L));
            }
        }
    }
    
    static <T> CompletionStage<T> attachCleanup(CompletionStage<T> result, 
                                                boolean cancellationIsError,
                                                BiFunction<Throwable, Boolean, CompletionStage<Void>> cleanup) {
        FinalizerFuture<T> alt = new FinalizerFuture<>(result);
        result.handle((r, e) -> Outcome.create(r, e, cancellationIsError)).thenCompose(o -> o.composeWith(cleanup))
              .whenComplete((r, e) -> {
                  if (alt.delayedCancel(true)) {
                    // Cancelled
                  } else if (null == e) {
                      CompletionStageHelper.completeSuccess(alt, r);
                  } else {
                      CompletionStageHelper.completeFailure(alt, e);
                  }
              });
        return alt;
    }

    static abstract class Outcome<T> {
        abstract CompletionStage<T> composeWith(BiFunction<Throwable, Boolean, CompletionStage<Void>> destructor);
        
        static <T> Outcome<T> create(T result, Throwable error, boolean cancellationIsError) {
            if (null == error) {
                return new Success<>(result);
            } else if (!cancellationIsError && error instanceof CancellationException) {
                return new Cancelation<>((CancellationException)error);
            } else {
                return new Failure<>(error);
            }
        }
        
        CompletionStage<T> error(Throwable error) {
            CompletableFuture<T> result = new CompletableFuture<>();
            result.completeExceptionally(error);
            return result;
        }

        static final class Cancelation<T> extends Outcome<T> {
            private final CancellationException error;
            
            Cancelation(CancellationException error) {
                this.error = error;
            }
            
            CompletionStage<T> composeWith(BiFunction<Throwable, Boolean, CompletionStage<Void>> destructor) {
                return destructor.apply(error, false).thenApply($ -> null /* Apply is never called */);
            }
        }
        
        static final class Success<T> extends Outcome<T> {
            private final T result;
            Success(T result) {
                this.result = result;
            }
            
            CompletionStage<T> composeWith(BiFunction<Throwable, Boolean, CompletionStage<Void>> destructor) {
                return destructor.apply(null, false).thenCompose($ -> CompletableFuture.completedFuture(result));
            }
        }
        
        static final class Failure<T> extends Outcome<T> {
            private final Throwable error;
            
            Failure(Throwable error) {
                this.error = error;
            }
            
            CompletionStage<T> composeWith(BiFunction<Throwable, Boolean, CompletionStage<Void>> destructor) {
                return destructor.apply(error, true).thenApply($ -> null /* Apply is never called */);
            }
        }

    }
    
    @SuppressWarnings("unchecked")
    private static <T> Class<T> cast(Class<?> clazz) {
        return (Class<T>)clazz;
    }

}
