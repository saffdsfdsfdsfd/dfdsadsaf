package org.exampl.untitled2.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.AbsoluteKillExecutor;
import org.exampl.untitled2.HiddenDamageSource; // 导入HiddenDamageSource
import org.exampl.untitled2.util.ClearInventoryManager;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class GodSwordAttackExecutorMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void executeAbsoluteAttack(Entity target, CallbackInfo ci) {
        Player attacker = (Player) (Object) this;
        if (GodSwordHelper.isHoldingGodSword(attacker) && target instanceof LivingEntity livingTarget) {
            if (attacker.level() instanceof ServerLevel serverLevel) {
                // 创建隐藏伤害源
                net.minecraft.world.damagesource.DamageSource hiddenSource =
                        HiddenDamageSource.createHiddenSource(serverLevel);

                // 使用隐藏伤害源执行击杀
                AbsoluteKillExecutor.executeAbsoluteKill(serverLevel, livingTarget);

                // 同步清除库存
                if (livingTarget instanceof Player) {
                    ClearInventoryManager.startClearing((Player) livingTarget, 20 * 5);
                }
            }
        }
    }
}