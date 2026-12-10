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

import net.tascalate.async.AsyncLambda.Call;
import net.tascalate.async.AsyncLambda.F0;
import net.tascalate.async.AsyncLambda.F1;
import net.tascalate.async.AsyncLambda.F2;
import net.tascalate.async.AsyncLambda.F3;
import net.tascalate.async.AsyncLambda.F4;
import net.tascalate.async.AsyncLambda.F5;
import net.tascalate.async.AsyncLambda.F6;
import net.tascalate.async.__AsyncLambda;
import net.tascalate.async.core.InternalCallContext;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.ContextView;

public final class ReactorMethods {
    
    ReactorMethods() {}
    
    public final <T, F extends Mono<T>> F mono(F1<Call, ? extends F> call) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL);
    }

    public final <P1, T, F extends Mono<T>> F mono(F2<Call, ? super P1, ? extends F> call,
                                                   P1 p1) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1);
    }

    public final <P1, P2, T, F extends Mono<T>> F mono(F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                       P1 p1, P2 p2) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2);
    }

    public final <P1, P2, P3, T, F extends Mono<T>> F mono(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                           P1 p1, P2 p2, P3 p3) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3);
    }

    public final <P1, P2, P3, P4, T, F extends Mono<T>> F mono(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                               P1 p1, P2 p2, P3 p3, P4 p4) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4);
    }

    public final <P1, P2, P3, P4, P5, T, F extends Mono<T>> F mono(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                   P1 p1, P2 p2, P3 p3, P4 p4, P5 p5) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4, p5);
    }
    
    public final <T, F extends Mono<T>> F0<F> mono0(F1<Call, ? extends F> call) {
        return __AsyncLambda.bindCall0(call);
    }

    public final <P1, T, F extends Mono<T>> F1<P1, F> mono1(F2<Call, ? super P1, ? extends F> call) {
        return __AsyncLambda.bindCall1(call);
    }

    public final <P1, P2, T, F extends Mono<T>> F2<P1, P2, F> mono2(F3<Call, ? super P1, ? super P2, ? extends F> call) {
        return __AsyncLambda.bindCall2(call);
    }

    public final <P1, P2, P3, T, F extends Mono<T>> F3<P1, P2, P3, F> mono3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call) {
        return __AsyncLambda.bindCall3(call);
    }

    public final <P1, P2, P3, P4, T, F extends Mono<T>> F4<P1, P2, P3, P4, F> mono4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call) {
        return __AsyncLambda.bindCall4(call);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends Mono<T>> F5<P1, P2, P3, P4, P5, F> mono5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call) {
        return __AsyncLambda.bindCall5(call);
    }    

    public final <T, F extends Flux<T>> F flux(F1<Call, ? extends F> call) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL);
    }

    public final <P1, T, F extends Flux<T>> F flux(F2<Call, ? super P1, ? extends F> call,
                                                   P1 p1) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1);
    }

    public final <P1, P2, T, F extends Flux<T>> F flux(F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                       P1 p1, P2 p2) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2);
    }

    public final <P1, P2, P3, T, F extends Flux<T>> F flux(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                           P1 p1, P2 p2, P3 p3) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3);
    }

    public final <P1, P2, P3, P4, T, F extends Flux<T>> F flux(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                               P1 p1, P2 p2, P3 p3, P4 p4) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends Flux<T>> F flux(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                   P1 p1, P2 p2, P3 p3, P4 p4, P5 p5) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4, p5);
    }
    
    public final <T, F extends Flux<T>> F0<F> flux0(F1<Call, ? extends F> call) {
        return __AsyncLambda.bindCall0(call);
    }
    
    public final <P1, T, F extends Flux<T>> F1<P1, F> flux1(F2<Call, ? super P1, ? extends F> call) {
        return __AsyncLambda.bindCall1(call);
    }
    
    public final <P1, P2, T, F extends Flux<T>> F2<P1, P2, F> flux2(F3<Call, ? super P1, ? super P2, ? extends F> call) {
        return __AsyncLambda.bindCall2(call);
    }
    
    public final <P1, P2, P3, T, F extends Flux<T>> F3<P1, P2, P3, F> flux3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call) {
        return __AsyncLambda.bindCall3(call);
    }
    
    public final <P1, P2, P3, P4, T, F extends Flux<T>> F4<P1, P2, P3, P4, F> flux4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call) {
        return __AsyncLambda.bindCall4(call);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends Flux<T>> F5<P1, P2, P3, P4, P5, F> flux5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call) {
        return __AsyncLambda.bindCall5(call);
    }
    
    public final ContextView context() {
        return __ReactorCallContext.__reactorContext(InternalCallContext.extensionContext(true));
    }
}
