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
package net.tascalate.async.spring;

import java.util.Optional;
import java.util.concurrent.ExecutorService;

import org.aspectj.lang.annotation.Aspect;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import net.tascalate.async.Scheduler;
import net.tascalate.async.scheduler.Contextualizer;
import net.tascalate.async.scheduler.SchedulingOptimizationPolicy;
import net.tascalate.async.spring.concurrent.AsyncAwaitExecutorProperties;
import net.tascalate.async.spring.concurrent.TaskSchedulerFactory;


@Configuration
@ComponentScan(basePackages = {
    "net.tascalate.async.spring",
    "net.tascalate.async.mutiny.spring",
    "net.tascalate.async.reactor.spring"
})
class AsyncAwaitConfiguration {

    @DefaultAsyncAwaitExecutor
    @Lazy
    @Bean(name="<<default-async-await-executor>>", destroyMethod = "shutdown")
    @Conditional(ExecutorConditions.UsePlatformThreads.class)
    @ConditionalOnMissingBean(annotation = DefaultAsyncAwaitExecutor.class)
    ExecutorService defaultAsyncAwaitExecutorService(AsyncAwaitExecutorProperties executorProperties) {
        return executorProperties.createExecutorService();
    }

    @DefaultAsyncAwaitScheduler
    @Bean(name="<<default-async-await-scheduler>>")
    @ConditionalOnMissingBean(annotation = DefaultAsyncAwaitScheduler.class)
    Scheduler defaultAsyncAwaitScheduler(@DefaultAsyncAwaitExecutor ExecutorService executor, 
                                         @DefaultAsyncAwaitContextualizer Optional<Contextualizer> contextualizer,
                                         @Value("${async-await.executor.scheduling-optimization-policy:CONSERVATIVE}") SchedulingOptimizationPolicy schedulingOptimizationPolicy,
                                         Optional<TaskSchedulerFactory> taskSchedulerFactory) {
        
        return taskSchedulerFactory.map(tsf -> tsf.create(executor, contextualizer.orElse(null), schedulingOptimizationPolicy))
                                   .orElseGet(() -> Scheduler.interruptible(executor, contextualizer.orElse(null), schedulingOptimizationPolicy));
    }

    @Configuration
    @ConditionalOnProperty(name = "async-await.async-call-scope.enable", havingValue = "true", matchIfMissing = true)
    @ConditionalOnClass({Aspect.class, AopUtils.class})
    static class AsyncCallScopeConfiguration {

        @Bean(name="<<default-async-call-boundary-interceptor>>")
        @ConditionalOnMissingBean(DefaultAsyncCallBoundaryInterceptor.class)
        @ConditionalOnProperty(prefix = "spring.aop", name = "auto", havingValue = "true", matchIfMissing = true)
        DefaultAsyncCallBoundaryInterceptor defaultAsyncCallBoundaryInterceptor() {
            return new DefaultAsyncCallBoundaryInterceptor();
        }

    }
}
