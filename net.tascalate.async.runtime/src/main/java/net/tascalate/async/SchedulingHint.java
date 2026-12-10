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
import java.util.Set;
import java.util.function.Predicate;

public interface SchedulingHint {
    
    default Set<SchedulingHint> self() {
        return Collections.singleton(this);
    }
    
    default Set<SchedulingHint> and(SchedulingHint other) {
        if (this.equals(other)) {
            return self();
        } else {
            Set<SchedulingHint> result = new HashSet<>();
            result.add(this);
            result.add(other);
            return Collections.unmodifiableSet(result);
        }
    }
    
    default Set<SchedulingHint> and(Set<SchedulingHint> others) {
        int othersSize = others.size();
        if (othersSize == 0) {
          return self();  
        } else if (others.size() == 1 && others.contains(this)) {
            return others;
        } else {
            Set<SchedulingHint> result = new HashSet<>();
            result.add(this);
            result.addAll(others);
            return Collections.unmodifiableSet(result);
        }
    }


    public static enum Standard implements SchedulingHint {
        METHOD_START, 
        METHOD_WITH_BLOCKING_CALLS
    }
    
    public static final Predicate<Set<SchedulingHint>> OPTIMIZE_ANY = $ -> true;
    public static final Predicate<Set<SchedulingHint>> OPTIMIZE_NONE = $ -> false;
    public static final Predicate<Set<SchedulingHint>> OPTIMIZE_EXCEPT_METHOD_START = hints ->
        hints == null || hints.isEmpty() || !hints.contains(Standard.METHOD_START);
    public static final Predicate<Set<SchedulingHint>> OPTIMIZE_EXCEPT_METHOD_WITH_BLOCKING_CALLS = hints ->
        hints == null || hints.isEmpty() || !hints.contains(Standard.METHOD_WITH_BLOCKING_CALLS);
    public static final Predicate<Set<SchedulingHint>> OPTIMIZE_PESSIMISTIC= hints ->
        hints == null || hints.isEmpty() || 
        !(
            hints.contains(Standard.METHOD_WITH_BLOCKING_CALLS) ||
            hints.contains(Standard.METHOD_START)
        );
}
