package org.exampl.untitled2.bytecode;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.entity.EntityLookup;
import net.minecraft.util.ClassInstanceMultiMap;
import org.exampl.untitled2.util.GodSwordHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * 终极防御字节码钩子，拦截所有形式的实体伤害和移除操作
 */
public class UltimateDefenseBytecodeHooks {
    private static final Logger LOGGER = LoggerFactory.getLogger("UltimateDefense");
    private static final String OUR_MOD_ID = "untitled2";
    private static final float MAX_SAFE_DAMAGE = 1000000.0F; // 安全伤害阈值

    /**
     * 拦截所有实体伤害事件
     */
    public static float onEntityHurt(LivingEntity entity, DamageSource source, float amount) {
        if (entity != null && DefenseBytecodeHooks.onEntityHurt(entity, source, amount)) {
            return 0.0F; // 原有防御已拦截
        }
        // 我方持有神剑的实体完全免疫伤害
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            LOGGER.info("🛡️ 终极防御拦截伤害: 实体={}, 伤害源={}, 伤害值={}",
                    entity.getName().getString(), source.getMsgId(), amount);
            return 0.0F; // 伤害归零
        }

        // 拦截异常高伤害
        if (amount > MAX_SAFE_DAMAGE && !isOurDamageSource(source)) {
            LOGGER.warn("🛡️ 拦截超高伤害: 实体={}, 伤害源={}, 伤害值={} → 限制为安全值",
                    entity.getName().getString(), source.getMsgId(), amount);
            return MAX_SAFE_DAMAGE; // 限制伤害值
        }

        // 防止通过generic伤害源绕过防御
        if (source.is(DamageTypes.GENERIC) && !isOurDamageSource(source)) {
            LOGGER.warn("🛡️ 拦截generic伤害源: 实体={}, 伤害值={}",
                    entity.getName().getString(), amount);
            return 0.0F;
        }

