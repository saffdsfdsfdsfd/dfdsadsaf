package org.exampl.untitled2.bytecode;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.AdviceAdapter;

/**
 * 实体移除方法的字节码增强器
 */
public class EntityRemoveTransformer extends ClassVisitor {
    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String REMOVE_METHOD = "remove";
    private static final String REMOVE_DESC = "(Lnet/minecraft/world/entity/Entity$RemovalReason;)V";
    private static final String DEFENSE_HOOKS = "org/exampl/untitled2/bytecode/UltimateDefenseBytecodeHooks";

    public EntityRemoveTransformer(ClassVisitor classVisitor) {
        super(Opcodes.ASM9, classVisitor);
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);

        // 增强Entity的remove方法
        if (name.equals(REMOVE_METHOD) && descriptor.equals(REMOVE_DESC)) {
            return new RemoveMethodVisitor(mv, access, name, descriptor);
        }

        return mv;
    }

    private static class RemoveMethodVisitor extends AdviceAdapter {
        protected RemoveMethodVisitor(MethodVisitor methodVisitor, int access, String name, String descriptor) {
            super(Opcodes.ASM9, methodVisitor, access, name, descriptor);
        }

        @Override
        protected void onMethodEnter() {
            // 加载this和移除原因到操作数栈
            mv.visitVarInsn(Opcodes.ALOAD, 0); // this
            mv.visitVarInsn(Opcodes.ALOAD, 1); // RemovalReason

            // 调用我们的防御钩子方法
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, DEFENSE_HOOKS,
                    "onEntityRemove", "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$RemovalReason;)Z", false);

            // 如果钩子返回true，则跳过原方法
            Label skipOriginal = new Label();
            mv.visitJumpInsn(Opcodes.IFNE, skipOriginal);

            // 原方法执行
            // ...

            mv.visitLabel(skipOriginal);
            mv.visitInsn(Opcodes.RETURN);
        }
    }
}