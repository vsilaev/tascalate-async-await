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
package net.tascalate.async.reactor;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.function.Predicate;

import net.tascalate.async.SchedulingHint;
import net.tascalate.async.scheduler.AbstractScheduler;
import net.tascalate.async.scheduler.Contextualizer;
import net.tascalate.async.scheduler.ExecutorThreadOwnership;
import net.tascalate.async.scheduler.SchedulingOptimizationPolicy;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Base class for schedulers backed by a Reactor {@link Scheduler}.
 * <p>
 * Concrete subclasses decide:
 * <ul>
 *   <li>Which Reactor scheduler to use as the delegate.</li>
 *   <li>Whether to allow inline execution on the calling thread.</li>
 *   <li>Which {@link Characteristic}s to advertise.</li>
 * </ul>
 */
public abstract class ReactorSchedulerAdapter extends AbstractScheduler {
    
    static final Set<Characteristic> DEFAULT_INTERRUPTIBLE_CHARACTERISTICS =
        Collections.singleton(Characteristic.INTERRUPTIBLE);

    protected final Scheduler delegate;

    protected ReactorSchedulerAdapter(Scheduler delegate, Set<Characteristic> characteristics, Contextualizer contextualizer) {
        super(characteristics, contextualizer);
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public CompletionStage<?> schedule(Runnable command, Set<SchedulingHint> hints) {
        if (shouldInline(hints)) {
            try {
                command.run();
                return success();
            } catch (Throwable ex) {
                return failure(ex);
            }
        }

        try {
            return Mono.fromRunnable(command)
                       .subscribeOn(delegate)
                       .toFuture();
        } catch (Throwable ex) {
            return failure(ex);
        }
    }

    /**
     * Decide whether to run {@code command} inline on the calling thread.
     */
    protected abstract boolean shouldInline(Set<SchedulingHint> hints);

    // =========================================================================
    // Reactor Scheduler-based variants
    // =========================================================================

    /**
     * Conservative inlining: wraps a Reactor {@link Scheduler} (default: {@code boundedElastic()}),
     * advertises {@link Characteristic#INTERRUPTIBLE}, and allows inline execution only when
     * the current thread is not interrupted and not a Reactor {@code NonBlocking} thread.
     * <p>
     * This is the safe default: it prevents accidental blocking of Reactor event loops.
     */
    public static class Conservative extends ReactorSchedulerAdapter {
        private final Predicate<Set<SchedulingHint>> optimizeScheduling;

        public Conservative() {
            this(Schedulers.boundedElastic(), DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, SchedulingOptimizationPolicy.NEVER);
        }

        public Conservative(Scheduler delegate) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, SchedulingOptimizationPolicy.NEVER);
        }

