package com.grittycraft.worldgen;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GrittyFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, GrittyCraft.MODID);

    public static final DeferredHolder<Feature<?>, OreVeinFeature> ORE_VEIN =
            FEATURES.register("ore_vein", () -> new OreVeinFeature(NoneFeatureConfiguration.CODEC));

    private GrittyFeatures() {
    }
}
