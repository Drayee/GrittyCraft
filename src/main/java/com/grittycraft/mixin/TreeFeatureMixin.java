package com.grittycraft.mixin;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.StumpCatalog;
import com.grittycraft.wood.ModWoodRegistry;
import com.grittycraft.wood.ModdedStumpBlockEntity;
import com.grittycraft.wood.ModdedWoodCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the bottom-most trunk log(s) of every generated or sapling-grown tree
 * with the matching species tree stump block from {@link StumpCatalog} (e.g. {@code oak_stump}).
 */
@Mixin(TreeFeature.class)
public abstract class TreeFeatureMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void grittycraft$replaceBaseWithStump(FeaturePlaceContext<TreeConfiguration> context,
                                                  CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int replaced = 0;

        // Check origin and immediate neighbors (y=0..1) to cover 1x1 trees, 2x2 mega trees, and offset trunks
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    BlockPos base = origin.offset(dx, dy, dz);
                    BlockState baseState = level.getBlockState(base);
                    if (!baseState.is(BlockTags.LOGS)) {
                        continue;
                    }
                    // Only replace logs that sit directly on non-log ground and support another log above
                    if (!level.getBlockState(base.below()).is(BlockTags.LOGS)
                            && level.getBlockState(base.above()).is(BlockTags.LOGS)) {
                        Block stump = StumpCatalog.forLog(baseState);
                        if (stump != null) {
                            level.setBlock(base, stump.defaultBlockState(), Block.UPDATE_ALL);
                            replaced++;
                        } else {
                            ModWoodRegistry.ModWoodEntry modWood = ModWoodRegistry.forLog(baseState);
                            if (modWood != null) {
                                level.setBlock(base, ModdedWoodCatalog.MODDED_STUMP.get().defaultBlockState(), Block.UPDATE_ALL);
                                if (level.getBlockEntity(base) instanceof ModdedStumpBlockEntity be) {
                                    be.setWoodId(modWood.id());
                                }
                                replaced++;
                            }
                        }
                        break;
                    }
                }
            }
        }
        if (replaced > 0) {
            GrittyCraft.LOGGER.debug("[TreeStump] replaced {} log(s) at {}", replaced, origin);
        }
    }
}
