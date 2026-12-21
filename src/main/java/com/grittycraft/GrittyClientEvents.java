package com.grittycraft;

import com.grittycraft.menu.GrindScreen;
import com.grittycraft.menu.WorkbenchScreen;
import com.grittycraft.registry.GrittyMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = GrittyCraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GrittyClientEvents {
    private GrittyClientEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(GrittyMenus.WORKBENCH.get(), WorkbenchScreen::new);
            MenuScreens.register(GrittyMenus.GRIND.get(), GrindScreen::new);
        });
    }
}
