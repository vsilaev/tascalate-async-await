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

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import net.tascalate.async.AsyncResult;
import net.tascalate.async.Scheduler;

final class ResultPromise<T> extends RestrictedCompletableFuture<T> 
                                     implements AsyncResult<T> {

    @SuppressWarnings("rawtypes")
    private static final AtomicReferenceFieldUpdater<ResultPromise, Runnable> COMMIT_UPDATER = 
            AtomicReferenceFieldUpdater.newUpdater(ResultPromise.class, Runnable.class, "commit");

    private volatile Runnable commit;

    private final Runnable cancelOuter;
    private final Scheduler scheduler;
    private final BooleanSupplier isRunning;
    
    public ResultPromise(Scheduler scheduler, Runnable cancelOuter, BooleanSupplier isRunning) {
        this.cancelOuter = cancelOuter;
        this.scheduler   = scheduler; 
        this.isRunning   = isRunning;
    }
    
    abstract class Outcome implements Runnable {
    }

    final class SuccessCommit extends Outcome {
        final T value;
        
        SuccessCommit(T value) {
            this.value = value; 
        }
        
        @Override public void run() { 
            internalSuccess(value); 
        }
    }

    final class FailureCommit extends Outcome {
        final Throwable error;
        
        FailureCommit(Throwable error) { 
            this.error = error; 
        }
        
        @Override 
        public void run() { 
            internalFailure(error); 
        }
    }

    final class CancellationCommit extends Outcome {
        private final boolean mayInterruptIfRunning;
        
        CancellationCommit(boolean mayInterruptIfRunning) { 
            this.mayInterruptIfRunning = mayInterruptIfRunning; 
        }
        
        @Override 
        public void run() { 
            internalCancel(mayInterruptIfRunning); 
        }
    }

    /** Slot marker: claimed for application, but retains the outcome kind + payload. */
    final class Applied implements Runnable {
        final Outcome outcome;
        Applied(Outcome outcome) { 
            this.outcome = outcome; 
        }
        
        @Override 
        public void run() { 
            outcome.run(); 
        }
    }

    @SuppressWarnings("unchecked")
    Outcome outcome() {
        Runnable c = commit;
        if (c instanceof ResultPromise.Applied) {
            return ((Applied)c).outcome;
        }
        if (c instanceof ResultPromise.Outcome) {
            return (Outcome) c;
        }
        return null;
    }
    
    final boolean success(T value) {
        return COMMIT_UPDATER.compareAndSet(this, null, new SuccessCommit(value));
    }

    final boolean failure(Throwable exception) {
        return COMMIT_UPDATER.compareAndSet(this, null, new FailureCommit(exception));
    }

    final boolean cancellation(boolean mayInterruptIfRunning) {
        return COMMIT_UPDATER.compareAndSet(this, null, new CancellationCommit(mayInterruptIfRunning));
    }

    final boolean interrupted() {
        return outcome() instanceof ResultPromise.CancellationCommit || isActuallyCancelled();
    }
    
    final boolean commit(boolean mustBeCompleted) {
        if (isActuallyDone()) {
            // OK, already committed
            return false;
        }
        Runnable theCommit = commit;
        if (theCommit instanceof ResultPromise.Outcome) {
            @SuppressWarnings("unchecked")
            Outcome typedOutcome = (Outcome)theCommit;
            if (COMMIT_UPDATER.compareAndSet(this, theCommit, new Applied(typedOutcome))) {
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
    
    @Override 
    public boolean isDone() {
        return super.isDone() || commit != null;
    }
    
    boolean isActuallyDone() { 
        return super.isDone(); 
    }

    @Override 
    public boolean isCancelled() {
        return super.isCancelled() || outcome() instanceof ResultPromise.CancellationCommit;
    }
    
    boolean isActuallyCancelled() { 
        return super.isCancelled(); 
    }

    @Override 
    public boolean isCompletedExceptionally() {
        Outcome o = outcome();
        return super.isCompletedExceptionally()
            || o instanceof ResultPromise.FailureCommit
            || o instanceof ResultPromise.CancellationCommit;   // cancellation is exceptional, per CF contract
    }

    private T decidedGet() throws ExecutionException {
        Outcome o = outcome();
        if (o instanceof ResultPromise.SuccessCommit) {
            return ((SuccessCommit) o).value;
        }
        if (o instanceof ResultPromise.CancellationCommit) {
            throw new CancellationException();
        }
        throw new ExecutionException(((FailureCommit)o).error);
    }

    private T decidedJoin() {
        Outcome o = outcome();
        if (o instanceof ResultPromise.SuccessCommit) {
            return ((SuccessCommit)o).value;
        }
        if (o instanceof ResultPromise.CancellationCommit) {
            throw new CancellationException();
        }
        throw new CompletionException(((FailureCommit) o).error);
    }

    @Override
    public T get() throws InterruptedException, ExecutionException {
        if (!super.isDone() && commit != null) return decidedGet();
        return super.get();
    }

    @Override
    public T join() {
        if (!super.isDone() && commit != null) return decidedJoin();
        return super.join();
    }

    @Override
    public T getNow(T valueIfAbsent) {
        if (super.isDone()) {
            return super.getNow(valueIfAbsent);
        }
        if (commit != null) {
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
            if (commit != null) {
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
        boolean doCancel = mayInterruptIfRunning || !isRunning.getAsBoolean();
        if (!doCancel) {
            return false;
        }
        boolean justCompleted = !isDone() && cancellation(true);
        if (justCompleted) { 
            cancelOuter.run();
            return true;
        } else {
            // This is a part of the finally phase: result is either set, or exception is thrown, or generator ran over
            return false;
        }
    }
    
    @Override
    public Scheduler scheduler() {
        return scheduler;
    }
    
    boolean internalCancel(boolean mayInterruptIfRunning) {
        return super.cancel(mayInterruptIfRunning);
    }
}
