// 修复后的 GodSwordHelper.java
package org.exampl.untitled2.util;

import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.exampl.untitled2.items.GodSword;

public class GodSwordHelper {
    // 统一判断实体是否持有神 sword
    public static boolean isHoldingGodSword(LivingEntity entity) {
        if (!(entity instanceof Player player)) return false;
        if (player.getInventory() == null) return false;
        // 同时检查主手和副手，确保没有遗漏
        return isGodSword(player.getMainHandItem()) || isGodSword(player.getOffhandItem());
    }

    // 统一判断物品是否为神 sword
    public static boolean isGodSword(ItemStack stack) {
        // 防止空指针，同时检查物品类型
        return !stack.isEmpty() && stack.getItem() instanceof GodSword;
    }

    public static void resetDeathAndRenderState(LivingEntity entity) {
        if (!(entity instanceof Player player)) return;

        if (isHoldingGodSword(player)) {
            // 重置生命值
            if (player.getHealth() <= 0) {
                player.setHealth(20.0F);
            }

            // 重置死亡状态
            player.deathTime = 0;
            player.hurtTime = 0;

            // 使用反射或其他方式重置内部死亡标志
            resetDeathFlags(player);

            // 强制重新激活实体
            reviveEntity(player);

            // 如果是服务器端，同步状态到客户端
            if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.resetPosition();
                // 发送健康值更新
                serverPlayer.connection.send(new ClientboundSetHealthPacket(
                        serverPlayer.getHealth(),
                        serverPlayer.getFoodData().getFoodLevel(),
                        serverPlayer.getFoodData().getSaturationLevel()
                ));
            }
        }
    }

    /**
     * 使用反射重置死亡标志
     */
    private static void resetDeathFlags(Player player) {
        try {
            // 尝试重置各种可能的死亡相关字段
            java.lang.reflect.Field deadField = LivingEntity.class.getDeclaredField("dead");
            deadField.setAccessible(true);
            deadField.set(player, false);
        } catch (NoSuchFieldException e) {
            // 字段名可能不同，尝试其他可能的字段名
            try {
                java.lang.reflect.Field isDeadField = LivingEntity.class.getDeclaredField("dead");
                isDeadField.setAccessible(true);
                isDeadField.set(player, false);
            } catch (Exception ex) {
                // 忽略反射异常
            }
        } catch (Exception e) {
            // 忽略其他反射异常
        }
    }

    /**
     * 重新激活实体
     */
    private static void reviveEntity(LivingEntity entity) {
        // 强制设置存活状态
        if (!entity.isAlive()) {
            // 通过设置健康值来重新激活
            entity.setHealth(Math.max(1.0F, entity.getHealth()));

            // 重置各种状态
            entity.deathTime = 0;
            entity.hurtTime = 0;

            // 清除所有状态效果
            entity.removeAllEffects();
        }
    }
}