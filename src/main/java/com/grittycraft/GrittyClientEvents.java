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
import com.grittycraft.station.ChoppingBlockRenderer;
import com.grittycraft.tool.ToolClientColors;
import com.grittycraft.wood.ModWoodData;
import com.grittycraft.wood.ModWoodRegistry;
import com.grittycraft.wood.ModdedStumpRenderer;
import com.grittycraft.wood.ModdedWoodCatalog;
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
        event.enqueueWork(() -> {
            ItemProperties.register(
                    ProcessingCatalog.HAND_SIEVE.get(),
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "mesh"),
                    (stack, level, entity, seed) -> HandSieveData.meshOrdinal(stack)
            );
            ItemProperties.register(
                    com.grittycraft.registry.GrittyItems.MAGNETIC_COMPASS.get(),
                    ResourceLocation.withDefaultNamespace("angle"),
                    (stack, level, entity, seed) -> com.grittycraft.item.MagneticCompassItem.needleAngle(stack, level, entity)
            );
            ItemProperties.register(
                    com.grittycraft.metallurgy.FoundryCatalog.METAL_BUCKET.get(),
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "content"),
                    (stack, level, entity, seed) -> com.grittycraft.metallurgy.MetalBucketItem.contentOverridePredicate(stack)
            );
        });
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(GrittyMenus.WORKBENCH.get(), WorkbenchScreen.constructor(WorkbenchTheme.DIRT));
        event.register(GrittyMenus.GRIND.get(), GrindScreen::new);
        event.register(GrittyMenus.HAND_SIEVE.get(), com.grittycraft.processing.HandSieveScreen::new);
        event.register(GrittyMenus.MULTIBLOCK_FURNACE.get(), com.grittycraft.multiblock.MultiblockFurnaceScreen::new);
        event.register(GrittyMenus.SIMPLE_FURNACE.get(), com.grittycraft.station.SimpleFurnaceScreen::new);
        event.register(GrittyMenus.TABLE_STORAGE.get(), com.grittycraft.station.TableStorageScreen::new);
        event.register(GrittyMenus.SEED_EXTRACTOR.get(), com.grittycraft.machine.SeedExtractorScreen::new);
        event.register(GrittyMenus.WOOD_DISASSEMBLER.get(), com.grittycraft.machine.WoodDisassemblerScreen::new);
        event.register(GrittyMenus.GLUE_MAKER.get(), com.grittycraft.machine.GlueMakerScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        ToolClientColors.register(event);
        AlloyClientColors.registerItems(event);
        event.register(
                (stack, tintIndex) -> ModWoodRegistry.colorFor(ModWoodData.getWoodId(stack)),
                ModdedWoodCatalog.MODDED_ROUGH_PLANK.get(),
                ModdedWoodCatalog.MODDED_PLANED_PLANK.get(),
                ModdedWoodCatalog.MODDED_MORTISE_PLANK.get()
        );
        event.register(
                (stack, tintIndex) -> tintIndex == 0
                        ? com.grittycraft.metallurgy.MetalBucketItem.getBucketColor(stack)
                        : com.grittycraft.metallurgy.MetalBucketItem.getContentColor(stack),
                com.grittycraft.metallurgy.FoundryCatalog.METAL_BUCKET.get()
        );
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
                GrittyBlockEntities.CHOPPING_BLOCK.get(),
                ChoppingBlockRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.MODDED_STUMP.get(),
                ModdedStumpRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.FOUNDRY_FAUCET.get(),
                com.grittycraft.metallurgy.FoundryRenderers.FaucetRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.MOLTEN_CHANNEL.get(),
                com.grittycraft.metallurgy.FoundryRenderers.ChannelRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.MOLTEN_PIPE.get(),
                com.grittycraft.metallurgy.FoundryRenderers.PipeRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.MOLTEN_TANK.get(),
                com.grittycraft.metallurgy.FoundryRenderers.TankRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.CASTING_BLOCK.get(),
                com.grittycraft.metallurgy.FoundryRenderers.CastingRenderer::new
        );
        event.registerBlockEntityRenderer(
                GrittyBlockEntities.ORE_PROSPECTOR.get(),
                com.grittycraft.worldgen.ProspectorRenderer::new
        );
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        ResourceLocation still = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "block/fluid/molten_metal_still");
        ResourceLocation flow = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "block/fluid/molten_metal_flow");
        for (com.grittycraft.metallurgy.MoltenMetal metal : com.grittycraft.metallurgy.MoltenMetalCatalog.all()) {
            final int tint = metal.color();
            event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return still;
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return flow;
                }

                @Override
                public int getTintColor() {
                    return tint;
                }
            }, metal.fluidType());
        }
        ResourceLocation creosoteTex = com.grittycraft.metallurgy.CreosoteFluid.TEXTURE;
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return creosoteTex;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return creosoteTex;
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }
        }, com.grittycraft.metallurgy.CreosoteFluid.FLUID_TYPE.get());
    }
}
