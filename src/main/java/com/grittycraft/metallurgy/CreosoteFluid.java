package com.grittycraft.metallurgy;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Registers the {@code grittycraft:creosote} fluid bound to {@code textures/block/fluid/creosote_still.png}.
 */
public final class CreosoteFluid {
    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "block/fluid/creosote_still");
    public static final int COLOR = 0xFF3A281A;

    public static final DeferredHolder<FluidType, FluidType> FLUID_TYPE = MoltenMetalCatalog.FLUID_TYPES.register(
            "creosote",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid." + GrittyCraft.MODID + ".creosote")
                    .density(1100)
                    .viscosity(1800)
                    .temperature(320)
                    .canSwim(true)
                    .canDrown(true)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY))
    );

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> STILL = MoltenMetalCatalog.FLUIDS.register(
            "creosote",
            () -> new BaseFlowingFluid.Source(getProperties())
    );

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = MoltenMetalCatalog.FLUIDS.register(
            "flowing_creosote",
            () -> new BaseFlowingFluid.Flowing(getProperties())
    );

    public static final DeferredHolder<net.minecraft.world.level.block.Block, LiquidBlock> BLOCK = GrittyBlocks.BLOCKS.register(
            "creosote",
            () -> new LiquidBlock(STILL.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable())
    );

    private static BaseFlowingFluid.Properties properties;

    private CreosoteFluid() {
    }

    private static BaseFlowingFluid.Properties getProperties() {
        if (properties == null) {
            properties = new BaseFlowingFluid.Properties(FLUID_TYPE, STILL, FLOWING)
                    .bucket(FoundryCatalog.CREOSOTE_BUCKET)
                    .block(BLOCK)
                    .slopeFindDistance(4)
                    .levelDecreasePerBlock(1)
                    .tickRate(15);
        }
        return properties;
    }

    public static void init() {
        // Trigger static initialization.
    }
}
