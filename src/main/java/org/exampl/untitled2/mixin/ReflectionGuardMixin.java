package org.exampl.untitled2.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(LivingEntity.class)
public class ReflectionGuardMixin {
    // 拦截生命值设置的底层方法（对抗反射修改）
    @Inject(method = "setHealth(F)V", at = @At("TAIL"))
    private void guardHealthSet(float health, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            // 强制恢复生命值（即使被反射修改）
            if (health <= 0) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    // 监控实体数据同步（防止客户端篡改后同步到服务端）
    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("HEAD"), cancellable = true)
    private void guardSyncedData(EntityDataAccessor<?> dataAccessor, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            // 拦截生命值相关的同步数据
            if (untitled2$isHealthDataAccessor(dataAccessor)) {
                ci.cancel();
                // 强制同步正确的生命值
                try {
                    player.getEntityData().set(untitled2$getHealthDataAccessor(), player.getMaxHealth());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    // 判断是否为生命值数据访问器
    @Unique
    @SuppressWarnings("unchecked")
    private boolean untitled2$isHealthDataAccessor(EntityDataAccessor<?> accessor) {
        try {
            Field dataHealthIdField = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
            dataHealthIdField.setAccessible(true);
            EntityDataAccessor<Float> healthId = (EntityDataAccessor<Float>) dataHealthIdField.get(null);
            return accessor.equals(healthId);
        } catch (Exception e) {
            return false;
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private EntityDataAccessor<Float> untitled2$getHealthDataAccessor() throws Exception {
        Field dataHealthIdField = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
        dataHealthIdField.setAccessible(true);
        return (EntityDataAccessor<Float>) dataHealthIdField.get(null);
    }
}