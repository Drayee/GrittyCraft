package com.grittycraft.metallurgy;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Objects;

/**
 * Definition and registry handles for one molten metal (or molten slag) fluid.
 * Uses Tinkers'-style units: 1 ingot = 144 mB, 1 nugget = 16 mB, 1 block = 1296 mB.
 */
public final class MoltenMetal {
    public static final int INGOT_MB = 144;
    public static final int NUGGET_MB = 16;
    public static final int PLATE_MB = 144;
    public static final int BLADE_MB = 288;
    public static final int BLOCK_MB = 1296;
    public static final int SHARD_MB = 48;
    public static final int RAW_ORE_MB = 96;
    public static final int ORE_BLOCK_MB = 192;
    public static final int POWDER_MB = 144;
    public static final int SLAG_BLOCK_MB = 576;

    private final String id;
    private final String displayName;
    private final int color; // ARGB e.g. 0xFFE07A3A
    private final int temperature; // Kelvin
    private final boolean alloy;
    private final boolean slag;
    private final DeferredHolder<FluidType, FluidType> fluidType;
    private final DeferredHolder<Fluid, BaseFlowingFluid.Source> still;
    private final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
    private final DeferredHolder<Block, LiquidBlock> liquidBlock;
    private BaseFlowingFluid.Properties properties;

    public MoltenMetal(String id, String displayName, int color, int temperature, boolean alloy, boolean slag) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.temperature = temperature;
        this.alloy = alloy;
        this.slag = slag;
        String fluidName = "molten_" + id;

        this.fluidType = MoltenMetalCatalog.FLUID_TYPES.register(fluidName, () -> new FluidType(
                FluidType.Properties.create()
                        .descriptionId("fluid." + GrittyCraft.MODID + "." + fluidName)
                        .density(2400)
                        .viscosity(4500)
                        .temperature(temperature)
                        .lightLevel(slag ? 8 : 13)
                        .canSwim(false)
                        .canDrown(true)
                        .canExtinguish(false)
                        .canConvertToSource(false)
                        .supportsBoating(false)
                        .motionScale(0.0023333333333333335D)
                        .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                        .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
        ));
        this.still = MoltenMetalCatalog.FLUIDS.register(fluidName,
                () -> new BaseFlowingFluid.Source(getProperties()));
        this.flowing = MoltenMetalCatalog.FLUIDS.register("flowing_" + fluidName,
                () -> new BaseFlowingFluid.Flowing(getProperties()));
        this.liquidBlock = GrittyBlocks.BLOCKS.register(fluidName,
                () -> new MoltenLiquidBlock(this.still.get(),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA).noLootTable(),
                        this.temperature));
    }

    /**
     * LiquidBlock that inherits full lava behavior (fire damage, ignition, viscous drag,
     * lava pop particles & sounds) with damage and burn duration scaled by fluid temperature.
     */
    public static final class MoltenLiquidBlock extends LiquidBlock {
        private final int temperature;
        private final float lavaDamage;
        private final int igniteSeconds;

        public MoltenLiquidBlock(FlowingFluid fluid, BlockBehaviour.Properties properties, int temperature) {
            super(fluid, properties);
            this.temperature = temperature;
            this.lavaDamage = Math.max(2.0F, Math.round(temperature / 250.0F * 2.0F) / 2.0F);
            this.igniteSeconds = Math.max(5, temperature / 100);
        }

        public int getTemperature() {
            return this.temperature;
        }

        public float getLavaDamage() {
            return this.lavaDamage;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!entity.fireImmune()) {
                entity.igniteForSeconds(this.igniteSeconds);
                if (entity.hurt(level.damageSources().lava(), this.lavaDamage)) {
                    entity.playSound(SoundEvents.GENERIC_BURN, 0.4F, 2.0F + level.random.nextFloat() * 0.4F);
                }
            }
            entity.makeStuckInBlock(state, new Vec3(0.5D, 0.4D, 0.5D));
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            BlockPos above = pos.above();
            if (level.getBlockState(above).isAir() && !level.getBlockState(above).isSolidRender(level, above)) {
                if (random.nextInt(100) == 0) {
                    double px = pos.getX() + random.nextDouble();
                    double py = pos.getY() + 1.0;
                    double pz = pos.getZ() + random.nextDouble();
                    level.addParticle(ParticleTypes.LAVA, px, py, pz, 0.0, 0.0, 0.0);
                    level.playLocalSound(px, py, pz, SoundEvents.LAVA_POP, SoundSource.BLOCKS,
                            0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
                }
                if (random.nextInt(200) == 0) {
                    level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), SoundEvents.LAVA_AMBIENT,
                            SoundSource.BLOCKS, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
                }
            }
        }
    }

    private BaseFlowingFluid.Properties getProperties() {
        if (this.properties == null) {
            this.properties = new BaseFlowingFluid.Properties(this.fluidType, this.still, this.flowing)
                    .block(this.liquidBlock)
                    .slopeFindDistance(3)
                    .levelDecreasePerBlock(2)
                    .tickRate(25);
        }
        return this.properties;
    }

    public Block fluidBlock() {
        return this.liquidBlock.get();
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public int color() {
        return this.color;
    }

    public int temperature() {
        return this.temperature;
    }

    public boolean isAlloy() {
        return this.alloy;
    }

    public boolean isSlag() {
        return this.slag;
    }

    public ResourceLocation stillId() {
        return this.still.getId();
    }

    public FluidType fluidType() {
        return this.fluidType.get();
    }

    public Fluid stillFluid() {
        return this.still.get();
    }

    public Fluid flowingFluid() {
        return this.flowing.get();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MoltenMetal other)) return false;
        return Objects.equals(this.id, other.id);
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }
}
