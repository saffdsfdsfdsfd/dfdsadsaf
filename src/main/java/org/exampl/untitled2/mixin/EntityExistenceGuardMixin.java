package org.exampl.untitled2.mixin;

import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(Entity.class)
public class EntityExistenceGuardMixin {

    @Unique
    private EntityDataAccessor<Float> DATA_HEALTH_ID;

    @Unique
    @SuppressWarnings("unchecked")
    private EntityDataAccessor<Float> untitled2$getHealthDataAccessor() {
        if (DATA_HEALTH_ID != null) {
            return DATA_HEALTH_ID;
        }

        try {
            // 尝试通过字段名获取（原始名或混淆名）
            Field field;
            try {
                field = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID"); // 原始名
            } catch (NoSuchFieldException e) {
                // 1.20.1 混淆名（如果是其他版本，需替换为对应混淆名）
                field = LivingEntity.class.getDeclaredField("f_20995_");
            }
            field.setAccessible(true);
            Object value = field.get(null);

            // 校验：必须是 EntityDataAccessor 且序列化器为 Float 类型
            if (value instanceof EntityDataAccessor<?>) {
                EntityDataAccessor<?> accessor = (EntityDataAccessor<?>) value;
                if (accessor.getSerializer() == EntityDataSerializers.FLOAT) {
                    DATA_HEALTH_ID = (EntityDataAccessor<Float>) accessor;
                    return DATA_HEALTH_ID;
                }
            }

            System.err.println("DATA_HEALTH_ID 不是 Float 类型的 EntityDataAccessor");
            return null;

        } catch (Exception e) {
            System.err.println("获取 DATA_HEALTH_ID 失败：" + e.getMessage());
            return null;
        }
    }

    @Inject(method = "discard()V", at = @At("HEAD"), cancellable = true)
    private void preventDiscard(CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("HEAD"), cancellable = true)
    private void correctSyncState(EntityDataAccessor<?> key, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            EntityDataAccessor<Float> healthAccessor = untitled2$getHealthDataAccessor();
            if (healthAccessor != null && key.equals(healthAccessor)) {
                player.getEntityData().set(healthAccessor, player.getMaxHealth());
                ci.cancel();
            }
        }
    }
}