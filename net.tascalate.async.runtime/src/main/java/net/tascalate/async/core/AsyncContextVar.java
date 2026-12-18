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
package net.tascalate.async.core;

import static net.tascalate.async.core.InternalCallContext.CHECK_THREAD;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

import net.tascalate.async.spi.ThreadVar;

public final class AsyncContextVar<T> {

    public static final int SCHEDULER_VAR_IDX = 0;
    public static final int CONTEXTUALIZER_VAR_IDX = 1;
    public static final int SCOPE_VAR1_IDX = 2;
    public static final int SCOPE_VAR2_IDX = 3;

    private final ThreadVar<T> threadVar;
    private final int idx;

    public AsyncContextVar(int idx, String name) {
        this.idx = idx;
        threadVar = new ThreadVar<>(name);
    }

    public void runWith(T modifiedValue, Runnable code) {
        if (CHECK_THREAD) {
            ThreadAsyncContextBase ctx = ThreadAsyncContextBase.current();
            if (null != ctx) {
                Object previous = ctx.values[idx];
                ctx.values[idx] = modifiedValue;
                try {
                    code.run();
                } finally {
                    ctx.values[idx] = previous;
                }
                return;
            }
        }
        threadVar.runWith(modifiedValue, code);
    }

    public <V> V supplyWith(T modifiedValue, Supplier<V> code) {
        if (CHECK_THREAD) {
            ThreadAsyncContextBase ctx = ThreadAsyncContextBase.current();
            if (null != ctx) {
                Object previous = ctx.values[idx];
                ctx.values[idx] = modifiedValue;
                try {
                    return code.get();
                } finally {
                    ctx.values[idx] = previous;
                }
            }
        }
        return threadVar.supplyWith(modifiedValue, code);
    }

    public <V> V callWith(T modifiedValue, Callable<V> code) throws Exception {
        if (CHECK_THREAD) {
            ThreadAsyncContextBase ctx = ThreadAsyncContextBase.current();
            if (null != ctx) {
                Object previous = ctx.values[idx];
                ctx.values[idx] = modifiedValue;
                try {
                    return code.call();
                } finally {
                    ctx.values[idx] = previous;
                }
            }
        }
        return threadVar.callWith(modifiedValue, code);
    }
    
    public <V> V callWith(T oldValue, T modifiedValue, Callable<V> code) throws Exception {
        if (CHECK_THREAD) {
            ThreadAsyncContextBase ctx = ThreadAsyncContextBase.current();
            if (null != ctx) {
                ctx.values[idx] = modifiedValue;
                try {
                    return code.call();
                } finally {
                    ctx.values[idx] = oldValue;
                }
            }
        }
        return threadVar.callWith(oldValue, modifiedValue, code);
    }

    public T value() {
        ThreadAsyncContextBase ctx = CHECK_THREAD ? ThreadAsyncContextBase.current() : null;
        if (null != ctx) {
            Object value = ctx.values[idx];
            if (null == value) {
                return null;
            }
            @SuppressWarnings("unchecked")
            T result = (T) value;
            return result;
        } else {
            return threadVar.value();
        }
    }

}
