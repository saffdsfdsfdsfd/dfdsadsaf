// DefenseBytecodeHooks.java - 添加防御拦截日志
package org.exampl.untitled2.bytecode;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import org.exampl.untitled2.util.GodSwordHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DefenseBytecodeHooks {
    private static final Logger LOGGER = LoggerFactory.getLogger("DefenseBytecodeHooks");

    public static boolean onEntityHurt(Entity entity, DamageSource source, float amount) {
        // 如果实体持有神剑，完全免疫伤害
        if (entity instanceof LivingEntity living && GodSwordHelper.isHoldingGodSword(living)) {
            LOGGER.info("🛡️ 神剑防御拦截伤害: 实体={}, 伤害源={}, 伤害值={}, 拦截方式=完全免疫",
                    living.getName().getString(), source.getMsgId(), amount);
            return true; // 拦截伤害
        }

        // 对玩家特殊保护
        if (entity instanceof Player player) {
            boolean intercepted = protectPlayer(player, source, amount);
            if (intercepted) {
                LOGGER.info("🛡️ 玩家防御拦截伤害: 玩家={}, 伤害源={}, 伤害值={}",
                        player.getName().getString(), source.getMsgId(), amount);
            }
            return intercepted;
        }

        return false; // 不拦截
    }

    private static boolean protectPlayer(Player player, DamageSource source, float amount) {
        // 检查是否为我们的攻击（避免自伤）
        if (isOurDamageSource(source)) {
            LOGGER.debug("🔧 忽略自身攻击: 玩家={}, 伤害源={}",
                    player.getName().getString(), source.getMsgId());
            return false;
        }

        // 持有神剑时免疫所有伤害
        if (GodSwordHelper.isHoldingGodSword(player)) {
            // 重置死亡状态（防止被秒杀）
            if (player.getHealth() - amount <= 0) {
                LOGGER.warn("⚡ 神剑防御触发紧急复活: 玩家={}, 原血量={}, 伤害值={}",
                        player.getName().getString(), player.getHealth(), amount);
                GodSwordHelper.resetDeathAndRenderState(player);
            }
            return true;
        }

        return false;
    }

    private static boolean isOurDamageSource(DamageSource source) {
        // 检查伤害源是否来自我们的模组
        return source.getMsgId().contains("untitled2") ||
                source.getMsgId().contains("god_sword") ||
                (source.getEntity() != null &&
                        source.getEntity().getType().getDescriptionId().contains("untitled2"));
    }
}