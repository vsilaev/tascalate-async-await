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
package net.tascalate.async.mutiny;

import java.util.concurrent.CompletionStage;
import java.util.function.Function;

import io.smallrye.mutiny.Context;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import net.tascalate.async.AsyncGenerator;
import net.tascalate.async.Scheduler;
import net.tascalate.async.core.AbstractAsyncMethod;
import net.tascalate.async.core.AsyncGeneratorMethod;
import net.tascalate.async.core.AsyncTaskMethod;

public final class __MutinyCallContext {
    private __MutinyCallContext() {
        
    }
    
    public static <T> AsyncGenerator<T> __generator(Multi<? extends T> multi, Scheduler scheduler) {
        return MutinyAsyncAwaitBridge.createGenerator(multi, 1L, scheduler);
    }
    
    public static <T> AsyncGenerator<T> __generator(Multi<? extends T> multi, long batchSize, Scheduler scheduler) {
        return MutinyAsyncAwaitBridge.createGenerator(multi, batchSize, scheduler);
    }
    
    public static Context __mutinyContext(Object context) {
        return null == context ? Context.empty() : (Context)context;
    }
    
    // For await
    public static <T> CompletionStage<T> __convert(Uni<T> uni) {
        return MutinyAsyncAwaitBridge.promise(uni);
    }
    
    // For single result
    public static <T> Uni<T> __convert(AsyncTaskMethod<T> proto, Uni<T> nil) {
        Function<Object, AbstractAsyncMethod> deferred = proto.deferred();
        return Uni.createFrom().context(ctx -> {
            @SuppressWarnings("unchecked")
            AsyncTaskMethod<T> method = (AsyncTaskMethod<T>)deferred.apply(ctx);
            return MutinyAsyncAwaitBridge.uni(method.future());
        });
    }
    
    // For multiple results
    public static <T> Multi<T> __convert(AsyncGeneratorMethod<T> proto, Multi<T> nil) {
        Function<Object, AbstractAsyncMethod> deferred = proto.deferred();
        return MutinyAsyncAwaitBridge.doCreateMulti((sink, ctx) -> {
            @SuppressWarnings("unchecked")
            AsyncGeneratorMethod<T> method = (AsyncGeneratorMethod<T>)deferred.apply(ctx);
            return method.generator().lazyFetch(sink::emit);
        }, false);
    }
}
