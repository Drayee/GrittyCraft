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
import com.grittycraft.station.StationCatalog;
import com.grittycraft.tool.ModularToolData;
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
        ByproductCatalog.init();
        MultiblockCatalog.init();

        GrittyBlocks.BLOCKS.register(modEventBus);
        GrittyItems.ITEMS.register(modEventBus);
        GrittyBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        GrittyMenus.MENUS.register(modEventBus);
        GrittyRecipes.SERIALIZERS.register(modEventBus);
        GrittyRecipes.TYPES.register(modEventBus);
        ModularToolData.DATA_COMPONENTS.register(modEventBus);
        com.grittycraft.processing.HandSieveData.DATA_COMPONENTS.register(modEventBus);
        GrittyCreativeTabs.TABS.register(modEventBus);

        GrittyEvents.register(modEventBus);
        modEventBus.addListener(com.grittycraft.registry.GrittyCapabilities::register);

        LOGGER.info("GrittyCraft initialized");
    }
}
