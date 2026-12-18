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

import static net.tascalate.async.tools.core.AnnotationIntrospection.invisibleAnnotationsOf;
import static net.tascalate.async.tools.core.AnnotationIntrospection.invisibleParameterAnnotationsOf;
import static net.tascalate.async.tools.core.AnnotationIntrospection.invisibleTypeAnnotationsOf;
import static net.tascalate.async.tools.core.AnnotationIntrospection.visibleAnnotationsOf;
import static net.tascalate.async.tools.core.AnnotationIntrospection.visibleParameterAnnotationsOf;
import static net.tascalate.async.tools.core.AnnotationIntrospection.visibleTypeAnnotationsOf;
import static net.tascalate.asmx.Opcodes.*;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.tascalate.asmx.Handle;
import net.tascalate.asmx.MethodVisitor;
import net.tascalate.asmx.Opcodes;
import net.tascalate.asmx.Type;
import net.tascalate.asmx.tree.AbstractInsnNode;
import net.tascalate.asmx.tree.AnnotationNode;
import net.tascalate.asmx.tree.ClassNode;
import net.tascalate.asmx.tree.FieldInsnNode;
import net.tascalate.asmx.tree.FieldNode;
import net.tascalate.asmx.tree.InnerClassNode;
import net.tascalate.asmx.tree.InsnList;
import net.tascalate.asmx.tree.InsnNode;
import net.tascalate.asmx.tree.InvokeDynamicInsnNode;
import net.tascalate.asmx.tree.LabelNode;
import net.tascalate.asmx.tree.LocalVariableAnnotationNode;
import net.tascalate.asmx.tree.LocalVariableNode;
import net.tascalate.asmx.tree.MethodInsnNode;
import net.tascalate.asmx.tree.MethodNode;
import net.tascalate.asmx.tree.ParameterNode;
import net.tascalate.asmx.tree.TypeAnnotationNode;
import net.tascalate.asmx.tree.TypeInsnNode;
import net.tascalate.asmx.tree.VarInsnNode;

abstract public class AbstractAsyncMethodTransformer {
    protected final static Logger log = LoggerFactory.getLogger(AsyncAwaitClassFileGenerator.class);

    static final String ASYNC_ANNOTATION_DESCRIPTOR = Type.getObjectType("net/tascalate/async/async").getDescriptor();
    static final String SKIP_ANNOTATION_DESCRIPTOR = Type.getObjectType("net/tascalate/async/core/skip").getDescriptor();
    
    static final Type ASYNC_GENERATOR_TYPE    = Type.getObjectType("net/tascalate/async/AsyncGenerator");
    static final Type COMPLETABLE_FUTURE_TYPE = Type.getObjectType("java/util/concurrent/CompletableFuture");
    static final Type TASCALATE_PROMISE_TYPE  = Type.getObjectType("net/tascalate/concurrent/Promise");

    static final Type ASYNC_LAMBDA_INTERFACE_TYPE       = Type.getObjectType("net/tascalate/async/AsyncLambda");
    static final Type ASYNC_LAMBDA_IMPLEMENTATION_TYPE  = Type.getObjectType("net/tascalate/async/__AsyncLambda");
    
    protected final static Type SUSPENDABLE_ANNOTATION_TYPE = Type.getObjectType("net/tascalate/async/suspendable");
    protected final static Type COMPLETION_STAGE_TYPE       = Type.getObjectType("java/util/concurrent/CompletionStage");
    protected final static Type OBJECT_TYPE                 = Type.getType(Object.class);
    protected final static Type ASYNC_METHOD_EXECUTOR_TYPE  = Type.getObjectType("net/tascalate/async/core/AsyncMethodExecutor");
    protected final static Type SCHEDULER_TYPE              = Type.getObjectType("net/tascalate/async/Scheduler");
    protected final static Type SEQUENCE_TYPE               = Type.getObjectType("net/tascalate/async/Sequence");

    protected final static Type ABSTRACT_ASYNC_METHOD_TYPE  = Type.getObjectType("net/tascalate/async/core/AbstractAsyncMethod");
    
    private final static String TASYNC_YIELD_NAME         = "net/tascalate/async/TAsyncYield";
    private final static String CALL_CONTEXT_NAME         = "net/tascalate/async/CallContext";

    private final static Type STRING_TYPE                 = Type.getType(String.class);
    private final static Type CLASS_TYPE                  = Type.getType(Class.class);    
    private final static Type METHOD_HANDLES_TYPE         = Type.getType(MethodHandles.class);
    private final static Type METHOD_HANDLES_LOOKUP_TYPE  = Type.getType(MethodHandles.Lookup.class);
    private final static Type METHOD_DEFINITION_TYPE      = Type.getObjectType("net/tascalate/async/spi/MethodDefinition");
    private final static Type SCHEDULER_PROVIDER_TYPE     = Type.getObjectType("net/tascalate/async/SchedulerProvider");
    private final static Type CUSTOMIZABLE_SEQUENCE_TYPE  = Type.getObjectType("net/tascalate/async/CustomizableSequence");
    private final static Type SEQUENCE_ACESS_TYPE         = Type.getObjectType("net/tascalate/async/sequence/SequenceAccess");
    private static final Type SEQUENCE_ITERATOR_TYPE      = Type.getObjectType("net/tascalate/async/SequenceIterator");
    private static final Type ASYNC_VALUES_TYPE           = Type.getObjectType("net/tascalate/async/AsyncGenerator$Values");
    
    private final static Type READY_VALUES_SEQUENCE_TYPE   = Type.getObjectType("net/tascalate/async/sequence/ReadyValuesSequence");
    private final static Type PENDING_VALUES_SEQUENCE_TYPE = Type.getObjectType("net/tascalate/async/sequence/PendingValuesSequence");
    private final static Type PENDING_ITERATOR_SOURCE_TYPE = Type.getObjectType("net/tascalate/async/sequence/PendingIteratorSource");

    protected final AsyncAwaitClassState classState;

    protected final ClassNode classNode;
    protected final MethodNode originalAsyncMethod;
    
    protected AbstractAsyncMethodTransformer(ClassNode classNode, MethodNode originalAsyncMethod, AsyncAwaitClassState classState) {
        this.classNode = classNode;
        this.originalAsyncMethod = originalAsyncMethod;
        this.classState = classState;
    }
    
    abstract protected ClassNode transform();
    
    protected ClassNode transform(Type superClassType) {
        if (log.isDebugEnabled()) {
            log.debug("Transforming blocking method: " + classNode.name + "." + originalAsyncMethod.name + 
                      originalAsyncMethod.desc);
        }
        //removeAsyncAnnotation(originalAsyncMethod);
        int classVersion = (classNode.version & 0x0000FFFF);
        boolean createAccessMethods = classVersion < V11 || !classState.supportsNestMemeber(); 
        if (createAccessMethods) {
            // Create accessor methods
            createAccessMethodsForAsyncMethod();            
        } else {
            createAccessMethodsForAsyncMethodLambdas();
        }
        // Create InnerClassNode for anonymous class
        String asyncTaskClassName = classState.generateAndRegisterInnerClassName();
        classNode.innerClasses.add(new InnerClassNode(asyncTaskClassName, null, null, ACC_FINAL));
        
        // Create ClassNode for anonymous class
        ClassNode asyncTaskClassNode = createAnonymousClass(asyncTaskClassName, superClassType);
        if (classVersion > V21) {
            // Otherwise Spring fails
            asyncTaskClassNode.innerClasses = Collections.singletonList(new InnerClassNode(asyncTaskClassName, null, null, ACC_FINAL));
        }
        
        if (!createAccessMethods) {
            if (classNode.nestHostClass == null) {
                asyncTaskClassNode.nestHostClass = classNode.name;
                if (classNode.nestMembers != null) {
                    List<String> nestMembers = new ArrayList<>(classNode.nestMembers);
                    nestMembers.add(asyncTaskClassName);
                    classNode.nestMembers = nestMembers;
                } else {
                    classNode.nestMembers = new ArrayList<>(Collections.singletonList(asyncTaskClassName));
                }
                if (log.isDebugEnabled()) {
                    log.debug(asyncTaskClassName + " DIRECT NEST HOST IS " + asyncTaskClassNode.nestHostClass);
                }
            } else {
                if (log.isDebugEnabled()) {
                    log.debug(asyncTaskClassName + " SKIP INDIRECT NEST HOST of " + classNode.nestHostClass);
                }
                classState.needNestMemeber(classNode.nestHostClass, asyncTaskClassName);
                asyncTaskClassNode.nestHostClass = classNode.nestHostClass;
            }
        }

        // Replace original method
        MethodNode newMethod = (MethodNode)createReplacementAsyncMethod(asyncTaskClassName);
        if (classState.isAsyncMethod(originalAsyncMethod)) {
            newMethod.visitAnnotation(AbstractAsyncMethodTransformer.SKIP_ANNOTATION_DESCRIPTOR, false);
        }
        classState.putMethod(newMethod, false /* Added via visitor */);
        
        //System.out.println(BytecodeTraceUtil.toString(classNode));
        return asyncTaskClassNode;
    }
    
