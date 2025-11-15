package org.exampl.untitled2.bytecode;

import cpw.mods.modlauncher.serviceapi.ILaunchPluginService;
import cpw.mods.jarhandling.SecureJar;
import cpw.mods.modlauncher.api.NamedPath;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;

public class BytecodeTransformerPlugin implements ILaunchPluginService {

    @Override
    public String name() {
        return "untitled2_bytecode_transformer";
    }

    @Override
    public EnumSet<Phase> handlesClass(Type classType, boolean isEmpty) {
        return isEmpty ? EnumSet.noneOf(Phase.class) : EnumSet.of(Phase.BEFORE);
    }

    @Override
    public boolean processClass(Phase phase, ClassNode classNode, Type classType, String reason) {
        String className = classType.getClassName();
        boolean transformed = false; // 声明并初始化变量，解决"无法解析符号"错误

        // 增强实体相关类（包含EntityRemoveTransformer逻辑）
        if (className.equals("net.minecraft.world.entity.Entity")) {
            transformed |= transformEntityClass(classNode);
        }

        // 增强伤害处理类（包含EntityHurtTransformer逻辑）
        if (className.equals("net.minecraft.world.entity.LivingEntity")) {
            transformed |= transformLivingEntityClass(classNode);
        }

        // 增强玩家相关类
        if (className.equals("net.minecraft.world.entity.player.Player")) {
            transformed |= transformPlayerClass(classNode);
        }

        // 增强物品相关类
        if (className.equals("net.minecraft.world.item.Item")) {
            transformed |= transformItemClass(classNode);
        }

        return transformed; // 返回最终的转换结果
    }

    private boolean transformEntityClass(ClassNode classNode) {
        boolean transformed = false;

        // 应用EntityRemoveTransformer字节码转换
        ClassVisitor removeTransformer = new EntityRemoveTransformer(classNode);
        removeTransformer.visitEnd();
        transformed = true;

        // 原有实体类转换逻辑
        for (MethodNode method : classNode.methods) {
            // 增强 remove 方法，绕过所有保护
            if (method.name.equals("remove") || method.name.equals("m_142687_")) {
                transformRemoveMethod(classNode, method);
                transformed = true;
            }

            // 增强 discard 方法
            if (method.name.equals("discard") || method.name.equals("m_146870_")) {
                transformDiscardMethod(classNode, method);
                transformed = true;
            }

            // 增强 hurt 方法，实现无敌防御
            if (method.name.equals("hurt") || method.name.equals("m_6469_")) {
                transformHurtMethod(classNode, method);
                transformed = true;
            }
        }

        return transformed;
    }

