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

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

import net.tascalate.async.Scheduler;
import net.tascalate.async.spi.MethodDefinition;
import net.tascalate.async.spi.SchedulerResolver;
import net.tascalate.async.spring.DefaultAsyncAwaitScheduler;
import net.tascalate.async.spring.DefaultAsyncAwaitSchedulerResolver;

@Configuration(proxyBeanMethods = false)
class AsyncAwaitSchedulerConfiguration {
    
    @DefaultAsyncOnSchedulerResolver
    @Bean(name = "<<async-on-scheduler-resolver>>")
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(annotation = DefaultAsyncOnSchedulerResolver.class)
    SchedulerResolver perMethodSchedulerResolver(ApplicationContext ctx) {
        return new AsyncOnSchedulerResolver(ctx);
    }

    @DefaultAsyncAwaitSchedulerResolver
    @Bean(name = "<<async-await-scheduler-resolver>>")
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(annotation = DefaultAsyncAwaitSchedulerResolver.class)
    @ConditionalOnProperty(name = "async-await.scheduler.install-default-scheduler", havingValue = "true", matchIfMissing = true)
    SchedulerResolver defaultSchedulerResolver(@DefaultAsyncAwaitScheduler Scheduler defaultScheduler) {
        return new SchedulerResolver() {
            @Override
            public Scheduler resolve(Object owner, Lookup ownerClassLookup, MethodDefinition methodDef) {
                return defaultScheduler;
            }
            
            @Override
            public int priority() {
                throw new UnsupportedOperationException();
            }
        };
    };
    
    @Bean(name = "<<async-on-scheduler-resolver-installer>>")
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    SchedulerResolverInstaller asyncSchedulerResolverInstaller(@DefaultAsyncOnSchedulerResolver SchedulerResolver resolverHi,
                                                               @DefaultAsyncAwaitSchedulerResolver SchedulerResolver resolverLo) {
        return new SchedulerResolverInstaller(resolverHi, resolverLo);
    }
}
