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

import net.tascalate.async.__AsyncLambda;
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
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.ContextView;

public final class __ReactorMethods {
    
    private __ReactorMethods() {
        
    }
    
    public static <T, F extends Mono<T>> F __mono(ReactorMethods l, F1<Call, ? extends F> call, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method));
    }

    public static <P1, T, F extends Mono<T>> F __mono(ReactorMethods l, F2<Call, ? super P1, ? extends F> call,
                                                      P1 p1, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1);
    }

    public static <P1, P2, T, F extends Mono<T>> F __mono(ReactorMethods l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                          P1 p1, P2 p2, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2);
    }

    public static <P1, P2, P3, T, F extends Mono<T>> F __mono(ReactorMethods l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                              P1 p1, P2 p2, P3 p3, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends Mono<T>> F __mono(ReactorMethods l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                  P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4);
    }

    public static <P1, P2, P3, P4, P5, T, F extends Mono<T>> F __mono(ReactorMethods l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                      P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4, p5);
    }
    
    public static <T, F extends Mono<T>> F0<F> __mono0(ReactorMethods l, F1<Call, ? extends F> call, 
                                                       AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall0(call, owner);
    }

    public static <P1, T, F extends Mono<T>> F1<P1, F> __mono1(ReactorMethods l, F2<Call, ? super P1, ? extends F> call, 
                                                              AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall1(call, owner);
    }

    public static <P1, P2, T, F extends Mono<T>> F2<P1, P2, F> __mono2(ReactorMethods l, F3<Call, ? super P1, ? super P2, ? extends F> call, 
                                                                       AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall2(call, owner);
    }

    public static <P1, P2, P3, T, F extends Mono<T>> F3<P1, P2, P3, F> __mono3(ReactorMethods l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call, 
                                                                               AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall3(call, owner);
    }

    public static <P1, P2, P3, P4, T, F extends Mono<T>> F4<P1, P2, P3, P4, F> __mono4(ReactorMethods l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call, 
                                                                                       AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall4(call, owner);
    }

    public static <P1, P2, P3, P4, P5, T, F extends Mono<T>> F5<P1, P2, P3, P4, P5, F> __mono5(ReactorMethods l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                               AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall5(call, owner);
    }

    public static <T, F extends Flux<T>> F __flux(ReactorMethods l, F1<Call, ? extends F> call, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method));
    }

    public static <P1, T, F extends Flux<T>> F __flux(ReactorMethods l, F2<Call, ? super P1, ? extends F> call,
                                                      P1 p1, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1);
    }

    public static <P1, P2, T, F extends Flux<T>> F __flux(ReactorMethods l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                          P1 p1, P2 p2, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2);
    }

    public static <P1, P2, P3, T, F extends Flux<T>> F __flux(ReactorMethods l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                              P1 p1, P2 p2, P3 p3, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends Flux<T>> F __flux(ReactorMethods l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                  P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4);
    }
    
    public static <P1, P2, P3, P4, P5, T, F extends Flux<T>> F __flux(ReactorMethods l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                      P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod<?> method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4, p5);
    }
    
    public static <T, F extends Flux<T>> F0<F> __flux0(ReactorMethods l, F1<Call, ? extends F> call, 
                                                       AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall0(call, owner);
    }

    public static <P1, T, F extends Flux<T>> F1<P1, F> __flux1(ReactorMethods l, F2<Call, ? super P1, ? extends F> call, 
                                                               AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall1(call, owner);
    }

    public static <P1, P2, T, F extends Flux<T>> F2<P1, P2, F> __flux2(ReactorMethods l, F3<Call, ? super P1, ? super P2, ? extends F> call, 
                                                                       AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall2(call, owner);
    }

    public static <P1, P2, P3, T, F extends Flux<T>> F3<P1, P2, P3, F> __flux3(ReactorMethods l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call, 
                                                                               AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall3(call, owner);
    }

    public static <P1, P2, P3, P4, T, F extends Flux<T>> F4<P1, P2, P3, P4, F> __flux4(ReactorMethods l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call, 
                                                                                       AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall4(call, owner);
    }

    public static <P1, P2, P3, P4, P5, T, F extends Flux<T>> F5<P1, P2, P3, P4, P5, F> __flux5(ReactorMethods l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                               AbstractAsyncMethod<?> owner) {
        return __AsyncLambda.bindCall5(call, owner);
    }
    
    public static ContextView __context(ReactorMethods l, AbstractAsyncMethod<?> method) {
        return __ReactorCallContext.__reactorContext(InternalCallContext.extensionContext(method));
    }    

}
