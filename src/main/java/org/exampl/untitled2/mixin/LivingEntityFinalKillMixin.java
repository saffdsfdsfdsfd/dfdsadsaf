package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.EnhancedKillHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 新增mixin：LivingEntityFinalKillMixin
@Mixin(LivingEntity.class)
public class LivingEntityFinalKillMixin {
    @Inject(method = "tick()V", at = @At("HEAD"))
    private void finalKillTick(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        // 使用公共方法而不是直接访问私有字段
        if (EnhancedKillHandler.isEntityTracked(entity)) {
            EnhancedKillHandler.applyForceSetHealth(entity, 0.0F);
            if (!entity.isRemoved()) {
                EnhancedKillHandler.applyForceRemoveEntity(
                        entity,
                        EnhancedKillHandler.getTrackedDamageSource(entity)
                );
            }
        }
    }
}

