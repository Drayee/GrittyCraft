package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.multiblock.HatchBlockEntity;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.multiblock.MultiblockControllerBlockEntity;
import com.grittycraft.multiblock.MultiblockShellBlockEntity;
import com.grittycraft.station.ChoppingBlockEntity;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.wood.ModdedStumpBlockEntity;
import com.grittycraft.wood.ModdedWoodCatalog;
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChoppingBlockEntity>> CHOPPING_BLOCK =
            BLOCK_ENTITIES.register("chopping_block", () -> BlockEntityType.Builder
                    .of(
                            ChoppingBlockEntity::new,
                            StationCatalog.CHOPPING_BLOCK.get()
                    )
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ModdedStumpBlockEntity>> MODDED_STUMP =
            BLOCK_ENTITIES.register("modded_stump", () -> BlockEntityType.Builder
                    .of(
                            ModdedStumpBlockEntity::new,
                            ModdedWoodCatalog.MODDED_STUMP.get()
                    )
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.metallurgy.FoundryFaucetBlockEntity>> FOUNDRY_FAUCET =
            BLOCK_ENTITIES.register("foundry_faucet", () -> BlockEntityType.Builder
                    .of(com.grittycraft.metallurgy.FoundryFaucetBlockEntity::new,
                            com.grittycraft.metallurgy.FoundryCatalog.FOUNDRY_FAUCET.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.metallurgy.MoltenChannelBlockEntity>> MOLTEN_CHANNEL =
            BLOCK_ENTITIES.register("molten_channel", () -> BlockEntityType.Builder
                    .of(com.grittycraft.metallurgy.MoltenChannelBlockEntity::new,
                            com.grittycraft.metallurgy.FoundryCatalog.MOLTEN_CHANNEL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.metallurgy.MoltenPipeBlockEntity>> MOLTEN_PIPE =
            BLOCK_ENTITIES.register("molten_pipe", () -> BlockEntityType.Builder
                    .of(com.grittycraft.metallurgy.MoltenPipeBlockEntity::new,
                            com.grittycraft.metallurgy.FoundryCatalog.MOLTEN_PIPE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.metallurgy.MoltenTankBlockEntity>> MOLTEN_TANK =
            BLOCK_ENTITIES.register("molten_tank", () -> BlockEntityType.Builder
                    .of(com.grittycraft.metallurgy.MoltenTankBlockEntity::new,
                            com.grittycraft.metallurgy.FoundryCatalog.MOLTEN_TANK.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.metallurgy.CastingBlockEntity>> CASTING_BLOCK =
            BLOCK_ENTITIES.register("casting_block", () -> BlockEntityType.Builder
                    .of(com.grittycraft.metallurgy.CastingBlockEntity::new,
                            com.grittycraft.metallurgy.FoundryCatalog.CASTING_TABLE.get(),
                            com.grittycraft.metallurgy.FoundryCatalog.CASTING_BASIN.get(),
                            com.grittycraft.metallurgy.FoundryCatalog.SAND_CASTING_BOX.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.metallurgy.ContinuousCasterBlockEntity>> CONTINUOUS_CASTER =
            BLOCK_ENTITIES.register("continuous_caster", () -> BlockEntityType.Builder
                    .of(com.grittycraft.metallurgy.ContinuousCasterBlockEntity::new,
                            com.grittycraft.metallurgy.FoundryCatalog.CONTINUOUS_CASTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.cooking.CrucibleBlockEntity>> CRUCIBLE =
            BLOCK_ENTITIES.register("crucible", () -> BlockEntityType.Builder
                    .of(com.grittycraft.cooking.CrucibleBlockEntity::new,
                            com.grittycraft.cooking.CookingCatalog.CRUCIBLE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.station.SimpleFurnaceBlockEntity>> SIMPLE_FURNACE =
            BLOCK_ENTITIES.register("simple_furnace", () -> BlockEntityType.Builder
                    .of(com.grittycraft.station.SimpleFurnaceBlockEntity::new,
                            StationCatalog.MUD_BRICK_FURNACE.get(),
                            StationCatalog.STONE_BRICK_FURNACE.get(),
                            StationCatalog.SANDSTONE_BRICK_FURNACE.get(),
                            StationCatalog.BRICK_FURNACE.get(),
                            StationCatalog.OBSIDIAN_FURNACE.get(),
                            StationCatalog.BASALT_FURNACE.get(),
                            StationCatalog.TIN_FURNACE.get(),
                            StationCatalog.LEAD_FURNACE.get(),
                            StationCatalog.COPPER_FURNACE.get(),
                            StationCatalog.BRASS_FURNACE.get(),
                            StationCatalog.BRONZE_FURNACE.get(),
                            StationCatalog.ALUMINUM_FURNACE.get(),
                            StationCatalog.IRON_FURNACE.get(),
                            StationCatalog.NICKEL_FURNACE.get(),
                            StationCatalog.STEEL_FURNACE.get(),
                            StationCatalog.STAINLESS_STEEL_FURNACE.get(),
                            StationCatalog.TITANIUM_FURNACE.get(),
                            StationCatalog.TUNGSTEN_STEEL_FURNACE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.worldgen.ProspectorBlockEntity>> ORE_PROSPECTOR =
            BLOCK_ENTITIES.register("ore_prospector", () -> BlockEntityType.Builder
                    .of(com.grittycraft.worldgen.ProspectorBlockEntity::new,
                            GrittyBlocks.ORE_PROSPECTOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.station.TableStorageBlockEntity>> TABLE_STORAGE =
            BLOCK_ENTITIES.register("table_storage", () -> {
                List<Block> tables = new ArrayList<>();
                for (var holder : com.grittycraft.station.FurnitureCatalog.allBlocks()) {
                    Block b = holder.get();
                    if (b instanceof com.grittycraft.station.FurnitureCatalog.WoodenTableBlock
                            || b instanceof com.grittycraft.station.FurnitureCatalog.WorkTableBlock) {
                        tables.add(b);
                    }
                }
                return BlockEntityType.Builder
                        .of(com.grittycraft.station.TableStorageBlockEntity::new, tables.toArray(Block[]::new))
                        .build(null);
            });

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.machine.SeedExtractorBlockEntity>> SEED_EXTRACTOR =
            BLOCK_ENTITIES.register("seed_extractor", () -> BlockEntityType.Builder
                    .of(com.grittycraft.machine.SeedExtractorBlockEntity::new,
                            com.grittycraft.station.FurnitureCatalog.SEED_EXTRACTOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.machine.WoodDisassemblerBlockEntity>> WOOD_DISASSEMBLER =
            BLOCK_ENTITIES.register("wood_disassembler", () -> BlockEntityType.Builder
                    .of(com.grittycraft.machine.WoodDisassemblerBlockEntity::new,
                            com.grittycraft.station.FurnitureCatalog.WOOD_DISASSEMBLER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.grittycraft.machine.GlueMakerBlockEntity>> GLUE_MAKER =
            BLOCK_ENTITIES.register("glue_maker", () -> BlockEntityType.Builder
                    .of(com.grittycraft.machine.GlueMakerBlockEntity::new,
                            com.grittycraft.station.FurnitureCatalog.GLUE_MAKER.get())
                    .build(null));

    private GrittyBlockEntities() {
    }
}
