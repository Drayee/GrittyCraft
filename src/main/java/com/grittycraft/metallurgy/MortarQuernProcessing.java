package com.grittycraft.metallurgy;

import com.grittycraft.GrittyCraft;
import com.grittycraft.processing.ProcessingCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Interactive crushing and grinding on Mortar ({@code mortar}) and Quern ({@code quern}):
 * <ul>
 *   <li>{@code calcite_ore} -> 3x {@code flux_powder}, {@code calcite_shard} -> 1x {@code flux_powder}</li>
 *   <li>{@code *_ore} -> 2x {@code *_shard} (with extra bonus shard chance on Quern)</li>
 *   <li>{@code raw_*} -> 2x {@code *_shard}</li>
 *   <li>{@code *_shard} (on Quern) -> 1x corresponding metal {@code *_powder}</li>
 *   <li>{@code slag} -> 1x {@code sand} + chance of trace {@code flux_powder}</li>
 * </ul>
 */
public final class MortarQuernProcessing {
    private static final Map<String, String> ORE_TO_METAL_POWDER = Map.ofEntries(
            Map.entry("hematite", "iron_powder"),
            Map.entry("magnetite", "iron_powder"),
            Map.entry("limonite", "iron_powder"),
            Map.entry("chalcopyrite", "copper_powder"),
            Map.entry("chalcocite", "copper_powder"),
            Map.entry("malachite", "copper_powder"),
            Map.entry("cassiterite", "tin_powder"),
            Map.entry("galena", "lead_powder"),
            Map.entry("sphalerite", "zinc_powder"),
            Map.entry("argentite", "silver_powder"),
            Map.entry("bauxite", "aluminum_powder"),
            Map.entry("pentlandite", "nickel_powder"),
            Map.entry("chromite", "chromium_powder"),
            Map.entry("wolframite", "tungsten_powder"),
            Map.entry("pyrolusite", "manganese_powder"),
            Map.entry("ilmenite", "titanium_powder")
    );

    private MortarQuernProcessing() {
    }

    public static boolean tryProcess(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        boolean isMortar = state.is(ProcessingCatalog.MORTAR.get());
        boolean isQuern = state.is(ProcessingCatalog.QUERN.get());
        if (!isMortar && !isQuern) {
            return false;
        }
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!GrittyCraft.MODID.equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        ItemStack result = resolveOutput(path, isQuern, level);
        if (result.isEmpty()) {
            return false;
        }
        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            Block.popResource(level, pos.above(), result);
            level.playSound(null, pos, isQuern ? SoundEvents.GRINDSTONE_USE : SoundEvents.STONE_HIT,
                    SoundSource.BLOCKS, 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        return true;
    }

    private static ItemStack resolveOutput(String path, boolean isQuern, Level level) {
        if ("calcite_ore".equals(path)) {
            return new ItemStack(FoundryCatalog.FLUX_POWDER.get(), isQuern ? 4 : 3);
        }
        if ("calcite_shard".equals(path)) {
            return new ItemStack(FoundryCatalog.FLUX_POWDER.get(), isQuern ? 2 : 1);
        }
        if ("slag".equals(path)) {
            return level.random.nextFloat() < 0.35F
                    ? new ItemStack(FoundryCatalog.FLUX_POWDER.get(), 1)
                    : new ItemStack(Items.GRAVEL, 1);
        }
        if (path.endsWith("_ore")) {
            String ore = path.substring(0, path.length() - 4);
            Item shard = BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, ore + "_shard")).orElse(Items.AIR);
            if (shard != Items.AIR) {
                int count = isQuern && level.random.nextFloat() < 0.40F ? 3 : 2;
                return new ItemStack(shard, count);
            }
        }
        if (path.startsWith("raw_")) {
            String ore = path.substring(4);
            Item shard = BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, ore + "_shard")).orElse(Items.AIR);
            if (shard != Items.AIR) {
                return new ItemStack(shard, isQuern ? 3 : 2);
            }
        }
        if (isQuern && path.endsWith("_shard")) {
            String ore = path.substring(0, path.length() - 6);
            String powderName = ORE_TO_METAL_POWDER.get(ore);
            if (powderName != null) {
                Item powder = BuiltInRegistries.ITEM.getOptional(
                        ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, powderName)).orElse(Items.AIR);
                if (powder != Items.AIR) {
                    return new ItemStack(powder, 1);
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
