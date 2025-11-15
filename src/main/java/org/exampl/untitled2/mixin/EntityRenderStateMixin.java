// 新增文件：EntityRenderStateMixin.java
package org.exampl.untitled2.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityRenderStateMixin {

    /**
     * 确保实体始终可渲染
     */
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void forceRender(CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            cir.setReturnValue(true); // 强制渲染
        }
    }

    /**
     * 确保实体始终在视野中渲染
     */
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void forceRenderAtDistance(double distance, CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && GodSwordHelper.isHoldingGodSword(player)) {
            cir.setReturnValue(true); // 强制在任何距离都渲染
        }
    }
}