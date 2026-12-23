package com.grittycraft.tool;

import com.grittycraft.registry.GrittyItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ToolPartItems {
    public static final int GRID_SIZE = 9;
    public static final int EXTRA_START = 9;

    private record PartMapping(ToolPartType partType, ResourceLocation materialId) {
    }

    private static final List<Map.Entry<Supplier<? extends Item>, PartMapping>> ENTRIES = List.of(
            Map.entry(GrittyItems.AXE_BLADE, new PartMapping(ToolPartType.HEAD, ToolMaterials.FLINT_ID)),
            Map.entry(GrittyItems.SHOVEL_BLADE, new PartMapping(ToolPartType.HEAD, ToolMaterials.FLINT_ID)),
            Map.entry(GrittyItems.SPEAR_BLADE, new PartMapping(ToolPartType.HEAD, ToolMaterials.FLINT_ID)),
            Map.entry(GrittyItems.DAGGER_BLADE, new PartMapping(ToolPartType.HEAD, ToolMaterials.FLINT_ID)),
            Map.entry(GrittyItems.BRANCH, new PartMapping(ToolPartType.HANDLE, ToolMaterials.BRANCH_ID)),
            Map.entry(GrittyItems.GRASS_ROPE, new PartMapping(ToolPartType.BINDING, ToolMaterials.GRASS_ROPE_ID))
    );

    private ToolPartItems() {
    }

    private static ResourceLocation findMaterial(ItemStack stack, ToolPartType partType) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        for (Map.Entry<Supplier<? extends Item>, PartMapping> entry : ENTRIES) {
            PartMapping mapping = entry.getValue();
            if (mapping.partType() == partType && entry.getKey().get() == item) {
                return mapping.materialId();
            }
        }
        return null;
    }

    public static void applyPartsFromInputs(ItemStack result, List<ItemStack> activeInputs) {
        if (!(result.getItem() instanceof ModularToolItem modularTool)) {
            return;
        }
        ResourceLocation head = null;
        ResourceLocation handle = null;
        ResourceLocation binding = null;

        int gridLimit = Math.min(GRID_SIZE, activeInputs.size());
        for (int i = 0; i < gridLimit; i++) {
            ItemStack stack = activeInputs.get(i);
            if (head == null) {
                head = findMaterial(stack, ToolPartType.HEAD);
            }
            if (handle == null) {
                handle = findMaterial(stack, ToolPartType.HANDLE);
            }
        }

        for (int i = EXTRA_START; i < activeInputs.size(); i++) {
            if (binding == null) {
                binding = findMaterial(activeInputs.get(i), ToolPartType.BINDING);
            }
        }

        ToolPartsComponent parts = new ToolPartsComponent(
                head != null ? head : ToolMaterials.FLINT_ID,
                handle != null ? handle : ToolMaterials.BRANCH_ID,
                binding != null ? binding : ToolMaterials.GRASS_ROPE_ID
        );
        ModularToolStats.applyToStack(result, modularTool.toolType(), parts);
    }
}
