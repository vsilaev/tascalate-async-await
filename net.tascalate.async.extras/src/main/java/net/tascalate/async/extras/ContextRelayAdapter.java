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
package net.tascalate.async.extras;

import java.util.Objects;
import java.util.function.Function;

import net.tascalate.async.scheduler.Contextualizer;
import net.tascalate.concurrent.var.ContextRelay;

public final class ContextRelayAdapter implements Contextualizer {
    
    private final ContextRelay<?> contextRelay;
    
    private ContextRelayAdapter(ContextRelay<?> contextRelay) {
        this.contextRelay = Objects.requireNonNull(contextRelay, "contextRelay");
    }

    @Override
    public Runnable contextualize(Runnable code) {
        return contextRelay.contextual(code);
    }
    
    @Override
    public <T, R> Function<T, R> contextualize(Function<T, R> code) {
        return contextRelay.contextual(code);
    }

    public static Contextualizer of(ContextRelay<?> relay) {
        return new ContextRelayAdapter(relay);
    }
}
