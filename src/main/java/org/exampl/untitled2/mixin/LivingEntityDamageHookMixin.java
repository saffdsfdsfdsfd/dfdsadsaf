package org.exampl.untitled2.mixin;
import net.minecraft.server.level.ServerLevel;
import org.exampl.untitled2.HiddenDamageSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.exampl.untitled2.util.GodSwordHelper;
import org.exampl.untitled2.util.EnhancedKillHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(LivingEntity.class)
public class LivingEntityDamageHookMixin {
    @Inject(
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(value = "HEAD"),
            cancellable = true
    )
    private void bypassDamageInterception(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity attacker = (LivingEntity) source.getEntity();
        LivingEntity target = (LivingEntity) (Object) this;

        if (attacker != null && GodSwordHelper.isHoldingGodSword(attacker) && attacker.level() instanceof ServerLevel serverLevel) {
            // 创建隐藏伤害源
            DamageSource hiddenSource = HiddenDamageSource.createHiddenSource(serverLevel);
            // 用隐藏伤害源触发增强击杀
            EnhancedKillHandler.startEnhancedKill(target, hiddenSource);
            cir.setReturnValue(true);
        }
    }
}
