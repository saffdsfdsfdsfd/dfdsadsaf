package org.exampl.untitled2.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.GodSwordHelper;
import org.exampl.untitled2.HiddenDamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ExtremeAttackEnhanceMixin {
    @Inject(
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void enforceDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity target = (LivingEntity) (Object) this;
        LivingEntity attacker = (LivingEntity) source.getEntity();

        if (attacker != null && GodSwordHelper.isHoldingGodSword(attacker) && attacker.level() instanceof ServerLevel serverLevel) {
            DamageSource hiddenSource = HiddenDamageSource.createHiddenSource(serverLevel);

            float currentHealth = target.getHealth();
            float newHealth = Math.max(0, currentHealth - (amount * 1000000000));
            target.setHealth(newHealth);

            if (newHealth <= 0) {
                untitled2$forceDeath(target, hiddenSource);
            }

            cir.setReturnValue(true);
        }
    }

    @Unique
    private void untitled2$forceDeath(LivingEntity entity, DamageSource source) {
        if (entity.isRemoved()) return;

        entity.discard();
        entity.level().gameEvent(null, net.minecraft.world.level.gameevent.GameEvent.ENTITY_DIE, entity.blockPosition());
        entity.level().broadcastEntityEvent(entity, (byte) 3);
    }

    @Inject(
            method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F",
            at = @At("HEAD"),
            cancellable = true
    )
    private void bypassDamageReduction(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity attacker = (LivingEntity) source.getEntity();
        if (attacker != null && GodSwordHelper.isHoldingGodSword(attacker)) {
            cir.setReturnValue(amount);
        }
    }
}