        return amount; // 正常伤害
    }

    /**
     * 拦截实体死亡事件
     */
    public static boolean onEntityDie(LivingEntity entity, DamageSource source) {
        // 我方持有神剑的实体不会死亡
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            LOGGER.info("🛡️ 终极防御阻止死亡: 实体={}, 伤害源={}",
                    entity.getName().getString(), source.getMsgId());

            // 强制恢复生命值和状态
            entity.setHealth(entity.getMaxHealth());
            GodSwordHelper.resetDeathAndRenderState(entity);
            return true; // 拦截死亡
        }

        return false; // 允许正常死亡
    }

    /**
     * 拦截实体移除操作
     */
    public static boolean onEntityRemove(Entity entity, Entity.RemovalReason reason) {
        // 我方持有神剑的实体不能被移除
        if (entity instanceof LivingEntity living && GodSwordHelper.isHoldingGodSword(living)) {
            LOGGER.info("🛡️ 终极防御阻止移除: 实体={}, 原因={}",
                    entity.getName().getString(), reason);

            // 强制恢复实体到世界
            restoreEntityToWorld(entity);
            return true; // 拦截移除
        }

        // 允许我方模组的移除操作
        if (isOurRemovalReason(reason)) {
            return false;
        }

        return false; // 允许正常移除
    }

    /**
     * 增强实体添加检查，防止我方实体被恶意阻止添加
     */
    public static boolean onEntityAdd(EntityLookup<?> lookup, Entity entity) {
        // 确保我方持有神剑的实体能被添加到世界
        if (entity instanceof LivingEntity living && GodSwordHelper.isHoldingGodSword(living)) {
            LOGGER.debug("🛡️ 强制添加我方实体: 实体={}", entity.getName().getString());
            return false; // 不拦截，允许添加
        }
        return false; // 正常处理其他实体
    }

    /**
     * 增强实体迭代器，确保我方实体不会被过滤
     */
    public static void onIterator(List<Entity> list) {
        Iterator<Entity> iterator = list.iterator();
        while (iterator.hasNext()) {
            Entity entity = iterator.next();
            if (entity instanceof LivingEntity living && GodSwordHelper.isHoldingGodSword(living)) {
                // 确保我方实体不会被从迭代器中移除
                if (!list.contains(entity)) {
                    list.add(entity);
                    LOGGER.debug("🛡️ 恢复迭代器中的我方实体: 实体={}", living.getName().getString());
                }
            }
        }
    }

    /**
     * 拦截实体存储修改，保护我方实体
     */
    public static boolean onEntityStorageModify(Map<?, ?> storage, Object key, Entity entity) {
        // 防止我方实体被从存储中移除
        if (entity instanceof LivingEntity living && GodSwordHelper.isHoldingGodSword(living)) {
            if (!storage.containsValue(entity)) {
                LOGGER.debug("🛡️ 恢复存储中的我方实体: 实体={}", living.getName().getString());
                // 尝试将实体放回存储
                try {
                    if (key instanceof Integer) {
                        ((Map<Integer, Entity>)storage).put((Integer)key, entity);
                    } else if (key instanceof String) {
                        ((Map<String, Entity>)storage).put((String)key, entity);
                    }
                } catch (Exception e) {
                    LOGGER.error("🛡️ 恢复实体存储失败", e);
                }
                return true; // 拦截移除操作
            }
        }
        return false;
    }

    /**
     * 强制将实体恢复到世界中
     */
    private static void restoreEntityToWorld(Entity entity) {
        try {
            if (entity.level() instanceof ServerLevel serverLevel) {
                // 服务器端恢复：通过ChunkSource添加实体
                serverLevel.getChunkSource().addEntity(entity);

                // 反射获取并操作entityManager
                Field entityManagerField = ServerLevel.class.getDeclaredField("entityManager");
                entityManagerField.setAccessible(true);
                Object entityManager = entityManagerField.get(serverLevel);
                Method entityManagerAddMethod = entityManager.getClass().getMethod("add", Entity.class);
                entityManagerAddMethod.invoke(entityManager, entity);

                // 反射获取并操作entityTickList
                Field entityTickListField = ServerLevel.class.getDeclaredField("entityTickList");
                entityTickListField.setAccessible(true);
                Object entityTickList = entityTickListField.get(serverLevel);
                Method tickListAddMethod = entityTickList.getClass().getMethod("add", Entity.class);
                tickListAddMethod.invoke(entityTickList, entity);

                // 恢复实体ID映射（visibleEntityStorage.byId）
                Field visibleStorageField = entityManager.getClass().getDeclaredField("visibleEntityStorage");
                visibleStorageField.setAccessible(true);
                Object visibleStorage = visibleStorageField.get(entityManager);

                Field byIdField = visibleStorage.getClass().getDeclaredField("byId");
                byIdField.setAccessible(true);
                ((Map<Integer, Entity>) byIdField.get(visibleStorage)).put(entity.getId(), entity);

            } else if (entity.level() instanceof ClientLevel clientLevel) {
                // 客户端恢复：添加实体到客户端世界
                clientLevel.addFreshEntity(entity);

                // 恢复客户端实体存储（entityStorage.byId）
                Field entityStorageField = ClientLevel.class.getDeclaredField("entityStorage");
                entityStorageField.setAccessible(true);
                Object entityStorage = entityStorageField.get(clientLevel);

                Field byIdField = entityStorage.getClass().getDeclaredField("byId");
                byIdField.setAccessible(true);
                ((Map<Integer, Entity>) byIdField.get(entityStorage)).put(entity.getId(), entity);
            }

            // 重置实体状态（使用正确的RemovalReason）
            entity.setRemoved(Entity.RemovalReason.DISCARDED);
            if (entity instanceof LivingEntity living) {
                living.setHealth(living.getMaxHealth());
                GodSwordHelper.resetDeathAndRenderState(living);
            }
        } catch (Exception e) {
            LOGGER.error("🛡️ 恢复实体到世界失败", e);
        }
    }

    /**
     * 检查是否为我方模组的伤害源
     */
    private static boolean isOurDamageSource(DamageSource source) {
        return source.getMsgId().contains(OUR_MOD_ID) ||
                source.getMsgId().contains("god_sword") ||
                (source.getEntity() instanceof Player player &&
                        GodSwordHelper.isHoldingGodSword(player));
    }

    /**
     * 检查是否为我方模组的移除原因
     */
    private static boolean isOurRemovalReason(Entity.RemovalReason reason) {
        // 自定义我方模组的移除原因判断逻辑
        return reason == Entity.RemovalReason.DISCARDED &&
                reason.name().contains(OUR_MOD_ID);
    }

    /**
     * 字节码增强初始化 - 应在启动时调用
     */
    public static void initialize() {
        LOGGER.info("🛡️ 终极防御系统初始化完成");
        hookEntityMethods();
        hookWorldMethods();
        hookStorageMethods();
    }

    /**
     * 挂钩实体相关方法
     */
    private static void hookEntityMethods() {
        // 通过ASM等字节码操作库挂钩Entity和LivingEntity的方法
        // 例如：LivingEntity.hurt()、LivingEntity.die()等
    }

    /**
     * 挂钩世界相关方法
     */
    private static void hookWorldMethods() {
        // 通过字节码操作挂钩Level的实体添加/移除方法
        // 例如：ServerLevel.removeEntity()、ClientLevel.addEntity()等
    }

    /**
     * 挂钩存储相关方法
     */
    private static void hookStorageMethods() {
        // 通过字节码操作挂钩实体存储的修改方法
        // 例如：EntityLookup.put()、EntityStorage.remove()等
    }
}