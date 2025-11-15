package org.exampl.untitled2.mixin;

import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import org.exampl.untitled2.items.GodSword;

@Mixin(Player.class)
public class PlayerInvulnerableMixin {
    // 拦截玩家受伤方法
    @Inject(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("HEAD"), cancellable = true)
    private void preventDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (untitled2$$isHoldingGodSword(player)) {
            cir.setReturnValue(false); // 无敌
            // 调用重置方法 - 这里应该是 player 而不是 entity
            GodSwordHelper.resetDeathAndRenderState(player);
        }
    }

    @Unique
    private boolean untitled2$$isHoldingGodSword(Player player) {
        return player.getMainHandItem().getItem() instanceof GodSword
                || player.getOffhandItem().getItem() instanceof GodSword;
    }
}