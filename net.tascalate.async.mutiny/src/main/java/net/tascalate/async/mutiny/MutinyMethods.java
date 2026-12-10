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

import io.smallrye.mutiny.Context;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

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

public final class MutinyMethods {
    
    MutinyMethods() {}
    
    public final <T, F extends Uni<T>> F uni(F1<Call, ? extends F> call) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL);
    }

    public final <P1, T, F extends Uni<T>> F uni(F2<Call, ? super P1, ? extends F> call,
                                                 P1 p1) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1);
    }

    public final <P1, P2, T, F extends Uni<T>> F uni(F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                     P1 p1, P2 p2) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2);
    }

    public final <P1, P2, P3, T, F extends Uni<T>> F uni(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                         P1 p1, P2 p2, P3 p3) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3);
    }

    public final <P1, P2, P3, P4, T, F extends Uni<T>> F uni(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                             P1 p1, P2 p2, P3 p3, P4 p4) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4);
    }

    public final <P1, P2, P3, P4, P5, T, F extends Uni<T>> F uni(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                 P1 p1, P2 p2, P3 p3, P4 p4, P5 p5) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4, p5);
    }

    public final <T, F extends Uni<T>> F0<F> uni0(F1<Call, ? extends F> call) {
        return __AsyncLambda.bindCall0(call);
    }

    public final <P1, T, F extends Uni<T>> F1<P1, F> uni1(F2<Call, ? super P1, ? extends F> call) {
        return __AsyncLambda.bindCall1(call);
    }

    public final <P1, P2, T, F extends Uni<T>> F2<P1, P2, F> uni2(F3<Call, ? super P1, ? super P2, ? extends F> call) {
        return __AsyncLambda.bindCall2(call);
    }

    public final <P1, P2, P3, T, F extends Uni<T>> F3<P1, P2, P3, F> uni3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call) {
        return __AsyncLambda.bindCall3(call);
    }

    public final <P1, P2, P3, P4, T, F extends Uni<T>> F4<P1, P2, P3, P4, F> uni4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call) {
        return __AsyncLambda.bindCall4(call);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends Uni<T>> F5<P1, P2, P3, P4, P5, F> uni5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call) {
        return __AsyncLambda.bindCall5(call);
    }    
    
    public final <T, F extends Multi<T>> F multi(F1<Call, ? extends F> call) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL);
    }

    public final <P1, T, F extends Multi<T>> F multi(F2<Call, ? super P1, ? extends F> call,
                                                     P1 p1) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1);
    }

    public final <P1, P2, T, F extends Multi<T>> F multi(F3<Call, ? super P1, ? super P2, ? extends F> call,
                                                         P1 p1, P2 p2) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2);
    }

    public final <P1, P2, P3, T, F extends Multi<T>> F multi(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call,
                                                             P1 p1, P2 p2, P3 p3) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3);
    }

    public final <P1, P2, P3, P4, T, F extends Multi<T>> F multi(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call,
                                                                 P1 p1, P2 p2, P3 p3, P4 p4) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends Multi<T>> F multi(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call,
                                                                     P1 p1, P2 p2, P3 p3, P4 p4, P5 p5) {
        return call.apply(__AsyncLambda.UNRESOLVED_CALL, p1, p2, p3, p4, p5);
    }
    
    public final <T, F extends Multi<T>> F0<F> multi0(F1<Call, ? extends F> call) {
        return __AsyncLambda.bindCall0(call);
    }
    
    public final <P1, T, F extends Multi<T>> F1<P1, F> multi1(F2<Call, ? super P1, ? extends F> call) {
        return __AsyncLambda.bindCall1(call);
    }
    
    public final <P1, P2, T, F extends Multi<T>> F2<P1, P2, F> multi2(F3<Call, ? super P1, ? super P2, ? extends F> call) {
        return __AsyncLambda.bindCall2(call);
    }
    
    public final <P1, P2, P3, T, F extends Multi<T>> F3<P1, P2, P3, F> multi3(F4<Call, ? super P1, ? super P2, ? super P3, ? extends F> call) {
        return __AsyncLambda.bindCall3(call);
    }
    
    public final <P1, P2, P3, P4, T, F extends Multi<T>> F4<P1, P2, P3, P4, F> multi4(F5<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? extends F> call) {
        return __AsyncLambda.bindCall4(call);
    }
    
    public final <P1, P2, P3, P4, P5, T, F extends Multi<T>> F5<P1, P2, P3, P4, P5, F> multi5(F6<Call, ? super P1, ? super P2, ? super P3, ? super P4, ? super P5, ? extends F> call) {
        return __AsyncLambda.bindCall5(call);
    }
    
    public final Context context() {
        return __MutinyCallContext.__mutinyContext(InternalCallContext.extensionContext(true));
    }
}
