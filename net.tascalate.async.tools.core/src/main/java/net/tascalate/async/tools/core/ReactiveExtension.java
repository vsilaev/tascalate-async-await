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
package net.tascalate.async.tools.core;

import java.io.IOException;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.tascalate.asmx.Type;

final class ReactiveExtension {
    
    final ReactiveMethodType methodType;
    final Type reactiveType;
    final Type interfaceType;
    final Type implementationType;
    final String method;
    final boolean runDirect;
    final URL declaringResource;
    
    ReactiveExtension(ReactiveMethodType methodType, Type reactiveType, Type interfaceType, String method, boolean runDirect, URL declaringResource) {
        this.methodType = methodType;
        this.reactiveType = reactiveType;
        this.interfaceType = interfaceType;
        this.implementationType = implementationForInterface(interfaceType);
        this.method = method;
        this.declaringResource = declaringResource;
        this.runDirect = runDirect;
    }
    
    String implementationInternalName() {
        return implementationType.getInternalName();
    }
    
    String methodOrDefault(String defaultMethodName) {
        if (null == method || method.length() == 0) {
            return defaultMethodName;
        } else {
            return method;
        }
    }
    
    static ReactiveExtension parse(String line, URL declaringResource, int lineIdx) throws IOException {
        Matcher m = PATTERN.matcher(line);
        if (!m.matches()) {
            throw new IOException(String.format(
                "Input line %s does not match the expected pattern: %s\nResource: %s", lineIdx, line, declaringResource.toExternalForm()
            ));
        }
        String methodTypeText = m.group(1);
        ReactiveMethodType methodType = ReactiveMethodType.findBySettingsKey(methodTypeText);
        String reactiveType = m.group(2).replace('.', '/');
        String implementation = m.group(3).replace('.', '/');
        String method = m.groupCount() > 3 ? m.group(4) : null;
        boolean runDirect = m.groupCount() > 4 && "!".equals(m.group(5));
        if (methodType == ReactiveMethodType.SINGLE_ITEM && (method == null || method.length() == 0)) {
            throw new IOException(String.format(
                "Input line %s does not define #<async-method> required for single-cardinality reactive method type: %s\nResource: %s", lineIdx, line, declaringResource.toExternalForm()
            ));
        }
        return new ReactiveExtension(methodType, Type.getObjectType(reactiveType), Type.getObjectType(implementation), method, runDirect, declaringResource);
    }
    
    private static Type implementationForInterface(Type interfaceType) {
        String name = interfaceType.getInternalName();
        int lastSlashIdx = name.lastIndexOf('/');
        String result;
        if (lastSlashIdx < 0) {
            result = "__" + name;
        } else {
            result = name.substring(0, lastSlashIdx + 1) + "__" + name.substring(lastSlashIdx + 1); 
        }
        return Type.getObjectType(result);
    }
    
    private static final Pattern PATTERN = Pattern.compile(
        "^\\s*(1|M|C|L)\\s*\\:\\s*((?:[a-zA-Z_$][a-zA-Z\\d_$]*\\.)*[a-zA-Z_$][a-zA-Z\\d_$]*)\\s*=\\s*((?:[a-zA-Z_$][a-zA-Z\\d_$]*\\.)*[a-zA-Z_$][a-zA-Z\\d_$]*)(?:\\s*#\\s*([a-zA-Z_$][a-zA-Z\\d_$]*))?(\\!)?$");
}
