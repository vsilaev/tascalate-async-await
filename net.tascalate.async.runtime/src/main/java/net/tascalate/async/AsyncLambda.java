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
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import net.tascalate.async.core.AbstractAsyncMethod;

public class AsyncLambda {
    protected AsyncLambda() {}

    public static final class Call {
        final AbstractAsyncMethod<?> owner;
        
        Call(AbstractAsyncMethod<?> owner) {
            this.owner = owner;
        }
    }
    
    @FunctionalInterface
    public static interface F0<R> extends Supplier<R> {
        public R apply();
        
        default public R get() {
            return apply();
        }
    }

    @FunctionalInterface
    public static interface F1<P1, R> extends Function<P1, R> {
        public R apply(P1 p1);
    }

    @FunctionalInterface
    public static interface F2<P1, P2, R> extends BiFunction<P1, P2, R> {
        public R apply(P1 p1, P2 p2);
    }

    @FunctionalInterface
    public static interface F3<P1, P2, P3, R> {
        public R apply(P1 p1, P2 p2, P3 p3);
    }

    @FunctionalInterface
    public static interface F4<P1, P2, P3, P4, R> {
        public R apply(P1 p1, P2 p2, P3 p3, P4 p4);
    }

    @FunctionalInterface
    public static interface F5<P1, P2, P3, P4, P5, R> {
        public R apply(P1 p1, P2 p2, P3 p3, P4 p4, P5 p5);
    }

    @FunctionalInterface
    public static interface F6<P1, P2, P3, P4, P5, P6, R> {
        public R apply(P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, P6 p6);
    }

    public final <T, F extends CompletionStage<T>> F task(F1<Call, ? extends F> call) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL);
    }

    public final <P1, T, F extends CompletionStage<T>> F task(F2<Call, ? super P1, ? extends F> call,
                                                              P1 p1) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1);
    }

    public final <P1, P2, T, F extends CompletionStage<T>> F task(F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                                  P1 p1, P2 p2) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2);
    }

    public final <P1, P2, P3, T, F extends CompletionStage<T>> F task(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                      P1 p1, P2 p2, P3 p3) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3);
    }

    public final <P1, P2, P3, P4, T, F extends CompletionStage<T>> F task(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                          P1 p1, P2 p2, P3 p3, P4 p4) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4);
    }

    public final <P1, P2, P3, P4, P5, T, F extends CompletionStage<T>> F task(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                              P1 p1, P2 p2, P3 p3, P4 p4, P5 p5) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4, p5);
    }
    
    public final <T, F extends CompletionStage<T>> F0<F> task0(F1<Call, ? extends F> call) {
        return __AsyncLambda.bindCall0(call);
    }

    public final <P1, T, F extends CompletionStage<T>> F1<P1, F> task1(F2<Call, ? super P1, ? extends F> call) {
        return __AsyncLambda.bindCall1(call);
    }

    public final <P1, P2, T, F extends CompletionStage<T>> F2<P1, P2, F> task2(F3<Call, ? super P1, ? super P2, ? extends F> call) {
        return __AsyncLambda.bindCall2(call);
    }

    public final <P1, P2, P3, T, F extends CompletionStage<T>> F3<P1, P2, P3, F> task3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call) {
        return __AsyncLambda.bindCall3(call);
    }

    public final <P1, P2, P3, P4, T, F extends CompletionStage<T>> F4<P1, P2, P3, P4, F> task4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call) {
        return __AsyncLambda.bindCall4(call);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends CompletionStage<T>> F5<P1, P2, P3, P4, P5, F> task5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call) {
        return __AsyncLambda.bindCall5(call);
    }

    public final <T, F extends AsyncGenerator<T>> F generator(F1<Call, ? extends F> call) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL);
    }

    public final <P1, T, F extends AsyncGenerator<T>> F generator(F2<Call, ? super P1, ? extends F> call,
                                                                  P1 p1) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1);
    }

    public final <P1, P2, T, F extends AsyncGenerator<T>> F generator(F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                                      P1 p1, P2 p2) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2);
    }

    public final <P1, P2, P3, T, F extends AsyncGenerator<T>> F generator(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                          P1 p1, P2 p2, P3 p3) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3);
    }

    public final <P1, P2, P3, P4, T, F extends AsyncGenerator<T>> F generator(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                              P1 p1, P2 p2, P3 p3, P4 p4) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends AsyncGenerator<T>> F generator(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                  P1 p1, P2 p2, P3 p3, P4 p4, P5 p5) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4, p5);
    }
   
    public final <T, F extends AsyncGenerator<T>> F0<F> generator0(F1<Call, ? extends F> call) {
        return __AsyncLambda.bindCall0(call);
    }
    
    public final <P1, T, F extends AsyncGenerator<T>> F1<P1, F> generator1(F2<Call, ? super P1, ? extends F> call) {
        return __AsyncLambda.bindCall1(call);
    }
    
    public final <P1, P2, T, F extends AsyncGenerator<T>> F2<P1, P2, F> generator2(F3<Call, ? super P1, ? super P2, ? extends F> call) {
        return __AsyncLambda.bindCall2(call);
    }
    
    public final <P1, P2, P3, T, F extends AsyncGenerator<T>> F3<P1, P2, P3, F> generator3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call) {
        return __AsyncLambda.bindCall3(call);
    }
    
    public final <P1, P2, P3, P4, T, F extends AsyncGenerator<T>> F4<P1, P2, P3, P4, F> generator4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call) {
        return __AsyncLambda.bindCall4(call);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends AsyncGenerator<T>> F5<P1, P2, P3, P4, P5, F> generator5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call) {
        return __AsyncLambda.bindCall5(call);
    }
}

