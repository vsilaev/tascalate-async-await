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

import static net.tascalate.async.tools.core.AnnotationIntrospection.invisibleTypeAnnotationsOf;
import static net.tascalate.async.tools.core.AnnotationIntrospection.visibleTypeAnnotationsOf;
import static net.tascalate.asmx.Opcodes.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.tascalate.asmx.Handle;
import net.tascalate.asmx.MethodVisitor;
import net.tascalate.asmx.Opcodes;
import net.tascalate.asmx.Type;
import net.tascalate.asmx.tree.AbstractInsnNode;
import net.tascalate.asmx.tree.ClassNode;
import net.tascalate.asmx.tree.FieldInsnNode;
import net.tascalate.asmx.tree.FieldNode;
import net.tascalate.asmx.tree.IincInsnNode;
import net.tascalate.asmx.tree.InsnList;
import net.tascalate.asmx.tree.InsnNode;
import net.tascalate.asmx.tree.IntInsnNode;
import net.tascalate.asmx.tree.InvokeDynamicInsnNode;
import net.tascalate.asmx.tree.JumpInsnNode;
import net.tascalate.asmx.tree.LabelNode;
import net.tascalate.asmx.tree.MethodInsnNode;
import net.tascalate.asmx.tree.MethodNode;
import net.tascalate.asmx.tree.TryCatchBlockNode;
import net.tascalate.asmx.tree.TypeInsnNode;
import net.tascalate.asmx.tree.VarInsnNode;

class AsyncGeneratorMethodTransformer extends AbstractAsyncMethodTransformer {
    private final static Type ASYNC_GENERATOR_METHOD_TYPE = Type.getObjectType("net/tascalate/async/core/AsyncGeneratorMethod");
    /*
    private final static String ASYNC_YIELD_NAME = "net/tascalate/async/AsyncYield";
    */
    AsyncGeneratorMethodTransformer(ClassNode classNode, MethodNode originalAsyncMethodNode, AsyncAwaitClassState classState) {
        super(classNode, originalAsyncMethodNode, classState);
    }

    @Override
    protected ClassNode transform() {
        return transform(ASYNC_GENERATOR_METHOD_TYPE);
    }
    
    @Override
    protected MethodVisitor createReplacementAsyncMethod(String asyncTaskClassName) {
        return createReplacementAsyncMethod(asyncTaskClassName, ASYNC_GENERATOR_METHOD_TYPE);
    }
   
