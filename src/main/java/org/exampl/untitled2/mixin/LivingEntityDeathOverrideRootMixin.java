package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathOverrideRootMixin {
    @Shadow public abstract float getMaxHealth();
    @Shadow public abstract void setHealth(float health);

    // 每tick强制重置死亡状态（对抗底层修改）
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void forceAliveState(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            // 强制生命值不为0
            if (entity.getHealth() <= 0) {
                setHealth(getMaxHealth());
            }
            // 强制清除死亡标记
            untitled2$resetDeathFlags(entity);
            // 强制取消死亡动画
            entity.deathTime = 0;
            entity.hurtTime = 0;
        }
    }

    // 反射强制重置所有死亡相关字段（覆盖混淆名）
    @Unique
    private void untitled2$resetDeathFlags(LivingEntity entity) {
        try {
            // 覆盖所有可能的死亡标记字段
            untitled2$setField(entity, "dead", false);
            untitled2$setField(entity, "f_21014_", false); // 1.20.1混淆名
            untitled2$setField(entity, "isDead", false);
            untitled2$setField(entity, "removed", false);
            untitled2$setField(entity, "f_19797_", false); // removed的混淆名
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Unique
    private void untitled2$setField(LivingEntity entity, String fieldName, boolean value) throws Exception {
        try {
            Field field = LivingEntity.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(entity, value);
        } catch (NoSuchFieldException e) {
            // 尝试从父类Entity查找
            Field field = Entity.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(entity, value);
        }
    }
}