package org.exampl.untitled2.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public class WorldEntityManagementMixin {

    /**
     * 注入 ServerLevel#removePlayerImmediately(ServerPlayer) 方法
     * 匹配实际存在的方法签名，实现“持有神剑时阻止玩家被移除”
     */
    @Inject(
            method = "removePlayerImmediately", // 匹配实际方法名
            at = @At("HEAD"),
            cancellable = true
    )
    public void preventPlayerRemoval(ServerPlayer player, Entity.RemovalReason reason, CallbackInfo ci) {
        if (GodSwordHelper.isHoldingGodSword(player)) {
            ci.cancel();
        }
    }

    /**
     * 注入 ServerLevel#tick() 方法，防止玩家因无动作超时被清理
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void protectPlayersFromCleanup(CallbackInfo ci) {
        ServerLevel serverLevel = (ServerLevel) (Object) this;
        for (ServerPlayer player : serverLevel.players()) {
            if (GodSwordHelper.isHoldingGodSword(player)) {
                player.setNoActionTime(0); // 重置无动作时间
                if (player.isRemoved()) {
                    player.setRemoved(Entity.RemovalReason.UNLOADED_WITH_PLAYER); // 取消移除状态
                }
            }
        }
    }
}