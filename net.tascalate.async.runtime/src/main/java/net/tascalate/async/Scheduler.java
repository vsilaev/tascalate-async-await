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
package net.tascalate.async;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;
import java.util.function.Predicate;

import net.tascalate.async.scheduler.Contextualizer;
import net.tascalate.async.scheduler.InterruptibleScheduler;
import net.tascalate.async.scheduler.SimpleScheduler;

public interface Scheduler {
    
    enum Characteristic {
        CANCELLABLE,
        INTERRUPTIBLE(CANCELLABLE);

        private final Set<Characteristic> closure;

        Characteristic(Characteristic... directlyImplied) {
            Set<Characteristic> all = new HashSet<>(4);
            all.add(this);
            for (Characteristic c : directlyImplied) {
                all.addAll(Objects.requireNonNull(c, "directlyImplied").closure);
            }
            this.closure = Collections.unmodifiableSet(all);
        }

        /** Full transitive closure, including {@code this}. Immutable. */
        public Set<Characteristic> implied() {
            return closure;
        }

        public boolean implies(Characteristic other) {
            return closure.contains(other);
        }
        
        public static Set<Characteristic> expand(Set<Characteristic> declared) {
            if (declared == null || declared.isEmpty()) {
                return Collections.emptySet();
            }
            Set<Characteristic> all = new HashSet<>(declared.size() * 2);
            for (Characteristic c : declared) {
                all.addAll(c.implied());
            }
            return Collections.unmodifiableSet(all);
        }
    }
    
    default Set<Characteristic> characteristics() {
        return Collections.emptySet();
    }
    
    default boolean hasCharacteristic(Characteristic c) {
        for (Characteristic k : characteristics()) {
            if (k.implies(c)) {
                return true;
            }
        }
        return false;
    }
    
    default Runnable contextualize(Runnable resumeContinuation) {
        return resumeContinuation;
    }
    
    default <T, R> Function<T, R> contextualize(Function<T, R> deferredAction) {
        return deferredAction;
    }
    
    default Scheduler withContextualizer(Contextualizer altContextualizer) {
        Objects.requireNonNull(altContextualizer, "altContextualizer");
        
        return new Delegate(this) {

            @Override
            public Runnable contextualize(Runnable resumeContinuation) {
                return altContextualizer.contextualize(resumeContinuation);
            }

            @Override
            public <T, R> Function<T, R> contextualize(Function<T, R> deferredAction) {
                return altContextualizer.contextualize(deferredAction);
            }
            
        };
    }
    
    abstract public CompletionStage<?> schedule(Runnable runnable, Set<SchedulingHint> hints);

    public static void installDefaultScheduler(Scheduler scheduler) {
        DefaultSchedulerHolder.setOnce(scheduler);
    }
    
    public static Scheduler defaultScheduler() {
        return DefaultSchedulerHolder.get();
    }
    
    public static Scheduler sameThreadContextless() {
        return SimpleScheduler.SAME_THREAD_SCHEDULER;
    }
    
    public static Scheduler nonInterruptible(Executor executor) {
        return new SimpleScheduler(executor);
    }
    
    public static Scheduler nonInterruptible(Executor executor, Contextualizer contextualizer) {
        return new SimpleScheduler(executor, contextualizer);
    }
    
    public static Scheduler interruptible(ExecutorService executor) {
        return new InterruptibleScheduler(executor);
    }
    
    public static Scheduler interruptible(ExecutorService executor, Contextualizer contextualizer) {
        return new InterruptibleScheduler(executor, contextualizer);
    }
    
    public static Scheduler interruptible(ExecutorService executor, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        return new InterruptibleScheduler(executor, contextualizer, optimizeScheduling);
    }
    
    public static class Delegate implements Scheduler {

        private final Scheduler delegate;
        
        protected Delegate(Scheduler delegate) {
            this.delegate = Objects.requireNonNull(delegate, "delegate");
        }
        
        @Override
        public Set<Characteristic> characteristics() {
            return delegate.characteristics();
        }

        @Override
        public boolean hasCharacteristic(Characteristic c) {
            return delegate.hasCharacteristic(c);
        }

        @Override
        public Runnable contextualize(Runnable resumeContinuation) {
            return delegate.contextualize(resumeContinuation);
        }

        @Override
        public <T, R> Function<T, R> contextualize(Function<T, R> deferredAction) {
            return delegate.contextualize(deferredAction);
        }
        
        @Override
        public Scheduler withContextualizer(Contextualizer altContextualizer) {
            return delegate.withContextualizer(altContextualizer);
        }

        @Override
        public CompletionStage<?> schedule(Runnable runnable, Set<SchedulingHint> hints) {
            return delegate.schedule(runnable, hints);
        }
        
        @Override
        public String toString() {
            return "<scheduler-delegate-of[" + delegate.toString() + "]>";
        }
    }
}
