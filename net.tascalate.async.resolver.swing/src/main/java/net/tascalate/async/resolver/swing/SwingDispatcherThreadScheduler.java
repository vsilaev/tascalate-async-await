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

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import javax.swing.SwingUtilities;

import net.tascalate.async.SchedulingHint;
import net.tascalate.async.core.CompletionStageHelper;
import net.tascalate.async.core.RestrictedCompletableFuture;
import net.tascalate.async.scheduler.AbstractScheduler;
import net.tascalate.async.scheduler.Contextualizer;

public class SwingDispatcherThreadScheduler extends AbstractScheduler {

    public SwingDispatcherThreadScheduler() {
        this(null, null);
    }
    
    public SwingDispatcherThreadScheduler(Set<Characteristics> characteristics) {
        this(characteristics, null);
    }
    
    public SwingDispatcherThreadScheduler(Contextualizer contextualizer) {
        this(null, contextualizer);
    }
    
    public SwingDispatcherThreadScheduler(Set<Characteristics> characteristics, Contextualizer contextualizer) {
        super(ensureNonInterruptibleCharacteristic(characteristics), contextualizer);
    }

    @Override
    public CompletionStage<?> schedule(Runnable command, Set<SchedulingHint> hints) {
        if (SwingUtilities.isEventDispatchThread()) {
            command.run();
            return CompletableFuture.completedFuture(null);
        } else {
            RestrictedCompletableFuture<?> result = new RestrictedCompletableFuture<>();
            Runnable wrapper = new Runnable() {
                @Override
                public void run() {
                    try {
                        command.run();
                        CompletionStageHelper.completeSuccess(result, null);
                    } catch (Throwable ex) {
                        CompletionStageHelper.completeFailure(result, ex);
                    }
                }
            };
            SwingUtilities.invokeLater(wrapper);
            return result;
        }
    }

    private static Set<Characteristics> ensureNonInterruptibleCharacteristic(Set<Characteristics> characteristics) {
        if (null == characteristics) {
            return characteristics;
        } else if (characteristics.contains(Characteristics.INTERRUPTIBLE)) {
            throw new IllegalArgumentException("Characteristics must not contain " + Characteristics.INTERRUPTIBLE);
        }
        return characteristics;
    }
}