    @Override
    protected MethodVisitor addAnonymousClassRunMethod(ClassNode asyncRunnableClass, FieldNode outerClassField) {
        List<MethodNode> ownerMethods = classNode.methods;
        
        boolean isStatic = (originalAsyncMethod.access & Opcodes.ACC_STATIC) != 0;
        int thisShiftNecessary = isStatic ? 1 : 0;

        Type[] originalArgTypes = Type.getArgumentTypes(originalAsyncMethod.desc);
        if (log.isTraceEnabled()) {
            log.trace("Method has " + originalArgTypes.length + " arguments");
        }

        MethodNode result = (MethodNode)asyncRunnableClass.visitMethod(
            ACC_FINAL + ACC_PROTECTED + (originalAsyncMethod.access & ACC_STRICT), "doRun", "()V", null, new String[]{"java/lang/Throwable"}
        );

        result.visitAnnotation(SUSPENDABLE_ANNOTATION_TYPE.getDescriptor(), true);

        LabelNode methodStart = new LabelNode();
        LabelNode methodEnd = new LabelNode();

        Map<LabelNode, LabelNode> labelsMap = new IdentityHashMap<>();
        for (AbstractInsnNode l = originalAsyncMethod.instructions.getFirst(); l != null; l = l.getNext()) {
            if (!(l instanceof LabelNode))
                continue;
            labelsMap.put((LabelNode) l, new LabelNode());
        }

        List<TryCatchBlockNode> tryCatchBlocks = new ArrayList<>();
        // Try-catch blocks
        for (Iterator<?> it = originalAsyncMethod.tryCatchBlocks.iterator(); it.hasNext();) {
            TryCatchBlockNode tn = (TryCatchBlockNode) it.next();
            TryCatchBlockNode newTn = new TryCatchBlockNode(
                labelsMap.get(tn.start), labelsMap.get(tn.end),
                labelsMap.get(tn.handler), tn.type);
            newTn.invisibleTypeAnnotations = copyTypeAnnotations(invisibleTypeAnnotationsOf(tn));
            newTn.visibleTypeAnnotations = copyTypeAnnotations(visibleTypeAnnotationsOf(tn));
            tryCatchBlocks.add(newTn);
        }
        result.tryCatchBlocks = tryCatchBlocks;

        InsnList newInstructions = new InsnList();
        newInstructions.add(methodStart);

        // Instructions
        int argumentsLength = Arrays.stream(originalArgTypes).mapToInt(a -> a.getSize()).sum();
        Map<Integer, Integer> oldToNewVarIndexes = new HashMap<>();
        for (AbstractInsnNode insn = originalAsyncMethod.instructions.getFirst(); null != insn; insn = insn.getNext()) {
            if (insn instanceof VarInsnNode) {
                VarInsnNode vin = (VarInsnNode) insn;
                // "this" -> outer class "this"
                if (!isStatic && vin.getOpcode() == ALOAD && vin.var == 0) {
                    if (log.isTraceEnabled()) {
                        log.trace("Found " + BytecodeTraceUtil.toString(vin));
                    }

                    newInstructions.add(new VarInsnNode(ALOAD, 0));
                    newInstructions.add(new FieldInsnNode(GETFIELD, asyncRunnableClass.name, outerClassField.name, outerClassField.desc));
                    continue;
                }

                // original method had arguments
                if (vin.getOpcode() != RET && (vin.var > 0 || isStatic)) {
                    if (log.isTraceEnabled()) {
                        log.trace("Found " + BytecodeTraceUtil.toString(vin));
                    }
                    // method argument -> inner class field
                    int argIdx = findOriginalArgumentIndex(originalArgTypes, vin.var, isStatic);
                    Type argType = argIdx < 0 ? null : originalArgTypes[argIdx];
                    if (null != argType) {
                        String argName = createOuterClassMethodArgFieldName(argIdx);
                        String argDesc = argType.getDescriptor();

                        newInstructions.add(new VarInsnNode(ALOAD, 0));
                        if (isLoadOpcode(vin.getOpcode())) {
                            assert (argType.getOpcode(ILOAD) == vin.getOpcode()) : 
                                "Wrong opcode " + vin.getOpcode() + ", expected " + argType.getOpcode(ILOAD);

                            newInstructions.add(new FieldInsnNode(GETFIELD, asyncRunnableClass.name, argName, argDesc));
                        } else {
                            assert (argType.getOpcode(ISTORE) == vin.getOpcode()) : 
                                "Wrong opcode " + vin.getOpcode() + ", expected " + argType.getOpcode(ISTORE);

                            if (argType.getSize() == 2) {
                                newInstructions.add(new InsnNode(DUP_X2));
                                newInstructions.add(new InsnNode(POP));
                            } else {
                                newInstructions.add(new InsnNode(SWAP));
                            }
                            newInstructions.add(new FieldInsnNode(PUTFIELD, asyncRunnableClass.name, argName, argDesc));
                        }
                        continue;
                    } else {
                        // decrease local variable indexes
                        int newIndex = vin.var - argumentsLength + thisShiftNecessary;
                        oldToNewVarIndexes.put(vin.var, newIndex);
                        newInstructions.add(new VarInsnNode(vin.getOpcode(), newIndex));
                        continue;
                    }
                }
            } else if (insn instanceof IincInsnNode) {
                IincInsnNode iins = (IincInsnNode)insn; 
                int argIdx = findOriginalArgumentIndex(originalArgTypes, iins.var, isStatic);
                Type argType = argIdx < 0 ? null : originalArgTypes[argIdx];
                if (null != argType) {
                    String argName = createOuterClassMethodArgFieldName(argIdx);
                    String argDesc = argType.getDescriptor();
                    // i+=2 ==> this.val$2 = this.val$2 + 2;
                    newInstructions.add(new VarInsnNode(ALOAD, 0));
                    newInstructions.add(new FieldInsnNode(GETFIELD, asyncRunnableClass.name, argName, argDesc));
                    newInstructions.add(new IntInsnNode(SIPUSH, iins.incr));
                    newInstructions.add(new InsnNode(IADD));
                    newInstructions.add(new VarInsnNode(ALOAD, 0));
                    newInstructions.add(new InsnNode(SWAP));
                    newInstructions.add(new FieldInsnNode(PUTFIELD, asyncRunnableClass.name, argName, argDesc));                    
                } else {
                    int newIndex = iins.var - argumentsLength + thisShiftNecessary;
                    oldToNewVarIndexes.put(iins.var, newIndex);
                    newInstructions.add(new IincInsnNode(newIndex, iins.incr));
                }
                continue;
                
            } else if (insn instanceof FieldInsnNode) {
                FieldInsnNode fin = (FieldInsnNode) insn;
                MethodNode accessMethod;
                if ((fin.getOpcode() == GETSTATIC || fin.getOpcode() == GETFIELD) && 
                    (accessMethod = getAccessMethod(fin.owner, fin.name, fin.desc, "G")) != null) {
                    
                    newInstructions.add(
                        new MethodInsnNode(INVOKESTATIC, classNode.name, accessMethod.name, accessMethod.desc, false)
                    );
                    continue;
                }
                if ((fin.getOpcode() == PUTSTATIC || fin.getOpcode() == PUTFIELD) && 
                    (accessMethod = getAccessMethod(fin.owner, fin.name, fin.desc, "S")) != null) {
                    
                    newInstructions.add(
                        new MethodInsnNode(INVOKESTATIC, classNode.name, accessMethod.name, accessMethod.desc, false)
                    );
                    continue;
                }
            } else if (insn instanceof MethodInsnNode) {
                // instance method call -> outer class instance method call
                // using a generated access method
                MethodInsnNode min = (MethodInsnNode) insn;
                MethodNode accessMethod;

                if ((min.getOpcode() == INVOKEVIRTUAL || 
                     min.getOpcode() == INVOKESPECIAL || 
                     min.getOpcode() == INVOKESTATIC
                    ) && 
                    (accessMethod = getAccessMethod(min.owner, min.name, min.desc, "M")) != null) {
                    
                    if (log.isTraceEnabled()) {
                        log.trace("Found " + BytecodeTraceUtil.toString(min));
                    }
                    
                    newInstructions.add(
                        new MethodInsnNode(INVOKESTATIC, classNode.name, accessMethod.name, accessMethod.desc, (classNode.access & ACC_INTERFACE) != 0)
                    );
                    continue;
                } else if (handleCommonSyntax(newInstructions, min, ASYNC_GENERATOR_METHOD_TYPE) ||
                           handleYieldCall(newInstructions, min)) {
                    continue;
                } else if (isAsyncCall(min)) {
                    throw new IllegalStateException("Async result must be used only inside non-generator methods");
                }
            } else if (insn instanceof InvokeDynamicInsnNode) {
                Object[] opts = findOwnerInvokeDynamic(insn, ownerMethods);
                if (null != opts) {
                    Handle h = (Handle)opts[0];
                    MethodNode lambdaAccess = getAccessMethod(h.getOwner(), h.getName(), h.getDesc(), "L");
                    newInstructions.add(
                        new MethodInsnNode(INVOKESTATIC, classNode.name, lambdaAccess.name, lambdaAccess.desc, (classNode.access & ACC_INTERFACE) != 0)
                    );
                    continue;
                }
            } else if (insn.getOpcode() == ARETURN) {
                AbstractInsnNode prev = newInstructions.getLast();
                if (prev.getOpcode() == Opcodes.CHECKCAST) {
                    TypeInsnNode checkCast = (TypeInsnNode)prev;
                    Type returnType = Type.getReturnType(originalAsyncMethod.desc);
                    if (ASYNC_GENERATOR_TYPE.equals(returnType) || 
                        classState.isSubclassOf(returnType.getInternalName(), ASYNC_GENERATOR_TYPE.getInternalName())) {
                        // OK, valid types;
                    } else if (returnType.getInternalName().equals(checkCast.desc)) {
                        // Case when originally method ix extension, like @async Flux<T>
                        // Checkcast copied is checking Flux, however it's replaced with LazyGenerator
                        checkCast.desc = ASYNC_GENERATOR_TYPE.getInternalName();
                    }
                }
                // GOTO methodEnd instead of returning value
                newInstructions.add(new JumpInsnNode(GOTO, methodEnd));
                continue;
            } else if (insn instanceof LabelNode) {
                newInstructions.add(labelsMap.get(insn));
                continue;
            }

            // do not make changes
            newInstructions.add(insn.clone(labelsMap));
        }
        newInstructions.add(methodEnd);

        // POP value from stack that was placed before ARETURN
        newInstructions.add(new InsnNode(POP));
        newInstructions.add(new InsnNode(RETURN));
        result.instructions = newInstructions;

        result.localVariables = copyRealVarsToRunMethod(asyncRunnableClass, oldToNewVarIndexes, labelsMap, methodStart, methodEnd);
        result.invisibleLocalVariableAnnotations = copyRealVarsAnnotations(originalAsyncMethod.invisibleLocalVariableAnnotations, oldToNewVarIndexes, labelsMap);
        result.visibleLocalVariableAnnotations = copyRealVarsAnnotations(originalAsyncMethod.visibleLocalVariableAnnotations, oldToNewVarIndexes, labelsMap);

        // Maxs
        // 2 for exception handling & asyncResult replacement
        result.maxLocals = Math.max(originalAsyncMethod.maxLocals - argumentsLength + thisShiftNecessary, 2);
        result.maxStack = Math.max(originalAsyncMethod.maxStack + 1, 2);  //+1 due to ALOAD in optimized calls

        return result;        
    }
    
