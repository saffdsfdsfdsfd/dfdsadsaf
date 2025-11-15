package org.exampl.untitled2;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.exampl.untitled2.bytecode.BytecodeSystem;
import org.exampl.untitled2.registry.ModItems;
import org.exampl.untitled2.util.ClearInventoryManager;
import org.exampl.untitled2.util.EnhancedKillHandler;

@Mod(Untitled2.MOD_ID)
public class Untitled2 {
    public static final String MOD_ID = "untitled2";

    public Untitled2() {
        IEventBus eventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.register(eventBus);
        eventBus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(this);
        BytecodeSystem.initialize();
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // 初始化操作
            BytecodeSystem.setupBytecodeEnhancements();
        });
    }

    @SubscribeEvent
    public void onPlayerLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        // 玩家登出时清理防御监控
        Player player = event.getEntity();
        BytecodeSystem.onPlayerLogout(player);
        // 停止神剑的防御监控
        org.exampl.untitled2.items.GodSword.shutdownPlayerDefense(player);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) { // 确保每tick只执行一次
            ClearInventoryManager.tick();
            EnhancedKillHandler.tick();
            BytecodeSystem.tick(); // 字节码系统tick
        }
    }

    @SubscribeEvent
    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        // 检查是否是战斗标签页
        if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.COMBAT) {
            // 将神剑添加到战斗标签页
            event.accept(ModItems.GOD_SWORD.get());
        }
    }
}