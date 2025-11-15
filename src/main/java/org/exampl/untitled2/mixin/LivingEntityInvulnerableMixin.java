package org.exampl.untitled2.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// LivingEntityInvulnerableMixin.java - 处理 LivingEntity 特有的方法
@Mixin(LivingEntity.class)
public class LivingEntityInvulnerableMixin {

    @Inject(
            method = "setHealth(F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void preventSetHealth(float health, CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(livingEntity)) {
            if (health <= 0) {
                ci.cancel();
                livingEntity.setHealth(1.0F);
            }
        }
    }

    @Inject(
            method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void preventDie(DamageSource source, CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(livingEntity)) {
            ci.cancel();
        }
    }
}

