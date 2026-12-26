package com.grittycraft;

import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyCreativeTabs;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyMenus;
import com.grittycraft.registry.GrittyRecipes;
import com.grittycraft.material.ByproductCatalog;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.processing.CraftingToolCatalog;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.registry.AlloyCatalog;
import com.grittycraft.registry.MetalCatalog;
import com.grittycraft.registry.WoodworkingCatalog;
import com.grittycraft.registry.StumpCatalog;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.tool.ModularToolData;
import com.grittycraft.wood.ModWoodData;
import com.grittycraft.wood.ModdedWoodCatalog;
import com.grittycraft.workbench.WorkbenchCatalog;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(GrittyCraft.MODID)
public class GrittyCraft {
    public static final String MODID = "grittycraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GrittyCraft(IEventBus modEventBus) {
        WorkbenchCatalog.init();
        StationCatalog.init();
        ProcessingCatalog.init();
        CraftingToolCatalog.init();
        AlloyCatalog.init();
        MetalCatalog.init();
        WoodworkingCatalog.init();
        StumpCatalog.init();
        ModdedWoodCatalog.init();
        ByproductCatalog.init();
        MultiblockCatalog.init();
        com.grittycraft.metallurgy.MoltenMetalCatalog.init();
        com.grittycraft.metallurgy.CreosoteFluid.init();
        com.grittycraft.metallurgy.FoundryCatalog.init();
        com.grittycraft.station.FurnitureCatalog.init();
        com.grittycraft.registry.StoneCatalog.init();
        com.grittycraft.registry.BrickCatalog.init();
        com.grittycraft.cooking.CookingCatalog.init();
        com.grittycraft.butchery.ButcheryCatalog.init();

        GrittyBlocks.BLOCKS.register(modEventBus);
        GrittyItems.ITEMS.register(modEventBus);
        GrittyBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        GrittyMenus.MENUS.register(modEventBus);
        GrittyRecipes.SERIALIZERS.register(modEventBus);
        GrittyRecipes.TYPES.register(modEventBus);
        com.grittycraft.worldgen.GrittyFeatures.FEATURES.register(modEventBus);
        com.grittycraft.metallurgy.MoltenMetalCatalog.FLUID_TYPES.register(modEventBus);
        com.grittycraft.metallurgy.MoltenMetalCatalog.FLUIDS.register(modEventBus);
        ModularToolData.DATA_COMPONENTS.register(modEventBus);
        ModWoodData.DATA_COMPONENTS.register(modEventBus);
        com.grittycraft.processing.HandSieveData.DATA_COMPONENTS.register(modEventBus);
        com.grittycraft.item.MagneticCompassItem.DATA_COMPONENTS.register(modEventBus);
        com.grittycraft.metallurgy.MoltenBucketItem.DATA_COMPONENTS.register(modEventBus);
        com.grittycraft.metallurgy.MetalBucketItem.DATA_COMPONENTS.register(modEventBus);
        com.grittycraft.butchery.CorpseItem.DATA_COMPONENTS.register(modEventBus);
        GrittyCreativeTabs.TABS.register(modEventBus);

        GrittyEvents.register(modEventBus);
        modEventBus.addListener(com.grittycraft.registry.GrittyCapabilities::register);
        modEventBus.addListener(com.grittycraft.network.SwitchStationPayload::register);
        modEventBus.addListener(com.grittycraft.network.TransferWorkbenchPayload::register);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStartedEvent e) -> {
                    com.grittycraft.machine.SeedExtractorRecipes.rebuild(
                            e.getServer().getRecipeManager(), e.getServer().registryAccess());
                    com.grittycraft.machine.WoodDisassemblerRecipes.rebuild(
                            e.getServer().getRecipeManager(), e.getServer().registryAccess());
                }
        );
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.OnDatapackSyncEvent e) -> {
                    var server = e.getPlayerList().getServer();
                    com.grittycraft.machine.SeedExtractorRecipes.rebuild(
                            server.getRecipeManager(), server.registryAccess());
                    com.grittycraft.machine.WoodDisassemblerRecipes.rebuild(
                            server.getRecipeManager(), server.registryAccess());
                }
        );

        LOGGER.info("GrittyCraft initialized");
    }
}
