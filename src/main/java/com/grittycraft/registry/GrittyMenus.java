package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.menu.GrindMenu;
import com.grittycraft.menu.WorkbenchMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class GrittyMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, GrittyCraft.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<WorkbenchMenu>> WORKBENCH = MENUS.register(
            "dirt_workbench",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new WorkbenchMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<GrindMenu>> GRIND = MENUS.register(
            "grind",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new GrindMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.processing.HandSieveMenu>> HAND_SIEVE = MENUS.register(
            "hand_sieve",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.processing.HandSieveMenu(windowId, inventory, data.readBoolean()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.multiblock.MultiblockFurnaceMenu>> MULTIBLOCK_FURNACE = MENUS.register(
            "multiblock_furnace",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.multiblock.MultiblockFurnaceMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.station.SimpleFurnaceMenu>> SIMPLE_FURNACE = MENUS.register(
            "simple_furnace",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.station.SimpleFurnaceMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.station.TableStorageMenu>> TABLE_STORAGE = MENUS.register(
            "table_storage",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.station.TableStorageMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.machine.SeedExtractorMenu>> SEED_EXTRACTOR = MENUS.register(
            "seed_extractor",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.machine.SeedExtractorMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.machine.WoodDisassemblerMenu>> WOOD_DISASSEMBLER = MENUS.register(
            "wood_disassembler",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.machine.WoodDisassemblerMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<com.grittycraft.machine.GlueMakerMenu>> GLUE_MAKER = MENUS.register(
            "glue_maker",
            () -> IMenuTypeExtension.create((windowId, inventory, data) -> new com.grittycraft.machine.GlueMakerMenu(windowId, inventory, data.readBlockPos()))
    );

    private GrittyMenus() {
    }
}
