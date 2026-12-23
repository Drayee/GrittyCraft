package com.grittycraft.tool;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModularToolData {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final RegistryObject<DataComponentType<ToolPartsComponent>> TOOL_PARTS =
            DATA_COMPONENTS.register(
                    "tool_parts",
                    () -> DataComponentType.<ToolPartsComponent>builder()
                            .persistent(ToolPartsComponent.CODEC)
                            .networkSynchronized(ToolPartsComponent.STREAM_CODEC)
                            .cacheEncoding()
                            .build()
            );

    private ModularToolData() {
    }
}
