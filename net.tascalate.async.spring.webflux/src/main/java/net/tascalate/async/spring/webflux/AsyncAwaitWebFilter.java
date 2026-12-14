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

import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import net.tascalate.async.Scheduler;
import net.tascalate.async.spi.SchedulerResolver;
import net.tascalate.async.spring.DefaultAsyncAwaitScheduler;
import net.tascalate.async.spring.DefaultAsyncAwaitSchedulerResolver;
import reactor.core.publisher.Mono;

@Component("<<async-await-flux-web-filter>>")
@ConditionalOnWebApplication(type = Type.REACTIVE)
class AsyncAwaitWebFilter implements WebFilter, 
                                     Ordered {
    
    private final Scheduler scheduler;
    
    AsyncAwaitWebFilter(@DefaultAsyncAwaitScheduler Scheduler scheduler,
                        @DefaultAsyncAwaitSchedulerResolver Optional<SchedulerResolver> schedulerResolverRef) {
        if (schedulerResolverRef.isPresent()) {
            this.scheduler = null;
        } else {
            this.scheduler = scheduler;
        }
    }
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return Mono.deferContextual(ctx -> Mono.using(
                                               () -> {
                                                   WebFluxData modifiedData = new WebFluxData(ctx, exchange, scheduler);
                                                   WebFluxData previousData = WebFluxData.update(modifiedData);
                                                   return new CapturedState(modifiedData, previousData);
                                               },
                                               state -> chain.filter(exchange),
                                               CapturedState::cleanup
                                           ));
    }


    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE - 1000;
    }

    
    static final class CapturedState {
        // final fields are safely published to the cleanup thread due to 
        // Reactive Streams happens-before guarantees between 
        // subscription and terminal signals.
        private final Thread subscriptionThread;
        private final WebFluxData previousData;
        private final WebFluxData modifiedData;
        
        CapturedState(WebFluxData modifiedData, WebFluxData previousData) {
            subscriptionThread = Thread.currentThread();
            this.modifiedData = modifiedData;
            this.previousData = previousData;
        }
        
        void cleanup() {
            Thread cleanupThread = Thread.currentThread();
            if (cleanupThread == subscriptionThread) {
                WebFluxData.restore(previousData);
            } else {
                // We can't clean threadLocal so at least don't keep references
                modifiedData.destroy();
            }
        }
    }
}
