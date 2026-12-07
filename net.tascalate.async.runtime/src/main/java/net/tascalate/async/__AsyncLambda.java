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
import net.tascalate.async.AsyncLambda.F1;
import net.tascalate.async.AsyncLambda.F2;
import net.tascalate.async.AsyncLambda.F3;
import net.tascalate.async.AsyncLambda.F4;
import net.tascalate.async.AsyncLambda.F5;
import net.tascalate.async.AsyncLambda.F6;
import net.tascalate.async.core.AbstractAsyncMethod;

public final class __AsyncLambda {
    
    private __AsyncLambda() {}
    
    public static AbstractAsyncMethod ownerOf(AsyncLambda.Call alc) {
        return alc.owner;
    }
    
    public static <T, F extends CompletionStage<T>> F __task(AsyncLambda l, F1<Call, ? extends F> call, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner));
    }

    public static <P1, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F2<Call, ? super P1, ? extends F> call,
                                                                P1 p1, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1);
    }

    public static <P1, P2, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                                    P1 p1, P2 p2, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2);
    }
    
    public static <P1, P2, P3, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                         P1 p1, P2 p2, P3 p3, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                             P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4);
    }

    public static <P1, P2, P3, P4, P5, T, F extends CompletionStage<T>> F __task(AsyncLambda l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                 P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4, p5);
    }

    public static <T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F1<Call, ? extends F> call, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner));
    }

    public static <P1, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F2<Call, ? super P1, ? extends F> call,
                                                                     P1 p1, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1);
    }

    public static <P1, P2, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                                         P1 p1, P2 p2, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2);
    }

    public static <P1, P2, P3, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                             P1 p1, P2 p2, P3 p3, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                                 P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4);
    }

    public static <P1, P2, P3, P4, P5, T, F extends AsyncGenerator<T>> F __generator(AsyncLambda l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                                     P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod owner) {
        return call.apply(asyncLambdaCall(owner), p1, p2, p3, p4, p5);
    }

    public static Call asyncLambdaCall(AbstractAsyncMethod owner) {
        return new AsyncLambda.Call(owner);
    }
    
    public static final AsyncLambda.Call UNRESOLVED_CALL = new AsyncLambda.Call(null);
}
