package org.exampl.untitled2.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.exampl.untitled2.Untitled2;

@Mod.EventBusSubscriber(modid = Untitled2.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientMod {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // 移除 ItemProperties.register 调用，因为它不是必需的
        // 物品默认会自动加载到正确的图集
    }
}