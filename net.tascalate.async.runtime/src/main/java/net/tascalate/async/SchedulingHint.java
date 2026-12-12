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

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * An additive fact about an async method that may change a scheduling decision.
 * <p>
 * Hints are deliberately heterogeneous: a hint may say <em>when</em> (a point in
 * the continuation lifecycle), <em>why</em> (a property of the body), or
 * <em>where</em>. They are not mutually exclusive states — a method carries a
 * {@link Set} of them, and several may hold at once.
 * <p>
 * A {@code null} hint set is treated as "no hints" by every predicate here.
 */
public interface SchedulingHint {

    /** This hint alone, as an immutable singleton set. */
    default Set<SchedulingHint> self() {
        return Collections.singleton(this);
    }

    /** Union of this hint and {@code other}, as an immutable set. */
    default Set<SchedulingHint> and(SchedulingHint other) {
        Objects.requireNonNull(other, "other");
        if (this.equals(other)) {
            return self();
        }
        Set<SchedulingHint> result = new HashSet<>(2);
        result.add(this);
        result.add(other);
        return Collections.unmodifiableSet(result);
    }

    /** Union of this hint and {@code others}, as an immutable set. */
    default Set<SchedulingHint> and(Set<SchedulingHint> others) {
        Objects.requireNonNull(others, "others");
        if (others.isEmpty() || (others.size() == 1 && others.contains(this))) {
            return self();
        }
        Set<SchedulingHint> result = new HashSet<>(others.size() + 1);
        result.add(this);
        result.addAll(others);
        if (result.contains(null)) {
            throw new NullPointerException("others contains null");
        }
        return Collections.unmodifiableSet(result);
    }

    /** True when the set contains this hint. */
    default Predicate<Set<SchedulingHint>> whenSelf() {
        return unlessSelf().negate();
    }

    /** True when the set is {@code null} or does not contain this hint. */
    default Predicate<Set<SchedulingHint>> unlessSelf() {
        return hints -> hints == null || !hints.contains(this);
    }

    /** True when the set contains at least one of {@code hints}. */
    static Predicate<Set<SchedulingHint>> whenAny(SchedulingHint... hints) {
        return unlessAny(hints).negate();
    }

    /**
     * True when the set is {@code null} or contains none of {@code hints}.
     * The arguments are snapshotted and rejected if any is {@code null}.
     */
    static Predicate<Set<SchedulingHint>> unlessAny(SchedulingHint... hints) {
        Objects.requireNonNull(hints, "hints");
        if (hints.length == 0) {
            return set -> true;
        }
        Set<SchedulingHint> blocked = new HashSet<>(hints.length);
        for (SchedulingHint hint : hints) {
            blocked.add(Objects.requireNonNull(hint, "hints contains null"));
        }
        Set<SchedulingHint> snapshot = Collections.unmodifiableSet(blocked);
        return set -> set == null || Collections.disjoint(set, snapshot);
    }

    /**
     * Conditions attached to a method's execution. Constants name conditions,
     * not exclusive states; a method may carry all of them.
     */
    enum ByMethodCondition implements SchedulingHint {
        /** The first entry into the continuation, as opposed to any resume. */
        INITIAL_START,
        /** The body performs a call that may block the executing thread. */
        BLOCKING_CALL
    }

    enum Policy implements Predicate<Set<SchedulingHint>> {
        ALWAYS(null) {
            @Override
            public boolean test(Set<SchedulingHint> hints) {
                return true;
            }
        },
        
        NEVER(null) {
            @Override
            public boolean test(Set<SchedulingHint> hints) {
                return false;
            }
        },
        
        UNLESS_INITIAL_START(ByMethodCondition.INITIAL_START.unlessSelf()),
        
        UNLESS_BLOCKING_CALL(ByMethodCondition.BLOCKING_CALL.unlessSelf()),
        
        CONSERVATIVE(SchedulingHint.unlessAny(ByMethodCondition.values()));

        private final Predicate<Set<SchedulingHint>> delegate;

        Policy(Predicate<Set<SchedulingHint>> delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean test(Set<SchedulingHint> hints) {
            return delegate.test(hints);
        }

        public static Policy defaultPolicy() {
            return CONSERVATIVE;
        }
    }
}
