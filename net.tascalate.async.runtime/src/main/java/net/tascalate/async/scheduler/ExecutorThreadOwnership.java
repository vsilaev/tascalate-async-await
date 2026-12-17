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
package net.tascalate.async.scheduler;

import java.lang.Thread.UncaughtExceptionHandler;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.function.Function;

import net.tascalate.async.core.AsyncMethodHolder;

public final class ExecutorThreadOwnership 
             extends AsyncMethodHolder 
             implements Thread.UncaughtExceptionHandler {

    private final ExecutorService owner;
    private final Thread.UncaughtExceptionHandler defaultExceptionHandler;
    
    ExecutorThreadOwnership(ExecutorService owner, Thread.UncaughtExceptionHandler defaultExceptionHandler) {
        this.owner = owner;
        this.defaultExceptionHandler = defaultExceptionHandler;
    }

    public static <ES extends ExecutorService> ES newManagedExecutorService(ThreadFactory originalFactory, Function<ThreadFactory, ES> constructor) {
        ExecutorBoundThreadFactory wrappedFactory = new ExecutorBoundThreadFactory(originalFactory);
        ES result = constructor.apply(wrappedFactory);
        wrappedFactory.owner = result;
        return result;
    }
    
    public static boolean isCurrentThreadOwnedBy(Executor executorService) {
        return isOwnerOf(executorService, Thread.currentThread());
    }
    
    public static boolean isOwnerOf(Executor executorService, Thread thread) {
        Object meta = thread.getUncaughtExceptionHandler();
        if (meta instanceof ExecutorThreadOwnership) {
            ExecutorThreadOwnership threadOwner = (ExecutorThreadOwnership)meta;
            return threadOwner.owner == executorService;
        } else {
            return false;
        }
    }

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        if (null != defaultExceptionHandler) {
            defaultExceptionHandler.uncaughtException(t, e);
            return;
        }
        
        ThreadGroup threadGroup = t.getThreadGroup();
        if (null != threadGroup) {
            threadGroup.uncaughtException(t, e);
            return;
        }
        
        UncaughtExceptionHandler globalHandler = Thread.getDefaultUncaughtExceptionHandler();
        if (null != globalHandler) {
            globalHandler.uncaughtException(t, e);
            return;
        }
        
        e.printStackTrace(System.err);
    }
    
    static final class ExecutorBoundThreadFactory implements ThreadFactory {
        private final ThreadFactory delegate;
        
        private ExecutorService owner;
        
        public ExecutorBoundThreadFactory(ThreadFactory delegate) {
            this.delegate = delegate;
        }
        
        @Override
        public Thread newThread(Runnable r) {
            Thread result = delegate.newThread(r);
            ExecutorThreadOwnership ownership = new ExecutorThreadOwnership(owner, result.getUncaughtExceptionHandler());
            result.setUncaughtExceptionHandler(ownership);
            return result;
        };        
    }
}
