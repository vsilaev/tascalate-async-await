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
import java.util.Set;
import java.util.function.Function;

import net.tascalate.async.Scheduler;

public abstract class AbstractScheduler implements Scheduler {
    private final Set<Characteristics> characteristics;
    private final Contextualizer contextualizer;
    
    protected AbstractScheduler(Set<Characteristics> characteristics, Contextualizer contextualizer) {
        this.characteristics = null != characteristics ? Collections.unmodifiableSet(characteristics) : EnumSet.noneOf(Scheduler.Characteristics.class);
        this.contextualizer  = contextualizer;
    }
    
    @Override
    public Set<Characteristics> characteristics() {
        return characteristics;
    }
    
    
    @Override
    public Runnable contextualize(Runnable resumeContinuation) {
        return contextualizer == null ? resumeContinuation : contextualizer.contextualize(resumeContinuation);
    } 
    
    @Override
    public <T, R> Function<T, R> contextualize(Function<T, R> deferredAction) {
        return contextualizer == null ? deferredAction : contextualizer.contextualize(deferredAction);
    }
    
    @Override
    public String toString() {
        return String.format(
            "%s[characteristics=%s, contextualizer=%s]",
            getClass().getSimpleName(), 
            characteristics, 
            null == contextualizer || Function.identity().equals(contextualizer) ? "<none>" : contextualizer.toString()
        );
    }
}
