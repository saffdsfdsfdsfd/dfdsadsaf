package org.exampl.untitled2.bytecode;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class EntityBytecodeHooks {

    public static void forceRemove(Entity entity, RemovalReason reason) {
        if (entity == null || entity.isRemoved()) return;

        try {
            // 先标记为已移除，防止重复处理
            entity.setRemoved(reason);

            // 操作removalReason字段
            Field removalReasonField = Entity.class.getDeclaredField("removalReason");
            removalReasonField.setAccessible(true);
            removalReasonField.set(entity, reason);

            // 强制从世界实体列表中移除
            if (entity.level() instanceof ServerLevel serverLevel) {
                removeFromEntityManager(serverLevel, entity);
            }

            // 清除所有引用
            clearEntityReferences(entity);

            // 立即同步到客户端
            if (entity.level() instanceof ServerLevel serverLevel) {
                serverLevel.getChunkSource().broadcast(entity, new net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket(entity.getId()));
            }

        } catch (Exception e) {
            // 降级到原始方法
            entity.setRemoved(reason);
        }
    }

    public static List<Entity> getEntitiesAtBytecodeLevel(Entity center, double range) {
        List<Entity> entities = new ArrayList<>();

        // 添加空值检查
        if (center == null || center.level() == null) {
            return entities;
        }

        if (center.level() instanceof ServerLevel serverLevel) {
            try {
                AABB aabb = center.getBoundingBox().inflate(range);

                // 反射访问entityManager（当前版本字段名仍为"entityManager"）
                Field entityManagerField = ServerLevel.class.getDeclaredField("entityManager");
                entityManagerField.setAccessible(true);
                Object entityManager = entityManagerField.get(serverLevel);

                // 获取visibleEntityStorage（实体查找器）
                Field entityLookupField = entityManager.getClass().getDeclaredField("visibleEntityStorage");
                entityLookupField.setAccessible(true);
                Object entityLookup = entityLookupField.get(entityManager);

                // 调用getAll方法获取所有实体
                Method getAllMethod = entityLookup.getClass().getMethod("getAll");
                @SuppressWarnings("unchecked")
                Iterable<Entity> allEntities = (Iterable<Entity>) getAllMethod.invoke(entityLookup);

                for (Entity entity : allEntities) {
                    if (entity != center && entity.getBoundingBox().intersects(aabb)) {
                        entities.add(entity);
                    }
                }

            } catch (Exception e) {
                // 降级到原版方法
                entities = serverLevel.getEntities(center, center.getBoundingBox().inflate(range));
            }
        }

        return entities;
    }

    public static void forceDiscard(Entity entity) {
        if (entity == null) return;

        try {
            // 操作removalReason字段，标记为DISCARDED（替代原removed字段）
            Field removalReasonField = Entity.class.getDeclaredField("removalReason");
            removalReasonField.setAccessible(true);
            removalReasonField.set(entity, RemovalReason.DISCARDED);

            // 强制移除
            forceRemove(entity, RemovalReason.DISCARDED);

        } catch (Exception e) {
            entity.setRemoved(RemovalReason.DISCARDED);
        }
    }

    private static void removeFromEntityManager(ServerLevel level, Entity entity) {
        try {
            Field entityManagerField = ServerLevel.class.getDeclaredField("entityManager");
            entityManagerField.setAccessible(true);
            Object entityManager = entityManagerField.get(level);

            // 反射调用entityManager的remove方法（参数为Entity）
            Method removeMethod = entityManager.getClass()
                    .getDeclaredMethod("remove", Entity.class);
            removeMethod.setAccessible(true);
            removeMethod.invoke(entityManager, entity);

        } catch (Exception e) {
            // 忽略错误
        }
    }

    private static void clearEntityReferences(Entity entity) {
        try {
            // 1. 清除level引用（字段名"level"当前版本存在）
            Field levelField = Entity.class.getDeclaredField("level");
            levelField.setAccessible(true);
            levelField.set(entity, null);

            // 2. 清除当前位置：操作position字段（Vec3类型）
            Field positionField = Entity.class.getDeclaredField("position");
            positionField.setAccessible(true);
            positionField.set(entity, new Vec3(0.0D, 0.0D, 0.0D)); // 赋值新Vec3对象

            // 3. 清除历史坐标缓存（xo/yo/zo，可选但建议补充）
            Field xoField = Entity.class.getDeclaredField("xo");
            Field yoField = Entity.class.getDeclaredField("yo");
            Field zoField = Entity.class.getDeclaredField("zo");
            xoField.setAccessible(true);
            yoField.setAccessible(true);
            zoField.setAccessible(true);
            xoField.setDouble(entity, 0.0D);
            yoField.setDouble(entity, 0.0D);
            zoField.setDouble(entity, 0.0D);

        } catch (Exception e) {
            // 忽略错误
        }
    }
}