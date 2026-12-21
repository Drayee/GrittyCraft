package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.menu.GrindMenu;
import com.grittycraft.menu.WorkbenchMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class GrittyMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, GrittyCraft.MODID);

    public static final RegistryObject<MenuType<WorkbenchMenu>> WORKBENCH = MENUS.register(
            "dirt_workbench",
            () -> IForgeMenuType.create((windowId, inventory, data) -> new WorkbenchMenu(windowId, inventory, data.readBlockPos()))
    );

    public static final RegistryObject<MenuType<GrindMenu>> GRIND = MENUS.register(
            "grind",
            () -> IForgeMenuType.create((windowId, inventory, data) -> new GrindMenu(windowId, inventory, data.readBlockPos()))
    );

    private GrittyMenus() {
    }
}
