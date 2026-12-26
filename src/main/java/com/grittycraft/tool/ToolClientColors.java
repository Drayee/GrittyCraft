package com.grittycraft.tool;

import com.grittycraft.registry.GrittyItems;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

public final class ToolClientColors {
    private ToolClientColors() {
    }

    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) -> {
                    ToolPartsComponent parts = ModularToolItem.getParts(stack);
                    return switch (tintIndex) {
                        case 0 -> parts.handleMaterial().color();
                        case 1 -> parts.headMaterial().color();
                        case 2 -> parts.bindingMaterial().color();
                        default -> 0xFFFFFFFF;
                    };
                },
                GrittyItems.MODULAR_AXE.get(),
                GrittyItems.MODULAR_SHOVEL.get(),
                GrittyItems.MODULAR_PICKAXE.get(),
                GrittyItems.MODULAR_HOE.get(),
                GrittyItems.MODULAR_SPEAR.get(),
                GrittyItems.MODULAR_DAGGER.get(),
                GrittyItems.MODULAR_HAMMER.get()
        );
        event.register(
                (stack, tintIndex) -> Blades.getMaterial(stack).color(),
                GrittyItems.AXE_BLADE.get(),
                GrittyItems.SHOVEL_BLADE.get(),
                GrittyItems.PICKAXE_BLADE.get(),
                GrittyItems.HOE_BLADE.get(),
                GrittyItems.SPEAR_BLADE.get(),
                GrittyItems.DAGGER_BLADE.get(),
                GrittyItems.HAMMER_HEAD.get()
        );
        event.register(
                (stack, tintIndex) -> Handles.getMaterial(stack).color(),
                GrittyItems.SOFT_BRANCH.get()
        );
    }
}
