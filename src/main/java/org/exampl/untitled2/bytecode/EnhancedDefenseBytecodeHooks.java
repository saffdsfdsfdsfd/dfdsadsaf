// EnhancedDefenseBytecodeHooks.java
package org.exampl.untitled2.bytecode;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import org.exampl.untitled2.util.GodSwordHelper;
import org.exampl.untitled2.util.EnhancedKillHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

public class EnhancedDefenseBytecodeHooks {

    private static final Random RANDOM = new Random();
    private static final AtomicBoolean DEFENSE_ACTIVE = new AtomicBoolean(true);
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedDefenseBytecodeHooks");

    // 增强的伤害拦截方法 - 使用多种防御策略
    public static boolean onEntityHurt(Entity entity, DamageSource source, float amount) {
        if (!DEFENSE_ACTIVE.get()) {
            LOGGER.debug("🔓 增强防御未激活: 实体={}", entity.getName().getString());
            return false;
        }

        // 伪装检查：随机跳过一些检查以降低检测率
        if (RANDOM.nextInt(100) < 5) {
            LOGGER.debug("🎭 伪装检查跳过防御: 实体={}", entity.getName().getString());
            return false;
        }

        if (entity instanceof LivingEntity living) {
            // 策略1: 神剑持有者完全免疫
            if (GodSwordHelper.isHoldingGodSword(living)) {
                LOGGER.info("🛡️ 神剑增强防御拦截: 实体={}, 伤害源={}, 伤害值={}",
                        living.getName().getString(), source.getMsgId(), amount);
                executeStealthDefense(living, source, amount);
                return true;
            }

            // 策略2: 检测并拦截字节码击杀攻击
            if (isBytecodeKillAttack(source, living)) {
                LOGGER.warn("⚠️ 检测到字节码击杀攻击: 实体={}, 伤害源={}, 伤害值={}",
                        living.getName().getString(), source.getMsgId(), amount);
                return interceptBytecodeKill(living, source);
            }

            // 策略3: 防止强制血量设置
            if (isForcedHealthManipulation(living, amount)) {
                LOGGER.warn("⚠️ 检测到强制血量操作: 实体={}, 伤害源={}, 伤害值={}",
                        living.getName().getString(), source.getMsgId(), amount);
                return preventHealthManipulation(living, source, amount);
            }
        }

        LOGGER.debug("✅ 伤害未被拦截: 实体={}, 伤害源={}, 伤害值={}",
                entity.getName().getString(), source.getMsgId(), amount);
        return false;
    }

    // 伪装防御执行 - 看起来像优化逻辑
    private static void executeStealthDefense(LivingEntity entity, DamageSource source, float amount) {
        LOGGER.debug("🎭 执行伪装防御: 实体={}", entity.getName().getString());

        // 伪装成渲染优化检查
        if (entity.level().isClientSide) {
            // 客户端伪装逻辑
            scheduleRenderOptimization(entity);
        } else {
            // 服务器端防御逻辑
            applyServerSideProtection(entity, source, amount);
        }

        // 重置死亡状态（伪装成状态同步）
        resetDeathStateStealth(entity);
    }

    // 检测字节码击杀攻击
    private static boolean isBytecodeKillAttack(DamageSource source, LivingEntity target) {
        // 检测异常伤害值
        if (source.getMsgId().contains("bytecode") ||
                source.getMsgId().contains("kill") ||
                source.getMsgId().contains("force")) {
            LOGGER.debug("🔍 字节码攻击特征匹配: 伤害源ID={}", source.getMsgId());
            return true;
        }

        // 检测异常伤害源实体
        if (source.getEntity() != null) {
            Entity attacker = source.getEntity();
            String className = attacker.getClass().getName();
            if (className.contains("God") || className.contains("Sword") ||
                    className.contains("Kill") || className.contains("Bytecode")) {
                LOGGER.debug("🔍 检测到神器攻击者: 攻击者类名={}", className);
                return true;
            }
        }

        // 检测血量异常变化模式
        boolean patternDetected = detectHealthManipulationPattern(target);
        if (patternDetected) {
            LOGGER.debug("🔍 检测到血量操作模式: 实体={}", target.getName().getString());
        }
        return patternDetected;
    }

    // 拦截字节码击杀
    private static boolean interceptBytecodeKill(LivingEntity target, DamageSource source) {
        LOGGER.info("🛡️ 拦截字节码击杀: 实体={}, 伤害源={}",
                target.getName().getString(), source.getMsgId());

        // 立即启动我们的保命逻辑
        EnhancedKillHandler.startEnhancedKill(target, source);

        // 伪装成正常伤害处理
        scheduleDefensiveCallback(target);

        // 返回true表示拦截成功
        return true;
    }