    private boolean handleYieldCall(InsnList newInstructions, MethodInsnNode min) {
        if (!isYieldCall(min)) {
            return false;
        }
        
        Type[] args = Type.getArgumentTypes(min.desc);
        // Check for yield(someReactive) from extension
        if (args.length == 1) {
            Type arg = args[0];
            if (OBJECT_TYPE.equals(arg) || COMPLETION_STAGE_TYPE.equals(arg) || SEQUENCE_TYPE.equals(arg)) {
                // default methods, no action
            } else {
                ReactiveExtension rxe = classState.getExtensionByReactiveType(arg.getInternalName());
                if (null == rxe) {
                    return false;
                } else {
                    switch (rxe.methodType) {
                        case SINGLE_ITEM: 
                            newInstructions.add(
                                new MethodInsnNode(INVOKESTATIC, 
                                                   rxe.implementationInternalName(), 
                                                   "__convert", 
                                                   Type.getMethodDescriptor(COMPLETION_STAGE_TYPE, arg), 
                                                   false));  
                            args[0] = COMPLETION_STAGE_TYPE;
                            break;
                        case MULTIPLE_ITEMS:
                            newInstructions.add(new VarInsnNode(ALOAD, 0));
                            newInstructions.add(new MethodInsnNode(INVOKEVIRTUAL, 
                                                                   ASYNC_GENERATOR_METHOD_TYPE.getInternalName(),
                                                                   "scheduler", 
                                                                   Type.getMethodDescriptor(SCHEDULER_TYPE), 
                                                                   false));                                        
                            newInstructions.add(
                                new MethodInsnNode(INVOKESTATIC, 
                                                   rxe.implementationInternalName(), 
                                                   "__" + rxe.methodOrDefault("generator"), 
                                                   Type.getMethodDescriptor(ASYNC_GENERATOR_TYPE, arg, SCHEDULER_TYPE), 
                                                   false));
                            args[0] = SEQUENCE_TYPE;
                            break;
                        default:
                            throw new IllegalStateException();
                    }
                }
            }
        }
        
        newInstructions.add(new VarInsnNode(ALOAD, 0));
        if (null != args) {
            switch (args.length) {
                case 0: 
                    break;
                case 1: 
                    newInstructions.add(new InsnNode(SWAP));
                    break;
                default:
                    throw new IllegalStateException("Can't support YIELD method with more than one argument");
            }
        }
        newInstructions.add(
            new MethodInsnNode(INVOKEVIRTUAL, 
                               ASYNC_GENERATOR_METHOD_TYPE.getInternalName(), 
                               "emit", 
                               Type.getMethodDescriptor(
                                   args.length == 0 ? ASYNC_GENERATOR_TYPE : Type.getReturnType(min.desc), 
                                   args
                               ), 
                               false
            )
        );
        newInstructions.add(new InsnNode(SWAP));
        newInstructions.add(new InsnNode(POP));
        return true;
    }
    