    abstract protected MethodVisitor createReplacementAsyncMethod(String asyncTaskClassName);
    abstract protected MethodVisitor addAnonymousClassRunMethod(ClassNode asyncRunnableClass, FieldNode outerClassField);
    
    private ClassNode createAnonymousClass(String asyncTaskClassName, Type superClassType) {
        boolean isStatic = (originalAsyncMethod.access & Opcodes.ACC_STATIC) != 0;

        ClassNode asyncRunnableClass = new ClassNode();

        asyncRunnableClass.visit(classNode.version, ACC_FINAL + ACC_SUPER + ACC_SYNTHETIC, asyncTaskClassName, null, superClassType.getInternalName(), null);
        asyncRunnableClass.visitSource(classNode.sourceFile, null);
        asyncRunnableClass.visitOuterClass(classNode.name, originalAsyncMethod.name, originalAsyncMethod.desc);

        // SerialVersionUID
        asyncRunnableClass.visitField(
            ACC_PRIVATE + ACC_FINAL + ACC_STATIC, 
            "serialVersionUID", 
            "J", 
            null,
            Long.valueOf(1L)
        );

        // Outer class instance field
        FieldNode outerClassField;
        if (!isStatic) {
            outerClassField = (FieldNode) asyncRunnableClass.visitField(
                ACC_FINAL + ACC_PRIVATE + ACC_SYNTHETIC,
                "this$0", 
                "L" + classNode.name + ";", 
                null, 
                null
            );
        } else {
            outerClassField = null;
        }

        // Original methods arguments
        Type[] argTypes = Type.getArgumentTypes(originalAsyncMethod.desc);
        int originalArity = argTypes.length;
        {
            for (int i = 0; i < originalArity; i++) {
                String argName = createOuterClassMethodArgFieldName(i);
                String argDesc = argTypes[i].getDescriptor();
                asyncRunnableClass.visitField(ACC_PRIVATE /* + ACC_FINAL */ + ACC_SYNTHETIC, argName, argDesc, null, null);
            }
        }
        addAnonymousClassMetadata(asyncRunnableClass);
        addAnonymousClassConstructor(asyncRunnableClass, superClassType, outerClassField);
        addAnonymousClassRunMethod(asyncRunnableClass, outerClassField);
        addAnonymousClassToStringMethod(asyncRunnableClass, superClassType);
        
        boolean isBlockingAsyncMethod =
        invisibleAnnotationsOf(originalAsyncMethod)
        .stream()
        .filter(an -> ASYNC_ANNOTATION_DESCRIPTOR.equals(an.desc))
        .map(an -> an.values == null ? Collections.emptyList() : an.values)
        .anyMatch(values -> {
            for (int i = 0; i < values.size(); i += 2) {
                String key = (String) values.get(i);
                Object value = values.get(i + 1);
                if ("blocking".equals(key) && Boolean.TRUE.equals(value)) {
                    return true;
                }
            }
            return false;
        });
        
        if (isBlockingAsyncMethod) {
            addAnonymousClassIsBlockingMethod(asyncRunnableClass);
        }
        return asyncRunnableClass;
    }
    
    private MethodVisitor addAnonymousClassConstructor(ClassNode asyncRunnableClass, Type superClassType, FieldNode outerClassField) {
        boolean isStatic = (originalAsyncMethod.access & Opcodes.ACC_STATIC) != 0;
        // Original methods arguments
        Type[] originalArgTypes = Type.getArgumentTypes(originalAsyncMethod.desc);
        int originalArity = originalArgTypes.length;

        String constructorDesc = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            appendArray(
                isStatic ? originalArgTypes : prependArray(originalArgTypes, Type.getObjectType(classNode.name)),
                SCHEDULER_TYPE
            )
        );

        MethodVisitor result = asyncRunnableClass.visitMethod(0, "<init>", constructorDesc, null, null);
        result.visitCode();

        if (!isStatic) {
            // Store outer class instance
            result.visitVarInsn(ALOAD, 0);
            result.visitVarInsn(ALOAD, 1);
            result.visitFieldInsn(PUTFIELD, asyncRunnableClass.name, outerClassField.name, outerClassField.desc);
        }

        // Store original method's arguments
        int paramVarIdx = isStatic ? 1 : 2;
        boolean hasDWordParam = false;
        for (int i = 0; i < originalArity; i++) {
            Type argType = originalArgTypes[i];
            result.visitVarInsn(ALOAD, 0);
            result.visitVarInsn(argType.getOpcode(ILOAD), paramVarIdx);
            paramVarIdx += argType.getSize();
            hasDWordParam |= argType.getSize() > 1; 
            result.visitFieldInsn(PUTFIELD, asyncRunnableClass.name, createOuterClassMethodArgFieldName(i), argType.getDescriptor());
        }

        // Invoke super()
        result.visitVarInsn(ALOAD, 0);
        result.visitVarInsn(ALOAD, paramVarIdx);
        result.visitMethodInsn(
            INVOKESPECIAL, superClassType.getInternalName(), 
            "<init>", Type.getMethodDescriptor(Type.VOID_TYPE, SCHEDULER_TYPE), false
        );

        result.visitInsn(RETURN);
        result.visitMaxs(hasDWordParam ? 3 : 2 /* stack */, paramVarIdx + 1 /* locals */);
        result.visitEnd();

