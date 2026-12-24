package com.grittycraft.tool;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModularToolData {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ToolPartsComponent>> TOOL_PARTS =
            DATA_COMPONENTS.register(
                    "tool_parts",
                    () -> DataComponentType.<ToolPartsComponent>builder()
                            .persistent(ToolPartsComponent.CODEC)
                            .networkSynchronized(ToolPartsComponent.STREAM_CODEC)
                            .cacheEncoding()
                            .build()
            );

    /** Material id of a blade item stack (see {@link Blades}); absent means flint. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> BLADE_MATERIAL =
            DATA_COMPONENTS.register(
                    "blade_material",
                    () -> DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ResourceLocation.STREAM_CODEC)
                            .cacheEncoding()
                            .build()
            );

    /** Material id of a handle item stack (see {@link Handles}); absent means branch. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> HANDLE_MATERIAL =
            DATA_COMPONENTS.register(
                    "handle_material",
                    () -> DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ResourceLocation.STREAM_CODEC)
                            .cacheEncoding()
                            .build()
            );

    private ModularToolData() {
    }
}