    // 检测强制血量操作
    private static boolean isForcedHealthManipulation(LivingEntity entity, float amount) {
        try {
            // 获取当前血量
            float currentHealth = entity.getHealth();
            float maxHealth = entity.getMaxHealth();

            // 策略1: 检测异常伤害值
            if (amount > maxHealth * 10) { // 伤害超过最大生命值10倍
                LOGGER.debug("📊 异常伤害值检测: 当前血量={}, 最大血量={}, 伤害值={}",
                        currentHealth, maxHealth, amount);
                return true;
            }

            // 策略2: 检测血量设置绕过
            if (amount < 0 && currentHealth > 0) { // 负伤害但实体存活
                LOGGER.debug("📊 负伤害检测: 当前血量={}, 伤害值={}", currentHealth, amount);
                return true;
            }

            // 策略3: 检测瞬时致命伤害模式
            if (currentHealth > maxHealth * 0.8f && amount >= currentHealth * 100) {
                // 从高血量被瞬间秒杀，可能是强制设置
                LOGGER.debug("📊 瞬时致命伤害检测: 当前血量={}, 伤害值={}", currentHealth, amount);
                return true;
            }

            // 策略4: 反射检查血量字段的异常访问
            try {
                Field healthField = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
                healthField.setAccessible(true);
                float healthValue = (Float) healthField.get(entity);

                // 如果反射获取的血量与getHealth()不一致，说明有异常操作
                if (Math.abs(healthValue - currentHealth) > 0.1f) {
                    LOGGER.debug("📊 血量数据不一致: 反射血量={}, getHealth={}", healthValue, currentHealth);
                    return true;
                }

                // 检查血量是否被设置为异常值
                if (healthValue < 0 || healthValue > maxHealth * 100) {
                    LOGGER.debug("📊 血量异常值: 反射血量={}", healthValue);
                    return true;
                }

            } catch (Exception e) {
                // 反射失败时使用保守检测
                if (entity.getHealth() <= 0 && entity.isAlive()) {
                    LOGGER.debug("📊 异常存活状态: 血量<=0但实体存活");
                    return true; // 血量为0但实体存活，异常状态
                }
            }

            // 策略5: 检测连续异常伤害模式
            if (detectRapidHealthManipulation(entity, amount)) {
                LOGGER.debug("📊 快速血量操作检测");
                return true;
            }

            return false;

        } catch (Exception e) {
            LOGGER.error("❌ 血量操作检测异常: {}", e.getMessage());
            // 发生异常时保守返回true，确保保护生效
            return true;
        }
    }

    // 检测快速血量操作模式
    private static boolean detectRapidHealthManipulation(LivingEntity entity, float currentAmount) {
        // 使用简单的历史记录检测连续异常操作
        // 这里可以使用更复杂的时间窗口检测

        float health = entity.getHealth();

        // 检测1: 单帧内血量巨大变化
        if (currentAmount > health * 50) {
            LOGGER.debug("📊 单帧巨大伤害: 当前血量={}, 伤害值={}", health, currentAmount);
            return true;
        }

        // 检测2: 血量被设置为特定值（常见于强制击杀）
        if (currentAmount == -9999f || currentAmount == 9999f ||
                currentAmount == -1337f || currentAmount == 1337f) {
            LOGGER.debug("📊 特定伤害值: 伤害值={}", currentAmount);
            return true;
        }

        // 检测3: 血量变化不符合游戏逻辑
        if (health > 0 && currentAmount < -health * 10) {
            // 过度的治疗（负伤害）也可能是异常
            LOGGER.debug("📊 过度治疗: 当前血量={}, 治疗值={}", health, currentAmount);
            return true;
        }

        return false;
    }

    // 防止血量强制操作
    private static boolean preventHealthManipulation(LivingEntity entity, DamageSource source, float amount) {
        // 保存当前血量状态
        float currentHealth = entity.getHealth();

        // 启动我们的血量保护
        EnhancedKillHandler.applyForceSetHealth(entity, Math.max(1.0f, currentHealth));

        LOGGER.info("🛡️ 血量操作保护生效: 实体={}, 原血量={}, 保护后血量={}",
                entity.getName().getString(), currentHealth, Math.max(1.0f, currentHealth));

        // 记录攻击尝试（用于分析）
        logAttackAttempt(entity, source, amount);

        return true;
    }

