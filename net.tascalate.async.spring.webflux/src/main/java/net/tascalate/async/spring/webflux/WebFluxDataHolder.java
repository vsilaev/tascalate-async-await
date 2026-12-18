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
package net.tascalate.async.spring.webflux;

import java.util.Set;
import java.util.function.Function;

import org.springframework.core.NamedThreadLocal;

import net.tascalate.async.core.AsyncContextVar;
import net.tascalate.async.spring.AsyncAwaitContextItem;
import net.tascalate.async.spring.ExecutorConditions;
import reactor.util.context.Context;

abstract class WebFluxDataHolder {
    
    protected final ThreadLocal<WebFluxData> threadLocal = new NamedThreadLocal<>("WebFluxData");
    
    abstract WebFluxData current();
    abstract Runnable contextualize(Runnable code, Set<AsyncAwaitContextItem> items);
    abstract <T, R> Function<T, R> contextualize(Function<T, R> code, Set<AsyncAwaitContextItem> items);
    
    static WebFluxData modified(WebFluxData current, Set<AsyncAwaitContextItem> items) {
        if (current.isEmpty()) {
            return null;
        }

        boolean needScheduler = items.contains(AsyncAwaitContextItem.SCHEDULER);
        boolean needExchange  = items.contains(AsyncAwaitContextItem.REQUEST);
        boolean needContext   = items.contains(AsyncAwaitContextItem.SECURITY_CONTEXT) || items.contains(AsyncAwaitContextItem.MISC_CONTEXT);
        
        if (!(needScheduler || needExchange || needContext)) {
            return null;
        }
        
        return new WebFluxData(
            needContext   ? current.context() : Context.empty(),
            needExchange  ? current.serverWebExchange() : null,
            needScheduler ? current.asyncAwaitScheduler() : null
        ); 
    }
    
    final WebFluxData update(WebFluxData webFluxData) {
        WebFluxData result = threadLocal.get();
        threadLocal.set(webFluxData);
        return result;
    }
    
    final void restore(WebFluxData previous) {
        if (null != previous && !previous.isEmpty()) {
            threadLocal.set(previous);
        } else {
            threadLocal.remove();
        }
    }
    
    static final class Legacy extends WebFluxDataHolder {
        
        @Override
        WebFluxData current() {
            return threadLocal.get();
        }
        
        @Override
        Runnable contextualize(Runnable code, Set<AsyncAwaitContextItem> items) {
            WebFluxData current = threadLocal.get();
            if (null == current) {
                return code;
            }

            WebFluxData modified = modified(current, items);
            
            if (null == modified) {
                return code;
            }
            
            return () -> {
                WebFluxData previous = update(modified);
                try {
                    code.run();
                } finally {
                    restore(previous);
                }                
            };
        }

        @Override
        <T, R> Function<T, R> contextualize(Function<T, R> code, Set<AsyncAwaitContextItem> items) {
            WebFluxData current = threadLocal.get();
            if (null == current) {
                return code;
            }

            WebFluxData modified = modified(current, items);
            
            if (null == modified) {
                return code;
            }
            
            return param -> {
                WebFluxData previous = update(modified);
                try {
                    return code.apply(param);
                } finally {
                    restore(previous);
                }                
            };
        }
    }
    
    static final class Modern extends WebFluxDataHolder {
        
        // In Java 25+ ThreadVar is backed by ScopedValue
        // It's used inside AsyncContextVar as a fallback;
        private final AsyncContextVar<WebFluxData> threadVar;
        
        Modern() {
            threadVar = new AsyncContextVar<>(AsyncContextVar.SCOPE_VAR2_IDX, "WebFluxData");
        }
        
        @Override
        WebFluxData current() {
            WebFluxData result = threadVar.value();
            if (null == result) {
                // If this is initial hand-over from WebFlux filter chain 
                result = threadLocal.get();
            }
            return result;
        }

        @Override
        Runnable contextualize(Runnable code, Set<AsyncAwaitContextItem> items) {
            WebFluxData current = current();
            if (null == current) {
                return code;
            }

            WebFluxData modified = modified(current, items);
            
            if (null == modified) {
                return code;
            }
            
            return () -> threadVar.runWith(modified, code);
        }

        @Override
        <T, R> Function<T, R> contextualize(Function<T, R> code, Set<AsyncAwaitContextItem> items) {
            WebFluxData current = current();
            if (null == current) {
                return code;
            }

            WebFluxData modified = modified(current, items);
            
            if (null == modified) {
                return code;
            }
            
            return param -> threadVar.supplyWith(modified, () -> code.apply(param));
        }
    }
    
    static WebFluxDataHolder newInstance() {
        return ExecutorConditions.JAVA_VERSION >= 25 ? new Modern() : new Legacy();
    }
}
