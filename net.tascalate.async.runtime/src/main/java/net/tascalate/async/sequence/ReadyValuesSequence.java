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
package net.tascalate.async.sequence;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletionStage;
import java.util.stream.Stream;

import net.tascalate.async.CustomizableSequence;
import net.tascalate.async.Sequence;
import net.tascalate.async.SequenceIterator;
import net.tascalate.async.SequenceKind;

public abstract class ReadyValuesSequence<T> implements Sequence<T> {
    
    @Override
    public SequenceKind kind() {
        return this instanceof CustomizableSequence 
               ? SequenceKind.READY_VALUES_CUSTOMIZABLE
               : SequenceKind.READY_VALUES_REGULAR;
    }
    
    @Override
    public final T next() {
        return takeNext();
    }
    
    abstract protected T takeNext();
    
    protected T takeNext(Object param) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void close() {
        doClose();
    }

    abstract protected void doClose();
    
    @SuppressWarnings("unchecked")
    public static <T> ReadyValuesSequence<T> empty() {
        return (ReadyValuesSequence<T>)EMPTY_SEQUENCE;
    }
    
    public static <T> ReadyValuesSequence<T> just(T value) {
        return new ReadyValuesSequence<T>() {
            
            private boolean closed = false;

            @Override
            public SequenceKind kind() {
                return SequenceKind.READY_VALUES_REGULAR;
            }

            @Override
            protected T takeNext() {
                if (closed) {
                    return null;
                }
                closed = true;
                return value;
            }

            @Override
            protected void doClose() {
                closed = true;
            }
            
            public SequenceIterator<T> iterator(boolean exclusive) {
                return new SequenceIterator.Closeable<T>() {
                    @Override
                    public boolean hasNext() {
                        return !closed;
                    }

                    @Override
                    public T next() {
                        if (closed) {
                            throw new NoSuchElementException();
                        }
                        closed = true;
                        return value;
                    }

                    @Override
                    public void close() {
                        closed = true;
                    }
                };
            }
        };
    }
    
    public static <T> ReadyValuesSequence<T> create(Stream<? extends T> items) {
        return create(items.iterator());
    }

    public static <T> ReadyValuesSequence<T> create(Iterable<? extends T> items) {
        return create(items.iterator());
    }
    
    private static <T> ReadyValuesSequence<T> create(Iterator<? extends T> items) {
        return new OrderedSequence<>(items);
    }
    
    private static final ReadyValuesSequence<Object> EMPTY_SEQUENCE = new ReadyValuesSequence<Object>() {

        @Override
        public SequenceKind kind() {
            return SequenceKind.READY_VALUES_REGULAR;
        }

        @Override
        protected CompletionStage<Object> takeNext() {
            return null;
        }

        @Override
        protected void doClose() {

        }
        
        @Override
        public String toString() {
            return "<empty-sequence>";
        }
        
    };
}
