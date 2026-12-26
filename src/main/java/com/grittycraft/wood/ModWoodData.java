package com.grittycraft.wood;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Data component storing the external mod wood species id (e.g. {@code biomesoplenty:redwood})
 * on universal tinted wooden parts, stumps, and workbenches.
 */
public final class ModWoodData {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> WOOD_ID =
            DATA_COMPONENTS.register("wood_id", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .build());

    private ModWoodData() {
    }

    public static ResourceLocation getWoodId(ItemStack stack) {
        return stack.get(WOOD_ID.get());
    }

    public static ItemStack withWood(ItemStack stack, ResourceLocation woodId) {
        if (woodId != null) {
            stack.set(WOOD_ID.get(), woodId);
        }
        return stack;
    }
}