        public Conservative(Scheduler delegate, Contextualizer contextualizer) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, contextualizer, SchedulingOptimizationPolicy.NEVER);
        }

        public Conservative(Scheduler delegate, Predicate<Set<SchedulingHint>> optimizeScheduling) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, optimizeScheduling);
        }

        public Conservative(Scheduler delegate, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, contextualizer, optimizeScheduling);
        }

        public Conservative(Scheduler delegate,
                            Set<Characteristic> characteristics,
                            Contextualizer contextualizer,
                            Predicate<Set<SchedulingHint>> optimizeScheduling) {
            
            super(delegate, requireInterruptible(characteristics), contextualizer);
            this.optimizeScheduling = Objects.requireNonNull(optimizeScheduling, "optimizeScheduling");
        }

        @Override
        protected boolean shouldInline(Set<SchedulingHint> hints) {
            return optimizeScheduling.test(hints) && 
                   !Thread.currentThread().isInterrupted() && 
                   !Schedulers.isInNonBlockingThread();
        }
    }

    /**
     * Optimistic inlining: wraps a Reactor {@link Scheduler}, advertises
     * {@link Characteristic#INTERRUPTIBLE}, and allows inline execution on any thread
     * (including Reactor {@code NonBlocking} threads) when the hints policy permits.
     * <p>
     * Use this only when you are certain the continuation will not block, or when the 
     * hints policy already excludes blocking calls.
     */
    public static class Optimistic extends ReactorSchedulerAdapter {
        private final Predicate<Set<SchedulingHint>> optimizeScheduling;

        public Optimistic() {
            this(Schedulers.boundedElastic(), DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, SchedulingOptimizationPolicy.NEVER);
        }

        public Optimistic(Scheduler delegate) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, SchedulingOptimizationPolicy.NEVER);
        }

        public Optimistic(Scheduler delegate, Contextualizer contextualizer) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, contextualizer, SchedulingOptimizationPolicy.NEVER);
        }

        public Optimistic(Scheduler delegate, Predicate<Set<SchedulingHint>> optimizeScheduling) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, optimizeScheduling);
        }

        public Optimistic(Scheduler delegate, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
            this(delegate, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, contextualizer, optimizeScheduling);
        }

        public Optimistic(Scheduler delegate,
                          Set<Characteristic> characteristics,
                          Contextualizer contextualizer,
                          Predicate<Set<SchedulingHint>> optimizeScheduling) {
            super(delegate, requireInterruptible(characteristics), contextualizer);
            this.optimizeScheduling = Objects.requireNonNull(optimizeScheduling, "optimizeScheduling");
        }

        @Override
        protected boolean shouldInline(Set<SchedulingHint> hints) {
            return optimizeScheduling.test(hints) && !Thread.currentThread().isInterrupted();
        }
    }

    // =========================================================================
    // Executor-based variants
    // =========================================================================

    /**
     * Wraps a plain {@link Executor} via {@link Schedulers#fromExecutor(Executor)}.
     * <p>
     * Advertises only {@link Characteristic#CANCELLABLE} (not {@link Characteristic#INTERRUPTIBLE}),
     * because the underlying executor cannot interrupt a running task.
     * <p>
     * Never allows inline execution; all work is submitted to the executor.
     * Mirrors the semantics of {@code SimpleScheduler}.
     */
    public static class CancelOnly extends ReactorSchedulerAdapter {

        private static final Set<Characteristic> DEFAULT_CHARACTERISTICS =
            Collections.singleton(Characteristic.CANCELLABLE);

        public CancelOnly(Executor executor) {
            this(Schedulers.fromExecutor(executor), DEFAULT_CHARACTERISTICS, Contextualizer.NOP);
        }

        public CancelOnly(Executor executor, Contextualizer contextualizer) {
            this(Schedulers.fromExecutor(executor), DEFAULT_CHARACTERISTICS, contextualizer);
        }

        public CancelOnly(Scheduler delegate,
                                Set<Characteristic> characteristics,
                                Contextualizer contextualizer) {
            super(delegate, requireStrictlyCancellable(characteristics), contextualizer);
        }

        @Override
        protected boolean shouldInline(Set<SchedulingHint> hints) {
            return false;
        }
        
        private static Set<Characteristic> requireStrictlyCancellable(Set<Characteristic> characteristics) {
            if (characteristics == null || characteristics.isEmpty()) {
                throw new IllegalArgumentException("Characteristics must imply " + Characteristic.CANCELLABLE);
            }

            boolean cancellable = false;
            boolean interruptible = false;

            for (Characteristic c : characteristics) {
                if (c.implies(Characteristic.CANCELLABLE)) {
                    cancellable = true;
                }
                if (c.implies(Characteristic.INTERRUPTIBLE)) {
                    interruptible = true;
                }
            }

            if (interruptible) {
                throw new IllegalArgumentException("Characteristics must not imply " + Characteristic.INTERRUPTIBLE);
            }
            if (!cancellable) {
                throw new IllegalArgumentException("Characteristics must imply " + Characteristic.CANCELLABLE);
            }

            return characteristics;
        }
    }

    /**
     * Wraps an {@link ExecutorService} via {@link Schedulers#fromExecutorService(ExecutorService)}.
     * <p>
     * Advertises {@link Characteristic#INTERRUPTIBLE}, and allows inline execution when:
     * <ul>
     *   <li>The hints policy permits it.</li>
     *   <li>The current thread is not interrupted.</li>
     *   <li>The current thread is owned by the wrapped {@link ExecutorService}.</li>
     * </ul>
     * <p>
     * Mirrors the semantics of {@code InterruptibleScheduler}.
     */
    public static class Interruptible extends ReactorSchedulerAdapter {

        private final ExecutorService executorService;
        private final Predicate<Set<SchedulingHint>> optimizeScheduling;

        public Interruptible(ExecutorService executorService) {
            this(executorService, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, SchedulingOptimizationPolicy.NEVER);
        }

        public Interruptible(ExecutorService executorService, Contextualizer contextualizer) {
            this(executorService, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, contextualizer, SchedulingOptimizationPolicy.NEVER);
        }

        public Interruptible(ExecutorService executorService, Predicate<Set<SchedulingHint>> optimizeScheduling) {
            this(executorService, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, Contextualizer.NOP, optimizeScheduling);
        }

        public Interruptible(ExecutorService executorService, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
            this(executorService, DEFAULT_INTERRUPTIBLE_CHARACTERISTICS, contextualizer, optimizeScheduling);
        }

        public Interruptible(ExecutorService executorService,
                             Set<Characteristic> characteristics,
                             Contextualizer contextualizer,
                             Predicate<Set<SchedulingHint>> optimizeScheduling) {
            super(Schedulers.fromExecutorService(executorService), requireInterruptible(characteristics), contextualizer);
            this.executorService = Objects.requireNonNull(executorService, "executorService");
            this.optimizeScheduling = Objects.requireNonNull(optimizeScheduling, "optimizeScheduling");
        }

        @Override
        protected boolean shouldInline(Set<SchedulingHint> hints) {
            return optimizeScheduling.test(hints) && canScheduleOnCurrentThread();
        }

        private boolean canScheduleOnCurrentThread() {
            Thread currentThread = Thread.currentThread();
            return !currentThread.isInterrupted()
                   && ExecutorThreadOwnership.isOwnerOf(executorService, currentThread);
        }
    }
}