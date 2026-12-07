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
package net.tascalate.async.mutiny;

import net.tascalate.async.__AsyncLambda;
import io.smallrye.mutiny.Context;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import net.tascalate.async.AsyncLambda.Call;
import net.tascalate.async.AsyncLambda.F1;
import net.tascalate.async.AsyncLambda.F2;
import net.tascalate.async.AsyncLambda.F3;
import net.tascalate.async.AsyncLambda.F4;
import net.tascalate.async.AsyncLambda.F5;
import net.tascalate.async.AsyncLambda.F6;
import net.tascalate.async.core.AbstractAsyncMethod;
import net.tascalate.async.core.InternalCallContext;

public final class __MutinyMethods {

    private __MutinyMethods() {
        
    }
    
    public static <T, F extends Uni<T>> F __uni(MutinyMethods l, F1<Call, ? extends F> call, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method));
    }

    public static <P1, T, F extends Uni<T>> F __uni(MutinyMethods l, F2<Call, ? super P1, ? extends F> call,
                                                    P1 p1, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1);
    }

    public static <P1, P2, T, F extends Uni<T>> F __uni(MutinyMethods l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                        P1 p1, P2 p2, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2);
    }

    public static <P1, P2, P3, T, F extends Uni<T>> F __uni(MutinyMethods l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                            P1 p1, P2 p2, P3 p3, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends Uni<T>> F __uni(MutinyMethods l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4);
    }

    public static <P1, P2, P3, P4, P5, T, F extends Uni<T>> F __uni(MutinyMethods l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                    P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4, p5);
    }

    public static <T, F extends Multi<T>> F __multi(MutinyMethods l, F1<Call, ? extends F> call, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method));
    }

    public static <P1, T, F extends Multi<T>> F __multi(MutinyMethods l, F2<Call, ? super P1, ? extends F> call,
                                                        P1 p1, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1);
    }

    public static <P1, P2, T, F extends Multi<T>> F __multi(MutinyMethods l, F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                            P1 p1, P2 p2, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2);
    }

    public static <P1, P2, P3, T, F extends Multi<T>> F __multi(MutinyMethods l, F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                                P1 p1, P2 p2, P3 p3, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3);
    }

    public static <P1, P2, P3, P4, T, F extends Multi<T>> F __multi(MutinyMethods l, F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                    P1 p1, P2 p2, P3 p3, P4 p4, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4);
    }
    
    public static <P1, P2, P3, P4, P5, T, F extends Multi<T>> F __multi(MutinyMethods l, F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                        P1 p1, P2 p2, P3 p3, P4 p4, P5 p5, AbstractAsyncMethod method) {
        return call.apply(__AsyncLambda.asyncLambdaCall(method), p1, p2, p3, p4, p5);
    }
    
    public static Context __context(MutinyMethods l, AbstractAsyncMethod method) {
        return __MutinyCallContext.__mutinyContext(InternalCallContext.context(method));
    }    

}
