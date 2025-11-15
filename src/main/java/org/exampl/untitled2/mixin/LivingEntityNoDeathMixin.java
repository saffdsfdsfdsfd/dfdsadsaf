package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.exampl.untitled2.items.GodSword;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityNoDeathMixin {
    // 拦截生命值设置方法
    @Inject(method = "setHealth(F)V", at = @At("HEAD"), cancellable = true)
    private void preventSetHealth(float health, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        // 若为持有GodSword的玩家，阻止生命值被设置为0或以下
        if (entity instanceof Player player && untitled2$$isHoldingGodSword(player)) {
            if (health <= 0) {
                ci.cancel(); // 取消设置生命值为0的操作
                player.setHealth(20.0F); // 强制保留1点生命值（可调整）
            }
        }
    }
    @Inject(method = "kill()V", at = @At("HEAD"), cancellable = true)
    private void preventKill(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            ci.cancel();
        }
    }

    // 拦截die方法（防止强制死亡）
    @Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("HEAD"), cancellable = true)
    private void preventDie(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            ci.cancel();
        }
        GodSwordHelper.resetDeathAndRenderState(entity);
    }

    @Unique
    private boolean untitled2$$isHoldingGodSword(Player player) {
        // 先校验背包非空，再检查手持物品
        if (player.getInventory() == null) return false;
        return untitled2$$isGodSword(player.getMainHandItem()) || untitled2$$isGodSword(player.getOffhandItem());
    }

    @Unique
    private boolean untitled2$$isGodSword(ItemStack stack) {
        return stack.getItem() instanceof GodSword;
    }
}