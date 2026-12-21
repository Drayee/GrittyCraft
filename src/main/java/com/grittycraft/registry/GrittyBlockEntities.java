package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.block.DirtWorkbenchBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class GrittyBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GrittyCraft.MODID);

    public static final RegistryObject<BlockEntityType<DirtWorkbenchBlockEntity>> DIRT_WORKBENCH =
            BLOCK_ENTITIES.register("dirt_workbench", () -> BlockEntityType.Builder
                    .of(DirtWorkbenchBlockEntity::new, GrittyBlocks.DIRT_WORKBENCH.get())
                    .build(null));

    private GrittyBlockEntities() {
    }
}
