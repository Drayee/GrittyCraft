package com.grittycraft.registry;

import com.grittycraft.multiblock.HatchBlockEntity;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.multiblock.MultiblockControllerBlockEntity;
import com.grittycraft.multiblock.MultiblockShellBlockEntity;
import com.grittycraft.workbench.AlloyWorkbenchBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * NeoForge capability registrations replacing the old Forge {@code getCapability} overrides.
 * <ul>
 *   <li>Alloy / metal workbenches: FE energy on the power-port faces, item handler on all faces.</li>
 *   <li>Multiblock controller (while formed): FE energy and item handler on all faces.</li>
 *   <li>Hatch / shell proxies: forward FE energy (HV power port) and item handler (item hatches)
 *       to the linked controller.</li>
 * </ul>
 */
public final class GrittyCapabilities {
    private GrittyCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, GrittyBlockEntities.ALLOY_WORKBENCH.get(),
                (be, side) -> be.isPowerPortSide(side) ? be.energyStorage() : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GrittyBlockEntities.ALLOY_WORKBENCH.get(),
                (be, side) -> be.itemHandler());

        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, GrittyBlockEntities.MULTIBLOCK_CONTROLLER.get(),
                (be, side) -> be.isFormed() ? be.energyStorage() : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GrittyBlockEntities.MULTIBLOCK_CONTROLLER.get(),
                (be, side) -> be.isFormed() ? be.itemStorage() : null);

        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, GrittyBlockEntities.MULTIBLOCK_HATCH.get(),
                (be, side) -> {
                    if (!be.getBlockState().is(MultiblockCatalog.HV_POWER_PORT.get())) {
                        return null;
                    }
                    MultiblockControllerBlockEntity controller = be.getController();
                    return controller != null ? controller.energyStorage() : null;
                });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GrittyBlockEntities.MULTIBLOCK_HATCH.get(),
                (be, side) -> {
                    if (!be.getBlockState().is(MultiblockCatalog.ITEM_INPUT_HATCH.get())
                            && !be.getBlockState().is(MultiblockCatalog.ITEM_OUTPUT_HATCH.get())) {
                        return null;
                    }
                    MultiblockControllerBlockEntity controller = be.getController();
                    return controller != null ? controller.itemStorage() : null;
                });

        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, GrittyBlockEntities.MULTIBLOCK_SHELL.get(),
                (be, side) -> {
                    if (!be.isEnergyPort()) {
                        return null;
                    }
                    MultiblockControllerBlockEntity controller = be.getController();
                    return controller != null ? controller.energyStorage() : null;
                });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GrittyBlockEntities.MULTIBLOCK_SHELL.get(),
                (be, side) -> {
                    if (!be.isItemHatch()) {
                        return null;
                    }
                    MultiblockControllerBlockEntity controller = be.getController();
                    return controller != null ? controller.itemStorage() : null;
                });
    }
}
