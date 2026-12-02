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
package net.tascalate.async.reactor;

import java.util.concurrent.CompletionStage;

import net.tascalate.async.AsyncGenerator;
import net.tascalate.async.CallContext;
import net.tascalate.async.Scheduler;
import net.tascalate.async.suspendable;
import net.tascalate.async.core.AsyncGeneratorMethod;
import net.tascalate.async.core.AsyncMethodExecutor;
import net.tascalate.async.core.AsyncTaskMethod;
import net.tascalate.async.core.InternalCallContext;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

public final class ReactorCallContext {
    
    public static final ReactorLambda reactor = new ReactorLambda();
    
    private ReactorCallContext() {}

    public static @suspendable <T> T await(Mono<T> mono) {
        return AsyncMethodExecutor.await(__convert(mono));
    }

    // Synonym for async in "return async(value)" 
    // I.e. "return mono(value)"
    public static <T> Mono<T> mono(T value) {
        return methodCallMustBeReplaced(); 
    }
    
    @SuppressWarnings("unchecked")
    public static <T> FluxYield<T> flux() {
        return (FluxYield<T>)FluxYield.INSTANCE;
    }
    
    @SuppressWarnings("unchecked")
    public static <T> FluxYield<T> flux(Class<T> type) {
        return (FluxYield<T>)FluxYield.INSTANCE;
    }
    
    public static <T> AsyncGenerator<T> generator(Flux<? extends T> flux) {
        return __generator(flux, CallContext.scheduler());
    }
    
    public static ContextView reactorContext() {
        return __reactorContext(InternalCallContext.context(true));
    }
    
    public static <T> AsyncGenerator<T> __generator(Flux<? extends T> flux, Scheduler scheduler) {
        return ReactorAsyncAwaitBridge.createGenerator(flux, scheduler);
    }
    
    public static ContextView __reactorContext(Object context) {
        return null == context ? Context.empty() : (ContextView)context;
    }
    
    // For await
    public static <T> CompletionStage<T> __convert(Mono<T> mono) {
        return ReactorAsyncAwaitBridge.promise(mono);
    }
    
    // For single result
    public static <T> Mono<T> __convert(AsyncTaskMethod<T> proto, Mono<T> nil) {
        return Mono.deferContextual(ctx -> {
            AsyncTaskMethod<T> method = proto.clone();
            method.startNow(ctx);
            return ReactorAsyncAwaitBridge.mono(method.future()); 
        });
    }
    
    // For multiple results
    public static <T> Flux<T> __convert(AsyncGeneratorMethod<T> proto, Flux<T> nil) {
        return ReactorAsyncAwaitBridge.doCreateFlux((sink, ctx) -> {
            AsyncGeneratorMethod<T> method = proto.clone();
            method.startNow(ctx);
            return method.generator().lazyFetch(sink::next);
        }, false);
    }
    
    static <R> R methodCallMustBeReplaced() {
        throw new IllegalStateException("Method call must be replaced by bytecode enhancer");
    }
}