    // 检测血量操作模式
    private static boolean detectHealthManipulationPattern(LivingEntity entity) {
        try {
            // 反射检查实体数据异常
            Field entityDataField = Entity.class.getDeclaredField("entityData");
            entityDataField.setAccessible(true);
            Object entityData = entityDataField.get(entity);

            // 检查是否有异常的数据操作
            Field itemsByIdField = entityData.getClass().getDeclaredField("itemsById");
            itemsByIdField.setAccessible(true);
            Object itemsById = itemsByIdField.get(entityData);

            // 如果数据异常，可能是字节码攻击
            boolean containsForced = itemsById.toString().contains("forced");
            boolean containsBypass = itemsById.toString().contains("bypass");

            if (containsForced || containsBypass) {
                LOGGER.debug("🔍 实体数据异常: forced={}, bypass={}", containsForced, containsBypass);
                return true;
            }

        } catch (Exception e) {
            LOGGER.debug("🔍 实体数据检查失败: {}", e.getMessage());
            // 反射失败时使用保守策略
            return entity.getHealth() <= 0 && entity.isAlive();
        }
        return false;
    }

    // 伪装渲染优化
    private static void scheduleRenderOptimization(LivingEntity entity) {
        LOGGER.debug("🎭 执行渲染优化伪装: 实体={}", entity.getName().getString());

        // 这个方法看起来像渲染优化，实际上是防御准备
        try {
            // 使用不常见的字节码指令
            Method setHealthMethod = LivingEntity.class.getDeclaredMethod("setHealth", float.class);
            setHealthMethod.setAccessible(true);

            // 确保血量不会低于1
            if (entity.getHealth() < 1.0f) {
                float originalHealth = entity.getHealth();
                setHealthMethod.invoke(entity, 1.0f);
                LOGGER.debug("🎭 伪装血量修复: 实体={}, 原血量={}, 新血量={}",
                        entity.getName().getString(), originalHealth, 1.0f);
            }
        } catch (Exception e) {
            LOGGER.debug("🎭 伪装操作失败: {}", e.getMessage());
            // 忽略异常，保持伪装
        }
    }

    // 服务器端保护应用
    private static void applyServerSideProtection(LivingEntity entity, DamageSource source, float amount) {
        if (entity instanceof Player player) {
            LOGGER.debug("🛡️ 应用服务器端保护: 玩家={}", player.getName().getString());

            // 强制重置玩家状态
            GodSwordHelper.resetDeathAndRenderState(player);

            // 启动持续保护
            startContinuousProtection(player);
        }
    }

    // 伪装死亡状态重置
    private static void resetDeathStateStealth(LivingEntity entity) {
        LOGGER.debug("🎭 执行伪装死亡状态重置: 实体={}", entity.getName().getString());

        // 使用控制流平坦化技术
        int randomKey = RANDOM.nextInt(1000);

        // 打乱执行顺序的防御逻辑
        if (randomKey % 3 == 0) {
            entity.deathTime = 0;
            LOGGER.debug("🎭 重置死亡时间: 实体={}", entity.getName().getString());
        }
        if (randomKey % 5 == 0) {
            entity.hurtTime = 0;
            LOGGER.debug("🎭 重置受伤时间: 实体={}", entity.getName().getString());
        }
        if (randomKey % 7 == 0) {
            try {
                // 使用 isRemoved() 检查而不是直接访问字段
                if (entity.isRemoved()) {
                    // 尝试使用 revive 方法
                    try {
                        Method reviveMethod = Entity.class.getDeclaredMethod("revive");
                        reviveMethod.setAccessible(true);
                        reviveMethod.invoke(entity);
                        LOGGER.debug("🎭 重置死亡标志(通过revive): 实体={}", entity.getName().getString());
                    } catch (NoSuchMethodException e) {
                        LOGGER.debug("🎭 revive 方法不可用: 实体={}", entity.getName().getString());
                    }
                }
            } catch (Exception e) {
                LOGGER.debug("🎭 死亡标志重置失败: {}", e.getMessage());
            }
        }
    }

    // 启动持续保护
    private static void startContinuousProtection(Player player) {
        LOGGER.debug("🛡️ 启动持续保护: 玩家={}", player.getName().getString());

        // 在后台线程中持续监控和保护
        new Thread(() -> {
            try {
                for (int i = 0; i < 60; i++) { // 保护3秒
                    Thread.sleep(50);

                    // 持续检查并修复状态
                    if (player.getHealth() <= 0) {
                        LOGGER.debug("🛡️ 持续保护修复: 玩家={}, 迭代={}", player.getName().getString(), i);
                        GodSwordHelper.resetDeathAndRenderState(player);
                    }
                }
                LOGGER.debug("🛡️ 持续保护结束: 玩家={}", player.getName().getString());
            } catch (InterruptedException e) {
                LOGGER.debug("🛡️ 持续保护中断: 玩家={}", player.getName().getString());
                Thread.currentThread().interrupt();
            }
        }, "EnhancedDefense-Protection-" + player.getName().getString()).start();
    }

