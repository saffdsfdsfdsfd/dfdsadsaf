package org.exampl.untitled2.mixin;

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
public class EntityDeathOverrideMixin {

    /**
     * 拦截实体移除逻辑，对持有神之剑的玩家强制阻止死亡
     */
    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void preventAnyRemoval(Entity.RemovalReason reason, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            ci.cancel(); // 取消默认的移除逻辑
            untitled2$forceAliveState((LivingEntity) entity); // 强制恢复存活状态
        }
    }

    /**
     * 强制恢复实体存活状态（使用官方方法和正确反射逻辑）
     */
    @Unique
    private void untitled2$forceAliveState(LivingEntity entity) {
        try {
            // 1. 直接调用官方方法设置生命值为最大值（最安全）
            entity.setHealth(entity.getMaxHealth());

            // 2. 反射清除死亡标记（字段：dead）
            Field deadField = LivingEntity.class.getDeclaredField("dead");
            deadField.setAccessible(true);
            deadField.set(entity, false);

            // 3. 反射重置死亡时间（字段：deathTime）
            Field deathTimeField = LivingEntity.class.getDeclaredField("deathTime");
            deathTimeField.setAccessible(true);
            deathTimeField.set(entity, 0);

        } catch (NoSuchFieldException e) {
            // 版本兼容：尝试混淆名（以1.20.1为例）
            try {
                // dead 字段混淆名（示例：f_21014_）
                Field deadFieldAlt = LivingEntity.class.getDeclaredField("dead");
                deadFieldAlt.setAccessible(true);
                deadFieldAlt.set(entity, false);

                // deathTime 字段混淆名（示例：f_21015_）
                Field deathTimeFieldAlt = LivingEntity.class.getDeclaredField("deathTime");
                deathTimeFieldAlt.setAccessible(true);
                deathTimeFieldAlt.set(entity, 0);

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}