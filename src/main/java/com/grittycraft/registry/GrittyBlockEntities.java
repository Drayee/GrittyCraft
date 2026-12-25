package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.multiblock.HatchBlockEntity;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.multiblock.MultiblockControllerBlockEntity;
import com.grittycraft.multiblock.MultiblockShellBlockEntity;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.workbench.AlloyWorkbenchBlockEntity;
import com.grittycraft.workbench.WorkbenchCatalog;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class GrittyBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GrittyCraft.MODID);

    private static Set<DeferredHolder<Block, Block>> poweredWorkbenches() {
        return Set.of(
                WorkbenchCatalog.COPPER_WORKBENCH,
                WorkbenchCatalog.TIN_WORKBENCH,
                WorkbenchCatalog.BRONZE_WORKBENCH,
                WorkbenchCatalog.IRON_WORKBENCH,
                WorkbenchCatalog.STEEL_WORKBENCH,
                WorkbenchCatalog.BRASS_WORKBENCH,
                WorkbenchCatalog.SILVER_WORKBENCH,
                WorkbenchCatalog.GOLD_WORKBENCH,
                WorkbenchCatalog.LEAD_WORKBENCH,
                WorkbenchCatalog.NICKEL_WORKBENCH,
                WorkbenchCatalog.ALLOY_WORKBENCH
        );
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DirtWorkbenchBlockEntity>> DIRT_WORKBENCH =
            BLOCK_ENTITIES.register("dirt_workbench", () -> {
                Set<DeferredHolder<Block, Block>> powered = poweredWorkbenches();
                List<Block> validBlocks = new ArrayList<>();
                validBlocks.add(GrittyBlocks.DIRT_WORKBENCH.get());
                WorkbenchCatalog.allBlocks().forEach(holder -> {
                    if (!powered.contains(holder)) {
                        validBlocks.add(holder.get());
                    }
                });
                return BlockEntityType.Builder
                        .of(DirtWorkbenchBlockEntity::new, validBlocks.toArray(Block[]::new))
                        .build(null);
            });

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloyWorkbenchBlockEntity>> ALLOY_WORKBENCH =
            BLOCK_ENTITIES.register("alloy_workbench", () -> {
                List<Block> powered = new ArrayList<>();
                poweredWorkbenches().forEach(holder -> powered.add(holder.get()));
                return BlockEntityType.Builder
                        .of(AlloyWorkbenchBlockEntity::new, powered.toArray(Block[]::new))
                        .build(null);
            });

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MultiblockControllerBlockEntity>> MULTIBLOCK_CONTROLLER =
            BLOCK_ENTITIES.register("multiblock_controller", () -> BlockEntityType.Builder
                    .of(
                            MultiblockControllerBlockEntity::new,
                            StationCatalog.COKE_OVEN_CONTROLLER.get(),
                            StationCatalog.BLAST_FURNACE_CONTROLLER.get(),
                            MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get()
                    )
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HatchBlockEntity>> MULTIBLOCK_HATCH =
            BLOCK_ENTITIES.register("multiblock_hatch", () -> BlockEntityType.Builder
                    .of(
                            HatchBlockEntity::new,
                            MultiblockCatalog.ITEM_INPUT_HATCH.get(),
                            MultiblockCatalog.ITEM_OUTPUT_HATCH.get(),
                            MultiblockCatalog.HV_POWER_PORT.get()
                    )
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MultiblockShellBlockEntity>> MULTIBLOCK_SHELL =
            BLOCK_ENTITIES.register("multiblock_shell", () -> BlockEntityType.Builder
                    .of(
                            MultiblockShellBlockEntity::new,
                            MultiblockCatalog.MULTIBLOCK_SHELL.get()
                    )
                    .build(null));

    private GrittyBlockEntities() {
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.worldgen.ProspectorBlockEntity>> ORE_PROSPECTOR =
            BLOCK_ENTITIES.register("ore_prospector", () -> BlockEntityType.Builder
                    .of(com.grittycraft.worldgen.ProspectorBlockEntity::new,
                            GrittyBlocks.ORE_PROSPECTOR.get())
                    .build(null));
}
