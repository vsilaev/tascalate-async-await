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

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.SmartInitializingSingleton;

import net.tascalate.async.spi.SchedulerResolver;

final class SchedulerResolverInstaller implements SmartInitializingSingleton, DisposableBean {

    private final SchedulerResolver resolverHi;
    private final SchedulerResolver resolverLo;

    private volatile Runnable uninstall1;
    private volatile Runnable uninstall2;

    SchedulerResolverInstaller(SchedulerResolver resolverHi, SchedulerResolver resolverLo) { 
        this.resolverHi = resolverHi;
        this.resolverLo = resolverLo;
    }

    @Override 
    public void afterSingletonsInstantiated() {
        uninstall1 = VMDefaultSchedulerResolverHigh.install(resolverHi);
        uninstall2 = VMDefaultSchedulerResolverLow.install(resolverLo);
    }

    @Override 
    public void destroy() {
        try {
            Runnable u = uninstall1;
            if (null != u) { 
                uninstall1 = null; 
                u.run(); 
            }
        } finally {
            Runnable u = uninstall2;
            if (null != u) { 
                uninstall2 = null; 
                u.run(); 
            }
        }
    }
}