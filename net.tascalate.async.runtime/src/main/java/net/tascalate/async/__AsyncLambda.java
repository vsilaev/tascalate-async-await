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
package net.tascalate.async;

import java.util.concurrent.CompletionStage;

import net.tascalate.async.AsyncLambda.Call;
import net.tascalate.async.AsyncLambda.F0;
import net.tascalate.async.AsyncLambda.F1;
import net.tascalate.async.AsyncLambda.F2;
import net.tascalate.async.AsyncLambda.F3;
import net.tascalate.async.AsyncLambda.F4;
import net.tascalate.async.AsyncLambda.F5;
import net.tascalate.async.AsyncLambda.F6;
import net.tascalate.async.core.AbstractAsyncMethod;
import net.tascalate.async.core.InternalCallContext;

public final class __AsyncLambda {
    
    private __AsyncLambda() {}
    
    public static AbstractAsyncMethod<?> ownerOf(AsyncLambda.Call alc) {
        return alc.owner;
    }
    
    public static <T, F extends CompletionStage<T>> F __task(AsyncLambda l, F1<Call, ? extends F> call, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner));
    }

    public static <P1, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F2<Call, ? super P1, ? extends F> call,
                                                                P1 p1, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1);
    }

    public static <P1, P2, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                                    P1 p1, P2 p2, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2);
    }
    
    public static <P1, P2, P3, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                         P1 p1, P2 p2, P3 p3, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                             P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4);
    }

    public static <P1, P2, P3, P4, P5, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                 P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4, p5);
    }

    public static <T, F extends CompletionStage<T>> F0<F> __task0(AsyncLambda l, F1<Call, ? extends F> call, 
                                                                  AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall0(call, owner);
    }

    public static <P1, T, F extends CompletionStage<T>> F1<P1, F> __task1(AsyncLambda l, F2<Call, ? super P1, ? extends F> call, 
                                                                          AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall1(call, owner);
    }

    public static <P1, P2, T, F extends CompletionStage<T>> F2<P1, P2, F> __task2(AsyncLambda l, F3<Call, ? super P1, ? super P2, ? extends F> call, 
                                                                                  AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall2(call, owner);
    }

    public static <P1, P2, P3, T, F extends CompletionStage<T>> F3<P1, P2, P3, F> __task3(AsyncLambda l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call, 
                                                                                          AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall3(call, owner);
    }

    public static <P1, P2, P3, P4, T, F extends CompletionStage<T>> F4<P1, P2, P3, P4, F> __task4(AsyncLambda l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call, 
                                                                                                  AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall4(call, owner);
    }
    
    public static <P1, P2, P3, P4, P5, T, F extends CompletionStage<T>> F5<P1, P2, P3, P4, P5, F> __task5(AsyncLambda l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                                          AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall5(call, owner);
    }
    
    
    public static <T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F1<Call, ? extends F> call, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner));
    }

    public static <P1, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F2<Call, ? super P1, ? extends F> call,
                                                                     P1 p1, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1);
    }

    public static <P1, P2, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                                         P1 p1, P2 p2, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2);
    }

    public static <P1, P2, P3, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                             P1 p1, P2 p2, P3 p3, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                                 P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4);
    }

    public static <P1, P2, P3, P4, P5, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                     P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod<?> owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4, p5);
    }
    
    public static <T, F extends AsyncGenerator<T>> F0<F> __generator0(AsyncLambda l, F1<Call, ? extends F> call, 
                                                                      AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall0(call, owner);
    }
    
    public static <P1, T, F extends AsyncGenerator<T>> F1<P1, F> __generator1(AsyncLambda l, F2<Call, ? super P1, ? extends F> call, 
                                                                              AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall1(call, owner);
    }
    
    public static <P1, P2, T, F extends AsyncGenerator<T>> F2<P1, P2, F> __generator2(AsyncLambda l, F3<Call, ? super P1, ? super P2, ? extends F> call, 
                                                                                      AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall2(call, owner);
    }
    
    public static <P1, P2, P3, T, F extends AsyncGenerator<T>> F3<P1, P2, P3, F> __generator3(AsyncLambda l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call, 
                                                                                              AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall3(call, owner);
    }
    
    public static <P1, P2, P3, P4, T, F extends AsyncGenerator<T>> F4<P1, P2, P3, P4, F> __generator4(AsyncLambda l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call, 
                                                                                                      AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall4(call, owner);
    }
    
    public static <P1, P2, P3, P4, P5, T, F extends AsyncGenerator<T>> F5<P1, P2, P3, P4, P5, F> __generator5(AsyncLambda l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                                              AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall5(call, owner);
    }

    public static Call asyncLambdaCall(AbstractAsyncMethod<?> owner) {
        return new AsyncLambda.Call(owner);
    }
    
    public static <R> F0<R> bindCall0(F1<Call, ? extends R> call) {
        return bindCall0(call, InternalCallContext.asyncMethod());
    }
    
    public static <R> F0<R> bindCall0(F1<Call, ? extends R> call, AbstractAsyncMethod<?> method) {
        AsyncLambda.Call asyncCall = asyncLambdaCall(method);
        return () -> call.apply(asyncCall);
    }

    
    public static <P1,R> F1<P1, R> bindCall1(F2<Call, ? super P1, ? extends R> call) {
        return bindCall1(call, InternalCallContext.asyncMethod());
    }
    
    public static <P1, R> F1<P1, R> bindCall1(F2<Call, ? super P1, ? extends R> call, AbstractAsyncMethod<?> method) {
        AsyncLambda.Call asyncCall = asyncLambdaCall(method);
        return p1 -> call.apply(asyncCall, p1);
    }
    
    public static <P1, P2, R> F2<P1, P2, R> bindCall2(F3<Call, ? super P1, ? super P2, ? extends R> call) {
        return bindCall2(call, InternalCallContext.asyncMethod());
    }
    
    public static <P1, P2, R> F2<P1, P2, R> bindCall2(F3<Call, ? super P1, ? super P2, ? extends R> call, AbstractAsyncMethod<?> method) {
        AsyncLambda.Call asyncCall = asyncLambdaCall(method);
        return (p1, p2) -> call.apply(asyncCall, p1, p2);
    }

    public static <P1, P2, P3, R> F3<P1, P2, P3, R> bindCall3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends R> call) {
        return bindCall3(call, InternalCallContext.asyncMethod());
    }
    
    public static <P1, P2, P3, R> F3<P1, P2, P3, R> bindCall3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends R> call, AbstractAsyncMethod<?> method) {
        AsyncLambda.Call asyncCall = asyncLambdaCall(method);
        return (p1, p2, p3) -> call.apply(asyncCall, p1, p2, p3);
    }

    public static <P1, P2, P3, P4, R> F4<P1, P2, P3, P4, R> bindCall4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends R> call) {
        return bindCall4(call, InternalCallContext.asyncMethod());
    }
    
    public static <P1, P2, P3, P4, R> F4<P1, P2, P3, P4, R> bindCall4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends R> call, AbstractAsyncMethod<?> method) {
        AsyncLambda.Call asyncCall = asyncLambdaCall(method);
        return (p1, p2, p3, p4) -> call.apply(asyncCall, p1, p2, p3, p4);
    }
    
    public static <P1, P2, P3, P4, P5, R> F5<P1, P2, P3, P4, P5, R> bindCall5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends R> call) {
        return bindCall5(call, InternalCallContext.asyncMethod());
    }
    
    public static <P1, P2, P3, P4, P5, R> F5<P1, P2, P3, P4, P5, R> bindCall5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends R> call, AbstractAsyncMethod<?> method) {
        AsyncLambda.Call asyncCall = asyncLambdaCall(method);
        return (p1, p2, p3, p4, p5) -> call.apply(asyncCall, p1, p2, p3, p4, p5);
    }
    
    public static final AsyncLambda.Call UNRESOLVED_CALL = new AsyncLambda.Call(null);
}
