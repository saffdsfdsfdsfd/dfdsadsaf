package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class PlayerDeathStateSyncMixin {

    /**
     * 最简单的方法：直接阻止持有神剑时的死亡
     */
    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void preventDeathWithGodSword(net.minecraft.world.damagesource.DamageSource damageSource, CallbackInfo ci) {
        Player player = (Player) (Object) this;

        if (GodSwordHelper.isHoldingGodSword(player)) {
            ci.cancel(); // 取消死亡

            // 恢复玩家状态
            player.setHealth(player.getMaxHealth());
            player.clearFire();
            // 添加其他需要恢复的状态
        }
    }
}