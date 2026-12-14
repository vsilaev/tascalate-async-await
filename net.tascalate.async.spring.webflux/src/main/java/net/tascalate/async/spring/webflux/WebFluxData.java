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
package net.tascalate.async.spring.webflux;

import java.util.Set;
import java.util.function.Function;

import org.springframework.web.server.ServerWebExchange;

import net.tascalate.async.Scheduler;
import net.tascalate.async.spring.AsyncAwaitContextItem;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

final class WebFluxData {

    private static final WebFluxData EMPTY = new WebFluxData(Context.empty(), null, null);
    private static final WebFluxDataHolder HOLDER = WebFluxDataHolder.newInstance();
    
    private /*final*/ ContextView context;
    private /*final*/ ServerWebExchange serverWebExchange;
    private /*final*/ Scheduler asyncAwaitScheduler;
    
    WebFluxData(ContextView context, ServerWebExchange serverWebExchange, Scheduler asyncAwaitScheduler) {
        this.context = null == context ? Context.empty() : context;
        this.serverWebExchange = serverWebExchange;
        this.asyncAwaitScheduler = asyncAwaitScheduler;
    }
    
    ContextView context() {
        return context;
    }
    
    ServerWebExchange serverWebExchange() {
        return serverWebExchange;
    }
    
    Scheduler asyncAwaitScheduler() {
        return asyncAwaitScheduler;
    }
    
    boolean isEmpty() {
        return null == asyncAwaitScheduler && 
               null == serverWebExchange &&
               Context.empty().equals(context);
    }
    
    static WebFluxData safeGet() {
        WebFluxData result = HOLDER.current();
        return result == null || result.isEmpty() ? EMPTY : result;
    }

    static WebFluxData update(WebFluxData webFluxDataHolder) {
        return HOLDER.update(webFluxDataHolder);
    }
    
    static void restore(WebFluxData previous) {
        HOLDER.restore(previous);
    }
    
    static Runnable contextualize(Runnable code, Set<AsyncAwaitContextItem> items) {
        return HOLDER.contextualize(code, items);
    }
    
    static <T, R> Function<T, R> contextualize(Function<T, R> code, Set<AsyncAwaitContextItem> items) {
        return HOLDER.contextualize(code, items);
    }

    void destroy() {
        // Release references
        context = Context.empty();
        serverWebExchange = null;
        asyncAwaitScheduler = null;
    }
}
