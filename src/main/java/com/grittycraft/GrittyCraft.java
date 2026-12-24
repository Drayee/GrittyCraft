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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(GrittyCraft.MODID)
public class GrittyCraft {
    public static final String MODID = "grittycraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GrittyCraft(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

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
        GrittyCreativeTabs.TABS.register(modEventBus);

        GrittyEvents.register(modEventBus);

        LOGGER.info("GrittyCraft initialized");
    }
}
