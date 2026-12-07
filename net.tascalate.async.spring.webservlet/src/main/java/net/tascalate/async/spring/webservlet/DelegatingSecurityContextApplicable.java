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
package net.tascalate.async.spring.webservlet;

import java.util.function.Function;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.Assert;

public class DelegatingSecurityContextApplicable<T, R> implements Function<T, R> {

    private final Function<T, R> delegate;


    /**
     * The {@link SecurityContext} that the delegate {@link Function} will be
     * ran as.
     */
    private final SecurityContext delegateSecurityContext;

    /**
     * The {@link SecurityContext} that was on the {@link SecurityContextHolder}
     * prior to being set to the delegateSecurityContext.
     */
    private SecurityContext originalSecurityContext;

    /**
     * Creates a new {@link DelegatingSecurityContextApplicable} with a specific
     * {@link SecurityContext}.
     * @param delegate the delegate {@link DelegatingSecurityContextApplicable} to run with
     * the specified {@link SecurityContext}. Cannot be null.
     * @param securityContext the {@link SecurityContext} to establish for the delegate
     * {@link Function}. Cannot be null.
     */
    public DelegatingSecurityContextApplicable(Function<T, R> delegate, SecurityContext securityContext) {
        Assert.notNull(delegate, "delegate cannot be null");
        Assert.notNull(securityContext, "securityContext cannot be null");
        this.delegate = delegate;
        this.delegateSecurityContext = securityContext;
    }

    /**
     * Creates a new {@link DelegatingSecurityContextApplicable} with the
     * {@link SecurityContext} from the {@link SecurityContextHolder}.
     * @param delegate the delegate {@link Function} to run under the current
     * {@link SecurityContext}. Cannot be null.
     */
    public DelegatingSecurityContextApplicable(Function<T, R> delegate) {
        this(delegate, SecurityContextHolder.getContext());
    }

    @Override
    public R apply(T param) {
        this.originalSecurityContext = SecurityContextHolder.getContext();

        try {
            SecurityContextHolder.setContext(delegateSecurityContext);
            return delegate.apply(param);
        }
        finally {
            SecurityContext emptyContext = SecurityContextHolder.createEmptyContext();
            if (emptyContext.equals(originalSecurityContext)) {
                SecurityContextHolder.clearContext();
            } else {
                SecurityContextHolder.setContext(originalSecurityContext);
            }
            this.originalSecurityContext = null;
        }
    }

    @Override
    public String toString() {
        return delegate.toString();
    }

    /**
     * Creates a {@link DelegatingSecurityContextApplicable} and with the given
     * {@link Function} and {@link SecurityContext}, but if the securityContext is null
     * will defaults to the current {@link SecurityContext} on the
     * {@link SecurityContextHolder}
     *
     * @param delegate the delegate {@link DelegatingSecurityContextApplicable} to run with
     * the specified {@link SecurityContext}. Cannot be null.
     * @param securityContext the {@link SecurityContext} to establish for the delegate
     * {@link Function}. If null, defaults to {@link SecurityContextHolder#getContext()}
     * @return
     */
    public static <T, R> Function<T, R> create(Function<T, R> delegate, SecurityContext securityContext) {
        return securityContext == null 
               ? new DelegatingSecurityContextApplicable<>(delegate) 
               : new DelegatingSecurityContextApplicable<>(delegate, securityContext);
    }
}

