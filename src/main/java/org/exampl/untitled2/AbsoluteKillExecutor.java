package org.exampl.untitled2;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.damagesource.DamageSource;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class AbsoluteKillExecutor {
    /**
     * 自定义击杀方法：通过设置移除原因和其他状态来彻底清除实体
     */
    //@SuppressWarnings("unchecked")
    public static void executeAbsoluteKill(ServerLevel level, LivingEntity target) {
        if (level.isClientSide() || target == null) return;

        try {
            // 1. 设置移除原因 - 这是关键字段
            Field removalReasonField = Entity.class.getDeclaredField("removalReason");
            removalReasonField.setAccessible(true);

            // 使用KILLED作为移除原因
            Object killedReason = Entity.RemovalReason.KILLED;
            removalReasonField.set(target, killedReason);

            // 2. 重置火焰相关状态
            try {
                Field remainingFireTicksField = Entity.class.getDeclaredField("remainingFireTicks");
                remainingFireTicksField.setAccessible(true);
                remainingFireTicksField.setInt(target, 0);

                Field hasVisualFireField = Entity.class.getDeclaredField("hasVisualFire");
                hasVisualFireField.setAccessible(true);
                hasVisualFireField.setBoolean(target, false);

                Field wasOnFireField = Entity.class.getDeclaredField("wasOnFire");
                wasOnFireField.setAccessible(true);
                wasOnFireField.setBoolean(target, false);
            } catch (Exception e) {
                // 火焰状态重置失败不影响主要逻辑
            }

            // 3. 清除掉落物捕获状态（如果有）
            try {
                Field captureDropsField = Entity.class.getDeclaredField("captureDrops");
                captureDropsField.setAccessible(true);
                captureDropsField.set(target, null);
            } catch (Exception e) {
                // 忽略此错误
            }

            // 4. 清除实体同步数据
            SynchedEntityData entityData = target.getEntityData();
            try {
                Field itemsByIdField = SynchedEntityData.class.getDeclaredField("itemsById");
                itemsByIdField.setAccessible(true);
                ((Int2ObjectMap<?>) itemsByIdField.get(entityData)).clear();
            } catch (Exception e){
            }

            // 5. 从世界实体列表中移除
            try {
                // 方法1: 通过实体管理器
                Field entityManagerField = ServerLevel.class.getDeclaredField("entityManager");
                entityManagerField.setAccessible(true);
                Object entityManager = entityManagerField.get(level);

                Method removeMethod = entityManager.getClass().getDeclaredMethod("remove", Entity.class);
                removeMethod.setAccessible(true);
                removeMethod.invoke(entityManager, target);
            } catch (Exception e) {
                // 方法2: 直接调用实体的remove方法
                try {
                    Method removeMethod = Entity.class.getDeclaredMethod("remove", Entity.RemovalReason.class);
                    removeMethod.setAccessible(true);
                    removeMethod.invoke(target, Entity.RemovalReason.KILLED);
                } catch (Exception e2) {
                    // 方法3: 使用discard方法
                    target.discard();
                }
            }

            // 6. 触发死亡事件
            level.gameEvent(null, GameEvent.ENTITY_DIE, target.position());

        } catch (Exception e) {
            // 降级方案：使用标准的丢弃方法
            target.discard();
            level.broadcastEntityEvent(target, (byte) 3);
        }
    }
    public static void executeAbsoluteKill(ServerLevel level, LivingEntity target, DamageSource damageSource) {
        if (level.isClientSide() || target == null) return;

        try {
            // 1. 强制应用伤害（使用隐藏伤害源）
            target.hurt(damageSource, Float.MAX_VALUE);

            // 2. 后续逻辑保持不变（移除实体、同步状态等）
            // ...（保留原有反射移除实体的代码）

            // 3. 用隐藏伤害源触发死亡事件
            level.gameEvent(null, net.minecraft.world.level.gameevent.GameEvent.ENTITY_DIE, target.position());

        } catch (Exception e) {
            target.discard();
            level.broadcastEntityEvent(target, (byte) 3);
        }
    }
}