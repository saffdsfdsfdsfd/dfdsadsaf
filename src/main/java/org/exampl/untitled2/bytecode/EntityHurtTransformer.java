package org.exampl.untitled2.bytecode;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.AdviceAdapter;

/**
 * 实体伤害方法的字节码增强器
 */
public class EntityHurtTransformer extends ClassVisitor {
    private static final String LIVING_ENTITY = "net/minecraft/world/entity/LivingEntity";
    private static final String HURT_METHOD = "hurt";
    private static final String HURT_DESC = "(Lnet/minecraft/world/damagesource/DamageSource;F)Z";
    private static final String DEFENSE_HOOKS = "org/exampl/untitled2/bytecode/UltimateDefenseBytecodeHooks";

    public EntityHurtTransformer(ClassVisitor classVisitor) {
        super(Opcodes.ASM9, classVisitor);
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);

        // 增强LivingEntity的hurt方法
        if (name.equals(HURT_METHOD) && descriptor.equals(HURT_DESC)) {
            return new HurtMethodVisitor(mv, access, name, descriptor);
        }

        return mv;
    }

    private static class HurtMethodVisitor extends AdviceAdapter {
        protected HurtMethodVisitor(MethodVisitor methodVisitor, int access, String name, String descriptor) {
            super(Opcodes.ASM9, methodVisitor, access, name, descriptor);
        }

        @Override
        protected void onMethodEnter() {
            // 加载this和方法参数到操作数栈
            mv.visitVarInsn(Opcodes.ALOAD, 0); // this
            mv.visitVarInsn(Opcodes.ALOAD, 1); // DamageSource
            mv.visitVarInsn(Opcodes.FLOAD, 2); // amount

            // 调用我们的防御钩子方法
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, DEFENSE_HOOKS,
                    "onEntityHurt", "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F", false);

            // 将返回的伤害值存回局部变量
            mv.visitVarInsn(Opcodes.FSTORE, 2);
        }
    }
}