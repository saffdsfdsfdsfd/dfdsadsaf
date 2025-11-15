package org.exampl.untitled2.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import org.exampl.untitled2.mixin.AccessorSimpleContainer;

import java.util.HashMap;
import java.util.Map;
import java.lang.reflect.Field;

public class ClearInventoryManager {
    // 存储需要清空的玩家和剩余持续时间（tick）
    private static final Map<Player, Integer> targetPlayers = new HashMap<>();

    /**
     * 启动对目标玩家的持续清空任务
     * @param player 被攻击的玩家
     * @param durationTicks 持续时间（tick）
     */
    public static void startClearing(Player player, int durationTicks) {
        if (!player.level().isClientSide) { // 仅在服务器端执行
            targetPlayers.put(player, durationTicks);
        }
    }

    /**
     * 每tick执行的逻辑，处理清空和计时
     */
    public static void tick() {
        // 遍历并移除无效或到期的玩家
        targetPlayers.entrySet().removeIf(entry -> {
            Player player = entry.getKey();
            int remainingTicks = entry.getValue();

            // 玩家死亡或不在服务器端时停止
            if (!player.isAlive() || player.level().isClientSide) {
                return true;
            }

            // 每20tick（1秒）清空一次物品栏
            if (remainingTicks % 20 == 0) {
                clearPlayerInventory(player);
            }

            // 减少剩余时间，到期后移除
            return --remainingTicks <= 0;
        });
    }

    /**
     * 清空玩家的所有物品栏（包括末影箱）
     */
    private static void clearPlayerInventory(Player player) {
        Inventory inventory = player.getInventory();

        // 清空主手、副手、盔甲栏
        clearNonNullList(inventory.items);
        clearNonNullList(inventory.offhand);
        clearNonNullList(inventory.armor);

        // 清空末影箱
        PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
        clearNonNullList(((AccessorSimpleContainer) enderChest).getItems());

        // 同步物品栏状态
        inventory.setChanged();
        enderChest.setChanged();
    }

    /**
     * 清空NonNullList中的所有物品
     */
    private static void clearNonNullList(NonNullList<ItemStack> list) {
        for (int i = 0; i < list.size(); i++) {
            list.set(i, ItemStack.EMPTY);
        }
    }

    /**
     * 强制清空玩家物品栏，绕过所有保护
     */
    public static void forceClearInventory(Player player) {
        if (player == null || player.level().isClientSide) return;

        try {
            Inventory inventory = player.getInventory();

            // 使用反射直接访问物品栏列表，绕过所有保护
            clearInventoryList(inventory.items);   // 主手
            clearInventoryList(inventory.offhand); // 副手
            clearInventoryList(inventory.armor);   // 盔甲

            // 清空末影箱
            PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
            for (int i = 0; i < enderChest.getContainerSize(); i++) {
                enderChest.setItem(i, ItemStack.EMPTY);
            }

            // 强制同步
            inventory.setChanged();
            enderChest.setChanged();

            // 立即添加到清空目标（持续清空）
            startClearing(player, 20 * 3); // 持续3秒

        } catch (Exception e) {
            // 降级处理
            clearPlayerInventory(player);
        }
    }

    /**
     * 检查玩家是否正在被清空物品栏
     */
    public static boolean isPlayerBeingCleared(Player player) {
        return targetPlayers.containsKey(player);
    }

    private static void clearInventoryList(NonNullList<ItemStack> list) {
        for (int i = 0; i < list.size(); i++) {
            list.set(i, ItemStack.EMPTY);
        }
    }
}