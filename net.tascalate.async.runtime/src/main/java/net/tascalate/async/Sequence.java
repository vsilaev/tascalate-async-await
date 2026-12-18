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
package net.tascalate.async;

import java.util.NoSuchElementException;
import java.util.function.Function;

import java.util.stream.Stream;

import org.apache.commons.javaflow.api.ContinuableIterable;

import net.tascalate.async.sequence.OrderedSequence;
import net.tascalate.async.sequence.ReadyValuesSequence;

public interface Sequence<T> extends ContinuableIterable<T>, AutoCloseable {
    @suspendable T next();
    
    @suspendable void close();
    
    default <D> D as(Function<? super Sequence<T>, ? extends D> decoratorFactory) {
        return decoratorFactory.apply(this);
    }

    default SequenceIterator<T> iterator() {
        return iterator(false);
    }

    default SequenceIterator<T> iterator(boolean exclusive) {
        return new SequenceIterator.Closeable<T>() {
            private boolean advance  = true;
            private T current = null;
            
            @Override
            public boolean hasNext() {
                advanceIfNecessary();
                return current != null;
            }

            @Override
            public T next() {
                advanceIfNecessary();
                if (null == current) {
                    throw new NoSuchElementException();
                }
                advance = true;
                return current;
            }

            public void close() {
                current = null;
                advance = false;
                Sequence.this.close();
            }
            
            protected @suspendable void advanceIfNecessary() {
                if (advance) {
                    current = Sequence.this.next();
                }
                advance = false;
            }

            @Override
            public String toString() {
                return String.format("%s-SequenceIterator[owner=%s, current=%s]", getClass().getSimpleName(), Sequence.this, current);
            }            
        };
    }
    
    default T nullItem() {
        return null;
    }
    
    default SequenceKind kind() {
        return SequenceKind.GENERIC_REGULAR;
    }
    
    public static <T> ReadyValuesSequence<T> empty() {
        return ReadyValuesSequence.empty();
    }
    
    public static <T> ReadyValuesSequence<T> just(T value) {
        return OrderedSequence.just(value); 
    }
    
    public static <T> ReadyValuesSequence<T> of(T value) {
        return OrderedSequence.just(value);
    }
    
    @SafeVarargs
    public static <T> ReadyValuesSequence<T> of(T... values) {
        return of(Stream.of(values));
    }

    public static <T> ReadyValuesSequence<T> of(Iterable<? extends T> values) {
        return OrderedSequence.create(values);
    }
    
    public static <T> ReadyValuesSequence<T> of(Stream<? extends T> values) {
        return OrderedSequence.create(values);
    }
}
