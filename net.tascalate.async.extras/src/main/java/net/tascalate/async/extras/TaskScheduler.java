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
package net.tascalate.async.extras;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

import java.util.concurrent.ExecutorService;
import java.util.function.Predicate;

import net.tascalate.async.SchedulingHint;
import net.tascalate.async.scheduler.AbstractExecutorScheduler;
import net.tascalate.async.scheduler.Contextualizer;
import net.tascalate.async.scheduler.SchedulingOptimizationPolicy;
import net.tascalate.concurrent.CompletableTask;
import net.tascalate.concurrent.Promise;
import net.tascalate.concurrent.Promises;

public class TaskScheduler extends AbstractExecutorScheduler<ExecutorService> {
    
    private static final Set<Characteristic> DEFAULT_CHARACTERISTICS =
            Collections.singleton(Characteristic.INTERRUPTIBLE);

    private final Predicate<Set<SchedulingHint>> optimizeScheduling;

    public TaskScheduler(ExecutorService executor) {
        this(executor, DEFAULT_CHARACTERISTICS, Contextualizer.NOP);
    }
    
    public TaskScheduler(ExecutorService executor, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(executor, DEFAULT_CHARACTERISTICS, null, optimizeScheduling);
    }
    
    public TaskScheduler(ExecutorService executor, Set<Characteristic> characteristics) {
        this(executor, characteristics, Contextualizer.NOP);
    }
    
    public TaskScheduler(ExecutorService executor, Set<Characteristic> characteristics, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(executor, characteristics, null, optimizeScheduling);
    }

    public TaskScheduler(ExecutorService executor, Contextualizer contextualizer) {
        this(executor, DEFAULT_CHARACTERISTICS, contextualizer);
    }
    
    public TaskScheduler(ExecutorService executor, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(executor, DEFAULT_CHARACTERISTICS, contextualizer, optimizeScheduling);
    }   
    
    public TaskScheduler(ExecutorService executor, Set<Characteristic> characteristics, Contextualizer contextualizer) {
        this(executor, characteristics, contextualizer, SchedulingOptimizationPolicy.NEVER);
    }
    
    public TaskScheduler(ExecutorService executor, Set<Characteristic> characteristics, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        super(executor, requireInterruptible(characteristics), contextualizer);
        this.optimizeScheduling = Objects.requireNonNull(optimizeScheduling, "optimizeScheduling");
    }
    
    @Override
    public Promise<?> schedule(Runnable command, Set<SchedulingHint> hints) {
        if (optimizeScheduling.test(hints) && canScheduleOnCurrentThread()) {
            try {
                command.run();
                return Promises.success(null);
            } catch (Throwable ex) {
                return Promises.failure(ex);
            }
        }
        try {
            return CompletableTask.runAsync(command, executor);
        } catch (Throwable ex) {
            return Promises.failure(ex);
        }
    }
}
