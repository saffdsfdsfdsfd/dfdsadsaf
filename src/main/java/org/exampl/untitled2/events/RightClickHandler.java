package org.exampl.untitled2.events;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.projectile.WitherSkull;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class RightClickHandler {
    public static void handleMassacre(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        ServerLevel level = serverPlayer.serverLevel();
        BlockPos pos = serverPlayer.blockPosition();
        int range = 50;
        AABB aabb = new AABB(
                pos.getX() - range, pos.getY() - range, pos.getZ() - range,
                pos.getX() + range, pos.getY() + range, pos.getZ() + range
        );

        LoggerFactory.getLogger("untitled2").info(
                "玩家{}触发范围清除，预期范围：{}",
                player.getName().getString(),
                aabb.toString()
        );

        // 第一步：立即清除所有凋灵骷髅头
        clearAllWitherSkulls(level);

        // 第二步：清除范围内的凋灵骷髅头
        clearWitherSkullsInRange(level, aabb);

        // 修复：使用正确的实体获取方法
        List<Entity> entities = level.getEntitiesOfClass(Entity.class, aabb);

        LoggerFactory.getLogger("untitled2").info(
                "玩家{}的范围内实际找到{}个实体",
                player.getName().getString(),
                entities.size()
        );

        // 创建伤害源
        DamageSource damageSource = createOutOfWorldDamage(level);

        int processed = 0;
        for (Entity entity : entities) {
            if (entity == serverPlayer || entity.isRemoved()) continue;

            // 跳过凋灵骷髅头（已经处理过）
            if (entity instanceof WitherSkull) continue;

            if (entity instanceof LivingEntity livingEntity && livingEntity.isAlive()) {
                try {
                    // 1. 清除库存（针对玩家实体）
                    clearInventoryIfPlayer(entity);

                    LoggerFactory.getLogger("untitled2").info(
                            "执行清除: {}", livingEntity.getName().getString()
                    );

                    // 2. 清除实体周围的凋灵骷髅头
                    clearWitherSkullsAroundEntity(level, entity);

                    // 3. 使用不可抵抗的伤害源造成致命伤害
                    livingEntity.hurt(damageSource, Float.MAX_VALUE);

                    // 4. 强制设置生命值为0
                    livingEntity.setHealth(0.0F);

                    // 5. 触发死亡事件
                    livingEntity.kill();

                    // 6. 强制标记为已移除
                    if (!entity.isRemoved()) {
                        entity.remove(Entity.RemovalReason.KILLED);
                    }

                    processed++;

                    // 每处理10个实体暂停一下，避免卡顿
                    if (processed % 10 == 0) {
                        try {
                            Thread.sleep(1);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                } catch (Exception e) {
                    LoggerFactory.getLogger("RightClickHandler").error("处理实体时出错: {}", entity.getName().getString(), e);
                }
            }
        }

        LoggerFactory.getLogger("untitled2").info(
                "范围清除完成，处理了{}个实体", processed
        );
    }

    /**
     * 清除所有凋灵骷髅头
     */
    private static void clearAllWitherSkulls(ServerLevel level) {
        try {
            // 修复：使用正确的方法获取所有实体
            List<WitherSkull> allSkulls = StreamSupport.stream(level.getAllEntities().spliterator(), false)
                    .filter(e -> e instanceof WitherSkull)
                    .map(e -> (WitherSkull) e)
                    .collect(Collectors.toList());

            if (!allSkulls.isEmpty()) {
                LoggerFactory.getLogger("RightClickHandler").info(
                        "清除全局 {} 个凋灵骷髅头", allSkulls.size()
                );

                for (WitherSkull skull : allSkulls) {
                    skull.discard();
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("RightClickHandler").error("清除全局凋灵骷髅头异常", e);
        }
    }

    /**
     * 清除范围内的凋灵骷髅头
     */
    private static void clearWitherSkullsInRange(ServerLevel level, AABB aabb) {
        try {
            // 修复：使用正确的实体获取方法
            List<WitherSkull> skullsInRange = level.getEntitiesOfClass(
                    WitherSkull.class,
                    aabb
            );

            if (!skullsInRange.isEmpty()) {
                LoggerFactory.getLogger("RightClickHandler").info(
                        "清除范围内 {} 个凋灵骷髅头", skullsInRange.size()
                );

                for (WitherSkull skull : skullsInRange) {
                    skull.discard();
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("RightClickHandler").error("清除范围内凋灵骷髅头异常", e);
        }
    }

    /**
     * 清除实体周围的凋灵骷髅头
     */
    private static void clearWitherSkullsAroundEntity(ServerLevel level, Entity entity) {
        try {
            // 修复：使用正确的实体获取方法
            List<WitherSkull> nearbySkulls = level.getEntitiesOfClass(
                    WitherSkull.class,
                    entity.getBoundingBox().inflate(15.0)
            );

            if (!nearbySkulls.isEmpty()) {
                for (WitherSkull skull : nearbySkulls) {
                    skull.discard();
                }
            }
        } catch (Exception e) {
            // 忽略异常
        }
    }

    // 创建"掉出世界"伤害源的正确方法
    private static DamageSource createOutOfWorldDamage(ServerLevel level) {
        return level.damageSources().fellOutOfWorld();
    }

    private static void clearInventoryIfPlayer(Entity entity) {
        if (entity instanceof Player player) {
            Inventory inventory = player.getInventory();

            // 1. 直接清空主物品栏
            NonNullList<ItemStack> mainInventory = inventory.items;
            for (int i = 0; i < mainInventory.size(); i++) {
                mainInventory.set(i, ItemStack.EMPTY);
            }

            // 2. 直接清空副手栏
            NonNullList<ItemStack> offhand = inventory.offhand;
            if (!offhand.isEmpty()) {
                offhand.set(0, ItemStack.EMPTY);
            }

            // 3. 直接清空盔甲栏
            NonNullList<ItemStack> armor = inventory.armor;
            for (int i = 0; i < armor.size(); i++) {
                armor.set(i, ItemStack.EMPTY);
            }

            // 4. 清空末影箱
            PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
            for (int i = 0; i < enderChest.getContainerSize(); i++) {
                enderChest.setItem(i, ItemStack.EMPTY);
            }

            // 5. 强制同步物品栏状态到客户端
            inventory.setChanged();
            enderChest.setChanged();
        }
    }
}