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

import java.util.Objects;

import org.apache.commons.javaflow.core.StackRecorder;

import net.tascalate.async.InvalidCallContextException;
import net.tascalate.async.Scheduler;
import net.tascalate.async.spi.ThreadVar;

public final class InternalCallContext {

    public static final boolean CHECK_THREAD = Boolean.getBoolean("net.tascalate.async.check-thread"); 
    private static final ThreadVar<AbstractAsyncMethod<?>> CURRENT_ASYNC_CALL = new ThreadVar<>("<current-async-call>");
    
    private InternalCallContext() {}
    
    static void runAsyncMethod(AbstractAsyncMethod<?> call, Runnable code) {
        if (CHECK_THREAD && ThreadAsyncContextBase.tryRunAsyncMethod(call, code)) {
            return;
        } else {
            CURRENT_ASYNC_CALL.runWith(call, code);
        }
    }
    
    public static Scheduler scheduler(boolean asyncCallMustBeAvailable) {
        AbstractAsyncMethod<?> asyncMethod = asyncMethod(asyncCallMustBeAvailable);
        return asyncMethod != null ? scheduler(asyncMethod) : null;
    }
    
    public static Scheduler scheduler(AbstractAsyncMethod<?> asyncMethod) {
        Objects.requireNonNull(asyncMethod, "asyncMehtod must not be null");
        return asyncMethod.scheduler();
    }
    
    public static boolean interrupted(boolean asyncCallMustBeAvailable) {
        AbstractAsyncMethod<?> asyncMethod = asyncMethod(asyncCallMustBeAvailable);
        return asyncMethod != null && interrupted(asyncMethod);
    }
    
    public static boolean interrupted(AbstractAsyncMethod<?> asyncMethod) {
        Objects.requireNonNull(asyncMethod, "asyncMehtod must not be null");
        return asyncMethod.interrupted();
    }
    
    public static Object extensionContext(boolean asyncCallMustBeAvailable) {
        AbstractAsyncMethod<?> asyncMethod = asyncMethod(asyncCallMustBeAvailable);
        return asyncMethod != null ? extensionContext(asyncMethod) : null;
    }
    
    public static Object extensionContext(AbstractAsyncMethod<?> asyncMethod) {
        Objects.requireNonNull(asyncMethod, "asyncMehtod must not be null");
        return asyncMethod.extensionContext();
    }
    
    public static boolean isExitSignal(Throwable ex) {
        return StackRecorder.isExitSignal(ex);
    }
    
    public static void checkExitSignal(Throwable ex) {
        if (StackRecorder.isExitSignal(ex)) {
            throw (Error)ex;
        }
    }
    
    public static AbstractAsyncMethod<?> asyncMethod() {
        return asyncMethod(true);
    }
    
    private static AbstractAsyncMethod<?> asyncMethod(boolean mustBeAvailable) {
        AbstractAsyncMethod<?> result;
        ThreadAsyncContextBase ctx = CHECK_THREAD ? ThreadAsyncContextBase.current() : null;
        if (null != ctx) {
            result = ctx.asyncMethod;
        } else {
            result = CURRENT_ASYNC_CALL.value();
        }
        if (null != result) {
            return result;
        } else if (mustBeAvailable) {
            throw new InvalidCallContextException(
                "Current runnable is not " + AbstractAsyncMethod.class.getName() + " - are your classes instrumented for javaflow?"
            );
        } else {
            return null;
        }
    }
    
    @SuppressWarnings("unchecked")
    public static <T, E extends Throwable> T sneakyThrow(Throwable ex) throws E {
        throw (E)ex;
    }
}
