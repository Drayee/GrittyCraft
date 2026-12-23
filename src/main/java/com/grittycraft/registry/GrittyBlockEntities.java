package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.workbench.AlloyWorkbenchBlockEntity;
import com.grittycraft.workbench.WorkbenchCatalog;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public final class GrittyBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GrittyCraft.MODID);

    public static final RegistryObject<BlockEntityType<DirtWorkbenchBlockEntity>> DIRT_WORKBENCH =
            BLOCK_ENTITIES.register("dirt_workbench", () -> {
                List<Block> validBlocks = new ArrayList<>();
                validBlocks.add(GrittyBlocks.DIRT_WORKBENCH.get());
                WorkbenchCatalog.allBlocks().forEach(holder -> {
                    if (holder != WorkbenchCatalog.ALLOY_WORKBENCH) {
                        validBlocks.add(holder.get());
                    }
                });
                return BlockEntityType.Builder
                        .of(DirtWorkbenchBlockEntity::new, validBlocks.toArray(Block[]::new))
                        .build(null);
            });

    public static final RegistryObject<BlockEntityType<AlloyWorkbenchBlockEntity>> ALLOY_WORKBENCH =
            BLOCK_ENTITIES.register("alloy_workbench", () -> BlockEntityType.Builder
                    .of(AlloyWorkbenchBlockEntity::new, WorkbenchCatalog.ALLOY_WORKBENCH.get())
                    .build(null));

    private GrittyBlockEntities() {
    }
}
