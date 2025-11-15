package org.exampl.untitled2.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.EnhancedKillHandler;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityAttackRootMixin {
    @Inject(
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(value = "HEAD"), // 改为方法头部注入，更稳定
            cancellable = true
    )
    private void interceptDamageAtRoot(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity attacker = (LivingEntity) source.getEntity();
        if (attacker != null && GodSwordHelper.isHoldingGodSword(attacker)) {
            EnhancedKillHandler.startEnhancedKill((LivingEntity) (Object) this, source);
            cir.setReturnValue(true);
        }
    }
}