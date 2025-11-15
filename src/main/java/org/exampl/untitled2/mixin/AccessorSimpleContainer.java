package org.exampl.untitled2.mixin;


import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SimpleContainer.class)
public interface AccessorSimpleContainer {
    @Accessor("items")
    NonNullList<ItemStack> getItems();
}