        return result;        
    }

    private MethodVisitor addAnonymousClassToStringMethod(ClassNode asyncRunnableClass, Type runnableBaseClass) {
        MethodVisitor result = asyncRunnableClass.visitMethod(
            ACC_PUBLIC, "toString", Type.getMethodDescriptor(STRING_TYPE), null, null
        );
        result.visitVarInsn(ALOAD, 0);
        result.visitLdcInsn(classNode.name.replace('/', '.'));
        result.visitLdcInsn(getMethodSignature(originalAsyncMethod, true));
        result.visitMethodInsn(
            INVOKEVIRTUAL, runnableBaseClass.getInternalName(), 
            "toString", Type.getMethodDescriptor(STRING_TYPE, STRING_TYPE, STRING_TYPE), 
            false
         );
        result.visitInsn(ARETURN);
        result.visitMaxs(3, 1);
        return result;
    }
    
    private void addAnonymousClassIsBlockingMethod(ClassNode asyncRunnableClass) {
        MethodVisitor mv = asyncRunnableClass.visitMethod(
            ACC_PROTECTED, 
            "isBlocking", 
            Type.getMethodDescriptor(Type.BOOLEAN_TYPE), 
            null, 
            null
        );
        mv.visitCode();
        mv.visitInsn(ICONST_1); // Push 'true' (1) onto the stack
        mv.visitInsn(IRETURN);  // Return boolean
        mv.visitMaxs(1, 1);     // Max stack 1, max locals 1 (this)
        mv.visitEnd();
    }
    
    private MethodVisitor addAnonymousClassMetadata(ClassNode asyncRunnableClass) {
        asyncRunnableClass.visitField(Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                                      "__METHOD_DEFINITION",
                                      METHOD_DEFINITION_TYPE.getDescriptor(), // descriptor
                                      METHOD_DEFINITION_TYPE.getDescriptor(), // generic signature (optional)
                                      null /* no compile-time constant */);
        MethodVisitor result = asyncRunnableClass.visitMethod(ACC_STATIC, "<clinit>", "()V", null, null);
        // 1) push the String name
        result.visitLdcInsn(originalAsyncMethod.name);
        // 2) push the return type as a Class literal, e.g. java.lang.String.class
        pushClassLiteral(result, Type.getReturnType(originalAsyncMethod.desc));

        // 3) build Class[] for varargs: new Class[n]; fill elements
        Type[] argTypes = Type.getArgumentTypes(originalAsyncMethod.desc);
        int n = argTypes.length;

        // push array length
        // push array length
        switch (n) {
            case 0: result.visitInsn(Opcodes.ICONST_0); break;
            case 1: result.visitInsn(Opcodes.ICONST_1); break;
            case 2: result.visitInsn(Opcodes.ICONST_2); break;
            case 3: result.visitInsn(Opcodes.ICONST_3); break;
            case 4: result.visitInsn(Opcodes.ICONST_4); break;
            case 5: result.visitInsn(Opcodes.ICONST_5); break;
            default:
                if (n <= Short.MAX_VALUE) {
                    result.visitIntInsn(Opcodes.SIPUSH, n);
                } else {
                    result.visitLdcInsn(n);
                }
        }

        // create new array of java.lang.Class
        result.visitTypeInsn(Opcodes.ANEWARRAY, CLASS_TYPE.getInternalName());

        // fill array: for each index do DUP, push index, push class literal, AASTORE
        for (int i = 0; i < n; i++) {
            result.visitInsn(Opcodes.DUP);

            // push index
            switch (i) {
                case 0: result.visitInsn(Opcodes.ICONST_0); break;
                case 1: result.visitInsn(Opcodes.ICONST_1); break;
                case 2: result.visitInsn(Opcodes.ICONST_2); break;
                case 3: result.visitInsn(Opcodes.ICONST_3); break;
                case 4: result.visitInsn(Opcodes.ICONST_4); break;
                case 5: result.visitInsn(Opcodes.ICONST_5); break;
                default:
                    if (i <= Short.MAX_VALUE) {
                        result.visitIntInsn(Opcodes.SIPUSH, i);
                    } else {
                        result.visitLdcInsn(i);
                    }
            }

            // push class literal for argTypes[i]
            pushClassLiteral(result, argTypes[i]);
            // store into array
            result.visitInsn(Opcodes.AASTORE);
        }
        
        result.visitMethodInsn(
            Opcodes.INVOKESTATIC, METHOD_DEFINITION_TYPE.getInternalName(), "create", 
            "(Ljava/lang/String;Ljava/lang/Class;[Ljava/lang/Class;)" + METHOD_DEFINITION_TYPE.getDescriptor(), false
        );
        result.visitFieldInsn(
            Opcodes.PUTSTATIC, asyncRunnableClass.name, "__METHOD_DEFINITION", METHOD_DEFINITION_TYPE.getDescriptor()
        );
        result.visitInsn(RETURN);
        result.visitMaxs(3, 0);
        return result;
    }
    
    protected MethodVisitor createReplacementAsyncMethod(String asyncTaskClassName, Type runnableBaseClass) {
        boolean isStatic = (originalAsyncMethod.access & Opcodes.ACC_STATIC) != 0;
        int thisArgShift = isStatic ? 0 : 1;
        Type[] originalArgTypes = Type.getArgumentTypes(originalAsyncMethod.desc);
        int originalArity = originalArgTypes.length;

        MethodVisitor result = classNode.visitMethod( 
            originalAsyncMethod.access, originalAsyncMethod.name, 
            originalAsyncMethod.desc, originalAsyncMethod.signature, 
            originalAsyncMethod.exceptions == null ? null : originalAsyncMethod.exceptions.toArray(new String[originalAsyncMethod.exceptions.size()])
        );
        
        // 1. Visit Method Parameters (Names and access flags) FIRST
        if (originalAsyncMethod.parameters != null) {
            for (ParameterNode pn : originalAsyncMethod.parameters) {
                result.visitParameter(pn.name, pn.access);
            }
        }

        // 2. Visit Custom Attributes
        if (null != originalAsyncMethod.attrs) {
            originalAsyncMethod.attrs.forEach(result::visitAttribute);
        }

        // 3. Visit Method Annotations
        invisibleAnnotationsOf(originalAsyncMethod)
            .stream()
            .filter(an -> !ASYNC_ANNOTATION_DESCRIPTOR.equals(an.desc))
            .forEach(an -> an.accept( result.visitAnnotation(an.desc, false) ) );
         
        visibleAnnotationsOf(originalAsyncMethod)
            .forEach(an -> an.accept( result.visitAnnotation(an.desc, true) ) );

        // Inject @Suspendable
        // result.visitAnnotation(SUSPENDABLE_ANNOTATION_TYPE.getDescriptor(), true).visitEnd();
        

        // 4. Visit Type Annotations
        invisibleTypeAnnotationsOf(originalAsyncMethod)
            .forEach(an -> an.accept( result.visitTypeAnnotation(an.typeRef, an.typePath, an.desc, false)) );
        visibleTypeAnnotationsOf(originalAsyncMethod)
            .forEach(an -> an.accept( result.visitTypeAnnotation(an.typeRef, an.typePath, an.desc, true)) );
        
        // 5. Visit Parameter Annotations (with the offset fix)
        copyParameterAnnotations(result, originalAsyncMethod, invisibleParameterAnnotationsOf(originalAsyncMethod), false);
        copyParameterAnnotations(result, originalAsyncMethod, visibleParameterAnnotationsOf(originalAsyncMethod), true);

        // 6. Finally, visit Code
        result.visitCode();

        // --- 1. Load Scheduler Parameter (Fixed local variable indexing) ---
        int providedSchedulerParamIdx = schedulerProviderParamIdx(originalAsyncMethod);
        if (providedSchedulerParamIdx >= 0) {
            // Calculate the ACTUAL local variable index by summing sizes of preceding parameters
            int schedulerParamVarIdx = thisArgShift;
            for (int i = 0; i < providedSchedulerParamIdx; i++) {
                schedulerParamVarIdx += originalArgTypes[i].getSize();
            }
            result.visitVarInsn(ALOAD, schedulerParamVarIdx);
        } else {
            result.visitInsn(ACONST_NULL);
        }

        // --- 2. Resolve Owner ---
        if (isStatic) {
            result.visitInsn(ACONST_NULL);
        } else {
            result.visitVarInsn(ALOAD, 0);
        }
        
        if (AsyncAwaitClassState.isAsyncLambda(originalAsyncMethod)) {
            int callParamVarIdx = -1;
            int currentVarIdx = thisArgShift;
            
            // Find the first parameter of type AsyncLambda.Call
            for (int i = 0; i < originalArity; i++) {
                if (AsyncAwaitClassState.ASYNC_LAMBDA_CALL_TYPE.equals(originalArgTypes[i])) {
                    callParamVarIdx = currentVarIdx;
                    break;
                }
                currentVarIdx += originalArgTypes[i].getSize();
            }
            
            if (callParamVarIdx >= 0) {
                result.visitVarInsn(ALOAD, callParamVarIdx);
            } else {
                throw new IllegalStateException("Unnable to find index of " + AsyncAwaitClassState.ASYNC_LAMBDA_CALL_TYPE + " parameter");
                // Fallback if somehow not found (shouldn't happen for valid async lambdas)
                // result.visitInsn(ACONST_NULL);
            }
        } else {
            result.visitInsn(ACONST_NULL);
        }

        // --- 3. Resolve Scheduler via Executor ---
        result.visitMethodInsn(
            INVOKESTATIC, METHOD_HANDLES_TYPE.getInternalName(), "lookup", 
            Type.getMethodDescriptor(METHOD_HANDLES_LOOKUP_TYPE), false
        );
        result.visitFieldInsn(Opcodes.GETSTATIC, asyncTaskClassName, "__METHOD_DEFINITION", METHOD_DEFINITION_TYPE.getDescriptor());
        result.visitMethodInsn(
            INVOKESTATIC, ASYNC_METHOD_EXECUTOR_TYPE.getInternalName(), "currentScheduler", 
            Type.getMethodDescriptor(SCHEDULER_TYPE, 
                SCHEDULER_TYPE, OBJECT_TYPE, AsyncAwaitClassState.ASYNC_LAMBDA_CALL_TYPE, METHOD_HANDLES_LOOKUP_TYPE, METHOD_DEFINITION_TYPE
            ), 
            false
        );
        
        // --- 4. Store Resolved Scheduler ---
        int schedulerVarIdx = Arrays.stream(originalArgTypes).mapToInt(a -> a.getSize()).sum() + thisArgShift;
        result.visitVarInsn(ASTORE, schedulerVarIdx);
        
        // --- 5. Instantiate AsyncTask ---
        String constructorDesc = Type.getMethodDescriptor(
            Type.VOID_TYPE, 
            appendArray(
                isStatic ? originalArgTypes : prependArray(originalArgTypes, Type.getObjectType(classNode.name)),
                SCHEDULER_TYPE
            )
        );
        
        result.visitTypeInsn(NEW, asyncTaskClassName);
        result.visitInsn(DUP);
        if (!isStatic) {
            result.visitVarInsn(ALOAD, 0); // Reference to outer this
        }

        int paramVarIdx = thisArgShift;
        for (int i = 0; i < originalArity; i++) {
            Type originalArgType = originalArgTypes[i];
            result.visitVarInsn(originalArgType.getOpcode(ILOAD), paramVarIdx);
            paramVarIdx += originalArgType.getSize();
        }
        
        result.visitVarInsn(ALOAD, schedulerVarIdx); // Load resolved scheduler
        result.visitMethodInsn(INVOKESPECIAL, asyncTaskClassName, "<init>", constructorDesc, false);
        
        int methodVarIdx = schedulerVarIdx + 1;
        result.visitVarInsn(ASTORE, methodVarIdx);

        // --- 6. Handle Return Type (Fixed Opcodes and MaxLocals) ---
        Type returnType = Type.getReturnType(originalAsyncMethod.desc);
        boolean hasResult = !Type.VOID_TYPE.equals(returnType); 
        
        if (hasResult) {
            int returnVarIdx = methodVarIdx + 1;
            boolean startNow = convertAsyncMethodResult(result, asyncTaskClassName, returnType, methodVarIdx, returnVarIdx);
            
            // Use getOpcode to safely handle any return type
            result.visitVarInsn(returnType.getOpcode(ISTORE), returnVarIdx);

            if (startNow) {
                result.visitVarInsn(ALOAD, methodVarIdx);
                result.visitMethodInsn(
                    INVOKESTATIC, ASYNC_METHOD_EXECUTOR_TYPE.getInternalName(), "execute", 
                    Type.getMethodDescriptor(Type.VOID_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), false
                );
            }
            
            result.visitVarInsn(returnType.getOpcode(ILOAD), returnVarIdx);
            result.visitInsn(returnType.getOpcode(IRETURN));
        } else {
            result.visitVarInsn(ALOAD, methodVarIdx);
            result.visitMethodInsn(
                INVOKESTATIC, ASYNC_METHOD_EXECUTOR_TYPE.getInternalName(), "execute", 
                Type.getMethodDescriptor(Type.VOID_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), false
            );
            result.visitInsn(RETURN);
        }

        // --- 7. Finalize Method ---
        result.visitMaxs(
            Math.max(5 /*to resolve scheduler*/, methodVarIdx + 2), // Stack size
            methodVarIdx + 2 // Local vars count: Fixed off-by-one (need +2 because returnVarIdx = methodVarIdx + 1)
        );

        result.visitEnd();
        return result;
    }
    
    abstract boolean convertAsyncMethodResult(MethodVisitor mv, String asyncTaskClassName, Type returnType, int methodVarIdx, int returnVarIdx); 

    protected Object[] findOwnerInvokeDynamic(AbstractInsnNode instruction, List<MethodNode> ownerMethods) {
        if (instruction instanceof InvokeDynamicInsnNode) {
            InvokeDynamicInsnNode n = (InvokeDynamicInsnNode) instruction;
            Handle bsm = n.bsm;
            if ("java/lang/invoke/LambdaMetafactory".equals(bsm.getOwner()) && "metafactory".equals(bsm.getName())) {
                Handle method = Arrays
                    .stream(n.bsmArgs)
                    .filter(Handle.class::isInstance)
                    .map(Handle.class::cast)
                    .filter(h -> h.getOwner().equals(classNode.name) /*&& h.getName().startsWith("lambda$")*/)
                    .findFirst()
                    .orElse(null);
                
                if (null != method) {
                    MethodNode targetMethodNode = classState.getMethod(method.getName(), method.getDesc());
                    if (null != targetMethodNode && (targetMethodNode.access & (/*ACC_STATIC + ACC_PRIVATE +*/ ACC_SYNTHETIC)) == /*ACC_STATIC + ACC_PRIVATE + */ACC_SYNTHETIC) {
                        return new Object[] {method, targetMethodNode};
                    }
                }
            }
        }
        return null;
    }

    protected void copyParameterAnnotations(MethodVisitor target, MethodNode originalMethod, List<AnnotationNode>[] annotationsByIdx, boolean visible) {
        if (null == annotationsByIdx || annotationsByIdx.length == 0) {
            return;
        }
        
        int totalParams = Type.getArgumentTypes(originalMethod.desc).length;
        int annotatedParams = annotationsByIdx.length;
        
        // For lambda methods, javac only emits parameter annotations for the explicit 
        // lambda parameters, which are located at the END of the synthetic method's parameter list.
        // The captured variables are at the beginning and have no annotations.
        int offset = totalParams - annotatedParams;
        
        // Pass totalParams so the array/attribute matches the full method signature
        target.visitAnnotableParameterCount(totalParams, visible);

        for (int i = 0; i < annotatedParams; i++) {
            List<AnnotationNode> annotations = annotationsByIdx[i];
            if (null != annotations && !annotations.isEmpty()) {
                for (AnnotationNode an : annotations) {
                    // Apply the offset to target the correct parameter index!
                    an.accept(target.visitParameterAnnotation(offset + i, an.desc, visible));
                }
            }
        }
    }
    
    protected static List<TypeAnnotationNode> copyTypeAnnotations(List<TypeAnnotationNode> originalAnnotations) {
        if (null == originalAnnotations || originalAnnotations.isEmpty()) {
            return null;
        }
        return originalAnnotations
            .stream()
            .map(t -> new TypeAnnotationNode(t.typeRef, t.typePath, t.desc))
            .collect(Collectors.toCollection(ArrayList::new));
    }
    
    protected List<LocalVariableNode> copyRealVarsToRunMethod(ClassNode asyncRunnableClass, Map<Integer, Integer> oldToNewVarIndexes, 
                                                              Map<LabelNode, LabelNode> labelsMap, LabelNode start, LabelNode end) {
        List<LocalVariableNode> allCloned = new ArrayList<>();
        LocalVariableNode self = new LocalVariableNode("this", Type.getObjectType(asyncRunnableClass.name).getDescriptor(), null, start, end, 0);
        allCloned.add(self);

        if (originalAsyncMethod.localVariables != null && !originalAsyncMethod.localVariables.isEmpty()) {
            for (LocalVariableNode original : originalAsyncMethod.localVariables) {
                Integer newIndex = oldToNewVarIndexes.get(original.index);
                if (null == newIndex) {
                    continue;
                }
                LocalVariableNode cloned = new LocalVariableNode(
                    original.name, original.desc, original.signature,
                    labelsMap.get(original.start), labelsMap.get(original.end),
                    newIndex
                );
                allCloned.add(cloned);
            }
        }
        

        return allCloned;
    }
    
    protected static List<LocalVariableAnnotationNode> copyRealVarsAnnotations(List<LocalVariableAnnotationNode> annotations, Map<Integer, Integer> oldToNewVarIndexes, 
                                                                               Map<LabelNode, LabelNode> labelsMap) {
        if (null == annotations || annotations.isEmpty()) {
            return null;
        }
        
        List<LocalVariableAnnotationNode> result = new ArrayList<>();
        for (LocalVariableAnnotationNode original : annotations) {
            List<LabelNode> newStartLabels = new ArrayList<>();
            List<LabelNode> newEndLabels = new ArrayList<>();
            List<Integer> newIndicies = new ArrayList<>();
            
            for (int i = 0; i < original.index.size(); i++) {
                Integer originalVarIndex = original.index.get(i);
                Integer newIndex = oldToNewVarIndexes.get(originalVarIndex);
                if (null == newIndex) {
                    continue;
                }
                // Access start/end by position i, not by variable index
                LabelNode newStartLabel = labelsMap.get(original.start.get(i));
                LabelNode newEndLabel   = labelsMap.get(original.end.get(i));

                newStartLabels.add(newStartLabel);
                newEndLabels.add(newEndLabel);
                newIndicies.add(newIndex);
            }

            // Only add the cloned annotation if at least one variable survived filtering
            if (!newIndicies.isEmpty()) {
                LocalVariableAnnotationNode cloned = new LocalVariableAnnotationNode(
                    original.typeRef, original.typePath,
                    newStartLabels.toArray(new LabelNode[newStartLabels.size()]),
                    newEndLabels.toArray(new LabelNode[newEndLabels.size()]),
                    newIndicies.stream().mapToInt(Integer::intValue).toArray(),
                    original.desc);
                cloned.values = original.values;
                result.add(cloned);
            }
        }
        return result;
    }
    
    private int schedulerProviderParamIdx(MethodNode methodNode) {
        // 1. Search Declaration Annotations (Standard for normal methods)
        int idx = findInDeclarationAnnotations(methodNode, visibleParameterAnnotationsOf(methodNode));
        if (idx < 0) {
            idx = findInDeclarationAnnotations(methodNode, invisibleParameterAnnotationsOf(methodNode));
        }
        
        // 2. Search Type Annotations (Required for lambda methods with @Target(TYPE_USE))
        if (idx < 0) {
            idx = findInTypeAnnotations(methodNode, visibleTypeAnnotationsOf(methodNode));
        }
        if (idx < 0) {
            idx = findInTypeAnnotations(methodNode, invisibleTypeAnnotationsOf(methodNode));
        }
        
        return idx;
    }

    private int findInDeclarationAnnotations(MethodNode methodNode, List<AnnotationNode>[] annotationBatches) {
        if (annotationBatches == null || annotationBatches.length == 0) return -1;
        
        int totalParams = Type.getArgumentTypes(methodNode.desc).length;
        int annotatedParams = annotationBatches.length;
        
        // Crucial for lambda methods: offset by the number of captured variables
        int offset = totalParams - annotatedParams; 
        
        for (int i = 0; i < annotatedParams; i++) {
            List<AnnotationNode> annotations = annotationBatches[i];
            if (annotations != null) {
                boolean found = annotations.stream().anyMatch(a -> SCHEDULER_PROVIDER_TYPE.getDescriptor().equals(a.desc));
                if (found) {
                    return offset + i;
                }
            }
        }
        return -1;
    }

    private int findInTypeAnnotations(MethodNode methodNode, List<TypeAnnotationNode> typeAnnotations) {
        if (typeAnnotations == null || typeAnnotations.isEmpty()) return -1;
        
        int totalParams = Type.getArgumentTypes(methodNode.desc).length;
        
        for (TypeAnnotationNode tan : typeAnnotations) {
            if (SCHEDULER_PROVIDER_TYPE.getDescriptor().equals(tan.desc)) {
                
                // Decode the TypeReference manually from the 32-bit integer
                // The most significant byte contains the target_type (sort)
                int sort = (tan.typeRef >>> 24) & 0xFF;
                
                // 0x16 (22) is TypeReference.METHOD_FORMAL_PARAMETER
                if (sort == 0x16) { 
                    // The second byte contains the formal_parameter_index
                    int paramIdx = (tan.typeRef >>> 16) & 0xFF;
                    
                    if (paramIdx >= 0 && paramIdx < totalParams) {
                        return paramIdx;
                    }
                }
            }
        }
        return -1;
    }
    
    private void createAccessMethodsForAsyncMethod() {
        List<MethodNode> methods = classNode.methods;
        Set<String> processedMethods = new HashSet<>();
        Set<String> processedFields = new HashSet<>();
        for (Iterator<?> i = originalAsyncMethod.instructions.iterator(); i.hasNext();) {
            AbstractInsnNode instruction = (AbstractInsnNode) i.next();
            if (instruction instanceof MethodInsnNode) {
                MethodInsnNode min = (MethodInsnNode) instruction;
                
                String key = min.owner + '#' + min.name + '#' + min.desc;
                if (!processedMethods.add(key)) {
                    continue;
                }
                
                boolean isOwnMethod = min.owner.equals(classNode.name);
                int mopcode = min.getOpcode();
                if (
                    (mopcode == INVOKEVIRTUAL || mopcode == INVOKESPECIAL || mopcode == INVOKESTATIC) && 
                    (isOwnMethod || classState.isSubClassOf(min.owner))) {
                    
                    String actualClassName;
                    // Even it's reported as an own method in insn, it may be declared in superclass
                    MethodNode targetMethodNode = isOwnMethod ? classState.getMethod(min.name, min.desc) : null;
                    
                    if (null == targetMethodNode) {
                        targetMethodNode = findSuperclassMethod(classNode.superName, min);
                        actualClassName = targetMethodNode != null ? targetMethodNode.signature : null; // Some superclass
                        isOwnMethod = false;
                    } else {
                        // this class
                        actualClassName = classNode.name;
                    }

                    boolean samePackageAccessible = 
                        // Note that INVOKESPECIAL IS NOT ACCESSIBLE OTSIDE CLASS ITSELF AT ALL
                        (mopcode == INVOKEVIRTUAL || mopcode == INVOKESTATIC || (mopcode == INVOKESPECIAL && "<init>".equals(min.name))) &&
                        null != targetMethodNode &&
                        (targetMethodNode.access & ACC_PRIVATE) == 0 &&
                        ((targetMethodNode.access & ACC_PUBLIC) != 0 || samePackage(classNode.name, actualClassName));        
                    
                    if (!samePackageAccessible) {
                        if (log.isTraceEnabled()) {
                            log.trace("Found private call " + BytecodeTraceUtil.toString(min));
                        }
                        // TODO Add special handling for private constructor calls
                        createAccessMethod(min);
                    }
                }
            }
            if (instruction instanceof FieldInsnNode) {
                FieldInsnNode fin = (FieldInsnNode) instruction;
                
                String key = fin.owner + '#' + fin.name + "#" + fin.desc;
                if (!processedFields.add(key)) {
                    continue;
                }
                
                boolean isOwnField = fin.owner.equals(classNode.name);
                if (isOwnField || classState.isSubClassOf(fin.owner)) {
                    String actualClassName;
                    FieldNode targetFieldNode = isOwnField ? classState.getField(fin.name, fin.desc) : null;
                    if (null == targetFieldNode) {
                        targetFieldNode = findSuperclassField(classNode.superName, fin);
                        actualClassName = null != targetFieldNode ? targetFieldNode.signature : null;
                        isOwnField = false;
                    } else {
                        actualClassName = classNode.name;
                    }
                    
                    boolean samePackageAccessible = 
                        null != targetFieldNode &&
                        (targetFieldNode.access & ACC_PRIVATE) == 0 &&
                        ((targetFieldNode.access & ACC_PUBLIC) != 0 || samePackage(classNode.name, actualClassName));
                    
                    if (!samePackageAccessible) {
                        if (log.isTraceEnabled()) {
                            log.trace("Found private field access " + BytecodeTraceUtil.toString(fin));
                        }
                        
                        if (fin.getOpcode() == GETSTATIC || 
                            fin.getOpcode() == GETFIELD) {
                            
                            createAccessGetter(fin);
                            
                        } else if (fin.getOpcode() == PUTSTATIC || 
                                   fin.getOpcode() == PUTFIELD) {
                            
                            createAccessSetter(fin);
                        }
                    }
                }
            }
            if (instruction instanceof InvokeDynamicInsnNode) {
                Object[] result = findOwnerInvokeDynamic(instruction, methods);
                if (null != result) {
                    createAccessLambda((InvokeDynamicInsnNode)instruction, (Handle)result[0], true);
                }
            }            
        }
    }
    
    private void createAccessMethodsForAsyncMethodLambdas() {
        List<MethodNode> methods = classNode.methods;
        for (Iterator<?> i = originalAsyncMethod.instructions.iterator(); i.hasNext();) {
            AbstractInsnNode instruction = (AbstractInsnNode) i.next();
            if (instruction instanceof InvokeDynamicInsnNode) {
                Object[] result = findOwnerInvokeDynamic(instruction, methods);
                if (null != result) {
                    createAccessLambda((InvokeDynamicInsnNode)instruction, (Handle)result[0], true);
                }
            }            
        }
    }
    
    private MethodNode createAccessLambda(InvokeDynamicInsnNode dynNode, Handle h, boolean isStatic) {
        MethodNode accessMethodNode = 
                getAccessMethod(h.getOwner(), h.getName(), h.getDesc(), "L");
            
        if (null != accessMethodNode) {
            return accessMethodNode;
        }

        String name = classState.createAccessMethodName();
        Type[] originalArgTypes = Type.getArgumentTypes(dynNode.desc);
        // Need to check why is it so!
        /*
        Type[] argTypes = isStatic ? originalArgTypes : prependArray(originalArgTypes, Type.getObjectType(classNode.name));
        */
        Type[] argTypes = originalArgTypes; // As isStatic == true always
        Type returnType = Type.getReturnType(dynNode.desc);
        String desc = Type.getMethodDescriptor(returnType, argTypes);

        int publicFlag = (classNode.access & ACC_INTERFACE) != 0 ? ACC_PUBLIC : 0;
        accessMethodNode = new MethodNode(ACC_STATIC + ACC_SYNTHETIC + publicFlag, name, desc, null, null);
        accessMethodNode.visitAnnotation(SUSPENDABLE_ANNOTATION_TYPE.getDescriptor(), true).visitEnd();
        accessMethodNode.visitCode();

        // load all method arguments into stack
        int paramVarIdx = 0;
        int arity = argTypes.length;
        for (int i = 0; i < arity; i++) {
            Type argType = argTypes[i];
            int opcode = argType.getOpcode(ILOAD);
            if (log.isTraceEnabled()) {
                log.trace("Using opcode " + opcode + " for loading " + argType);
            }
            accessMethodNode.visitVarInsn(opcode, paramVarIdx);
            paramVarIdx += argType.getSize();
        }
        accessMethodNode.visitInvokeDynamicInsn(
            dynNode.name, dynNode.desc, dynNode.bsm, dynNode.bsmArgs
        );
        accessMethodNode.visitInsn(returnType.getOpcode(IRETURN));
        accessMethodNode.visitMaxs(Math.max(paramVarIdx, returnType.getSize()), paramVarIdx);
        accessMethodNode.visitEnd();

        // Register mapping
        registerAccessMethod(h.getOwner(), h.getName(), h.getDesc(), "L", accessMethodNode);
        return accessMethodNode;
    }
    
    private MethodNode createAccessMethod(MethodInsnNode targetMethodNode) {
        
        MethodNode accessMethodNode = 
            getAccessMethod(targetMethodNode.owner, targetMethodNode.name, targetMethodNode.desc, "M");
        
        if (null != accessMethodNode) {
            return accessMethodNode;
        }

        String name = classState.createAccessMethodName();
        Type[] originalArgTypes = Type.getArgumentTypes(targetMethodNode.desc);
        Type[] argTypes = 
            targetMethodNode.getOpcode() == INVOKESTATIC ? 
            originalArgTypes 
            : 
            prependArray(originalArgTypes, Type.getObjectType(classNode.name));
        
        Type returnType = Type.getReturnType(targetMethodNode.desc);
        String desc = Type.getMethodDescriptor(returnType, argTypes);
        
        int publicFlag = (classNode.access & ACC_INTERFACE) != 0 ? ACC_PUBLIC : 0;

        accessMethodNode = new MethodNode(ACC_STATIC + ACC_SYNTHETIC + publicFlag, name, desc, null, null);
        accessMethodNode.visitAnnotation(SUSPENDABLE_ANNOTATION_TYPE.getDescriptor(), true).visitEnd();
        accessMethodNode.visitCode();

        // load all method arguments into stack
        int paramVarIdx = 0;
        int arity = argTypes.length;
        for (int i = 0; i < arity; i++) {
            Type argType = argTypes[i];
            int opcode = argType.getOpcode(ILOAD);
            if (log.isTraceEnabled()) {
                log.trace("Using opcode " + opcode + " for loading " + argType);
            }
            accessMethodNode.visitVarInsn(opcode, paramVarIdx);
            paramVarIdx += argType.getSize();
        }
        accessMethodNode.visitMethodInsn(
            targetMethodNode.getOpcode(), targetMethodNode.owner, targetMethodNode.name, targetMethodNode.desc, targetMethodNode.itf
        );
        accessMethodNode.visitInsn(returnType.getOpcode(IRETURN));
        accessMethodNode.visitMaxs(Math.max(paramVarIdx, returnType.getSize()), paramVarIdx);
        accessMethodNode.visitEnd();

        // Register mapping
        registerAccessMethod(targetMethodNode.owner, targetMethodNode.name, targetMethodNode.desc, "M", accessMethodNode);
        return accessMethodNode;
    }

    private MethodNode createAccessGetter(FieldInsnNode targetFieldNode) {
        
        MethodNode accessMethodNode = 
            getAccessMethod(targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc, "G");
        
        if (null != accessMethodNode) {
            return accessMethodNode;
        }

        String name = classState.createAccessMethodName();
        Type returnType = Type.getType(targetFieldNode.desc);
        if (targetFieldNode.getOpcode() == GETSTATIC) {
            String desc = Type.getMethodDescriptor(returnType);   
            accessMethodNode = new MethodNode(ACC_STATIC + ACC_SYNTHETIC, name, desc, null, null);
            accessMethodNode.visitCode();
            accessMethodNode.visitFieldInsn(GETSTATIC, targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc);
            accessMethodNode.visitInsn(returnType.getOpcode(IRETURN));
            accessMethodNode.visitMaxs(1, 0);
        } else {
            if (targetFieldNode.getOpcode() != GETFIELD) {
                throw new IllegalArgumentException("Unexpected opcode, should be either GETSTATIC / GETFILED: " + targetFieldNode.getOpcode());
            }            
            Type objectType = Type.getObjectType(classNode.name);
            String desc = Type.getMethodDescriptor(returnType, objectType);   
            accessMethodNode = new MethodNode(ACC_STATIC + ACC_SYNTHETIC, name, desc, null, null);
            accessMethodNode.visitCode();
            accessMethodNode.visitVarInsn(objectType.getOpcode(ILOAD), 0);
            accessMethodNode.visitFieldInsn(GETFIELD, targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc);
            accessMethodNode.visitInsn(returnType.getOpcode(IRETURN));
            accessMethodNode.visitMaxs(1, 1);
        }
        accessMethodNode.visitEnd();
        // Register mapping
        registerAccessMethod(targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc, "G", accessMethodNode);
        return accessMethodNode;
    }

    private MethodNode createAccessSetter(FieldInsnNode targetFieldNode) {
        
        MethodNode accessMethodNode = 
            getAccessMethod(targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc, "S");
        
        if (null != accessMethodNode) {
            return accessMethodNode;
        }

        String name = classState.createAccessMethodName();
        Type fieldType = Type.getType(targetFieldNode.desc); 
        if (targetFieldNode.getOpcode() == PUTSTATIC) {
            String desc = Type.getMethodDescriptor(Type.VOID_TYPE, fieldType);
            accessMethodNode = new MethodNode(ACC_STATIC + ACC_SYNTHETIC, name, desc, null, null);
            accessMethodNode.visitCode();
            accessMethodNode.visitVarInsn(fieldType.getOpcode(ILOAD), 0);
            accessMethodNode.visitFieldInsn(PUTSTATIC, targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc);
            accessMethodNode.visitInsn(RETURN);     
            accessMethodNode.visitMaxs(1, 1);
            
        } else {
            if (targetFieldNode.getOpcode() != PUTFIELD) {
                throw new IllegalArgumentException("Unexpected opcode, should be either PUTSTATIC / PUTFILED: " + targetFieldNode.getOpcode());
            }
            Type objectType = Type.getObjectType(classNode.name);
            String desc = Type.getMethodDescriptor(Type.VOID_TYPE, objectType, fieldType);
            accessMethodNode = new MethodNode(ACC_STATIC + ACC_SYNTHETIC, name, desc, null, null);
            accessMethodNode.visitCode();
            accessMethodNode.visitVarInsn(objectType.getOpcode(ILOAD), 0);
            accessMethodNode.visitVarInsn(fieldType.getOpcode(ILOAD), 1);
            accessMethodNode.visitFieldInsn(PUTFIELD, targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc);
            accessMethodNode.visitInsn(RETURN);
            accessMethodNode.visitMaxs(1 + fieldType.getSize(), 1 + fieldType.getSize());
        }
        accessMethodNode.visitEnd();

        // Register mapping
        registerAccessMethod(targetFieldNode.owner, targetFieldNode.name, targetFieldNode.desc, "S", accessMethodNode);
        return accessMethodNode;
    }
    
    private void registerAccessMethod(String owner, String name, String desc, String kind, MethodNode methodNode) {
        classState.registerAccessMethod(owner, name, desc, kind, methodNode);
    }

    protected MethodNode getAccessMethod(String owner, String name, String desc, String kind) {
        return classState.getAccessMethod(owner, name, desc, kind);
    }
    
    private boolean optimizeSequenceCall(InsnList instructions, MethodInsnNode min) {
        int opcode = min.getOpcode(); 
        if (opcode == INVOKEVIRTUAL || opcode == INVOKEINTERFACE) {
            // ok
        } else {
            return false;
        }
        
        if ("iterator".equals(min.name) && 
             (classState.isSubclassOf(min.owner, ASYNC_GENERATOR_TYPE.getInternalName()) || 
              classState.isSubclassOf(min.owner, ASYNC_VALUES_TYPE.getInternalName())    ||
              classState.isSubclassOf(min.owner, PENDING_ITERATOR_SOURCE_TYPE.getInternalName()))) {
            
            Type[] argTypes = Type.getArgumentTypes(min.desc);
            int argCount = argTypes.length;
            boolean correctArgs = argCount == 0 || argCount == 1 && Type.BOOLEAN_TYPE.equals(argTypes[0]);
            if (!correctArgs) {
                return false;
            }
            Type resultType = Type.getReturnType(min.desc);
            if (!classState.isSubclassOf(resultType.getInternalName(), SEQUENCE_ITERATOR_TYPE.getInternalName())) {
                return false;
            }
            if (argCount == 0) {
                instructions.add(new InsnNode(Opcodes.ICONST_1)); // true
            }
            instructions.add(new VarInsnNode(ALOAD, 0));
            instructions.add(
                new MethodInsnNode(INVOKESTATIC, 
                                   SEQUENCE_ACESS_TYPE.getInternalName(), 
                                   "iteratorOfPendingIteratorSource", 
                                   Type.getMethodDescriptor(SEQUENCE_ITERATOR_TYPE, OBJECT_TYPE, Type.BOOLEAN_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), 
                                   false
                )
            );
            insertCheckCastIfNecessary(resultType, instructions);
            return true;
        }
        
        if ("next".equals(min.name) && classState.isSubclassOf(min.owner, SEQUENCE_TYPE.getInternalName())) {
        
            Type[] argTypes = Type.getArgumentTypes(min.desc);
            Type resultType = Type.getReturnType(min.desc);
            int argCount = argTypes.length;
            boolean correctArgs = argCount == 0 || 
                                 (argCount == 1 && 
                                  OBJECT_TYPE.equals(argTypes[0]) &&
                                  // Must be a CustomizableSequence
                                  classState.isSubclassOf(min.owner, CUSTOMIZABLE_SEQUENCE_TYPE.getInternalName())
                                  );
            if (!correctArgs) {
                return false;
            }
            if (classState.isSubclassOf(min.owner, READY_VALUES_SEQUENCE_TYPE.getInternalName())) {
                // Sequence.next is generally suspendable, insert non-suspendable
                // wrapper to call non-suspendable takeNext
                instructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       SEQUENCE_ACESS_TYPE.getInternalName(), 
                                       "nextReadyValue", 
                                       argCount == 0
                                       ?
                                       Type.getMethodDescriptor(OBJECT_TYPE, SEQUENCE_TYPE)
                                       :
                                       Type.getMethodDescriptor(OBJECT_TYPE, SEQUENCE_TYPE,
                                                                             OBJECT_TYPE), 
                                       false
                    )
                );
            } else if (classState.isSubclassOf(min.owner, PENDING_VALUES_SEQUENCE_TYPE.getInternalName())||
                       classState.isSubclassOf(min.owner, ASYNC_GENERATOR_TYPE.getInternalName())) {
                // Already suspendable, but add caller to avoid inspection threadVar for current caller
                instructions.add(new VarInsnNode(ALOAD, 0));
                instructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       SEQUENCE_ACESS_TYPE.getInternalName(), 
                                       "nextPendingValue", 
                                       argCount == 0
                                       ?
                                       Type.getMethodDescriptor(OBJECT_TYPE, SEQUENCE_TYPE, 
                                                                             ABSTRACT_ASYNC_METHOD_TYPE)
                                       :
                                       Type.getMethodDescriptor(OBJECT_TYPE, SEQUENCE_TYPE,
                                                                             OBJECT_TYPE,
                                                                             ABSTRACT_ASYNC_METHOD_TYPE), 
                                       false
                    )
                );                    
            } else {
                // Can't detect specific type, general Sequence - just add caller so if it's a 
                // suspendable sequence it will not inspect threadVar
                instructions.add(new VarInsnNode(ALOAD, 0));
                instructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       SEQUENCE_ACESS_TYPE.getInternalName(), 
                                       "__next", 
                                       argCount == 0
                                       ?
                                       Type.getMethodDescriptor(OBJECT_TYPE, SEQUENCE_TYPE, 
                                                                             ABSTRACT_ASYNC_METHOD_TYPE)
                                       :
                                       Type.getMethodDescriptor(OBJECT_TYPE, CUSTOMIZABLE_SEQUENCE_TYPE,
                                                                             OBJECT_TYPE,
                                                                             ABSTRACT_ASYNC_METHOD_TYPE), 
                                       false
                    )
                );
            }
            insertCheckCastIfNecessary(resultType, instructions);
            return true;
        }
        
        if ("close".equals(min.name) && classState.isSubclassOf(min.owner, SEQUENCE_TYPE.getInternalName())) {

            Type[] argTypes = Type.getArgumentTypes(min.desc);
            Type resultType = Type.getReturnType(min.desc);
            int argCount = argTypes.length;
            if (argCount != 0 || !Type.VOID_TYPE.equals(resultType)) {
                return false;
            }
            if (classState.isSubclassOf(min.owner, READY_VALUES_SEQUENCE_TYPE.getInternalName())) {
                instructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       SEQUENCE_ACESS_TYPE.getInternalName(), 
                                       "closeReadyValues", 
                                       Type.getMethodDescriptor(Type.VOID_TYPE, SEQUENCE_TYPE), 
                                       false
                    )
                );                    
            } else if (classState.isSubclassOf(min.owner, PENDING_VALUES_SEQUENCE_TYPE.getInternalName()) ||
                       classState.isSubclassOf(min.owner, ASYNC_GENERATOR_TYPE.getInternalName())) {
                // Known to be suspendable, just add caller as param
                instructions.add(new VarInsnNode(ALOAD, 0));
                instructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       SEQUENCE_ACESS_TYPE.getInternalName(), 
                                       "closePendingValues", 
                                       Type.getMethodDescriptor(Type.VOID_TYPE, 
                                                                SEQUENCE_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), 
                                       false
                    )
                );                    
            } else {
                // Generic type, need to insert safety suspendable bridge and optionally supply caller
                instructions.add(new VarInsnNode(ALOAD, 0));
                instructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       SEQUENCE_ACESS_TYPE.getInternalName(), 
                                       "__close", 
                                       Type.getMethodDescriptor(Type.VOID_TYPE, 
                                                                SEQUENCE_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), 
                                       false
                    )
                );
            }
            return true;                     
        }
        
        /*
        if ("close".equals(min.name) && classState.isSubclassOf(min.owner, ASYNC_VALUES_TYPE.getInternalName())) {
            instructions.add(new VarInsnNode(ALOAD, 0));
            instructions.add(
                new MethodInsnNode(INVOKESTATIC, 
                                   SEQUENCE_ACESS_TYPE.getInternalName(), 
                                   "closeAsyncValues", 
                                   Type.getMethodDescriptor(Type.VOID_TYPE, 
                                                            ASYNC_VALUES_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), 
                                   false
                )
            );  
            return true;
        }
        */
        
        return false;
    }
    
    private static void insertCheckCastIfNecessary(Type originalReturnType, InsnList instructions) {
        if (originalReturnType.getSort() == Type.OBJECT || 
            originalReturnType.getSort() == Type.ARRAY) {
            
            if (!originalReturnType.equals(OBJECT_TYPE)) {
                instructions.add(new TypeInsnNode(CHECKCAST, originalReturnType.getInternalName()));
            }
        }        
    }
    
    private MethodNode findSuperclassMethod(String className, MethodInsnNode methodInstructionNode) {
        AsyncAwaitClassState superclassState = classState.superclass(className);
        MethodNode result = superclassState.getMethod(methodInstructionNode.name, methodInstructionNode.desc);
        if (null != result) {
            result.signature = superclassState.classNode.name;
            return result;
        } else {
            String superClassName = superclassState.classNode.superName;
            if (null == superClassName) {
                return null;
            } else {
                return findSuperclassMethod(superClassName, methodInstructionNode);
            }
        }
    }
    
    private FieldNode findSuperclassField(String className, FieldInsnNode fieldInstructionNode) {
        AsyncAwaitClassState superclassState = classState.superclass(className);
        FieldNode result = superclassState.getField(fieldInstructionNode.name, fieldInstructionNode.desc);
        if (null != result) {
            result.signature = superclassState.classNode.name;
            return result;
        } else {
            String superClassName = superclassState.classNode.superName;
            if (null == superClassName) {
                return null;
            } else {
                return findSuperclassField(superClassName, fieldInstructionNode);
            }
        }
    }

    protected static int findOriginalArgumentIndex(Type[] arguments, int var, boolean isStaticMethod) {
        int varParamIdx = isStaticMethod ? 0 : 1;
        int arity = arguments.length;
        for (int i = 0; i < arity && varParamIdx <= var; i++) {
          if (varParamIdx == var) {
              return i;
          }
          varParamIdx += arguments[i].getSize();
        }
        return -1;
    }
    
    protected static Type[] prependArray(Type[] array, Type value) {
        Type[] result = new Type[array.length + 1];
        result[0] = value;
        System.arraycopy(array, 0, result, 1, array.length);
        return result;
    }
    
    protected static Type[] appendArray(Type[] array, Type value) {
        Type[] result = new Type[array.length + 1];
        System.arraycopy(array, 0, result, 0, array.length);
        result[result.length - 1] = value;
        return result;
    }

    protected static boolean isLoadOpcode(int opcode) {
        return opcode >= ILOAD && opcode < ISTORE;
    }
    
    protected static String createOuterClassMethodArgFieldName(int index) {
        return "val$" + index;
    }

    private static boolean samePackage(String classA, String classB) {
        return Objects.equals(packageNameOf(classA), packageNameOf(classB));
    }
    
    private static String packageNameOf(String clazz) {
        int ind = null == clazz ? -1 : clazz.lastIndexOf('/');
        return ind > 0 ? clazz.substring(0, ind) : "";
    }
    
    private static void pushClassLiteral(MethodVisitor mv, Type t) {
        if (t.getSort() == Type.VOID) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Void", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.BOOLEAN) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Boolean", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.CHAR) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Character", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.BYTE) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Byte", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.SHORT) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Short", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.INT) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Integer", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.LONG) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Long", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.FLOAT) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Float", "TYPE", "Ljava/lang/Class;");
        } else if (t.getSort() == Type.DOUBLE) {
            mv.visitFieldInsn(GETSTATIC, "java/lang/Double", "TYPE", "Ljava/lang/Class;");
        } else {
            mv.visitLdcInsn(t);
        }
    }
    
    private static String getMethodSignature(MethodNode methodNode, boolean outputExceptions) {
        StringBuilder result = new StringBuilder();
        int access = methodNode.access;
        if ((access & ACC_PUBLIC) != 0) result.append("public ");
        if ((access & ACC_PROTECTED) != 0) result.append("protected ");
        if ((access & ACC_PRIVATE) != 0) result.append("private ");
        if ((access & ACC_ABSTRACT) != 0) result.append("abstract ");
        if ((access & ACC_FINAL) != 0) result.append("final ");
        if ((access & ACC_STATIC) != 0) result.append("static ");
        if ((access & ACC_STRICT) != 0) result.append("strictfp ");
        if ((access & ACC_SYNCHRONIZED) != 0) result.append("synchronized ");
        result.append(Type.getReturnType(methodNode.desc).getClassName()).append(' ');
        result.append(methodNode.name);
        result.append('(');
        result.append(
            Arrays.stream( Type.getArgumentTypes(methodNode.desc) )
                .map(t -> t.getClassName())
                .collect(Collectors.joining(", "))
        );
        result.append(')');
        if (outputExceptions && null != methodNode.exceptions && !methodNode.exceptions.isEmpty()) {
            result.append(" throws ");
            List<String> exceptions = (List<String>)methodNode.exceptions;
            result.append(
                exceptions.stream()
                    .map(v -> v.toString().replace('/', '.'))
                    .collect(Collectors.joining(", "))
            );
        }
        return result.toString();
    }
    
    protected boolean handleCommonSyntax(InsnList newInstructions, MethodInsnNode min, Type generatedRunnableType) {
        if (handleAwait(newInstructions, min)) {
            return true;
        }
        
        if (handleAsyncLambdaCall(newInstructions, min)) {
            return true;
        }

        if (min.getOpcode() == INVOKESTATIC && CALL_CONTEXT_NAME.equals(min.owner)) {
            switch (min.name) {
                case "interrupted":
                    newInstructions.add(new VarInsnNode(ALOAD, 0));
                    newInstructions.add(new MethodInsnNode(INVOKEVIRTUAL, 
                                                           generatedRunnableType.getInternalName(),
                                                           "interrupted", 
                                                           Type.getMethodDescriptor(Type.BOOLEAN_TYPE), 
                                                           false));
                    return true;
                case "scheduler":
                    newInstructions.add(new VarInsnNode(ALOAD, 0));
                    newInstructions.add(new MethodInsnNode(INVOKEVIRTUAL, 
                                                           generatedRunnableType.getInternalName(),
                                                           "scheduler", 
                                                           Type.getMethodDescriptor(SCHEDULER_TYPE), 
                                                           false));
                    return true;
                case "context":
                    newInstructions.add(new VarInsnNode(ALOAD, 0));
                    newInstructions.add(new MethodInsnNode(INVOKEVIRTUAL, 
                                                           generatedRunnableType.getInternalName(),
                                                           "context", 
                                                           Type.getMethodDescriptor(OBJECT_TYPE), 
                                                           false));
                    return true;                    
                case "throwing":
                    int exceptionTypesCount = Type.getArgumentTypes(min.desc).length;
                    // POP-out method arguments from stack
                    for (int i = exceptionTypesCount; i > 0; i--) {
                        newInstructions.add(new InsnNode(POP));
                    }
                    return true;
            }
        } else if (optimizeSequenceCall(newInstructions, min)) {
            return true;
        } else if (handleGenerator(newInstructions, min, generatedRunnableType)) {
            return true;
        } else if (handleContext(newInstructions, min, generatedRunnableType)) {
            return true;
        }
        return false;
    }
    
    private boolean handleAwait(InsnList newInstructions, MethodInsnNode min) {
        ReactiveExtension rxe = null;
        if (min.getOpcode() == INVOKESTATIC && CALL_CONTEXT_NAME.equals(min.owner) && "await".equals(min.name) || 
            (rxe = checkExtensionAwaitCall(min)) != null) {
            
            if (!CALL_CONTEXT_NAME.equals(min.owner)) {
                newInstructions.add(new MethodInsnNode(INVOKESTATIC, 
                                                       rxe.implementationInternalName(), 
                                                       "__convert", 
                                                       Type.getMethodDescriptor(COMPLETION_STAGE_TYPE, rxe.reactiveType), 
                                                       false));
            }
            newInstructions.add(new VarInsnNode(ALOAD, 0));
            newInstructions.add(new MethodInsnNode(INVOKESTATIC, 
                                                   ASYNC_METHOD_EXECUTOR_TYPE.getInternalName(), 
                                                   "await", 
                                                   Type.getMethodDescriptor(OBJECT_TYPE, COMPLETION_STAGE_TYPE, ABSTRACT_ASYNC_METHOD_TYPE), 
                                                   false));
            return true;
        } else {
            return false;
        }
    }
    
    private boolean handleAsyncLambdaCall(InsnList newInstructions, MethodInsnNode min) {
        ReactiveExtension rxe = null;
        if (min.getOpcode() == INVOKEVIRTUAL && ASYNC_LAMBDA_INTERFACE_TYPE.getInternalName().equals(min.owner) ||
            (rxe = classState.getExtension(min.owner, ReactiveMethodType.LAMBDA)) != null) {
            newInstructions.add(new VarInsnNode(ALOAD, 0));
            
            Type[] originalArgs = Type.getArgumentTypes(min.desc);
            Type[] args = new Type[originalArgs.length + 2];
            args[0] = null == rxe ? ASYNC_LAMBDA_INTERFACE_TYPE : rxe.interfaceType;
            System.arraycopy(originalArgs, 0, args, 1, originalArgs.length);
            args[args.length - 1] = ABSTRACT_ASYNC_METHOD_TYPE;

            
            newInstructions.add(new MethodInsnNode(INVOKESTATIC,
                                                   null == rxe ? ASYNC_LAMBDA_IMPLEMENTATION_TYPE.getInternalName()
                                                               : rxe.implementationInternalName(),
                                                   "__" + min.name,
                                                   Type.getMethodDescriptor(Type.getReturnType(min.desc), args),
                                                   false));
            return true;
        }
        return false;
    }
    
    private boolean handleGenerator(InsnList newInstructions, MethodInsnNode min, Type generatedRunnableType) {
        ReactiveExtension rxe;
        if (min.getOpcode() == INVOKESTATIC &&
            (rxe = checkExtensionGeneratorCall(min)) != null) {
            
            newInstructions.add(new VarInsnNode(ALOAD, 0));
            newInstructions.add(new MethodInsnNode(INVOKEVIRTUAL, 
                                                   generatedRunnableType.getInternalName(),
                                                   "scheduler", 
                                                   Type.getMethodDescriptor(SCHEDULER_TYPE), 
                                                   false));    
            
            Type[] originalArgs = Type.getArgumentTypes(min.desc);
            newInstructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       rxe.implementationInternalName(), 
                                       "__" + rxe.methodOrDefault("generator"), 
                                       Type.getMethodDescriptor(AsyncGeneratorMethodTransformer.ASYNC_GENERATOR_TYPE, appendArray(originalArgs, SCHEDULER_TYPE)),
                                       false));
            return true;
        } else {
            return false;
        }
    }
    
    private boolean handleContext(InsnList newInstructions, MethodInsnNode min, Type generatedRunnableType) {
        ReactiveExtension rxe;
        if (min.getOpcode() == INVOKESTATIC && 
            (rxe = checkExtensionContextCall(min)) != null) {
            
            newInstructions.add(new VarInsnNode(ALOAD, 0));
            newInstructions.add(new MethodInsnNode(INVOKEVIRTUAL, 
                                                   generatedRunnableType.getInternalName(),
                                                   "extensionContext", 
                                                   Type.getMethodDescriptor(OBJECT_TYPE), 
                                                   false));    
            
            newInstructions.add(
                    new MethodInsnNode(INVOKESTATIC, 
                                       rxe.implementationInternalName(), 
                                       "__" + rxe.methodOrDefault("context"), 
                                       Type.getMethodDescriptor(rxe.reactiveType, OBJECT_TYPE), 
                                       false));
            return true;
        } else {
            return false;
        }
    }
    
    protected boolean isAsyncCall(MethodInsnNode min) {
        return
        min.getOpcode() == INVOKESTATIC && CALL_CONTEXT_NAME.equals(min.owner) && "async".equals(min.name) ||
        isExtensionAsyncCall(min);
    }
    
    protected boolean isYieldCall(MethodInsnNode min) {
        return
        min.getOpcode() == INVOKEVIRTUAL && "yield".equals(min.name) && Type.getArgumentTypes(min.desc).length < 2 &&
        (TASYNC_YIELD_NAME.equals(min.owner) || classState.isSubclassOf(min.owner, TASYNC_YIELD_NAME));
    }

    
    private boolean isExtensionAsyncCall(MethodInsnNode min) {
        ReactiveExtension rxe = classState.getExtension(min.owner, ReactiveMethodType.SINGLE_ITEM);
        return null != rxe && isValidExtensionSignature(min, rxe.method, rxe.reactiveType, OBJECT_TYPE);
    }
    
    private ReactiveExtension checkExtensionAwaitCall(MethodInsnNode min) {
        ReactiveExtension rxe = classState.getExtension(min.owner, ReactiveMethodType.SINGLE_ITEM);
        return rxe != null && isValidExtensionSignature(min, "await", OBJECT_TYPE, rxe.reactiveType)
               ? rxe : null;
    }
    
    private ReactiveExtension checkExtensionGeneratorCall(MethodInsnNode min) {
        ReactiveExtension rxe = classState.getExtension(min.owner, ReactiveMethodType.MULTIPLE_ITEMS);
        return null != rxe && isValidExtensionSignature(min, rxe.methodOrDefault("generator"), ASYNC_GENERATOR_TYPE, rxe.reactiveType)
               ? rxe : null;
    }
    
    private ReactiveExtension checkExtensionContextCall(MethodInsnNode min) {
        ReactiveExtension rxe = classState.getExtension(min.owner, ReactiveMethodType.CONTEXT);
        return rxe != null && isValidExtensionSignature(min, rxe.methodOrDefault("context"), rxe.reactiveType, null)
               ? rxe : null;
    }
    
    private static boolean isValidExtensionSignature(MethodInsnNode min, 
                                                     String expectedMethodName,
                                                     Type resultType, 
                                                     Type argumentType) {
        boolean valid =
        !min.itf &&
        min.getOpcode() == INVOKESTATIC &&
        expectedMethodName.equals(min.name);
        if (!valid) {
            return false;
        }
        Type args[] = Type.getArgumentTypes(min.desc);
        return (args.length == 0 && argumentType == null || args.length >= 1 && args[0].equals(argumentType)) 
               && 
               resultType.equals(Type.getReturnType(min.desc));
    }
}
