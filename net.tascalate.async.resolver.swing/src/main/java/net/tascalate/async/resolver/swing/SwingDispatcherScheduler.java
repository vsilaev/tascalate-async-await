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
package net.tascalate.async.resolver.swing;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

import javax.swing.SwingUtilities;

import net.tascalate.async.SchedulingHint;
import net.tascalate.async.core.RestrictedCompletableFuture;
import net.tascalate.async.scheduler.AbstractScheduler;
import net.tascalate.async.scheduler.Contextualizer;
import net.tascalate.async.scheduler.SchedulingOptimizationPolicy;

/**
 * Scheduler backed by Swing's Event Dispatch Thread.
 * <p>
 * Never {@link Characteristic#INTERRUPTIBLE} (the EDT cannot be interrupted),
 * and optionally {@link Characteristic#CANCELLABLE} (cancellation prevents a
 * queued task from starting, but cannot stop a running one).
 */
public class SwingDispatcherScheduler extends AbstractScheduler {

    private static final Set<Characteristic> DEFAULT_CHARACTERISTICS =
        EnumSet.of(Characteristic.CANCELLABLE);

    private final Predicate<Set<SchedulingHint>> optimizeScheduling;
    private final boolean isCancellable;

    public SwingDispatcherScheduler() {
        this(DEFAULT_CHARACTERISTICS, (Contextualizer)null, SchedulingOptimizationPolicy.NEVER);
    }

    public SwingDispatcherScheduler(Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(DEFAULT_CHARACTERISTICS, (Contextualizer)null, optimizeScheduling);
    }

    public SwingDispatcherScheduler(Set<Characteristic> characteristics) {
        this(characteristics, (Contextualizer)null, SchedulingOptimizationPolicy.NEVER);
    }

    public SwingDispatcherScheduler(Set<Characteristic> characteristics, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(characteristics, (Contextualizer)null, optimizeScheduling);
    }

    public SwingDispatcherScheduler(Contextualizer contextualizer) {
        this(DEFAULT_CHARACTERISTICS, contextualizer, SchedulingOptimizationPolicy.NEVER);
    }

    public SwingDispatcherScheduler(Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        this(DEFAULT_CHARACTERISTICS, contextualizer, optimizeScheduling);
    }

    public SwingDispatcherScheduler(Set<Characteristic> characteristics, Contextualizer contextualizer) {
        this(characteristics, contextualizer, SchedulingOptimizationPolicy.NEVER);
    }

    public SwingDispatcherScheduler(Set<Characteristic> characteristics, Contextualizer contextualizer, Predicate<Set<SchedulingHint>> optimizeScheduling) {
        super(requireNonInterruptible(characteristics), contextualizer);
        this.optimizeScheduling = Objects.requireNonNull(optimizeScheduling, "optimizeScheduling");
        this.isCancellable = hasCharacteristic(Characteristic.CANCELLABLE);
    }
    
    @Override
    public CompletionStage<?> schedule(Runnable command, Set<SchedulingHint> hints) {
        if (!isCancellable && optimizeScheduling.test(hints) && SwingUtilities.isEventDispatchThread()) {
            try {
                command.run();
                return success();
            } catch (Throwable ex) {
                return failure(ex);
            } 
        } else {
            RestrictedCompletableFuture<?> result = new RestrictedCompletableFuture<>();
            Runnable wrapper = new Runnable() {
                @Override
                public void run() {
                    try {
                        if (result.isCancelled()) {
                            return;
                        }
                        command.run();
                        success(result, null);
                    } catch (Throwable ex) {
                        failure(result, ex);
                    }
                }
            };
            try {
                SwingUtilities.invokeLater(wrapper);
            } catch (Throwable ex) {
                failure(result, ex);
            }
            return result;
        }
    }

    private static Set<Characteristic> requireNonInterruptible(Set<Characteristic> characteristics) {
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
