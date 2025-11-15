// 修改后的 PlayerNoDisarmMixin.java
package org.exampl.untitled2.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public class PlayerNoDisarmMixin {

    @Shadow @Final public Player player;

    // 1. 仅保护主手不被替换，放宽副手限制
    @Inject(method = "setItem", at = @At("HEAD"), cancellable = true)
    private void preventDisarm(int slot, ItemStack stack, CallbackInfo ci) {
        // 只限制主手（slot=0），允许副手自由更换
        if (slot == 0 && GodSwordHelper.isHoldingGodSword(player)) {
            if (!GodSwordHelper.isGodSword(stack)) {
                ci.cancel(); // 阻止主手被非神剑替换
            }
        }
    }

    // 2. 仅阻止主手神剑被移除
    @Inject(method = "removeItemNoUpdate", at = @At("HEAD"), cancellable = true)
    private void preventRemove(int slot, CallbackInfoReturnable<ItemStack> cir) {
        // 只保护主手神剑不被移除
        if (slot == 0 && GodSwordHelper.isHoldingGodSword(player)) {
            cir.setReturnValue(ItemStack.EMPTY); // 假装移除成功但实际保留
        }
    }

    // 3. 优化清空逻辑，只保留主手神剑
    @Inject(method = "clearContent", at = @At("HEAD"), cancellable = true)
    private void preventClear(CallbackInfo ci) {
        if (GodSwordHelper.isHoldingGodSword(player)) {
            ItemStack mainHand = player.getMainHandItem();
            ci.cancel();
            ((Inventory)(Object)this).clearContent();
            // 只恢复主手神剑，副手不强制恢复
            player.setItemInHand(InteractionHand.MAIN_HAND,
                    GodSwordHelper.isGodSword(mainHand) ? mainHand : ItemStack.EMPTY);
        }
    }

    // 4. 移除强制替换逻辑，改为仅在主手神剑被意外移除时恢复（允许玩家主动切换）
    @Inject(method = "setChanged()V", at = @At("HEAD"))
    private void monitorInventoryChange(CallbackInfo ci) {
        if (GodSwordHelper.isHoldingGodSword(player)) {
            // 仅当主手原本有神剑但现在没有时才恢复（允许玩家主动切换到其他物品）
            ItemStack currentMain = player.getMainHandItem();
            if (!GodSwordHelper.isGodSword(currentMain) && untitled2$hasGodSwordInInventory()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, untitled2$findGodSwordInInventory());
            }
        }
    }

    // 辅助判断：背包中是否存在神剑（避免无神剑时仍尝试替换）
    @Unique
    private boolean untitled2$hasGodSwordInInventory() {
        for (ItemStack stack : player.getInventory().items) {
            if (GodSwordHelper.isGodSword(stack)) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (GodSwordHelper.isGodSword(stack)) {
                return true;
            }
        }
        return false;
    }

    // 5. 修复物品引用问题，返回复制的物品栈避免"幽灵武器"
    @Unique
    private ItemStack untitled2$findGodSwordInInventory() {
        for (ItemStack stack : player.getInventory().items) {
            if (GodSwordHelper.isGodSword(stack)) {
                return stack.copy(); // 复制物品栈，避免原物品被多位置引用
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (GodSwordHelper.isGodSword(stack)) {
                return stack.copy(); // 复制物品栈
            }
        }
        return ItemStack.EMPTY;
    }
}