package org.exampl.untitled2.mixin;

import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.items.GodSword;

@Mixin(LivingEntity.class)
public class LivingEntityNoStatusChangeMixin {

    // 拦截状态效果添加方法（正确签名：返回boolean，参数为效果和来源）
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void preventStatusEffect(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (untitled2$$isHoldingGodSword(entity)) {
            cir.setReturnValue(false); // 阻止添加状态效果
        }
    }
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
            at = @At("HEAD"), cancellable = true)
    private void preventStatusEffectNoSource(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            cir.setReturnValue(false);
        }
    }
    @Unique
    private boolean untitled2$$isHoldingGodSword(LivingEntity entity) {
        if (entity instanceof Player player) {
            return player.getMainHandItem().getItem() instanceof GodSword
                    || player.getOffhandItem().getItem() instanceof GodSword;
        }
        return false;
    }
}