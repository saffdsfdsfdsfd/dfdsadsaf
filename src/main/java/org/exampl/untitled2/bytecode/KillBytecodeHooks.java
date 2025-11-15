// KillBytecodeHooks.java - 添加死亡拦截日志
package org.exampl.untitled2.bytecode;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.EnhancedKillHandler;
import org.exampl.untitled2.util.GodSwordHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KillBytecodeHooks {
    private static final Logger LOGGER = LoggerFactory.getLogger("KillBytecodeHooks");

    public static boolean beforeDie(LivingEntity entity) {
        // 如果实体持有神剑，阻止死亡
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            LOGGER.info("💀 神剑死亡拦截: 实体={}, 拦截方式=死亡阻止", entity.getName().getString());
            GodSwordHelper.resetDeathAndRenderState(entity);
            return true; // 拦截死亡
        }

        // 如果是我们的攻击目标，使用增强击杀
        if (EnhancedKillHandler.isEntityTracked(entity)) {
            LOGGER.info("💀 增强击杀系统接管: 实体={}", entity.getName().getString());
            EnhancedKillHandler.applyForceSetHealth(entity, 0.0F);
            return true; // 拦截原版死亡逻辑
        }

        LOGGER.debug("💀 死亡未被拦截: 实体={}", entity.getName().getString());
        return false; // 不拦截
    }

    public static boolean beforeKill(LivingEntity entity) {
        // 持有神剑时免疫击杀
        if (GodSwordHelper.isHoldingGodSword(entity)) {
            LOGGER.info("💀 神剑击杀免疫: 实体={}", entity.getName().getString());
            return true; // 拦截
        }

        LOGGER.debug("💀 击杀未被拦截: 实体={}", entity.getName().getString());
        return false;
    }
}