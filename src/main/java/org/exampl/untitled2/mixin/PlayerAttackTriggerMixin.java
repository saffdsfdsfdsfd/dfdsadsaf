package org.exampl.untitled2.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.exampl.untitled2.util.ClearInventoryManager;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class PlayerAttackTriggerMixin {

    /**
     * 监听玩家攻击行为，当持有神剑的玩家攻击其他玩家时触发清空逻辑
     */
    @Inject(method = "attack", at = @At("HEAD"))
    private void onAttack(Entity target, CallbackInfo ci) {
        Player attacker = (Player) (Object) this;

        // 条件：攻击者持有神剑 + 被攻击目标是LivingEntity（包含玩家）
        if (GodSwordHelper.isHoldingGodSword(attacker) && target instanceof LivingEntity livingTarget) {
            // 1. 获取世界的DamageTypeManager（用于获取玩家攻击对应的DamageType）
            Level level = attacker.level(); // 获取攻击者所在的世界
            var damageTypeManager = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);

            // 2. 获取玩家攻击对应的DamageType的Holder（基于DamageTypes.PLAYER）
            var playerAttackDamageType = damageTypeManager.getHolderOrThrow(DamageTypes.PLAYER_ATTACK);

            // 3. 构造玩家攻击的伤害源（source）
            DamageSource source = new DamageSource(playerAttackDamageType, attacker);

            // 4. 定义伤害值（可根据武器实际伤害调整，示例为5.0F）
            float amount = 5.0F;

            // 调用增强攻击的方法
            untitled2$enhanceAttack(livingTarget, source, amount);

            // 若目标是玩家，启动清空背包任务
            if (target instanceof Player victim) {
                ClearInventoryManager.startClearing(victim, 20 * 5); // 20tick=1秒，持续5秒
            }
        }
    }

    // 攻击增强逻辑（示例）
    @Unique
    private void untitled2$enhanceAttack(LivingEntity target, DamageSource source, float amount) {
        target.hurt(source, amount); // 对目标造成伤害
    }
}