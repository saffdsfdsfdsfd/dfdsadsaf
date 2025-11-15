package org.exampl.untitled2.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.exampl.untitled2.items.GodSword; // 根据实际包路径调整

@Mixin(Entity.class)
public class EntityUnselectableMixin {
    // 拦截实体是否可被选中的方法
    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void preventSelection(CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity) (Object) this;
        if (untitled2$$isHoldingGodSword(entity)) {
            cir.setReturnValue(false); // 不可选中
        }
    }

    @Unique
    // 新增方法：判断是否持有神 sword（以$开头）
    private boolean untitled2$$isHoldingGodSword(Entity entity) {
        if (entity instanceof Player player) {
            return player.getMainHandItem().getItem() instanceof GodSword
                    || player.getOffhandItem().getItem() instanceof GodSword;
        }
        return false;
    }
}