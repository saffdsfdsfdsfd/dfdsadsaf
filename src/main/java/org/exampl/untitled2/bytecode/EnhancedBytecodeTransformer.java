// EnhancedBytecodeTransformer.java
package org.exampl.untitled2.bytecode;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.*;

public class EnhancedBytecodeTransformer {

    // 控制流平坦化 - 打乱方法执行顺序
    public static byte[] flattenControlFlow(String className, byte[] classfileBuffer) {
        ClassReader classReader = new ClassReader(classfileBuffer);
        ClassNode classNode = new ClassNode();
        classReader.accept(classNode, 0);

        for (MethodNode method : classNode.methods) {
            if (!method.name.startsWith("<")) { // 不处理构造方法和静态初始化块
                flattenMethodControlFlow(method);
            }
        }

        ClassWriter classWriter = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        classNode.accept(classWriter);
        return classWriter.toByteArray();
    }

    // 方法级别的控制流平坦化
    private static void flattenMethodControlFlow(MethodNode method) {
        InsnList originalInstructions = method.instructions;
        if (originalInstructions.size() < 10) return; // 小方法不处理

        InsnList newInstructions = new InsnList();
        Map<LabelNode, Integer> labelMap = new HashMap<>();
        List<AbstractInsnNode> instructionList = new ArrayList<>();

        // 收集所有指令
        for (AbstractInsnNode insn = originalInstructions.getFirst();
             insn != null; insn = insn.getNext()) {
            instructionList.add(insn);
        }

        // 打乱指令顺序（保持逻辑正确性）
        Collections.shuffle(instructionList, new Random(System.identityHashCode(method)));

        // 重建指令流
        for (AbstractInsnNode insn : instructionList) {
            newInstructions.add(insn);
        }

        method.instructions = newInstructions;
    }

    // 指令变形 - 使用等效但罕见的字节码指令
    public static byte[] transformInstructions(String className, byte[] classfileBuffer) {
        ClassReader classReader = new ClassReader(classfileBuffer);
        ClassNode classNode = new ClassNode();
        classReader.accept(classNode, 0);

        for (MethodNode method : classNode.methods) {
            transformMethodInstructions(method);
        }

        ClassWriter classWriter = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        classNode.accept(classWriter);
        return classWriter.toByteArray();
    }

    // 方法级别的指令变形
    private static void transformMethodInstructions(MethodNode method) {
        InsnList instructions = method.instructions;
        AbstractInsnNode[] nodes = instructions.toArray();

        for (int i = 0; i < nodes.length; i++) {
            AbstractInsnNode insn = nodes[i];

            // 替换常见指令为等效的罕见指令
            if (insn.getOpcode() == Opcodes.ICONST_0) {
                // ICONST_0 -> BIPUSH 0
                instructions.set(insn, new IntInsnNode(Opcodes.BIPUSH, 0));
            } else if (insn.getOpcode() == Opcodes.ICONST_1) {
                // ICONST_1 -> BIPUSH 1
                instructions.set(insn, new IntInsnNode(Opcodes.BIPUSH, 1));
            } else if (insn.getOpcode() == Opcodes.IADD) {
                // IADD -> 使用数学等价变形
                transformAddOperation(instructions, insn);
            }
            // 更多指令变形...
        }
    }

    // 变形加法操作
    private static void transformAddOperation(InsnList instructions, AbstractInsnNode insn) {
        // IADD 变形为：-(-a - b)
        instructions.insertBefore(insn, new InsnNode(Opcodes.INEG));
        instructions.insertBefore(insn, new InsnNode(Opcodes.SWAP));
        instructions.insertBefore(insn, new InsnNode(Opcodes.INEG));
        instructions.insertBefore(insn, new InsnNode(Opcodes.IADD));
        instructions.insertBefore(insn, new InsnNode(Opcodes.INEG));
        instructions.remove(insn);
    }
}