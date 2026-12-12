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
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;

import net.tascalate.async.Scheduler;
import net.tascalate.async.core.CompletionStageHelper;
import net.tascalate.async.core.RestrictedCompletableFuture;

public abstract class AbstractScheduler implements Scheduler {
    private final Set<Characteristic> declared;
    private final Set<Characteristic> effective;
    private final Contextualizer contextualizer;

    protected AbstractScheduler(Set<Characteristic> characteristics, Contextualizer contextualizer) {
        this.declared = (null == characteristics || characteristics.isEmpty())
            ? Collections.emptySet()
            : Collections.unmodifiableSet(EnumSet.copyOf(characteristics));
        this.effective = Characteristic.expand(this.declared);
        this.contextualizer = contextualizer == null ? Contextualizer.NOP : contextualizer;
    }

    @Override
    public Set<Characteristic> characteristics() {
        return declared;
    }

    @Override
    public boolean hasCharacteristic(Characteristic c) {
        return effective.contains(Objects.requireNonNull(c, "characteristic"));
    }

    @Override
    public Runnable contextualize(Runnable resumeContinuation) {
        return contextualizer.contextualize(resumeContinuation);
    }

    @Override
    public <T, R> Function<T, R> contextualize(Function<T, R> deferredAction) {
        return contextualizer.contextualize(deferredAction);
    }

    @Override
    public String toString() {
        String name = getClass().getSimpleName();
        return String.format(
            "%s[characteristics=%s, contextualizer=%s]",
            name.isEmpty() ? getClass().getName() : name,
            declared,
            null == contextualizer ? "<none>" : contextualizer
        );
    }

    protected static <T> boolean success(RestrictedCompletableFuture<T> result, T value) {
        return CompletionStageHelper.completeSuccess(result, value);
    }
    
    protected static <T> boolean failure(RestrictedCompletableFuture<T> result, Throwable exception) {
        return CompletionStageHelper.completeFailure(result, exception);
    }

    
    protected static <T> CompletionStage<T> success() {
        return success(null);
    }
    
    protected static <T> CompletionStage<T> success(T value) {
        RestrictedCompletableFuture<T> success = new RestrictedCompletableFuture<>();
        CompletionStageHelper.completeSuccess(success, value);
        return success;
    }

    
    protected static <T> CompletionStage<T> failure(Throwable ex) {
        RestrictedCompletableFuture<T> failure = new RestrictedCompletableFuture<>();
        CompletionStageHelper.completeFailure(failure, ex);
        return failure;
    }
    
    
    protected static Set<Characteristic> requireInterruptible(Set<Characteristic> characteristics) {
        if (null != characteristics) {
            for (Characteristic c : characteristics) {
                if (c.implies(Characteristic.INTERRUPTIBLE)) {
                    return characteristics;
                }
            }
        }
        throw new IllegalArgumentException(
            "Characteristics must imply " + Characteristic.INTERRUPTIBLE + ", got: " + characteristics);
    }
}