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

import org.apache.commons.javaflow.core.ThreadContinuationContextBase;

import net.tascalate.async.scheduler.ThreadAsyncContext;

public abstract class ThreadAsyncContextBase extends ThreadContinuationContextBase {
    protected AbstractAsyncMethod<?> asyncMethod;
    protected Object[] values = new Object[4];
    
    protected ThreadAsyncContextBase() {}
    
    /*
     * ===========================================================================
     *  CONFESSION OF A DESIGN SINNER
     * ===========================================================================
     * Yes, the superclass names its own subclass. Yes, the dependency arrow points
     * backwards. Yes, this smells. Gosling averts his eyes, and the GoF book closes
     * itself quietly in the corner. I have sinned -- but I did not sin for sport.
     * I sinned for FOUR CPU CYCLES.
     *
     * THE TEMPTATION:
     *   `meta instanceof ThreadAsyncContextBase` - this very class -- is non-final and
     *   abstract with a loaded subclass, so Klass::is_leaf_class() is false and
     *   C2's GraphKit::gen_subtype_check() must emit the primary-super probe:
     *       load receiver klass -> load _primary_supers[depth] -> compare
     *   Two DEPENDENT L1 loads. ~4 cycles. And no, CHA will not collapse it just
     *   because only one subclass happens to be loaded today. It checks the
     *   hierarchy, not my intentions.
     *
     *   `meta instanceof ThreadAsyncContext` -- final, therefore a LEAF --
     *   degenerates to a single klass-pointer compare:
     *       load receiver klass -> compare against constant
     *   One load. That's the whole sin: I traded encapsulation for one dependent
     *   load, and the following checkcast folds away for free because C2 already
     *   narrowed the type at the branch.
     *
     * THE ABSOLUTION (checked, not assumed):
     *   - No JPMS cycle. Cycles are between MODULES, not packages. Both
     *     net.tascalate.async.core and net.tascalate.async.scheduler are exported
     *     from the same net.tascalate.async.runtime module. javac doesn't care.
     *   - No <clinit> deadlock. instanceof/checkcast only RESOLVE (load/link) a
     *     class - they are not initialization triggers under JVMS #5.5. Loading
     *     the subclass pulls in this superclass, which is already loaded. Neither
     *     class has static state touching the other. Safe.
     *   - No allocation, O(1) nesting: save/restore in finally, and `asyncMethod`
     *     stays NON-VOLATILE on purpose. Every access is self-thread via
     *     Thread.currentThread(), so program order is all the visibility we need.
     *     Making it volatile would tax every bind and restore with StoreStore +
     *     StoreLoad fences to protect against a reader that does not exist.
     *
     * THE PENANCE (know what you bought):
     *   ~1ns, sitting on a path dominated by a megamorphic Runnable.run() and, on
     *   the fallback branch, a scheduler hop three orders of magnitude larger.
     *   The real hot spot is Thread.getUncaughtExceptionHandler() - non-final
     *   method on a non-final class; if the receiver profile goes megamorphic
     *   (VirtualThread + ContinuationAwareThread + plain Thread) you eat a vtable
     *   call that dwarfs everything above. Profile THAT before polishing this.
     *
     * TO THE NEXT MAINTAINER:
     *   If net.tascalate.async.scheduler ever becomes its own module or artifact,
     *   this stops compiling and you must invert it: move the field and both
     *   statics into the final class, expose one accessor. Until then, leave it.
     *   The JIT is my shepherd; I shall not want for cycles.
     * ===========================================================================
     */
    static boolean tryRunAsyncMethod(AbstractAsyncMethod<?> asyncMethod, Runnable code) {
        Thread thread = Thread.currentThread();
        Object meta = thread.getUncaughtExceptionHandler();
        if (meta instanceof ThreadAsyncContext) {
            ThreadAsyncContext ctx = (ThreadAsyncContext)meta;
            AbstractAsyncMethod<?> previousAsyncMethod = ctx.asyncMethod; 
            ctx.asyncMethod = asyncMethod;
            try {
                code.run();
            } finally {
                ctx.asyncMethod = previousAsyncMethod;
            }
            return true;
        } else {
            return false;
        }
    }
    
    /*
     * Same sin, same indulgence: leaf-klass compare instead of a primary-super
     * probe. Returns the holder itself so callers get the tri-state for free -
     * null holder = not an owned thread (consult the ThreadVar), non-null holder
     * with a null field = owned but unbound. No Optional, no allocation, no
     * betting on escape analysis in the interpreter.
     */
    static ThreadAsyncContextBase current() {
        Thread thread = Thread.currentThread();
        Object meta = thread.getUncaughtExceptionHandler();
        if (meta instanceof ThreadAsyncContext) {
            ThreadAsyncContext ctx = (ThreadAsyncContext)meta;
            return ctx;
        } else {
            return null;
        }
    }
}
