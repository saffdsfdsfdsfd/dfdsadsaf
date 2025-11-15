package org.exampl.untitled2.bytecode;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import org.exampl.untitled2.util.ClearInventoryManager;
import org.exampl.untitled2.util.GodSwordHelper;

public class InventoryBytecodeHooks {

    public static Inventory onGetInventory(Player player) {
        Inventory original = player.getInventory();

        // 如果玩家正在被清空物品栏，返回空的物品栏视图
        if (ClearInventoryManager.isPlayerBeingCleared(player) &&
                !GodSwordHelper.isHoldingGodSword(player)) {
            return createEmptyInventoryView(original);
        }

        return original;
    }

    private static Inventory createEmptyInventoryView(Inventory original) {
        // 创建一个代理，在访问时返回空物品
        return new Inventory(original.player) {
            @Override
            public void setItem(int index, net.minecraft.world.item.ItemStack stack) {
                // 阻止设置物品
            }

            @Override
            public net.minecraft.world.item.ItemStack getItem(int index) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
        };
    }
}