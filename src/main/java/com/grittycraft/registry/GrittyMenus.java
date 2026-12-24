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

    private GrittyMenus() {
    }
}
