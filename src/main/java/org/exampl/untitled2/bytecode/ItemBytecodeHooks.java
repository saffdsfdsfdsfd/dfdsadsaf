// ItemBytecodeHooks.java
package org.exampl.untitled2.bytecode;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import org.exampl.untitled2.items.GodSword;

public class ItemBytecodeHooks {

    public static InteractionResult onItemUse(Item item, UseOnContext context) {
        // 如果是神剑，执行增强的右键逻辑
        if (item instanceof GodSword) {
            return ((GodSword) item).enhancedUseOn(context);
        }

        // 其他物品使用原版逻辑
        return item.useOn(context);
    }
}