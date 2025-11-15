package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityNoRemoveMixin {

    @Inject(
            method = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void preventRemove(Entity.RemovalReason reason, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        // 仅对持有神剑的玩家生效
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            ci.cancel(); // 取消移除操作
        }
    }
}