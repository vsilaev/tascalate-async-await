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
package net.tascalate.async.spring.scheduler;

import java.lang.invoke.MethodHandles.Lookup;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import net.tascalate.async.Scheduler;
import net.tascalate.async.spi.MethodDefinition;
import net.tascalate.async.spi.SchedulerResolver;

final class SchedulerResolverReference implements SchedulerResolver {
    
    static final class Link {
        final SchedulerResolver resolver;
        final Link next;
        Link(SchedulerResolver r, Link n) { 
            resolver = r; 
            next = n; 
        }
    }

    private final AtomicReference<Link> head = new AtomicReference<>();
    private final int priority;
    
    SchedulerResolverReference(int priority) {
        this.priority = priority;
    }

    @Override public int priority() { 
        return priority; 
    }

    @Override
    public Scheduler resolve(Object owner, Lookup l, MethodDefinition m) {
        for (Link n = head.get(); n != null; n = n.next) {
            Scheduler s = n.resolver.resolve(owner, l, m);
            if (null != s) {
                return s;
            }
        }
        return null;
    }

    Runnable install(SchedulerResolver delegate) {
        Objects.requireNonNull(delegate, "delegate");
        Link prev = head.updateAndGet(h -> has(h, delegate) ? h : new Link(delegate, h));
        if (has(prev, delegate)) {
            return () -> {}; // shared instance: not ours to remove
        }
        return () -> head.updateAndGet(h -> without(h, delegate));
    }

    private static boolean has(Link h, SchedulerResolver d) {
        for (Link n = h; n != null; n = n.next) {
            if (n.resolver == d) {
                return true;
            }
        }
        return false;
    }

    private static Link without(Link h, SchedulerResolver d) {
        if (h == null) {
            return null;
        }
        if (h.resolver == d) {
            return h.next; // identity ⇒ at most one match
        }
        Link tail = without(h.next, d);
        return tail == h.next ? h : new Link(h.resolver, tail); // structural sharing
    }
}