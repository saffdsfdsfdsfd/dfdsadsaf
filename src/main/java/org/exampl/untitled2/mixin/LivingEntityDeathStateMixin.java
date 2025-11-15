package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique; // 导入@Unique
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathStateMixin {

    @Shadow public int deathTime;
    @Shadow public int hurtTime;
    @Shadow public abstract boolean isDeadOrDying();
    @Shadow public abstract void setHealth(float health);
    @Shadow public abstract float getHealth();

    @Unique // 添加@Unique
    @Inject(method = "tick()V", at = @At("HEAD"))
    private void resetDeathStateEarly(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (GodSwordHelper.isHoldingGodSword(entity)) {
            deathTime = 0;
            hurtTime = 0;

            if (!entity.isAlive() || isDeadOrDying()) {
                entity.setHealth(Math.max(1.0F, getHealth()));
                untitled2$resetDeathFlags(entity);
            }
        }
    }

    @Unique // 添加@Unique
    @Inject(method = "tickDeath", at = @At("HEAD"), cancellable = true)
    private void preventTickDeath(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            deathTime = 0;
            ci.cancel();
        }
    }

    @Unique // 若该方法仅在当前Mixin中使用，也可添加@Unique
    private void untitled2$resetDeathFlags(LivingEntity entity) {
        try {
            java.lang.reflect.Field deadField = LivingEntity.class.getDeclaredField("dead");
            deadField.setAccessible(true);
            deadField.set(entity, false);
        } catch (Exception e) {
        }
    }
}