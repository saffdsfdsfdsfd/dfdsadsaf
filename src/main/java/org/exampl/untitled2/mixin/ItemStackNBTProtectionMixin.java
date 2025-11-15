package org.exampl.untitled2.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.exampl.untitled2.util.GodSwordHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackNBTProtectionMixin {

    /**
     * 阻止修改神 sword的NBT标签
     */
    @Inject(
            method = "setTag",
            at = @At("HEAD"),
            cancellable = true
    )
    private void preventGodSwordNBTTampering(CompoundTag tag, CallbackInfo ci) {
        ItemStack stack = (ItemStack) (Object) this;
        // 若为神 sword，阻止修改NBT
        if (GodSwordHelper.isGodSword(stack)) {
            ci.cancel();
        }
    }

    /**
     * 拦截NBT标签获取，确保神 sword的NBT不可被恶意读取后篡改
     */
    @Inject(
            method = "getTag",
            at = @At("HEAD"),
            cancellable = true
    )
    private void secureGodSwordTagAccess(CallbackInfoReturnable<CompoundTag> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (GodSwordHelper.isGodSword(stack)) {
            // 返回不可修改的空标签或默认标签，防止通过获取标签后篡改
            cir.setReturnValue(new CompoundTag());
        }
    }
}