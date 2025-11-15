package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.NonNullList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public class ForceClearInventoryMixin {

    // 匹配源码中的字段：public final NonNullList<ItemStack> items
    @Shadow @Final
    public NonNullList<ItemStack> items;

    @Inject(
            method = "setItem",
            at = @At("HEAD"),
            cancellable = true
    )
    private void allowEmptyItem(int slot, ItemStack stack, CallbackInfo ci) {
        // 只处理物品栏（items）的槽位（0-35），避免影响盔甲栏或副手栏
        if (stack.isEmpty() && slot >= 0 && slot < this.items.size()) {
            ci.cancel(); // 取消原方法执行
            // 使用 NonNullList 的 set 方法直接修改，避免调用 setItem 递归
            this.items.set(slot, stack);
            // 触发数据同步
            ((Inventory)(Object)this).setChanged();
        }
    }
}