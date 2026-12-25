package com.grittycraft.worldgen;

import com.grittycraft.logic.BlockStackLimit;
import com.grittycraft.logic.HungerMechanics;
import com.grittycraft.material.ByproductCatalog;
import com.grittycraft.processing.CraftingToolCatalog;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.wood.ModWoodRegistry;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adds {@code /grittyvein} to locate the nearest ore vein region around the caller,
 * and {@code /grittyvein audit} to verify all GrittyCraft progression invariants.
 */
public final class OreVeinCommands {
    private OreVeinCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("grittyvein")
                .executes(ctx -> locateNearest(ctx.getSource()))
                .then(Commands.literal("audit").executes(ctx -> runAudit(ctx.getSource())))
                .then(Commands.literal("survey").executes(ctx -> runSurvey(ctx.getSource())))
                .then(Commands.literal("sizes").executes(ctx -> runSizes(ctx.getSource())))
                .then(Commands.literal("test_prospector").executes(ctx -> runTestProspector(ctx.getSource()))));
    }

    private static int runTestProspector(CommandSourceStack source) {
        if (!(source.getEntity() instanceof net.minecraft.world.entity.player.Player player)) {
            source.sendFailure(Component.literal("必须由玩家执行"));
            return 0;
        }
        net.minecraft.core.BlockPos pos = player.blockPosition();
        net.minecraft.world.level.block.state.BlockState state = source.getLevel().getBlockState(pos);
        if (!(state.getBlock() instanceof com.grittycraft.worldgen.ProspectorBlock)) {
            source.getLevel().setBlock(pos, com.grittycraft.registry.GrittyBlocks.ORE_PROSPECTOR.get().defaultBlockState(), 3);
            state = source.getLevel().getBlockState(pos);
        }
        return com.grittycraft.worldgen.ProspectorBlock.startScan(state, source.getLevel(), pos, player) ? 1 : 0;
    }

    private static int runSizes(CommandSourceStack source) {
        long seed = source.getLevel().getSeed();
        for (OreVeinDefinitions.VeinType type : OreVeinDefinitions.VEINS) {
            int count = 0, min = Integer.MAX_VALUE, max = 0, giant = 0, maxBranches = 0;
            long sum = 0;
            for (int rx = -10; rx < 10; rx++) {
                for (int rz = -10; rz < 10; rz++) {
                    OreVeinDefinitions.PlacedVein v = OreVeinDefinitions.getVein(seed, rx, rz, type);
                    if (v == null) continue;
                    OreVeinFeature.VeinPlan plan = OreVeinFeature.plan(v);
                    count++;
                    sum += plan.targetBlocks();
                    min = Math.min(min, plan.targetBlocks());
                    max = Math.max(max, plan.targetBlocks());
                    if (plan.giant()) giant++;
                    maxBranches = Math.max(maxBranches, plan.mainBranches() + plan.extraBranchBudget());
                }
            }
            final int fCount = count, fMin = min, fMax = max, fAvg = count == 0 ? 0 : (int) (sum / count);
            final int fBranches = maxBranches, fGiant = giant;
            final OreVeinDefinitions.VeinType fType = type;
            source.sendSuccess(() -> Component.literal(String.format(
                    "[矿脉规模] %s: 出现 %d/400 区域 | 目标 %d~%d (均值 %d) | 最多 %d 枝 | 巨脉 %d",
                    fType.displayName(), fCount, fCount == 0 ? 0 : fMin, fMax,
                    fAvg, fBranches, fGiant)), false);
        }
        return 1;
    }

    private static int runSurvey(CommandSourceStack source) {
        if (!(source.getEntity() instanceof net.minecraft.world.entity.player.Player player)) {
            source.sendFailure(Component.literal("必须由玩家执行"));
            return 0;
        }
        com.grittycraft.worldgen.ProspectorScan.scan(player.level(), player.blockPosition(), player);
        return 1;
    }

    private static int locateNearest(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        int rx = OreVeinDefinitions.toRegionCoord(pos.getX() >> 4);
        int rz = OreVeinDefinitions.toRegionCoord(pos.getZ() >> 4);
        long seed = level.getSeed();

        OreVeinDefinitions.PlacedVein best = null;
        double bestDist2 = Double.MAX_VALUE;
        for (int drx = -2; drx <= 2; drx++) {
            for (int drz = -2; drz <= 2; drz++) {
                for (OreVeinDefinitions.PlacedVein vein : OreVeinDefinitions.getVeinsForRegion(
                        seed, rx + drx, rz + drz)) {
                    double dx = vein.centerX() - pos.getX();
                    double dz = vein.centerZ() - pos.getZ();
                    double d2 = dx * dx + dz * dz;
                    if (d2 < bestDist2) {
                        bestDist2 = d2;
                        best = vein;
                    }
                }
            }
        }

        if (best == null) {
            source.sendFailure(Component.literal("附近 5x5 区域内未检测到矿脉"));
            return 0;
        }

        final OreVeinDefinitions.PlacedVein found = best;
        int dist = (int) Math.round(Math.sqrt(bestDist2));
        String ores = found.type().displayName()
                + " | 矿石: " + found.type().stoneOre()
                + " / " + found.type().deepslateOre()
                + " | 核心: " + (found.type().rawBlock() == null ? "矿石" : found.type().rawBlock())
                + " | 规模: " + found.type().minBlocks() + "-" + found.type().maxBlocks()
                + " 块, 最多 " + found.type().maxBranches() + " 枝"
                + " (巨脉 " + OreVeinDefinitions.GIANT_MIN_BLOCKS + "-" + OreVeinDefinitions.GIANT_MAX_BLOCKS + " 块 / "
                + OreVeinDefinitions.GIANT_MAX_BRANCHES + " 枝)";
        source.sendSuccess(() -> Component.literal(String.format(
                "最近矿脉: %s | 中心: (%d, %d, %d) | 水平距离: %d 格 | 高度: Y %d..%d | %s",
                found.type().displayName(),
                found.centerX(), found.centerY(), found.centerZ(),
                dist, found.type().minY(), found.type().maxY(), ores
        )), false);
        return 1;
    }

    public static int runAudit(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        RecipeManager rm = level.getRecipeManager();

        // 1. Check all CraftingToolCatalog tools have recipes
        Set<ResourceLocation> recipeOutputs = new HashSet<>();
        for (RecipeHolder<?> holder : rm.getRecipes()) {
            ItemStack out = holder.value().getResultItem(level.registryAccess());
            if (!out.isEmpty()) {
                recipeOutputs.add(BuiltInRegistries.ITEM.getKey(out.getItem()));
            }
        }
        int missingTools = 0;
        StringBuilder missingNames = new StringBuilder();
        for (String toolId : CraftingToolCatalog.TOOLS.keySet()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("grittycraft", toolId);
            if (!recipeOutputs.contains(id)) {
                missingTools++;
                if (missingNames.length() > 0) missingNames.append(", ");
                missingNames.append(toolId);
            }
        }

        // 2. Check all BlockItems capped to <= 8
        int blockItems = 0;
        int overCap = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof BlockItem) {
                blockItems++;
                if (item.getDefaultInstance().getMaxStackSize() > BlockStackLimit.MAX_BLOCK_STACK) {
                    overCap++;
                }
            }
        }

        // 3. Check HungerMechanics mixin active
        FoodData probe = new FoodData();
        probe.addExhaustion(1.0F);
        float actualExhaustion = probe.getExhaustionLevel();
        boolean hungerOk = Math.abs(actualExhaustion - HungerMechanics.EXHAUSTION_MULTIPLIER) < 0.001F;

        // 4. Sample 10x10 region grid for ore veins
        Map<String, Integer> veinCounts = new LinkedHashMap<>();
        int totalVeins = 0;
        for (int rx = -5; rx < 5; rx++) {
            for (int rz = -5; rz < 5; rz++) {
                for (OreVeinDefinitions.PlacedVein v : OreVeinDefinitions.getVeinsForRegion(level.getSeed(), rx, rz)) {
                    totalVeins++;
                    veinCounts.merge(v.type().id(), 1, Integer::sum);
                }
            }
        }

        // 5. Check sieve recipes cover all 20 ore shards + 9 byproducts
        int gcSieveCount = 0;
        int exSieveCount = 0;
        for (RecipeHolder<?> holder : rm.getRecipes()) {
            ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType());
            if (typeId != null) {
                if ("grittycraft:sieve".equals(typeId.toString())) gcSieveCount++;
                else if ("exdeorum:sieve".equals(typeId.toString())) exSieveCount++;
            }
        }
        int missingShards = 0;
        for (String oreId : ProcessingCatalog.ORE_VEIN_IDS) {
            if (!recipeOutputs.contains(ResourceLocation.fromNamespaceAndPath("grittycraft", oreId + "_shard"))) {
                missingShards++;
            }
        }
        int missingByproducts = 0;
        for (var entry : ByproductCatalog.entries()) {
            if (!recipeOutputs.contains(BuiltInRegistries.ITEM.getKey(entry.getValue().get()))) {
                missingByproducts++;
            }
        }

        // 6. Mod wood count
        int modWoods = ModWoodRegistry.all().size();

        // 7. Foundry & molten metallurgy end-to-end self-test
        int moltenCount = com.grittycraft.metallurgy.MoltenMetalCatalog.all().size();
        var alloyBuf = new com.grittycraft.metallurgy.MultiFluidBuffer(4000, () -> {});
        alloyBuf.addMolten(com.grittycraft.metallurgy.MoltenMetalCatalog.COPPER, 108,
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        alloyBuf.addMolten(com.grittycraft.metallurgy.MoltenMetalCatalog.TIN, 36,
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        boolean alloyOk = alloyBuf.tryAlloy(950)
                && alloyBuf.getAmountOf(com.grittycraft.metallurgy.MoltenMetalCatalog.TIN_BRONZE) == 144;
        boolean castOk = !com.grittycraft.metallurgy.MoltenMetalCatalog.resolveCastOutput(
                com.grittycraft.metallurgy.MoltenMetalCatalog.IRON, "ingot").isEmpty()
                && !com.grittycraft.metallurgy.MoltenMetalCatalog.resolveCastOutput(
                com.grittycraft.metallurgy.MoltenMetalCatalog.TIN_BRONZE, "axe_blade").isEmpty()
                && !com.grittycraft.metallurgy.MoltenMetalCatalog.resolveCastOutput(
                com.grittycraft.metallurgy.MoltenMetalCatalog.SLAG, "block").isEmpty();
        int missingFoundry = 0;
        for (var holder : com.grittycraft.metallurgy.FoundryCatalog.allItems()) {
            ResourceLocation fid = BuiltInRegistries.ITEM.getKey(holder.get());
            String p = fid.getPath();
            if (p.equals("coke") || p.equals("slag") || p.equals("slag_brick")) continue; // kiln / furnace outputs
            if (!recipeOutputs.contains(fid)) {
                missingFoundry++;
            }
        }

        String report = String.format(
                "[GrittyAudit] Tools missing recipes: %d%s | Blocks: %d (over cap 8: %d) | Hunger 1.0->%.2f (ok=%s) | Veins in 10x10 regions: %d (%d types) | Sieve gc=%d ex=%d missingShards=%d missingByproducts=%d | ModWoods=%d | Foundry fluids=%d alloyOk=%s castOk=%s missingRecipes=%d",
                missingTools,
                missingTools > 0 ? " [" + missingNames + "]" : "",
                blockItems, overCap,
                actualExhaustion, hungerOk,
                totalVeins, veinCounts.size(),
                gcSieveCount, exSieveCount, missingShards, missingByproducts,
                modWoods,
                moltenCount, alloyOk, castOk, missingFoundry
        );
        com.grittycraft.GrittyCraft.LOGGER.info(report);
        source.sendSuccess(() -> Component.literal(report), false);
        return 1;
    }
}