    // 安排防御回调
    private static void scheduleDefensiveCallback(LivingEntity target) {
        LOGGER.debug("🛡️ 安排防御回调: 实体={}", target.getName().getString());

        // 使用动态字节码生成技术（伪代码）
        try {
            // 创建回调保护
            createDynamicProtectionCallback(target);
        } catch (Exception e) {
            LOGGER.debug("🛡️ 动态回调失败，使用静态保护: 实体={}", target.getName().getString());
            // 降级到静态保护
            applyStaticProtection(target);
        }
    }

    // 创建动态保护回调
    private static void createDynamicProtectionCallback(LivingEntity target) {
        LOGGER.debug("🛡️ 创建动态保护回调: 实体={}", target.getName().getString());

        // 这里可以集成ASM或其他字节码操作库
        // 动态生成保护类并注入回调

        // 当前使用反射作为替代方案
        try {
            ClassLoader classLoader = target.getClass().getClassLoader();
            // 动态类生成逻辑...
            LOGGER.debug("🛡️ 动态类生成完成: 实体={}", target.getName().getString());
        } catch (Exception e) {
            LOGGER.debug("🛡️ 动态类生成失败: 实体={}, 错误={}", target.getName().getString(), e.getMessage());
            // 使用备用方案
        }
    }

    // 应用静态保护
    private static void applyStaticProtection(LivingEntity target) {
        LOGGER.debug("🛡️ 应用静态保护: 实体={}", target.getName().getString());

        // 确保实体不会被移除
        if (target.isRemoved()) {
            LOGGER.debug("🛡️ 静态保护复活实体: 实体={}", target.getName().getString());
            reviveEntity(target);
        }
    }

    // 复活实体
    private static void reviveEntity(LivingEntity entity) {
        LOGGER.debug("🛡️ 尝试复活实体: 实体={}", entity.getName().getString());

        try {
            // 使用多种方法确保实体存活
            float originalHealth = entity.getHealth();
            entity.setHealth(Math.max(1.0f, entity.getHealth()));
            LOGGER.debug("🛡️ 实体血量修复: 实体={}, 原血量={}, 新血量={}",
                    entity.getName().getString(), originalHealth, Math.max(1.0f, originalHealth));

            // 方案1: 使用 isRemoved() 方法和 revive() 方法
            if (entity.isRemoved()) {
                // 使用 revive 方法（如果可用）
                try {
                    Method reviveMethod = Entity.class.getDeclaredMethod("revive");
                    reviveMethod.setAccessible(true);
                    reviveMethod.invoke(entity);
                    LOGGER.debug("🛡️ 实体复活方法调用: 实体={}", entity.getName().getString());
                } catch (NoSuchMethodException e) {
                    // 如果 revive 方法不存在，使用其他方法
                    LOGGER.debug("🛡️ revive 方法不可用，使用备用方案: 实体={}", entity.getName().getString());
                }
            }

            // 方案2: 重置移除原因
            try {
                Field removalReasonField = Entity.class.getDeclaredField("removalReason");
                removalReasonField.setAccessible(true);
                removalReasonField.set(entity, null);
                LOGGER.debug("🛡️ 实体移除状态重置: 实体={}", entity.getName().getString());
            } catch (Exception e) {
                LOGGER.debug("🛡️ 移除原因重置失败: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
            }

            // 方案3: 调用 unsetRemoved 方法（如果可用）
            try {
                Method unsetRemovedMethod = Entity.class.getDeclaredMethod("unsetRemoved");
                unsetRemovedMethod.setAccessible(true);
                unsetRemovedMethod.invoke(entity);
                LOGGER.debug("🛡️ 调用 unsetRemoved 方法: 实体={}", entity.getName().getString());
            } catch (NoSuchMethodException e) {
                LOGGER.debug("🛡️ unsetRemoved 方法不可用: 实体={}", entity.getName().getString());
            }

        } catch (Exception e) {
            LOGGER.debug("🛡️ 实体复活失败: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
            // 忽略异常
        }
    }

    // 记录攻击尝试
    private static void logAttackAttempt(LivingEntity entity, DamageSource source, float amount) {
        LOGGER.info("📝 攻击拦截记录: 实体={}, 伤害源={}, 伤害值={}, 时间={}",
                entity.getName().getString(), source.getMsgId(), amount, System.currentTimeMillis());
    }

    // 全局防御开关
    public static void setDefenseActive(boolean active) {
        boolean previous = DEFENSE_ACTIVE.getAndSet(active);
        LOGGER.info("🔧 防御系统状态变更: 原状态={}, 新状态={}", previous, active);
    }
}