    boolean convertAsyncMethodResult(MethodVisitor mv, String asyncTaskClassName,  Type returnType, int methodVarIdx, int returnVarIdx) {
        if (ASYNC_GENERATOR_TYPE.equals(returnType) || 
            classState.isSubclassOf(returnType.getInternalName(), ASYNC_GENERATOR_TYPE.getInternalName())) {
            mv.visitVarInsn(ALOAD, methodVarIdx);
            mv.visitMethodInsn(
                INVOKEVIRTUAL, asyncTaskClassName, 
                "generator", Type.getMethodDescriptor(ASYNC_GENERATOR_TYPE), false
            );
            return true;
        }
        ReactiveExtension rxe = classState.getExtensionByReactiveType(returnType.getInternalName());
        if (rxe != null) {
            mv.visitVarInsn(ALOAD, methodVarIdx);
            mv.visitInsn(ACONST_NULL);
            mv.visitMethodInsn(
                INVOKESTATIC, rxe.implementationInternalName(), "__convert", 
                Type.getMethodDescriptor(returnType, ASYNC_GENERATOR_METHOD_TYPE, returnType), false
            ); 
            return rxe.runDirect;
        } else {
            throw new IllegalStateException("Unsupported return type: " + returnType + " of " + asyncTaskClassName);
        }
    }
}
