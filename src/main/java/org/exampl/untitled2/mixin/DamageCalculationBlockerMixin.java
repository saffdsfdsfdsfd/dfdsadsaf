package org.exampl.untitled2.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class DamageCalculationBlockerMixin {
    // 拦截伤害计算的源头方法
    @Inject(
            method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F",
            at = @At("HEAD"),
            cancellable = true
    )
    private void blockDamageCalculation(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            cir.setReturnValue(0.0F);
        }
    }

    // 拦截实体状态更新（防止死亡动画）
    @Inject(method = "updateEffectVisibility()V", at = @At("HEAD"), cancellable = true)
    private void blockDeathVisuals(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            ci.cancel();
        }
    }
}