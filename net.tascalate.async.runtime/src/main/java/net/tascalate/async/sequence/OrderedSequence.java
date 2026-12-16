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
package net.tascalate.async.sequence;

import java.util.Iterator;
import java.util.NoSuchElementException;

import net.tascalate.async.SequenceIterator;
import net.tascalate.async.SequenceKind;

public class OrderedSequence<T> extends ReadyValuesSequence<T> {
    
    public static final SequenceIterator.Closeable<Object> EMPTY_ITERATOR = new SequenceIterator.Closeable<Object>() {

        @Override
        public Object next() {
            throw new NoSuchElementException();
        }

        @Override
        public boolean hasNext() {
            return false;
        }

        @Override
        public void close() {
        }
        
    };

    private final Iterator<? extends T> delegate;
    private volatile boolean closed = false; 
    
    protected OrderedSequence(Iterator<? extends T> delegate) {
        this.delegate  = delegate;
    }
    
    @Override
    public SequenceKind kind() {
        return SequenceKind.READY_VALUES_REGULAR;
    }
    
    @Override
    protected T takeNext() {
        if (closed) {
            return null;
        }
        
        if (delegate.hasNext()) {
            T result = delegate.next();
            if (null == result) {
                throw new IllegalStateException("Null element returned from the wrapped iterable");
            }
            return result;
        } else {
            return null;
        }
    }

    @Override
    public void close() {
        closed = true;
    }    
    
    @Override
    public String toString() {
        return String.format("%s[delegate=%s]", getClass().getSimpleName(), delegate);
    }
} 