    private void transformRemoveMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // this
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        // RemovalReason
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 1));

        // 先调用终极防御钩子
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/UltimateDefenseBytecodeHooks",
                "onEntityRemove",
                "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
                false));

        // 再调用原有钩子
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/EntityBytecodeHooks",
                "forceRemove",
                "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
                false));

        newInstructions.add(new InsnNode(Opcodes.RETURN));

        method.instructions = newInstructions;
        method.maxStack = 2;
        method.maxLocals = 2;
    }

    private void transformDiscardMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // this
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0));

        // 调用终极防御钩子（新增）
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/UltimateDefenseBytecodeHooks",
                "onEntityDiscard",
                "(Lnet/minecraft/world/entity/Entity;)V",
                false));

        // 调用原有钩子
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/EntityBytecodeHooks",
                "forceDiscard",
                "(Lnet/minecraft/world/entity/Entity;)V",
                false));

        newInstructions.add(new InsnNode(Opcodes.RETURN));

        method.instructions = newInstructions;
        method.maxStack = 1;
        method.maxLocals = 1;
    }

    private void transformHurtMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // 调用终极防御钩子（新增）
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 1)); // DamageSource
        newInstructions.add(new VarInsnNode(Opcodes.FLOAD, 2)); // amount
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/UltimateDefenseBytecodeHooks",
                "onEntityHurt",
                "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;F)F",
                false));
        newInstructions.add(new VarInsnNode(Opcodes.FSTORE, 2)); // 更新伤害值

        // 调用原有防御钩子
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 1)); // DamageSource
        newInstructions.add(new VarInsnNode(Opcodes.FLOAD, 2)); // amount

        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/DefenseBytecodeHooks",
                "onEntityHurt",
                "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
                false));

        LabelNode continueLabel = new LabelNode();
        newInstructions.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));

        // 如果拦截伤害，返回false
        newInstructions.add(new InsnNode(Opcodes.ICONST_0));
        newInstructions.add(new InsnNode(Opcodes.FRETURN));

        newInstructions.add(continueLabel);

        // 保留原始指令
        newInstructions.add(method.instructions);

        method.instructions = newInstructions;
        method.maxStack = Math.max(method.maxStack, 3);
    }

    private boolean transformLivingEntityClass(ClassNode classNode) {
        boolean transformed = false;

        // 应用EntityHurtTransformer字节码转换
        ClassVisitor hurtTransformer = new EntityHurtTransformer(classNode);
        hurtTransformer.visitEnd();
        transformed = true;

        // 原有LivingEntity转换逻辑
        for (MethodNode method : classNode.methods) {
            // 增强 die 方法
            if (method.name.equals("die") || method.name.equals("m_6667_")) {
                transformDieMethod(classNode, method);
                transformed = true;
            }

            // 增强 kill 方法
            if (method.name.equals("kill") || method.name.equals("m_6779_")) {
                transformKillMethod(classNode, method);
                transformed = true;
            }
        }

        return transformed;
    }

    private void transformDieMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // 调用终极防御死亡钩子（新增）
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/UltimateDefenseBytecodeHooks",
                "onEntityDie",
                "(Lnet/minecraft/world/entity/LivingEntity;)Z",
                false));

        LabelNode skipUltimateDefense = new LabelNode();
        newInstructions.add(new JumpInsnNode(Opcodes.IFEQ, skipUltimateDefense));

        // 如果终极防御拦截死亡，直接返回
        newInstructions.add(new InsnNode(Opcodes.RETURN));
        newInstructions.add(skipUltimateDefense);

        // 调用原有死亡拦截钩子
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this
        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/KillBytecodeHooks",
                "beforeDie",
                "(Lnet/minecraft/world/entity/LivingEntity;)Z",
                false));

        LabelNode continueLabel = new LabelNode();
        newInstructions.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));

        // 如果拦截死亡，直接返回
        newInstructions.add(new InsnNode(Opcodes.RETURN));
        newInstructions.add(continueLabel);

        // 保留原始指令
        newInstructions.add(method.instructions);

        method.instructions = newInstructions;
        method.maxStack = Math.max(method.maxStack, 1);
    }

    // 以下方法（transformKillMethod/transformPlayerClass等）保持不变，省略...
    private void transformKillMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // 调用击杀拦截钩子
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this

        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/KillBytecodeHooks",
                "beforeKill",
                "(Lnet/minecraft/world/entity/LivingEntity;)Z",
                false));

        LabelNode continueLabel = new LabelNode();
        newInstructions.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));

        // 如果拦截击杀，直接返回
        newInstructions.add(new InsnNode(Opcodes.RETURN));

        newInstructions.add(continueLabel);

        // 保留原始指令
        newInstructions.add(method.instructions);

        method.instructions = newInstructions;
        method.maxStack = Math.max(method.maxStack, 1);
    }

    private boolean transformPlayerClass(ClassNode classNode) {
        boolean transformed = false;

        for (MethodNode method : classNode.methods) {
            // 增强物品栏保护
            if (method.name.equals("getInventory") || method.name.equals("m_150109_")) {
                transformGetInventoryMethod(classNode, method);
                transformed = true;
            }
        }

        return transformed;
    }

    private void transformGetInventoryMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // 调用物品栏钩子
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this

        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/InventoryBytecodeHooks",
                "onGetInventory",
                "(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/entity/player/Inventory;",
                false));

        newInstructions.add(new InsnNode(Opcodes.ARETURN));

        method.instructions = newInstructions;
        method.maxStack = 1;
        method.maxLocals = 1;
    }

    private boolean transformItemClass(ClassNode classNode) {
        boolean transformed = false;

        for (MethodNode method : classNode.methods) {
            // 增强物品右键点击
            if ((method.name.equals("useOn") || method.name.equals("m_6225_")) &&
                    method.desc.equals("(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;")) {
                transformUseOnMethod(classNode, method);
                transformed = true;
            }
        }

        return transformed;
    }

    private void transformUseOnMethod(ClassNode classNode, MethodNode method) {
        InsnList newInstructions = new InsnList();

        // 调用物品使用钩子
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this (Item)
        newInstructions.add(new VarInsnNode(Opcodes.ALOAD, 1)); // UseOnContext

        newInstructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/exampl/untitled2/bytecode/ItemBytecodeHooks",
                "onItemUse",
                "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
                false));

        newInstructions.add(new InsnNode(Opcodes.ARETURN));

        method.instructions = newInstructions;
        method.maxStack = 2;
        method.maxLocals = 2;
    }

    @Override
    public void initializeLaunch(ITransformerLoader transformerLoader, NamedPath[] specialPaths) {
        // 初始化终极防御钩子（确保类被加载）
        UltimateDefenseBytecodeHooks.initialize();
    }

    @Override
    public void offerResource(Path resource, String name) {}

    @Override
    public void addResources(List<SecureJar> resources) {}

    @Override
    public void customAuditConsumer(String className, Consumer<String[]> auditDataAcceptor) {}

    @Override
    public <T> T getExtension() {
        return null;
    }
}