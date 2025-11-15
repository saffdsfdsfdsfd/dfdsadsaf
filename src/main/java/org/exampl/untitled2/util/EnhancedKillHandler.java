package org.exampl.untitled2.util;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntityLookup;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Iterator;

public class EnhancedKillHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnhancedKillHandler");

    private static class TrackedEntity {
        LivingEntity target;
        DamageSource damageSource;
        long startTime; // 游戏刻(tick)
        long lastAttemptTime;

        TrackedEntity(LivingEntity target, DamageSource damageSource, long startTime) {
            this.target = target;
            this.damageSource = damageSource;
            this.startTime = startTime;
            this.lastAttemptTime = startTime;
        }
    }

    private static final Map<LivingEntity, TrackedEntity> trackedEntities = new HashMap<>();

    /**
     * 启动增强击杀流程（初始强制击杀）
     */
    public static void startEnhancedKill(LivingEntity target, DamageSource source) {
        if (target.level().isClientSide || !(target.level() instanceof ServerLevel)) {
            LOGGER.debug("❌ 增强击杀失败: 目标={}, 原因=客户端或非服务器世界", target.getName().getString());
            return;
        }

        LOGGER.info("⚔️ 启动增强击杀: 目标={}, 伤害源={}",
                target.getName().getString(), source.getMsgId());

        float originalHealth = getEntityHealth(target);
        forceSetHealth(target, 0.0F); // 强制设为0血
        forceRemoveEntity(target, source); // 强制移除

        LOGGER.info("⚔️ 增强击杀执行: 目标={}, 原血量={}, 新血量={}",
                target.getName().getString(), originalHealth, getEntityHealth(target));

        // 追踪防止复活
        trackedEntities.put(target, new TrackedEntity(
                target,
                source,
                ((ServerLevel) target.level()).getGameTime()
        ));

        LOGGER.debug("⚔️ 目标已加入追踪: 目标={}, 追踪数量={}",
                target.getName().getString(), trackedEntities.size());
    }

    /**
     * 每tick执行的追踪逻辑
     */
    public static void tick() {
        if (trackedEntities.isEmpty()) {
            return;
        }

        LOGGER.debug("⏰ 增强击杀系统tick: 追踪数量={}", trackedEntities.size());

        // 获取服务端世界（避免空指针）
        ServerLevel serverLevel = null;
        for (LivingEntity entity : trackedEntities.keySet()) {
            if (entity.level() instanceof ServerLevel) {
                serverLevel = (ServerLevel) entity.level();
                break;
            }
        }
        if (serverLevel == null) {
            LOGGER.debug("❌ 无法获取服务器世界");
            return;
        }

        long currentTick = serverLevel.getGameTime();
        Iterator<Map.Entry<LivingEntity, TrackedEntity>> iterator = trackedEntities.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<LivingEntity, TrackedEntity> entry = iterator.next();
            LivingEntity target = entry.getKey();
            TrackedEntity data = entry.getValue();

            // 实体已彻底移除，停止追踪
            if (target.isRemoved() || serverLevel.getEntity(target.getId()) == null) {
                LOGGER.debug("✅ 停止追踪已移除实体: 实体={}", target.getName().getString());
                iterator.remove();
                continue;
            }

            long elapsedTicks = currentTick - data.startTime;

            // 10秒后执行终极击杀
            if (elapsedTicks >= 200) {
                LOGGER.warn("💥 执行终极击杀: 实体={}, 追踪时间={}ticks",
                        target.getName().getString(), elapsedTicks);
                executeUltimateKill(target, data.damageSource, serverLevel);
                iterator.remove();
                continue;
            }

            // 血量反弹时高频压制
            float currentHealth = getEntityHealth(target);
            if (currentHealth > 0 && currentTick - data.lastAttemptTime >= 1) {
                LOGGER.debug("🔄 血量反弹压制: 实体={}, 当前血量={}", target.getName().getString(), currentHealth);
                forceSetHealth(target, 0.0F);
                forceRemoveEntity(target, data.damageSource);
                data.lastAttemptTime = currentTick;
            }
        }
    }

    /**
     * 核心修正：反射操作父类 Entity 的 entityData，强制设置生命值
     * @param entity 目标生物实体
     * @param health 要设置的生命值（建议钳位到0，避免负数）
     */
    @SuppressWarnings("unchecked")
    private static void forceSetHealth(LivingEntity entity, float health) {
        try {
            float originalHealth = getEntityHealth(entity);

            // 步骤1：从父类 Entity 反射获取 entityData（关键修正！）
            // 非混淆名：Entity.class 的 "entityData"；混淆名（1.20.1为例）："f_19804_"
            Field entityDataField = Entity.class.getDeclaredField("entityData");
            entityDataField.setAccessible(true); // 突破 protected 访问限制
            SynchedEntityData entityData = (SynchedEntityData) entityDataField.get(entity);

            // 步骤2：从 LivingEntity 反射获取生命值的同步key（DATA_HEALTH_ID 是 LivingEntity 的静态字段）
            Field dataHealthIdField = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
            dataHealthIdField.setAccessible(true);
            Object dataHealthIdObj = dataHealthIdField.get(null); // 静态字段，传null

            // 类型安全检查：避免强制转换异常
            if (dataHealthIdObj instanceof EntityDataAccessor<?>) {
                EntityDataAccessor<Float> dataHealthId = (EntityDataAccessor<Float>) dataHealthIdObj;
                // 步骤3：直接设置同步数据（绕过 setHealth() 的所有拦截）
                float newHealth = Math.max(0.0F, health); // 钳位到0，防止负血量
                entityData.set(dataHealthId, newHealth);

                LOGGER.debug("🩸 强制设血成功: 实体={}, 原血量={}, 新血量={}, 方法=反射设血",
                        entity.getName().getString(), originalHealth, newHealth);
            } else {
                LOGGER.warn("❌ 强制设血失败: 实体={}, 原因=DATA_HEALTH_ID类型不匹配", entity.getName().getString());
            }

        } catch (NoSuchFieldException e) {
            // 版本兼容：尝试混淆名（需根据你的MC版本调整！）
            try {
                LOGGER.debug("🩸 尝试混淆名设血: 实体={}", entity.getName().getString());

                // 1. 尝试 Entity 类中 entityData 的混淆名（1.20.1为 f_19804_）
                Field entityDataFieldAlt = Entity.class.getDeclaredField("entityData");
                entityDataFieldAlt.setAccessible(true);
                SynchedEntityData entityData = (SynchedEntityData) entityDataFieldAlt.get(entity);

                // 2. 尝试 LivingEntity 类中 DATA_HEALTH_ID 的混淆名（1.20.1为 f_20995_）
                Field dataHealthIdFieldAlt = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
                dataHealthIdFieldAlt.setAccessible(true);
                Object dataHealthIdObj = dataHealthIdFieldAlt.get(null);

                if (dataHealthIdObj instanceof EntityDataAccessor<?>) {
                    EntityDataAccessor<Float> dataHealthId = (EntityDataAccessor<Float>) dataHealthIdObj;
                    float newHealth = Math.max(0.0F, health);
                    entityData.set(dataHealthId, newHealth);

                    LOGGER.debug("🩸 混淆名设血成功: 实体={}, 新血量={}", entity.getName().getString(), newHealth);
                } else {
                    LOGGER.warn("❌ 混淆名设血失败: 实体={}, 原因=类型不匹配", entity.getName().getString());
                }

            } catch (Exception ex) {
                LOGGER.error("❌ 强制设血完全失败: 实体={}, 错误={}", entity.getName().getString(), ex.getMessage());
                ex.printStackTrace();
            }
        } catch (IllegalAccessException e) {
            LOGGER.error("❌ 反射权限不足: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            LOGGER.error("❌ 强制设血异常: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 核心修正：反射获取生命值（绕过 getHealth()）
     */
    @SuppressWarnings("unchecked")
    private static float getEntityHealth(LivingEntity entity) {
        try {
            // 步骤1：从 Entity 类获取 entityData（关键修正！）
            Field entityDataField = Entity.class.getDeclaredField("entityData");
            entityDataField.setAccessible(true);
            SynchedEntityData entityData = (SynchedEntityData) entityDataField.get(entity);

            // 步骤2：从 LivingEntity 获取 DATA_HEALTH_ID
            Field dataHealthIdField = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
            dataHealthIdField.setAccessible(true);
            Object dataHealthIdObj = dataHealthIdField.get(null);

            if (dataHealthIdObj instanceof EntityDataAccessor<?>) {
                EntityDataAccessor<Float> dataHealthId = (EntityDataAccessor<Float>) dataHealthIdObj;
                float health = entityData.get(dataHealthId); // 直接读取同步数据
                LOGGER.debug("🩸 反射获取血量: 实体={}, 血量={}", entity.getName().getString(), health);
                return health;
            }

        } catch (NoSuchFieldException e) {
            // 尝试混淆名
            try {
                Field entityDataFieldAlt = Entity.class.getDeclaredField("entityData");
                entityDataFieldAlt.setAccessible(true);
                SynchedEntityData entityData = (SynchedEntityData) entityDataFieldAlt.get(entity);

                Field dataHealthIdFieldAlt = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
                dataHealthIdFieldAlt.setAccessible(true);
                Object dataHealthIdObj = dataHealthIdFieldAlt.get(null);

                if (dataHealthIdObj instanceof EntityDataAccessor<?>) {
                    EntityDataAccessor<Float> dataHealthId = (EntityDataAccessor<Float>) dataHealthIdObj;
                    float health = entityData.get(dataHealthId);
                    LOGGER.debug("🩸 混淆名获取血量: 实体={}, 血量={}", entity.getName().getString(), health);
                    return health;
                }

            } catch (Exception ex) {
                LOGGER.debug("🩸 反射获取血量失败，使用默认方法: 实体={}", entity.getName().getString());
                return entity.getHealth(); // 兜底：用默认方法
            }
        } catch (Exception e) {
            LOGGER.debug("🩸 获取血量异常，使用默认方法: 实体={}", entity.getName().getString());
            return entity.getHealth(); // 兜底
        }
        LOGGER.debug("🩸 最终使用默认方法获取血量: 实体={}", entity.getName().getString());
        return entity.getHealth(); // 最终兜底
    }

    /**
     * 优化：强制移除实体（避免重复调用 discard/remove）
     */
    private static void forceRemoveEntity(LivingEntity entity, DamageSource source) {
        if (entity.isRemoved()) {
            LOGGER.debug("✅ 实体已移除: 实体={}", entity.getName().getString());
            return;
        }

        LOGGER.info("🗑️ 强制移除实体: 实体={}, 伤害源={}", entity.getName().getString(), source.getMsgId());

        entity.discard();
        LOGGER.debug("🗑️ 实体discard调用完成: 实体={}, 移除状态={}", entity.getName().getString(), entity.isRemoved());

        if (entity.level() instanceof ServerLevel serverLevel) {
            try {
                // 步骤1：获取 ServerLevel 的 entityManager 字段（类型为 PersistentEntitySectionManager）
                Field entityManagerField = ServerLevel.class.getDeclaredField("entityManager");
                entityManagerField.setAccessible(true);
                PersistentEntitySectionManager<Entity> entityManager =
                        (PersistentEntitySectionManager<Entity>) entityManagerField.get(serverLevel);

                // 步骤2：反射获取 PersistentEntitySectionManager 的 visibleEntityStorage 字段（类型为 EntityLookup<Entity>）
                Field visibleEntityStorageField = PersistentEntitySectionManager.class.getDeclaredField("visibleEntityStorage");
                visibleEntityStorageField.setAccessible(true);
                EntityLookup<Entity> entityLookup = (EntityLookup<Entity>) visibleEntityStorageField.get(entityManager);

                // 步骤3：安全移除实体
                entityLookup.remove(entity);
                LOGGER.debug("🗑️ 实体管理器移除完成: 实体={}", entity.getName().getString());

            } catch (NoSuchFieldException | IllegalAccessException e) {
                LOGGER.error("❌ 实体管理器移除失败: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
                e.printStackTrace();
            }
        }

        entity.level().gameEvent(null, net.minecraft.world.level.gameevent.GameEvent.ENTITY_DIE, entity.blockPosition());
        LOGGER.debug("🗑️ 死亡事件触发: 实体={}", entity.getName().getString());

        if (entity.level() instanceof ServerLevel serverLevel) {
            Entity worldEntity = serverLevel.getEntity(entity.getId());
            if (worldEntity != null && !worldEntity.isRemoved()) {
                worldEntity.discard();
                LOGGER.debug("🗑️ 世界实体二次discard: 实体={}", entity.getName().getString());
            }
        }

        LOGGER.info("🗑️ 实体移除完成: 实体={}, 最终移除状态={}", entity.getName().getString(), entity.isRemoved());
    }

    /**
     * 终极击杀：针对极端拦截情况
     */
    private static void executeUltimateKill(LivingEntity target, DamageSource source, ServerLevel level) {
        LOGGER.warn("💥 执行终极击杀: 目标={}, 伤害源={}", target.getName().getString(), source.getMsgId());

        Entity entity = level.getEntity(target.getId());
        if (entity != null) {
            entity.discard();
            LOGGER.debug("💥 终极击杀discard完成: 实体={}", entity.getName().getString());

            SynchedEntityData entityData = entity.getEntityData();
            try {
                Field itemsByIdField = SynchedEntityData.class.getDeclaredField("itemsById");
                itemsByIdField.setAccessible(true);
                @SuppressWarnings("unchecked")
                Int2ObjectMap<SynchedEntityData.DataItem<?>> itemsById =
                        (Int2ObjectMap<SynchedEntityData.DataItem<?>>) itemsByIdField.get(entityData);
                itemsById.clear();
                LOGGER.debug("💥 实体数据清空: 实体={}", entity.getName().getString());
            } catch (Exception e) {
                LOGGER.error("❌ 实体数据清空失败: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
                e.printStackTrace();
            }
            clearEntityReferences(entity);
        } else {
            LOGGER.debug("💥 实体已不存在: 目标={}", target.getName().getString());
        }

        try {
            // 步骤1：获取 ServerLevel 的 entityManager 字段
            Field entityManagerField = ServerLevel.class.getDeclaredField("entityManager");
            entityManagerField.setAccessible(true);
            PersistentEntitySectionManager<Entity> entityManager =
                    (PersistentEntitySectionManager<Entity>) entityManagerField.get(level);

            // 步骤2：反射获取 visibleEntityStorage 字段
            Field visibleEntityStorageField = PersistentEntitySectionManager.class.getDeclaredField("visibleEntityStorage");
            visibleEntityStorageField.setAccessible(true);
            EntityLookup<Entity> entityLookup = (EntityLookup<Entity>) visibleEntityStorageField.get(entityManager);

            // 步骤3：安全移除实体
            if (entity != null) {
                entityLookup.remove(entity);
                LOGGER.debug("💥 终极实体管理器移除: 实体={}", entity.getName().getString());
            }
        } catch (Exception e) {
            LOGGER.error("❌ 终极实体管理器移除失败: 实体={}, 错误={}",
                    entity != null ? entity.getName().getString() : "null", e.getMessage());
            e.printStackTrace();
        }

        LOGGER.info("💥 终极击杀完成: 目标={}", target.getName().getString());
    }

    // 反射清除实体引用
    private static void clearEntityReferences(Entity entity) {
        LOGGER.debug("🧹 清除实体引用: 实体={}", entity.getName().getString());

        try {
            Field levelField = Entity.class.getDeclaredField("level");
            levelField.setAccessible(true);
            levelField.set(entity, null); // 切断与世界的关联
            LOGGER.debug("🧹 实体level引用清除: 实体={}", entity.getName().getString());
        } catch (Exception e) {
            LOGGER.error("❌ 实体引用清除失败: 实体={}, 错误={}", entity.getName().getString(), e.getMessage());
            e.printStackTrace();
        }
    }

    public static boolean isEntityTracked(LivingEntity entity) {
        boolean tracked = trackedEntities.containsKey(entity);
        LOGGER.debug("🔍 实体追踪状态检查: 实体={}, 是否被追踪={}", entity.getName().getString(), tracked);
        return tracked;
    }

    public static void applyForceSetHealth(LivingEntity entity, float health) {
        LOGGER.debug("🔧 应用强制设血: 实体={}, 血量={}", entity.getName().getString(), health);
        forceSetHealth(entity, health);
    }

    public static void applyForceRemoveEntity(LivingEntity entity, DamageSource damageSource) {
        LOGGER.debug("🔧 应用强制移除: 实体={}, 伤害源={}", entity.getName().getString(), damageSource.getMsgId());
        forceRemoveEntity(entity, damageSource);
    }

    public static DamageSource getTrackedDamageSource(LivingEntity entity) {
        // 1. 先获取追踪数据，判断是否为null
        TrackedEntity trackedData = trackedEntities.get(entity);
        if (trackedData == null) {
            LOGGER.debug("🔍 实体无追踪数据: 实体={}", entity.getName().getString());
            return null; // 返回null，由调用方决定后续处理
        }
        // 3. 非null时再返回伤害源
        LOGGER.debug("🔍 获取追踪伤害源: 实体={}, 伤害源={}", entity.getName().getString(), trackedData.damageSource.getMsgId());
        return trackedData.damageSource;
    }
}