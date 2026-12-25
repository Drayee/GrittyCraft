package com.grittycraft;

import com.grittycraft.material.AlloyClientColors;
import com.grittycraft.menu.GrindScreen;
import com.grittycraft.menu.WorkbenchScreen;
import com.grittycraft.menu.WorkbenchTheme;
import com.grittycraft.multiblock.MultiblockRenderer;
import com.grittycraft.processing.HandSieveData;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.registry.GrittyMenus;
import com.grittycraft.tool.ToolClientColors;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = GrittyCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GrittyClientEvents {
    private GrittyClientEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ProcessingCatalog.HAND_SIEVE.get(),
                ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "mesh"),
                (stack, level, entity, seed) -> HandSieveData.meshOrdinal(stack)
        ));
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(GrittyMenus.WORKBENCH.get(), WorkbenchScreen.constructor(WorkbenchTheme.DIRT));
        event.register(GrittyMenus.GRIND.get(), GrindScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        ToolClientColors.register(event);
        AlloyClientColors.registerItems(event);
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        AlloyClientColors.registerBlocks(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.MULTIBLOCK_CONTROLLER.get(),
                MultiblockRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.ORE_PROSPECTOR.get(),
                com.grittycraft.worldgen.ProspectorRenderer::new
        );
    }
}
