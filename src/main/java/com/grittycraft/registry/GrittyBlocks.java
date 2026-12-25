package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.block.DirtWorkbenchBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class GrittyBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, GrittyCraft.MODID);

    public static final DeferredHolder<Block, Block> DIRT_WORKBENCH = BLOCKS.register(
            "dirt_workbench",
            () -> new DirtWorkbenchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.8F)
                    .sound(SoundType.GRAVEL))
    );

    public static final DeferredHolder<Block, Block> ORE_PROSPECTOR = BLOCKS.register(
            "ore_prospector",
            () -> new com.grittycraft.worldgen.ProspectorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion())
    );

    private GrittyBlocks() {
    }
}
