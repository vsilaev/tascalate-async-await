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
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;

import net.tascalate.async.Scheduler;
import net.tascalate.async.SchedulingHint;
import net.tascalate.async.core.RestrictedCompletableFuture;

public class SimpleScheduler extends AbstractExecutorScheduler<Executor> {
    
    private static final Set<Characteristic> DEFAULT_CHARACTERISTICS =
            Collections.singleton(Characteristic.CANCELLABLE);
    
    public static final Scheduler SAME_THREAD_SCHEDULER = new SimpleScheduler(Runnable::run, Collections.emptySet()) {
        @Override
        public String toString() {
            return "<same-thread-contextless-scheduler>";
        }
    };
    
    public SimpleScheduler(Executor executor) {
        this(executor, DEFAULT_CHARACTERISTICS, null);
    }
    
    public SimpleScheduler(Executor executor, Set<Characteristic> characteristics) {
        this(executor, characteristics, null);
    }

    public SimpleScheduler(Executor executor, Contextualizer contextualizer) {
        this(executor, DEFAULT_CHARACTERISTICS, contextualizer);
    }        
    
    public SimpleScheduler(Executor executor, Set<Characteristic> characteristics, Contextualizer contextualizer) {
        super(executor, requireNonInterruptibleCharacteristic(characteristics), contextualizer);
    }
    
    @Override
    public CompletionStage<?> schedule(Runnable command, Set<SchedulingHint> hints) {
        RestrictedCompletableFuture<?> result = new RestrictedCompletableFuture<Void>();
        Runnable wrapper = () -> {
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
            executor.execute(wrapper);
        } catch (Throwable ex) {
            failure(result, ex);
        }
        return result;
    }
    
    private static Set<Characteristic> requireNonInterruptibleCharacteristic(Set<Characteristic> characteristics) {
        if (null != characteristics) {
            for (Characteristic c : characteristics) {
                if (c.implies(Characteristic.INTERRUPTIBLE)) {
                    throw new IllegalArgumentException(
                        "Characteristics must not imply " + Characteristic.INTERRUPTIBLE + ": " + c);
                }
            }
        }
        return characteristics;
    }
}
