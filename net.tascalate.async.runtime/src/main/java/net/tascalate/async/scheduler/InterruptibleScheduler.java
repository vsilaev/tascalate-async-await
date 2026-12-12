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
package net.tascalate.async.scheduler;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.Predicate;

import net.tascalate.async.SchedulingHint;
import net.tascalate.async.core.RestrictedCompletableFuture;

public class InterruptibleScheduler extends AbstractExecutorScheduler<ExecutorService> {
    
    private static final Set<Characteristic> DEFAULT_CHARACTERISTICS =
            Collections.singleton(Characteristic.INTERRUPTIBLE);
    
    private static final class Scheduled extends RestrictedCompletableFuture<Void> {
        private Future<?> delegate;
        private boolean cancelled;
        private boolean interruptOnCancel;

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            if (!super.cancel(mayInterruptIfRunning)) {
                return false;
            }
            Future<?> f;
            synchronized (this) {
                cancelled = true;
                interruptOnCancel = mayInterruptIfRunning;
                f = delegate;
            }
            if (f != null) {
                f.cancel(mayInterruptIfRunning);
            }
            return true;
        }

        void attach(Future<?> f) {
            boolean cancelNow, interrupt;
            synchronized (this) {
                delegate = f;
                cancelNow = cancelled;
                interrupt = interruptOnCancel;
            }
            if (cancelNow) {
                f.cancel(interrupt);
            }
        }
    }
    
    private final Predicate<Set<SchedulingHint>> optimizeScheduling;
    
    public InterruptibleScheduler(ExecutorService executor) {
        this(executor, DEFAULT_CHARACTERISTICS, Contextualizer.NOP);
    }
    
    public InterruptibleScheduler(ExecutorService executor, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(executor, DEFAULT_CHARACTERISTICS, null, optimizeScheduling);
    }
    
    public InterruptibleScheduler(ExecutorService executor, Set<Characteristic> characteristics) {
        this(executor, characteristics, Contextualizer.NOP);
    }
    
    public InterruptibleScheduler(ExecutorService executor, Set<Characteristic> characteristics, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(executor, characteristics, null, optimizeScheduling);
    }

    public InterruptibleScheduler(ExecutorService executor, Contextualizer contextualizer) {
        this(executor, DEFAULT_CHARACTERISTICS, contextualizer);
    }
    
    public InterruptibleScheduler(ExecutorService executor, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(executor, DEFAULT_CHARACTERISTICS, contextualizer, optimizeScheduling);
    }   
    
    public InterruptibleScheduler(ExecutorService executor, Set<Characteristic> characteristics, Contextualizer contextualizer) {
        this(executor, characteristics, contextualizer, SchedulingOptimizationPolicy.NEVER);
    }
    
    public InterruptibleScheduler(ExecutorService executor, Set<Characteristic> characteristics, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        super(executor, requireInterruptible(characteristics), contextualizer);
        this.optimizeScheduling = Objects.requireNonNull(optimizeScheduling, "optimizeScheduling");
    }
    
    @Override
    public CompletionStage<?> schedule(Runnable command, Set<SchedulingHint> hints) {
        if (optimizeScheduling.test(hints) && canScheduleOnCurrentThread()) {
            try {
                command.run();
                return success();
            } catch (Throwable ex) {
                return failure(ex);
            }
        }
        
        Scheduled result = new Scheduled();
        Runnable wrapped = () -> {
            if (result.isCancelled()) {
                return;
            }
            try {
                command.run();
                success(result, null);
            } catch (Throwable ex) {
                failure(result, ex);
            }
        };
        try {
            result.attach(executor.submit(wrapped));
        } catch (Throwable ex) {
            failure(result, ex);
        }
        return result;
    }
}
