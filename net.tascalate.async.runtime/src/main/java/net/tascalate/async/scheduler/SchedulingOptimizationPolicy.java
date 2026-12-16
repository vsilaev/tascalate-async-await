package net.tascalate.async.scheduler;

import java.util.Set;
import java.util.function.Predicate;

import net.tascalate.async.SchedulingHint;
import net.tascalate.async.SchedulingHint.ByMethodCondition;

public enum SchedulingOptimizationPolicy implements Predicate<Set<SchedulingHint>> {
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
    
    UNLESS_METHOD_ENTER(ByMethodCondition.METHOD_ENTER.unlessSelf()),
    
    UNLESS_BLOCKING_CALL(ByMethodCondition.BLOCKING_CALL.unlessSelf()),
    
    UNLESS_METHOD_EXIT(ByMethodCondition.METHOD_EXIT.unlessSelf()),
    
    UNLESS_METHOD_BOUNDARIES(SchedulingHint.unlessAny(ByMethodCondition.METHOD_ENTER, ByMethodCondition.METHOD_EXIT)),
    
    CONSERVATIVE(SchedulingHint.unlessAny(ByMethodCondition.values()));

    private final Predicate<Set<SchedulingHint>> delegate;

    SchedulingOptimizationPolicy(Predicate<Set<SchedulingHint>> delegate) {
        this.delegate = delegate;
    }

    @Override
    public boolean test(Set<SchedulingHint> hints) {
        return delegate.test(hints);
    }

    public static SchedulingOptimizationPolicy defaultPolicy() {
        return CONSERVATIVE;
    }
}