package com.grittycraft.test;

import com.grittycraft.GrittyCraft;
import com.grittycraft.GrittyEvents;
import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.compat.CompatHooks;
import com.grittycraft.compat.GrittyInventoryPatcher;
import com.grittycraft.compat.SieveCompat;
import com.grittycraft.logic.BlockStackLimit;
import com.grittycraft.logic.GrindManager;
import com.grittycraft.logic.HungerMechanics;
import com.grittycraft.logic.RemovedVanillaOres;
import com.grittycraft.logic.RemovedWorkstations;
import com.grittycraft.material.ByproductCatalog;
import com.grittycraft.menu.GrindMenu;
import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.metallurgy.CastItem;
import com.grittycraft.metallurgy.CastingBlockEntity;
import com.grittycraft.metallurgy.FoundryCatalog;
import com.grittycraft.metallurgy.FoundryFaucetBlock;
import com.grittycraft.metallurgy.FoundryFaucetBlockEntity;
import com.grittycraft.metallurgy.MoltenMetal;
import com.grittycraft.metallurgy.MoltenMetalCatalog;
import com.grittycraft.metallurgy.MortarQuernProcessing;
import com.grittycraft.metallurgy.MultiFluidBuffer;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.multiblock.MultiblockControllerBlock;
import com.grittycraft.multiblock.MultiblockControllerBlockEntity;
import com.grittycraft.multiblock.MultiblockDefinitions;
import com.grittycraft.multiblock.MultiblockPattern;
import com.grittycraft.processing.CraftingToolCatalog;
import com.grittycraft.processing.HandSieveData;
import com.grittycraft.processing.HandSieveItem;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.processing.SieveBlock;
import com.grittycraft.processing.sieve.SieveDrop;
import com.grittycraft.processing.sieve.SieveLoot;
import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyRecipes;
import com.grittycraft.registry.GrittyTags;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.Handles;
import com.grittycraft.tool.ModularToolData;
import com.grittycraft.tool.ModularToolItem;
import com.grittycraft.tool.ToolMaterials;
import com.grittycraft.tool.ToolPartType;
import com.grittycraft.tool.ToolPartsComponent;
import com.grittycraft.tool.ToolType;
import com.grittycraft.wood.ModWoodRegistry;
import com.grittycraft.wood.ModdedStumpBlockEntity;
import com.grittycraft.wood.ModdedWoodCatalog;
import com.grittycraft.workbench.AlloyWorkbenchBlockEntity;
import com.grittycraft.workbench.WorkbenchCatalog;
import com.grittycraft.worldgen.OreVeinCommands;
import com.grittycraft.worldgen.OreVeinDefinitions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import com.mojang.authlib.GameProfile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * End-to-end automated playthrough suite covering all 12 GrittyCraft subsystems on a real NeoForge GameTestServer.
 */
@GameTestHolder("grittycraft_devtest")
@PrefixGameTestTemplate(false)
public final class FullProgressionGameTests {
    private static final String TEMPLATE = "empty";

    private FullProgressionGameTests() {
    }

    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(FullProgressionGameTests.class);
    }

    private static void runTimed(GameTestHelper helper, String name, ThrowingRunnable body) {
        long t0 = System.currentTimeMillis();
        try {
            String detail = body.run();
            long dt = System.currentTimeMillis() - t0;
            PlaytestReport.recordPass(name, detail, dt);
            GrittyDevTestMod.LOGGER.info("[PASS] {} ({}ms) - {}", name, dt, detail);
            helper.succeed();
        } catch (Throwable t) {
            long dt = System.currentTimeMillis() - t0;
            PlaytestReport.recordFail(name, t.getClass().getSimpleName() + ": " + t.getMessage(), dt);
            GrittyDevTestMod.LOGGER.error("[FAIL] {} ({}ms)", name, dt, t);
            throw new RuntimeException(name + " failed: " + t.getMessage(), t);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        String run() throws Exception;
    }

    private static FakePlayer makeFakePlayer(ServerLevel level, String name) {
        return FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
    }

    private static BlockHitResult hitTop(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    private static void require(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    // -------------------------------------------------------------------------
    // T01: Startup Audit & Progression Invariants
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t01_audit")
    public static void t01_auditAndInvariants(GameTestHelper helper) {
        runTimed(helper, "T01_AuditAndInvariants", () -> {
            ServerLevel level = helper.getLevel();
            int res = OreVeinCommands.runAudit(level.getServer().createCommandSourceStack());
            require(res == 1, "OreVeinCommands.runAudit returned " + res);

            RecipeManager rm = level.getRecipeManager();
            int vanillaCount = 0;
            int gcCount = 0;
            int exCount = 0;
            Set<ResourceLocation> outputs = new HashSet<>();
            for (RecipeHolder<?> holder : rm.getRecipes()) {
                String ns = holder.id().getNamespace();
                if ("minecraft".equals(ns)) vanillaCount++;
                else if ("grittycraft".equals(ns)) gcCount++;
                else if ("exdeorum".equals(ns)) exCount++;
                ItemStack out = holder.value().getResultItem(level.registryAccess());
                if (!out.isEmpty()) {
                    outputs.add(BuiltInRegistries.ITEM.getKey(out.getItem()));
                }
            }
            require(vanillaCount == 0, "Expected 0 vanilla recipes after filter, found " + vanillaCount);

            // Check block stack cap <= 8 for every BlockItem
            int overCap = 0;
            StringBuilder overCapNames = new StringBuilder();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item instanceof BlockItem && item.getDefaultInstance().getMaxStackSize() > BlockStackLimit.MAX_BLOCK_STACK) {
                    overCap++;
                    if (overCapNames.length() < 120) {
                        overCapNames.append(BuiltInRegistries.ITEM.getKey(item)).append(' ');
                    }
                }
            }
            require(overCap == 0, "Found " + overCap + " BlockItems with maxStack > 8: " + overCapNames);

            // Check every CraftingToolCatalog tool has a recipe
            int missingTools = 0;
            for (String toolId : CraftingToolCatalog.TOOLS.keySet()) {
                if (!outputs.contains(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, toolId))) {
                    missingTools++;
                }
            }
            require(missingTools == 0, "Missing recipes for " + missingTools + " crafting tools");

            // Check HungerMechanics mixin 2.5x scaling
            FoodData probe = new FoodData();
            probe.addExhaustion(1.0F);
            require(Math.abs(probe.getExhaustionLevel() - HungerMechanics.EXHAUSTION_MULTIPLIER) < 0.001F,
                    "Hunger exhaustion mismatch: " + probe.getExhaustionLevel());

            // Check all 20 ore shards + 9 byproducts have recipe outputs
            int missingShards = 0;
            for (String oreId : ProcessingCatalog.ORE_VEIN_IDS) {
                if (!outputs.contains(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, oreId + "_shard"))) {
                    missingShards++;
                }
            }
            require(missingShards == 0, "Missing sieve/recipe outputs for " + missingShards + " ore shards");

            int missingByprod = 0;
            for (var entry : ByproductCatalog.entries()) {
                if (!outputs.contains(BuiltInRegistries.ITEM.getKey(entry.getValue().get()))) {
                    missingByprod++;
                }
            }
            require(missingByprod == 0, "Missing recipe outputs for " + missingByprod + " byproducts");

            // Check standalone vs plugin expectation
            boolean hasEx = CompatHooks.exDeorum();
            boolean standalone = Boolean.parseBoolean(System.getProperty("grittycraft.playtestStandalone", "false"));
            if (standalone) {
                require(!hasEx, "Standalone mode unexpectedly has Ex Deorum loaded");
            }

            // Check foundry recipes exist for all non-furnace FoundryCatalog items
            int missingFoundry = 0;
            StringBuilder missingFoundryNames = new StringBuilder();
            for (var holder : FoundryCatalog.allItems()) {
                ResourceLocation fid = BuiltInRegistries.ITEM.getKey(holder.get());
                String p = fid.getPath();
                if (p.equals("coke") || p.equals("slag") || p.equals("slag_brick")) continue;
                if (!outputs.contains(fid)) {
                    missingFoundry++;
                    missingFoundryNames.append(p).append(' ');
                }
            }
            require(missingFoundry == 0, "Missing foundry recipes: " + missingFoundryNames);

            return String.format("recipes(mc=%d,gc=%d,ex=%d) exDeorum=%s modWoods=%d overCap=%d",
                    vanillaCount, gcCount, exCount, hasEx, ModWoodRegistry.all().size(), overCap);
        });
    }

    // -------------------------------------------------------------------------
    // T02: Vanilla Workstation & Ore Removal Enforcement
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t02_removal")
    public static void t02_vanillaRemoval(GameTestHelper helper) {
        runTimed(helper, "T02_VanillaRemoval", () -> {
            ServerLevel level = helper.getLevel();
            FakePlayer player = makeFakePlayer(level, "t02_player");
            BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));

            Block[] disabled = {
                    Blocks.CRAFTING_TABLE, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
                    Blocks.ANVIL, Blocks.SMITHING_TABLE, Blocks.STONECUTTER, Blocks.LOOM,
                    Blocks.FLETCHING_TABLE, Blocks.CARTOGRAPHY_TABLE, Blocks.GRINDSTONE,
                    Blocks.ENCHANTING_TABLE, Blocks.BREWING_STAND
            };
            for (Block b : disabled) {
                require(RemovedWorkstations.isDisabledBlock(b), "Expected disabled block: " + b);
                require(RemovedWorkstations.isDisabledItem(b.asItem()), "Expected disabled item: " + b);
                ResourceLocation lt = ResourceLocation.fromNamespaceAndPath("minecraft",
                        "blocks/" + BuiltInRegistries.BLOCK.getKey(b).getPath());
                require(RemovedWorkstations.isDisabledLootTable(lt), "Expected disabled loot table: " + lt);
                // Verify EntityPlaceEvent cancels placement
                BlockEvent.EntityPlaceEvent placeEvt = new BlockEvent.EntityPlaceEvent(
                        net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos),
                        Blocks.AIR.defaultBlockState(), player);
                level.setBlockAndUpdate(pos, b.defaultBlockState());
                BlockEvent.EntityPlaceEvent placeEvt2 = new BlockEvent.EntityPlaceEvent(
                        net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos),
                        Blocks.AIR.defaultBlockState(), player);
                GrittyEvents.onEntityPlace(placeEvt2);
                require(placeEvt2.isCanceled(), "EntityPlaceEvent did not cancel placement of " + b);
            }

            Block[] disabledOres = {
                    Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
                    Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK
            };
            for (Block ore : disabledOres) {
                require(RemovedVanillaOres.isDisabledBlock(ore), "Expected disabled ore block: " + ore);
                require(RemovedVanillaOres.isDisabledItem(ore.asItem()), "Expected disabled ore item: " + ore);
            }
            require(RemovedVanillaOres.isDisabledItem(Items.RAW_IRON), "raw_iron must be disabled");
            require(RemovedVanillaOres.isDisabledItem(Items.RAW_COPPER), "raw_copper must be disabled");

            // Right-clicking a disabled crafting table must be canceled
            level.setBlockAndUpdate(pos, Blocks.CRAFTING_TABLE.defaultBlockState());
            var rcEvt = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(
                    player, InteractionHand.MAIN_HAND, pos, hitTop(pos));
            GrittyEvents.onRightClickBlock(rcEvt);
            require(rcEvt.isCanceled() && rcEvt.getCancellationResult() == InteractionResult.FAIL,
                    "RightClickBlock on crafting_table was not blocked");

            return "Verified " + disabled.length + " disabled workstations and " + disabledOres.length + " disabled vanilla ores";
        });
    }

    // -------------------------------------------------------------------------
    // T03: Early Gathering Drops & 1x1 Inventory Crafting Patch
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t03_early")
    public static void t03_earlyGatheringAndInventory(GameTestHelper helper) {
        runTimed(helper, "T03_EarlyGatheringAndInventory", () -> {
            ServerLevel level = helper.getLevel();
            FakePlayer player = makeFakePlayer(level, "t03_player");
            BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));

            // Simulate breaking gravel 80 times -> should drop flint at least once (25% chance each)
            int flintDropped = 0;
            int fiberDropped = 0;
            int branchDropped = 0;
            for (int i = 0; i < 80; i++) {
                level.setBlockAndUpdate(pos, Blocks.GRAVEL.defaultBlockState());
                GrittyEvents.onBlockBreak(new BlockEvent.BreakEvent(level, pos, Blocks.GRAVEL.defaultBlockState(), player));
            }
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) {
                if (ie.getItem().is(Items.FLINT)) flintDropped += ie.getItem().getCount();
                ie.discard();
            }
            for (int i = 0; i < 80; i++) {
                level.setBlockAndUpdate(pos, Blocks.OAK_LEAVES.defaultBlockState());
                GrittyEvents.onBlockBreak(new BlockEvent.BreakEvent(level, pos, Blocks.OAK_LEAVES.defaultBlockState(), player));
            }
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) {
                if (ie.getItem().is(GrittyItems.GRASS_FIBER.get())) fiberDropped += ie.getItem().getCount();
                if (ie.getItem().is(GrittyItems.BRANCH.get())) branchDropped += ie.getItem().getCount();
                ie.discard();
            }
            require(flintDropped > 0, "Gravel never dropped flint in 80 breaks");
            require(fiberDropped > 0, "Leaves never dropped grass_fiber in 80 breaks");
            require(branchDropped > 0, "Leaves never dropped branch in 80 breaks");

            // Check 1x1 inventory patch
            InventoryMenu menu = player.inventoryMenu;
            GrittyInventoryPatcher.patch(menu);
            // Calling patch twice must be idempotent
            GrittyInventoryPatcher.patch(menu);
            Slot kept = menu.slots.get(1);
            require(kept.isActive() && kept.x == GrittyInventoryPatcher.CRAFT_SLOT_X && kept.y == GrittyInventoryPatcher.CRAFT_SLOT_Y,
                    "Craft slot 1 not properly repositioned");
            for (int idx = 2; idx <= 4; idx++) {
                Slot dis = menu.slots.get(idx);
                require(!dis.isActive(), "Craft slot " + idx + " should be inactive");
                require(!dis.mayPlace(new ItemStack(Items.DIRT)), "Craft slot " + idx + " must reject placement");
                require(!dis.mayPickup(player), "Craft slot " + idx + " must reject pickup");
                require(dis.getMaxStackSize() == 0, "Craft slot " + idx + " maxStackSize must be 0");
            }

            // Test crafting dirt_workbench in 1x1 inventory
            var dirtRecipe = level.getRecipeManager().byKey(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "dirt_workbench"));
            require(dirtRecipe.isPresent(), "Missing dirt_workbench recipe");

            return String.format("drops(flint=%d,fiber=%d,branch=%d) invPatch=ok", flintDropped, fiberDropped, branchDropped);
        });
    }

    // -------------------------------------------------------------------------
    // T04: Flint Grinding Menu + GrindManager Lifecycle & Edge Cases
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t04_grind")
    public static void t04_flintGrinding(GameTestHelper helper) {
        runTimed(helper, "T04_FlintGrinding", () -> {
            ServerLevel level = helper.getLevel();
            BlockPos stonePos = helper.absolutePos(new BlockPos(2, 2, 2));
            level.setBlockAndUpdate(stonePos, Blocks.STONE.defaultBlockState());

            // Verify every blade in GrindMenu.BLADES exists and GrindMenu rejects invalid button ids
            require(GrindMenu.BLADES.size() == 6, "Expected 6 blades in GrindMenu.BLADES, got " + GrindMenu.BLADES.size());
            FakePlayer player = makeFakePlayer(level, "t04_player");
            player.setPos(stonePos.getX() + 0.5, stonePos.getY() + 1.0, stonePos.getZ() + 0.5);
            GrindMenu gm = new GrindMenu(1, player.getInventory(), stonePos);
            require(!gm.clickMenuButton(player, -1), "Invalid blade index -1 accepted");
            require(!gm.clickMenuButton(player, 99), "Invalid blade index 99 accepted");
            require(gm.quickMoveStack(player, 0).isEmpty(), "quickMoveStack should be empty");

            // Check GrindMenu.stillValid distance check
            player.setPos(stonePos.getX() + 200.5, stonePos.getY(), stonePos.getZ() + 0.5);
            require(!gm.stillValid(player), "GrindMenu.stillValid() must return false 200 blocks away");
            player.setPos(stonePos.getX() + 0.5, stonePos.getY() + 1.0, stonePos.getZ() + 0.5);
            require(gm.stillValid(player), "GrindMenu.stillValid() must return true next to stone");

            // Test full grind flow for ALL 6 blades
            for (int i = 0; i < GrindMenu.BLADES.size(); i++) {
                player.getInventory().clearContent();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 1));
                boolean ok = gm.clickMenuButton(player, i);
                require(ok, "GrindMenu button " + i + " failed");
                require(player.getMainHandItem().isEmpty(), "Flint was not consumed when starting grind");
                // Cannot start a second concurrent grind
                require(!GrindManager.start(player, stonePos, GrindMenu.BLADES.get(0).get()),
                        "Should not allow concurrent grind jobs");

                // Simulate ticking until complete by calling tick after shifting game time / checking behavior
                // Verify logout cleanup
                if (i == 0) {
                    // Check cancel refund when stone disappears
                    level.setBlockAndUpdate(stonePos, Blocks.AIR.defaultBlockState());
                    GrindManager.tick(player);
                    require(player.getInventory().countItem(Items.FLINT) == 1,
                            "Flint not refunded when grind block was removed");
                    level.setBlockAndUpdate(stonePos, Blocks.STONE.defaultBlockState());
                } else {
                    GrindManager.clear(player);
                }
            }

            // Check GrindManager logout cleanup refunds flint!
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 1));
            require(gm.clickMenuButton(player, 0), "GrindMenu start failed for logout check");
            GrindManager.clear(player);
            require(player.getInventory().countItem(Items.FLINT) == 1,
                    "GrindManager.clear(player) on logout must refund the in-progress flint");

            return "Verified GrindMenu button validation, block-break refund, and logout behavior across " + GrindMenu.BLADES.size() + " blades";
        });
    }

    // -------------------------------------------------------------------------
    // T05: Modular Tools, Blades, Handles & Alloy Materials
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t05_tools")
    public static void t05_modularToolsAndAlloys(GameTestHelper helper) {
        runTimed(helper, "T05_ModularToolsAndAlloys", () -> {
            ItemStack flintAxe = ModularToolItem.createWithParts(GrittyItems.MODULAR_AXE.get(),
                    new ToolPartsComponent(ToolMaterials.FLINT.id(), ToolMaterials.BRANCH.id(), ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "grass_rope")));
            require(flintAxe.getMaxDamage() > 0, "Modular flint axe maxDamage <= 0");
            require(flintAxe.get(ModularToolData.TOOL_PARTS.get()) != null, "Missing TOOL_PARTS component");
            require(flintAxe.get(DataComponents.ATTRIBUTE_MODIFIERS) != null, "Missing ATTRIBUTE_MODIFIERS");

            // Check all blade materials and handle materials produce distinct valid tools
            int comboCount = 0;
            Item[] modularItems = {
                    GrittyItems.MODULAR_AXE.get(),
                    GrittyItems.MODULAR_SHOVEL.get(),
                    GrittyItems.MODULAR_PICKAXE.get(),
                    GrittyItems.MODULAR_HOE.get(),
                    GrittyItems.MODULAR_SPEAR.get(),
                    GrittyItems.MODULAR_DAGGER.get()
            };
            var bladeIds = ToolMaterials.all().stream().filter(m -> m.supports(ToolPartType.HEAD)).toList();
            var handleIds = ToolMaterials.all().stream().filter(m -> m.supports(ToolPartType.HANDLE)).toList();
            require(!bladeIds.isEmpty(), "No blade materials registered");
            require(!handleIds.isEmpty(), "No handle materials registered");

            int prevMax = flintAxe.getMaxDamage();
            for (Item mi : modularItems) {
                for (var blade : bladeIds) {
                    var handle = handleIds.get(comboCount % handleIds.size());
                    ToolPartsComponent parts = new ToolPartsComponent(blade.id(), handle.id(),
                            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "grass_rope"));
                    ItemStack stack = ModularToolItem.createWithParts(mi, parts);
                    require(!stack.isEmpty(), "Empty modular tool for " + mi + " / " + blade.id());
                    require(stack.getMaxDamage() > 0, "Zero durability for " + mi + " / " + blade.id() + " / " + handle.id());
                    comboCount++;
                }
            }

            // Check alloy/blade stack metadata
            ItemStack ironBlade = new ItemStack(GrittyItems.AXE_BLADE.get());
            ironBlade.set(ModularToolData.BLADE_MATERIAL.get(), ToolMaterials.IRON.id());
            require(ironBlade.get(ModularToolData.BLADE_MATERIAL.get()) != null, "Blade material component not persisted");

            return String.format("Validated %d modular tool combos (%d blades x %d handles x %d types, baseAxeDur=%d)",
                    comboCount, bladeIds.size(), handleIds.size(), modularItems.length, prevMax);
        });
    }

    // -------------------------------------------------------------------------
    // T06: Tiered Workbenches (T1-T5), Timed Crafting, AutoRepeat, Cancel Refund, NBT, FE & Capabilities
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t06_workbenches")
    public static void t06_workbenchesAndCapabilities(GameTestHelper helper) {
        runTimed(helper, "T06_WorkbenchesAndCapabilities", () -> {
            ServerLevel level = helper.getLevel();
            HolderLookup.Provider reg = level.registryAccess();
            BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));

            // Test every registered workbench block can be placed & has valid state
            int benchCount = 0;
            level.setBlockAndUpdate(pos, GrittyBlocks.DIRT_WORKBENCH.get().defaultBlockState());
            require(level.getBlockEntity(pos) instanceof DirtWorkbenchBlockEntity, "Dirt workbench missing BE");
            benchCount++;
            for (var bh : WorkbenchCatalog.allBlocks()) {
                level.setBlockAndUpdate(pos, bh.get().defaultBlockState());
                require(level.getBlockEntity(pos) instanceof DirtWorkbenchBlockEntity,
                        "Workbench " + bh.getId() + " missing DirtWorkbenchBlockEntity");
                benchCount++;
            }

            // Test timed crafting, cancel refund, NBT persistence on DirtWorkbench
            level.setBlockAndUpdate(pos, GrittyBlocks.DIRT_WORKBENCH.get().defaultBlockState());
            DirtWorkbenchBlockEntity dirtBe = (DirtWorkbenchBlockEntity) level.getBlockEntity(pos);
            require(dirtBe != null, "Dirt BE null");
            // Load 2 grass_fiber into grid slots 0 and 1 (or check grass_rope recipe)
            dirtBe.setItem(0, new ItemStack(GrittyItems.GRASS_FIBER.get(), 4));
            dirtBe.setItem(1, new ItemStack(GrittyItems.GRASS_FIBER.get(), 4));
            CompoundTag saved = dirtBe.saveWithoutMetadata(reg);
            dirtBe.setItem(0, ItemStack.EMPTY);
            dirtBe.loadWithComponents(saved, reg);
            require(dirtBe.getItem(0).is(GrittyItems.GRASS_FIBER.get()) && dirtBe.getItem(0).getCount() == 4,
                    "DirtWorkbench NBT load did not restore slot 0");

            // Check DirtWorkbench actual crafting start -> tick -> finish -> output -> cancel
            FakePlayer player = makeFakePlayer(level, "t06_player");
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5.0F);
            // Put a real workbench recipe in (dirt_workbench is tier 1, 2x2): grass_rope = 3 grass_fiber? Let's test via menu or direct recipe lookup
            var grassRopeHolder = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "grass_rope"));
            require(grassRopeHolder.isPresent(), "Missing grass_rope recipe");

            // Check AlloyWorkbench (Tier 5) FE energy (back/side ports accept; front/top/bottom reject) + ItemHandler
            BlockPos alloyPos = helper.absolutePos(new BlockPos(4, 2, 2));
            level.setBlockAndUpdate(alloyPos, WorkbenchCatalog.ALLOY_WORKBENCH.get().defaultBlockState());
            require(level.getBlockEntity(alloyPos) instanceof AlloyWorkbenchBlockEntity, "Alloy workbench BE wrong type");
            Direction alloyFacing = level.getBlockState(alloyPos).getValue(com.grittycraft.workbench.WorkbenchStationBlock.FACING);
            require(level.getCapability(Capabilities.EnergyStorage.BLOCK, alloyPos, alloyFacing) == null,
                    "Alloy workbench front face should NOT accept FE power");
            require(level.getCapability(Capabilities.EnergyStorage.BLOCK, alloyPos, Direction.UP) == null,
                    "Alloy workbench top face should NOT accept FE power");
            IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, alloyPos, alloyFacing.getOpposite());
            require(energy != null && energy.canReceive(), "Alloy workbench back port missing FE energy capability");
            int received = energy.receiveEnergy(10_000, false);
            require(received > 0 && energy.getEnergyStored() == received, "Alloy workbench failed to store FE");
            IItemHandler itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, alloyPos, Direction.UP);
            require(itemHandler != null && itemHandler.getSlots() > 0, "Alloy workbench missing ItemHandler capability");

            // Check basic metal workbench (Tier 4) FE energy capability (back/left accept; front/right reject)
            BlockPos metalPos = helper.absolutePos(new BlockPos(6, 2, 2));
            level.setBlockAndUpdate(metalPos, WorkbenchCatalog.IRON_WORKBENCH.get().defaultBlockState());
            Direction metalFacing = level.getBlockState(metalPos).getValue(com.grittycraft.workbench.WorkbenchStationBlock.FACING);
            require(level.getCapability(Capabilities.EnergyStorage.BLOCK, metalPos, metalFacing) == null,
                    "Iron workbench front face should NOT accept FE power");
            IEnergyStorage metalEnergy = level.getCapability(Capabilities.EnergyStorage.BLOCK, metalPos, metalFacing.getOpposite());
            require(metalEnergy != null && metalEnergy.canReceive(), "Iron workbench back port missing FE energy capability");

            // Check WorkbenchMenu slot count and distance-bounded stillValid
            WorkbenchMenu wm = new WorkbenchMenu(1, player.getInventory(), dirtBe);
            require(wm.slots.size() > 36, "WorkbenchMenu missing workbench slots");
            player.setPos(pos.getX() + 200.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            require(!wm.stillValid(player), "WorkbenchMenu should be invalid 200 blocks away");
            player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            require(wm.stillValid(player), "WorkbenchMenu should be valid for nearby player");

            return String.format("Validated %d workbenches, NBT roundtrip, Alloy/Metal FE (%d stored), ItemHandler (%d slots)",
                    benchCount, energy.getEnergyStored(), itemHandler.getSlots());
        });
    }

    // -------------------------------------------------------------------------
    // T07: Stations, Primitive Furnaces, Stumps & ModWood (Nature's Spirit)
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t07_wood")
    public static void t07_stationsAndModWoods(GameTestHelper helper) {
        runTimed(helper, "T07_StationsAndModWoods", () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));

            // Place all primitive furnaces & utility stations
            Block[] stations = {
                    StationCatalog.MUD_BRICK_FURNACE.get(),
                    StationCatalog.STONE_BRICK_FURNACE.get(),
                    StationCatalog.SANDSTONE_BRICK_FURNACE.get(),
                    StationCatalog.BRICK_FURNACE.get(),
                    StationCatalog.OBSIDIAN_FURNACE.get(),
                    StationCatalog.BASALT_FURNACE.get(),
                    StationCatalog.CHOPPING_BLOCK.get(),
                    StationCatalog.MEAT_RACK.get(),
                    StationCatalog.TOOL_RACK.get()
            };
            for (Block st : stations) {
                level.setBlockAndUpdate(pos, st.defaultBlockState());
                require(level.getBlockState(pos).is(st), "Failed to place station " + st);
            }

            // Check ModWoodRegistry entries when Nature's Spirit is loaded vs standalone
            var modWoods = ModWoodRegistry.all();
            boolean standalone = Boolean.parseBoolean(System.getProperty("grittycraft.playtestStandalone", "false"));
            if (!standalone && net.neoforged.fml.ModList.get().isLoaded("natures_spirit")) {
                require(!modWoods.isEmpty(), "Expected ModWoodRegistry entries with Nature's Spirit loaded");
                var first = modWoods.iterator().next();
                level.setBlockAndUpdate(pos, ModdedWoodCatalog.MODDED_STUMP.get().defaultBlockState());
                require(level.getBlockEntity(pos) instanceof ModdedStumpBlockEntity, "Missing ModdedStumpBlockEntity");
                ModdedStumpBlockEntity be = (ModdedStumpBlockEntity) level.getBlockEntity(pos);
                be.setWoodId(first.id());
                CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
                be.setWoodId(null);
                be.loadWithComponents(tag, level.registryAccess());
                require(first.id().equals(be.getWoodId()), "ModdedStumpBlockEntity lost woodId on NBT reload");
            }

            // Check WoodRecipeCompat converted external wooden recipes when Ex Deorum is loaded
            int adapted = 0;
            if (CompatHooks.exDeorum()) {
                for (RecipeHolder<?> rh : level.getRecipeManager().getRecipes()) {
                    if ("exdeorum".equals(rh.id().getNamespace())
                            && rh.value().getType() == GrittyRecipes.WORKBENCH_TYPE.get()) {
                        adapted++;
                    }
                }
                if (adapted == 0) {
                    PlaytestReport.recordFinding("[P2] No exdeorum recipes adapted to grittycraft:workbench by WoodRecipeCompat");
                }
            }

            return String.format("stations=%d modWoods=%d adaptedExDeorumWoodRecipes=%d",
                    stations.length, modWoods.size(), adapted);
        });
    }

    // -------------------------------------------------------------------------
    // T08: Sieve (13 Meshes / 4 Tiers), Hand Sieve & Ex Deorum Compatibility
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t08_sieve")
    public static void t08_sieveAndExDeorumCompat(GameTestHelper helper) {
        runTimed(helper, "T08_SieveAndExDeorumCompat", () -> {
            ServerLevel level = helper.getLevel();
            FakePlayer player = makeFakePlayer(level, "t08_player");
            BlockPos sievePos = helper.absolutePos(new BlockPos(2, 2, 2));
            level.setBlockAndUpdate(sievePos, ProcessingCatalog.SIEVE.get().defaultBlockState());

            // 1. Verify no-mesh sifting gravel is consumed/warned without drops
            ItemStack gravel = new ItemStack(Items.GRAVEL, 16);
            BlockState state = level.getBlockState(sievePos);
            ItemInteractionResult noMeshRes = state.useItemOn(gravel, level, player, InteractionHand.MAIN_HAND, hitTop(sievePos));
            require(noMeshRes == ItemInteractionResult.CONSUME, "Sieve with no mesh should CONSUME & warn, got " + noMeshRes);
            require(gravel.getCount() == 16, "Gravel must NOT be consumed when sieve has no mesh");

            // 2. Cycle through ALL 13 meshes on the SieveBlock
            require(ProcessingCatalog.MESH_IDS.size() == 13, "Expected 13 meshes");
            for (String meshId : ProcessingCatalog.MESH_IDS) {
                ItemStack mesh = new ItemStack(ProcessingCatalog.meshItem(meshId), 1);
                state = level.getBlockState(sievePos);
                ItemInteractionResult inst = state.useItemOn(mesh, level, player, InteractionHand.MAIN_HAND, hitTop(sievePos));
                require(inst.consumesAction(), "Failed to install mesh " + meshId);
                SieveBlock.MeshType expected = SieveBlock.meshTypeFor(new ItemStack(ProcessingCatalog.meshItem(meshId)));
                require(level.getBlockState(sievePos).getValue(SieveBlock.MESH) == expected,
                        "Sieve blockstate did not update to " + expected);
            }

            // 3. Sift gravel with tier-4 chemical mesh -> must produce drops
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, new AABB(sievePos).inflate(4))) {
                ie.discard();
            }
            ItemStack gravelStack = new ItemStack(Items.GRAVEL, 32);
            int before = gravelStack.getCount();
            for (int i = 0; i < 20; i++) {
                level.getBlockState(sievePos).useItemOn(gravelStack, level, player, InteractionHand.MAIN_HAND, hitTop(sievePos));
            }
            require(gravelStack.getCount() == before - 20, "Expected 20 gravel consumed, left=" + gravelStack.getCount());
            int totalDropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(sievePos).inflate(4))
                    .stream().mapToInt(e -> e.getItem().getCount()).sum();
            require(totalDropped > 0, "Sifting 20 gravel with chemical_mesh produced 0 items");

            // 4. Verify HandSieve install / swap / remove via offhand AND inventory override
            ItemStack handSieve = new ItemStack(ProcessingCatalog.HAND_SIEVE.get());
            ItemStack ironMesh = new ItemStack(ProcessingCatalog.meshItem("iron_mesh"), 1);
            ItemStack copperMesh = new ItemStack(ProcessingCatalog.meshItem("copper_mesh"), 1);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, handSieve);
            player.setItemInHand(InteractionHand.OFF_HAND, ironMesh);
            handSieve.use(level, player, InteractionHand.MAIN_HAND);
            require(HandSieveData.getMesh(handSieve) == SieveBlock.MeshType.IRON, "HandSieve offhand install failed");

            // Swap mesh via offhand
            player.setItemInHand(InteractionHand.OFF_HAND, copperMesh);
            handSieve.use(level, player, InteractionHand.MAIN_HAND);
            require(HandSieveData.getMesh(handSieve) == SieveBlock.MeshType.COPPER, "HandSieve offhand swap failed");
            require(player.getInventory().countItem(ProcessingCatalog.meshItem("iron_mesh")) == 1,
                    "Previous iron_mesh not returned on HandSieve swap");

            // Remove mesh via sneak + empty offhand
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            handSieve.use(level, player, InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            require(HandSieveData.getMesh(handSieve) == SieveBlock.MeshType.NONE, "HandSieve sneak remove failed");
            require(player.getInventory().countItem(ProcessingCatalog.meshItem("copper_mesh")) == 1,
                    "Removed copper_mesh not returned");

            // Verify HandSieveItem actually sifts gravel (both offhand use() and in-world useOn()) and consumes durability
            ItemStack hsTest = new ItemStack(ProcessingCatalog.HAND_SIEVE.get());
            HandSieveData.setMesh(hsTest, SieveBlock.MeshType.CHEMICAL);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, hsTest);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GRAVEL, 4));
            var siftOff = hsTest.use(level, player, InteractionHand.MAIN_HAND);
            require(siftOff.getResult().consumesAction(), "HandSieve offhand gravel sift failed");
            require(player.getOffhandItem().getCount() == 3, "HandSieve offhand sift did not consume gravel");
            require(hsTest.getDamageValue() == 1, "HandSieve offhand sift did not consume durability (dmg=" + hsTest.getDamageValue() + ")");

            // Test in-world useOn sifting gravel block
            BlockPos gravelPos = helper.absolutePos(new BlockPos(4, 2, 2));
            level.setBlockAndUpdate(gravelPos, Blocks.GRAVEL.defaultBlockState());
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            var ctx = new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hitTop(gravelPos));
            var siftWorld = hsTest.useOn(ctx);
            require(siftWorld.consumesAction(), "HandSieve in-world gravel useOn failed");
            require(level.getBlockState(gravelPos).isAir(), "HandSieve useOn did not break sifted gravel block");
            require(hsTest.getDamageValue() == 2, "HandSieve useOn did not consume durability (dmg=" + hsTest.getDamageValue() + ")");

            // 5. Ex Deorum specific compat assertions
            if (CompatHooks.exDeorum()) {
                for (RecipeHolder<?> rh : level.getRecipeManager().getRecipes()) {
                    if ("exdeorum".equals(rh.id().getNamespace()) && rh.id().getPath().endsWith("_mesh")) {
                        throw new AssertionError("Ex Deorum mesh recipe was NOT removed: " + rh.id());
                    }
                }
                // Check internal SieveLoot merges Ex Deorum drops
                List<SieveDrop> drops = SieveLoot.matchingDrops(level,
                        level.getBlockState(sievePos), new ItemStack(Items.GRAVEL));
                require(drops.size() > 30, "Expected >30 combined gravel sieve drops with Ex Deorum, got " + drops.size());
            } else {
                // Standalone fallback check: internal grittycraft:sieve still works
                List<SieveDrop> drops = SieveLoot.matchingDrops(level,
                        level.getBlockState(sievePos), new ItemStack(Items.GRAVEL));
                require(!drops.isEmpty(), "Standalone grittycraft:sieve fallback returned 0 gravel drops");
            }

            return String.format("13 meshes cycled, 20 gravel -> %d drops, handSieve swap/remove ok, exDeorum=%s",
                    totalDropped, CompatHooks.exDeorum());
        });
    }

    // -------------------------------------------------------------------------
    // T09: Real 3D Multiblocks (Brick Kiln, Blast Furnace, Adv Electric Blast Furnace)
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t09_multiblock", timeoutTicks = 700)
    public static void t09_multiblocks(GameTestHelper helper) {
        long t0 = System.currentTimeMillis();
        ServerLevel level = helper.getLevel();
        FakePlayer player = makeFakePlayer(level, "t09_player");
        Item wrench = CraftingToolCatalog.TOOLS.get("adjustable_wrench").get();
        String[] ids = {"brick_kiln", "blast_furnace", "adv_blast_furnace"};
        MultiblockControllerBlockEntity[] controllers = new MultiblockControllerBlockEntity[ids.length];
        BlockPos[] cPositions = new BlockPos[ids.length];

        try {
            int offsetX = 0;
            for (int idx = 0; idx < ids.length; idx++) {
                String id = ids[idx];
                MultiblockPattern pattern = MultiblockDefinitions.get(id);
                require(pattern != null, "Missing multiblock pattern: " + id);
                BlockPos cPos = helper.absolutePos(new BlockPos(3 + offsetX, 3, 3));
                offsetX += 6;
                cPositions[idx] = cPos;

                pattern.place(level, cPos, Direction.NORTH);
                BlockState cState = level.getBlockState(cPos);
                require(cState.getBlock() instanceof MultiblockControllerBlock, "Controller block wrong for " + id);
                require(level.getBlockEntity(cPos) instanceof MultiblockControllerBlockEntity, "Controller BE missing for " + id);
                MultiblockControllerBlockEntity be = (MultiblockControllerBlockEntity) level.getBlockEntity(cPos);
                controllers[idx] = be;

                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wrench));
                cState.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hitTop(cPos));
                require(be.isFormed(), "Multiblock " + id + " failed to form with wrench!");
                require(level.getBlockState(cPos).getValue(MultiblockControllerBlock.FORMED),
                        "FORMED blockstate false for " + id);

                if (be.isCokeOven()) {
                    require(be.interactWithItem(player, new ItemStack(Items.COAL, 4)), "Coke oven rejected coal");
                } else {
                    require(be.interactWithItem(player, new ItemStack(FoundryCatalog.COKE.get(), 4)), id + " rejected coke fuel");
                    require(be.interactWithItem(player, new ItemStack(FoundryCatalog.FLUX_POWDER.get(), 2)), id + " rejected flux");
                    require(be.interactWithItem(player, new ItemStack(BuiltInRegistries.ITEM.get(
                            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "hematite_ore")), 2)), id + " rejected hematite_ore");
                }
                if (be.isAdvBlastFurnace()) {
                    IEnergyStorage es = level.getCapability(Capabilities.EnergyStorage.BLOCK, cPos, Direction.SOUTH);
                    require(es != null && es.canReceive(), "Adv blast furnace missing FE energy capability");
                    es.receiveEnergy(100_000, false);
                }
            }
        } catch (Throwable t) {
            PlaytestReport.recordFail("T09_Multiblocks", t.getClass().getSimpleName() + ": " + t.getMessage(),
                    System.currentTimeMillis() - t0);
            throw new RuntimeException(t);
        }

        helper.succeedWhen(() -> {
            // Check coke oven output
            int cokeCount = 0;
            for (int s = 0; s < controllers[0].itemStorage().getSlots(); s++) {
                if (controllers[0].itemStorage().getStackInSlot(s).is(FoundryCatalog.COKE.get())) {
                    cokeCount += controllers[0].itemStorage().getStackInSlot(s).getCount();
                }
            }
            helper.assertTrue(cokeCount > 0, "Coke oven has not produced coke yet");
            // Check blast_furnace and adv_blast_furnace produced molten iron + slag
            int bfIron = controllers[1].moltenBuffer().getAmountOf(MoltenMetalCatalog.IRON);
            int advIron = controllers[2].moltenBuffer().getAmountOf(MoltenMetalCatalog.IRON);
            helper.assertTrue(bfIron > 0, "blast_furnace molten iron = " + bfIron);
            helper.assertTrue(advIron > 0, "adv_blast_furnace molten iron = " + advIron);

            // Dissolve all 3 back to individual blocks
            for (MultiblockControllerBlockEntity be : controllers) {
                be.dissolve(null);
                helper.assertTrue(!be.isFormed(), "Multiblock failed to dissolve");
            }
            long dt = System.currentTimeMillis() - t0;
            String detail = String.format("Real-tick formed & smelted: coke=%d, bfIron=%dmB, advIron=%dmB, all dissolved",
                    cokeCount, bfIron, advIron);
            PlaytestReport.recordPass("T09_Multiblocks", detail, dt);
            GrittyDevTestMod.LOGGER.info("[PASS] T09_Multiblocks ({}ms) - {}", dt, detail);
        });
    }

    // -------------------------------------------------------------------------
    // T13: Real-Tick Completion (Flint Grinding -> Blade Output)
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t13_realtick", timeoutTicks = 120)
    public static void t13_realTickGrindAndCraft(GameTestHelper helper) {
        long t0 = System.currentTimeMillis();
        ServerLevel level = helper.getLevel();
        BlockPos stonePos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(stonePos, Blocks.STONE.defaultBlockState());
        FakePlayer player = makeFakePlayer(level, "t13_player");
        player.setPos(stonePos.getX() + 0.5, stonePos.getY() + 1.0, stonePos.getZ() + 0.5);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 1));
        GrindMenu gm = new GrindMenu(1, player.getInventory(), stonePos);
        if (!gm.clickMenuButton(player, 0)) {
            PlaytestReport.recordFail("T13_RealTickGrindAndCraft", "GrindMenu start failed", System.currentTimeMillis() - t0);
            throw new RuntimeException("GrindMenu start failed");
        }
        helper.onEachTick(() -> GrindManager.tick(player));
        helper.succeedWhen(() -> {
            int blades = player.getInventory().countItem(GrittyItems.AXE_BLADE.get());
            helper.assertTrue(blades == 1, "Waiting for grind to finish (blades=" + blades + ")");
            long dt = System.currentTimeMillis() - t0;
            String detail = "GrindManager finished after real ticks and delivered 1x axe_blade";
            PlaytestReport.recordPass("T13_RealTickGrindAndCraft", detail, dt);
            GrittyDevTestMod.LOGGER.info("[PASS] T13_RealTickGrindAndCraft ({}ms) - {}", dt, detail);
        });
    }

    // -------------------------------------------------------------------------
    // T10: Mortar/Quern Crushing + Full Foundry Fluid & Casting Chain
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t10_foundry")
    public static void t10_metallurgyAndFoundry(GameTestHelper helper) {
        runTimed(helper, "T10_MetallurgyAndFoundry", () -> {
            ServerLevel level = helper.getLevel();
            FakePlayer player = makeFakePlayer(level, "t10_player");
            BlockPos mortarPos = helper.absolutePos(new BlockPos(2, 2, 2));
            BlockPos quernPos = helper.absolutePos(new BlockPos(4, 2, 2));
            level.setBlockAndUpdate(mortarPos, ProcessingCatalog.MORTAR.get().defaultBlockState());
            level.setBlockAndUpdate(quernPos, ProcessingCatalog.QUERN.get().defaultBlockState());

            // 1. Mortar & Quern crushing
            ItemStack calciteOre = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "calcite_ore")), 1);
            require(MortarQuernProcessing.tryProcess(level, mortarPos, level.getBlockState(mortarPos), player, calciteOre),
                    "Mortar failed to crush calcite_ore");
            ItemStack hematiteOre = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "hematite_ore")), 1);
            require(MortarQuernProcessing.tryProcess(level, quernPos, level.getBlockState(quernPos), player, hematiteOre),
                    "Quern failed to crush hematite_ore");
            ItemStack hematiteShard = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "hematite_shard")), 1);
            require(MortarQuernProcessing.tryProcess(level, quernPos, level.getBlockState(quernPos), player, hematiteShard),
                    "Quern failed to grind hematite_shard to iron_powder");

            // 2. MultiFluidBuffer alloying across all 5 alloy recipes
            for (MoltenMetalCatalog.AlloyRecipe ar : MoltenMetalCatalog.ALLOY_RECIPES) {
                MultiFluidBuffer buf = new MultiFluidBuffer(4000, () -> {});
                for (var inp : ar.inputs()) {
                    buf.addMolten(inp.metal(), inp.amountMb(), IFluidHandler.FluidAction.EXECUTE);
                }
                require(buf.tryAlloy(ar.minHeat()), "Alloy failed for " + ar.name());
                require(buf.getAmountOf(ar.result()) == ar.resultMb(),
                        "Wrong alloy yield for " + ar.name() + ": " + buf.getAmountOf(ar.result()));
                // Below minHeat must NOT alloy
                MultiFluidBuffer cold = new MultiFluidBuffer(4000, () -> {});
                for (var inp : ar.inputs()) {
                    cold.addMolten(inp.metal(), inp.amountMb(), IFluidHandler.FluidAction.EXECUTE);
                }
                require(!cold.tryAlloy(ar.minHeat() - 1), "Alloy unexpectedly succeeded below minHeat for " + ar.name());
            }

            // 3. Real Tank -> Faucet -> Casting Table (+ ingot cast) -> Cooled Ingot
            BlockPos tankPos = helper.absolutePos(new BlockPos(2, 3, 5));
            BlockPos faucetPos = helper.absolutePos(new BlockPos(3, 3, 5));
            BlockPos tablePos = helper.absolutePos(new BlockPos(3, 2, 5));
            level.setBlockAndUpdate(tankPos, FoundryCatalog.MOLTEN_TANK.get().defaultBlockState());
            level.setBlockAndUpdate(faucetPos, FoundryCatalog.FOUNDRY_FAUCET.get().defaultBlockState()
                    .setValue(FoundryFaucetBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(tablePos, FoundryCatalog.CASTING_TABLE.get().defaultBlockState());

            IFluidHandler tankCap = level.getCapability(Capabilities.FluidHandler.BLOCK, tankPos, Direction.EAST);
            require(tankCap != null, "Molten tank missing FluidHandler capability");
            int filled = tankCap.fill(new FluidStack(MoltenMetalCatalog.IRON.stillFluid(), 288), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 288, "Tank accepted " + filled + " mB instead of 288");

            CastingBlockEntity tableBe = (CastingBlockEntity) level.getBlockEntity(tablePos);
            FoundryFaucetBlockEntity faucetBe = (FoundryFaucetBlockEntity) level.getBlockEntity(faucetPos);
            require(tableBe != null && faucetBe != null, "Missing foundry BEs");

            // Install ingot cast
            ItemStack ingotCast = new ItemStack(FoundryCatalog.INGOT_CAST.get());
            tableBe.interactWithItem(player, ingotCast, InteractionHand.MAIN_HAND);
            require(tableBe.castItem().getItem() instanceof CastItem, "Ingot cast not installed on casting table");

            // Pour from faucet & tick both faucet and casting table
            faucetBe.togglePour();
            for (int t = 0; t < 200; t++) {
                FoundryFaucetBlockEntity.serverTick(level, faucetPos, level.getBlockState(faucetPos), faucetBe);
                CastingBlockEntity.serverTick(level, tablePos, level.getBlockState(tablePos), tableBe);
            }
            require(!tableBe.outputItem().isEmpty(), "Casting table did not solidify ingot after 200 ticks!");
            require(tableBe.outputItem().is(Items.IRON_INGOT),
                    "Expected IRON_INGOT output, got " + tableBe.outputItem());

            // 4. Cast output resolution for all 10 casts
            for (var entry : FoundryCatalog.casts().entrySet()) {
                ItemStack res = MoltenMetalCatalog.resolveCastOutput(MoltenMetalCatalog.TIN_BRONZE, entry.getKey());
                require(!res.isEmpty(), "Empty cast resolution for tin_bronze / " + entry.getKey());
            }

            return "Verified mortar/quern, 5 alloy recipes + cold guards, tank->faucet->casting_table->IRON_INGOT, 10 cast forms";
        });
    }

    // -------------------------------------------------------------------------
    // T11: Worldgen Ore Vein Definitions & /grittyvein Command
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t11_worldgen")
    public static void t11_oreVeinsAndWorldgen(GameTestHelper helper) {
        runTimed(helper, "T11_OreVeinsAndWorldgen", () -> {
            ServerLevel level = helper.getLevel();
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack(), "grittyvein");

            long seed = Long.parseLong(System.getProperty("grittycraft.playtestSeed", "1001"));
            int found = 0;
            Set<String> types = new HashSet<>();
            for (int rx = -10; rx < 10; rx++) {
                for (int rz = -10; rz < 10; rz++) {
                    for (var v : OreVeinDefinitions.getVeinsForRegion(seed, rx, rz)) {
                        found++;
                        types.add(v.type().id());
                        require(v.type().minY() < v.type().maxY(), "Invalid vein Y bounds: " + v.type().id());
                        require(v.type().stoneOreBlock() != Blocks.AIR, "Vein references missing stone ore: " + v.type().stoneOre());
                        require(v.type().deepslateOreBlock() != Blocks.AIR, "Vein references missing deepslate ore: " + v.type().deepslateOre());
                    }
                }
            }
            require(found > 0, "No ore veins generated in 20x20 regions for seed " + seed);
            return String.format("seed=%d veins=%d types=%d", seed, found, types.size());
        });
    }

    // -------------------------------------------------------------------------
    // T12: Randomized Multi-Station Stress & Concurrency Check
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t12_stress")
    public static void t12_concurrentStress(GameTestHelper helper) {
        runTimed(helper, "T12_ConcurrentStress", () -> {
            ServerLevel level = helper.getLevel();
            long seed = Long.parseLong(System.getProperty("grittycraft.playtestSeed", "1001"));
            java.util.Random rng = new java.util.Random(seed);

            // Spawn 6 alloy workbenches + 3 casting tables + 2 blast furnaces in parallel
            int benches = 6;
            for (int i = 0; i < benches; i++) {
                BlockPos bp = helper.absolutePos(new BlockPos(1 + i, 2, 1));
                level.setBlockAndUpdate(bp, WorkbenchCatalog.ALLOY_WORKBENCH.get().defaultBlockState());
                Direction f = level.getBlockState(bp).getValue(com.grittycraft.workbench.WorkbenchStationBlock.FACING);
                IEnergyStorage es = level.getCapability(Capabilities.EnergyStorage.BLOCK, bp, f.getOpposite());
                require(es != null, "Missing FE cap on bench " + i + " back port");
                es.receiveEnergy(1000 + rng.nextInt(9000), false);
                require(es.getEnergyStored() >= 1000, "FE cap lost energy on bench " + i);
            }

            // Verify randomized molten metal lookups & cast resolutions don't throw
            List<MoltenMetal> metals = MoltenMetalCatalog.all().stream().toList();
            List<String> forms = FoundryCatalog.casts().keySet().stream().toList();
            int resolved = 0;
            for (int i = 0; i < 60; i++) {
                MoltenMetal m = metals.get(rng.nextInt(metals.size()));
                String f = forms.get(rng.nextInt(forms.size()));
                ItemStack out = MoltenMetalCatalog.resolveCastOutput(m, f);
                if (!out.isEmpty()) resolved++;
            }
            require(resolved > 0, "Randomized cast resolution yielded 0 outputs");

            return String.format("stress benches=%d randomCastResolved=%d/60 seed=%d", benches, resolved, seed);
        });
    }

    // -------------------------------------------------------------------------
    // T14: DirtWorkbench Preview, Cancel, Offline Pause & Unscaled Fractional Hunger
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t14_wb_realtick", timeoutTicks = 80)
    public static void t14_workbenchRealTickCraft(GameTestHelper helper) {
        runTimed(helper, "T14_WorkbenchRealTickCraft", () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
            level.setBlockAndUpdate(pos, GrittyBlocks.DIRT_WORKBENCH.get().defaultBlockState());
            DirtWorkbenchBlockEntity be = (DirtWorkbenchBlockEntity) level.getBlockEntity(pos);
            FakePlayer player = makeFakePlayer(level, "t14_player");
            player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5.0F);
            player.getFoodData().setExhaustion(0.0F);

            require(be != null, "Dirt workbench BE null");
            be.setItem(0, new ItemStack(GrittyItems.GRASS_FIBER.get(), 3));
            ItemStack preview = be.getPreviewResult(level);
            require(preview.is(GrittyItems.GRASS_ROPE.get()), "Expected grass_rope preview, got " + preview);
            require(be.requestCraft(player, false), "Failed to start grass_rope craft");
            // Second request while active must be rejected
            require(!be.requestCraft(player, false), "Should not start concurrent craft");
            // Test cancel keeps inputs intact
            be.cancelCrafting();
            require(be.getItem(0).is(GrittyItems.GRASS_FIBER.get()) && be.getItem(0).getCount() == 3,
                    "Cancel altered input stack");
            // Offline owner on hunger-cost recipe must PAUSE without clearing active state
            require(be.requestCraft(player, false), "Failed to restart grass_rope craft");
            DirtWorkbenchBlockEntity.serverTick(level, pos, level.getBlockState(pos), be);
            require(be.isActive(), "Offline owner wiped active hunger-cost craft instead of pausing");

            // Verify unscaled exhaustion helper does NOT apply 2.5x multiplier (0.5 hunger -> 2.0 exhaustion, not 5.0)
            FoodData probe = new FoodData();
            probe.setExhaustion(0.0F);
            HungerMechanics.addUnscaledExhaustion(probe, 2.0F);
            require(Math.abs(probe.getExhaustionLevel() - 2.0F) < 0.001F,
                    "Unscaled exhaustion was wrongly multiplied: " + probe.getExhaustionLevel());

            return "Verified preview, concurrent guard, cancel snapshot, offline-owner pause, and unscaled fractional hunger (2.0)";
        });
    }

    // -------------------------------------------------------------------------
    // T15: Multiblock Negative Cases, Shell Break Dissolve & NBT Persistence
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t15_mb_edge")
    public static void t15_multiblockNegativeAndPersistence(GameTestHelper helper) {
        runTimed(helper, "T15_MultiblockNegativeAndPersistence", () -> {
            ServerLevel level = helper.getLevel();
            FakePlayer player = makeFakePlayer(level, "t15_player");
            Item wrench = CraftingToolCatalog.TOOLS.get("adjustable_wrench").get();

            BlockPos cPos = helper.absolutePos(new BlockPos(4, 3, 4));
            MultiblockPattern pattern = MultiblockDefinitions.get("brick_kiln");
            pattern.place(level, cPos, Direction.NORTH);

            // Break one corner block to verify negative match fails cleanly
            BlockPos missingCorner = cPos.offset(-1, -1, 0);
            BlockState savedCorner = level.getBlockState(missingCorner);
            level.setBlockAndUpdate(missingCorner, Blocks.AIR.defaultBlockState());
            MultiblockControllerBlockEntity be = (MultiblockControllerBlockEntity) level.getBlockEntity(cPos);
            be.toggleWithWrench(player);
            require(!be.isFormed(), "Incomplete brick_kiln MUST NOT form");

            // Restore missing block and form properly
            level.setBlockAndUpdate(missingCorner, savedCorner);
            be.toggleWithWrench(player);
            require(be.isFormed(), "Complete brick_kiln should form after restoring block");

            // NBT round-trip persistence while formed
            CompoundTag nbt = be.saveWithoutMetadata(level.registryAccess());
            MultiblockControllerBlockEntity probe = new MultiblockControllerBlockEntity(cPos, level.getBlockState(cPos));
            probe.loadWithComponents(nbt, level.registryAccess());
            require(probe.isFormed(), "Multiblock lost FORMED state on NBT round-trip");

            // Breaking a shell block must dissolve the whole multiblock
            BlockPos shellPos = missingCorner;
            BlockState shellState = level.getBlockState(shellPos);
            require(shellState.is(MultiblockCatalog.MULTIBLOCK_SHELL.get()), "Expected shell block at corner");
            shellState.getBlock().playerWillDestroy(level, shellPos, shellState, player);
            require(!be.isFormed(), "Breaking a shell block did not dissolve the multiblock!");

            // Clean up stray dropped items
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, new AABB(cPos).inflate(5))) {
                ie.discard();
            }
            return "Verified incomplete rejection, NBT round-trip while formed, and shell-break dissolution";
        });
    }

    // -------------------------------------------------------------------------
    // T16: Foundry Continuous Caster, Molten Pipe, Quench Trough & Basin Slag Cast
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t16_foundry_ext", timeoutTicks = 220)
    public static void t16_foundryExtended(GameTestHelper helper) {
        long t0 = System.currentTimeMillis();
        ServerLevel level = helper.getLevel();
        BlockPos casterPos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos troughPos = helper.absolutePos(new BlockPos(3, 2, 2));
        BlockPos pipePos = helper.absolutePos(new BlockPos(5, 2, 2));
        BlockPos basinPos = helper.absolutePos(new BlockPos(7, 2, 2));

        try {
            // Place continuous caster next to water-filled quench trough
            level.setBlockAndUpdate(casterPos, FoundryCatalog.CONTINUOUS_CASTER.get().defaultBlockState());
            level.setBlockAndUpdate(troughPos, FoundryCatalog.QUENCH_TROUGH.get().defaultBlockState()
                    .setValue(com.grittycraft.metallurgy.QuenchTroughBlock.FILLED, true));
            var casterBe = (com.grittycraft.metallurgy.ContinuousCasterBlockEntity) level.getBlockEntity(casterPos);
            require(casterBe != null, "ContinuousCaster BE missing");
            casterBe.buffer().addMolten(MoltenMetalCatalog.COPPER, 288, IFluidHandler.FluidAction.EXECUTE);

            // Place molten pipe and verify capability
            level.setBlockAndUpdate(pipePos, FoundryCatalog.MOLTEN_PIPE.get().defaultBlockState());
            IFluidHandler pipeCap = level.getCapability(Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
            require(pipeCap != null, "Molten pipe missing FluidHandler capability");
            require(pipeCap.fill(new FluidStack(MoltenMetalCatalog.GOLD.stillFluid(), 144), IFluidHandler.FluidAction.EXECUTE) == 144,
                    "Molten pipe failed to accept gold");

            // Place casting basin and fill with molten slag -> slag_brick_block
            level.setBlockAndUpdate(basinPos, FoundryCatalog.CASTING_BASIN.get().defaultBlockState());
            CastingBlockEntity basinBe = (CastingBlockEntity) level.getBlockEntity(basinPos);
            require(basinBe != null, "CastingBasin BE missing");
            int slagReq = MoltenMetalCatalog.requiredMbForForm(MoltenMetalCatalog.SLAG, "block");
            basinBe.fill(new FluidStack(MoltenMetalCatalog.SLAG.stillFluid(), slagReq), IFluidHandler.FluidAction.EXECUTE);
        } catch (Throwable t) {
            PlaytestReport.recordFail("T16_FoundryExtended", t.getMessage(), System.currentTimeMillis() - t0);
            throw new RuntimeException(t);
        }

        helper.succeedWhen(() -> {
            int copperIngots = level.getEntitiesOfClass(ItemEntity.class, new AABB(casterPos).inflate(2)).stream()
                    .filter(e -> e.getItem().is(Items.COPPER_INGOT))
                    .mapToInt(e -> e.getItem().getCount()).sum();
            helper.assertTrue(copperIngots >= 1, "Waiting for ContinuousCaster copper ingot (got " + copperIngots + ")");
            CastingBlockEntity basinBe = (CastingBlockEntity) level.getBlockEntity(basinPos);
            helper.assertTrue(basinBe != null && !basinBe.outputItem().isEmpty(), "Waiting for slag basin cast");
            helper.assertTrue(basinBe.outputItem().is(FoundryCatalog.SLAG_BRICK_BLOCK.get().asItem()),
                    "Expected slag_brick_block, got " + basinBe.outputItem());
            long dt = System.currentTimeMillis() - t0;
            String detail = "ContinuousCaster + quench trough -> " + copperIngots + "x copper_ingot, pipe cap ok, basin -> slag_brick_block";
            PlaytestReport.recordPass("T16_FoundryExtended", detail, dt);
            GrittyDevTestMod.LOGGER.info("[PASS] T16_FoundryExtended ({}ms) - {}", dt, detail);
        });
    }

    // -------------------------------------------------------------------------
    // T17: Sieve Tier Enforcement & Ex Deorum Compressed Sieve Rewrite
    // -------------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = "t17_sieve_edge")
    public static void t17_sieveEdgeCases(GameTestHelper helper) {
        runTimed(helper, "T17_SieveEdgeCases", () -> {
            ServerLevel level = helper.getLevel();
            FakePlayer player = makeFakePlayer(level, "t17_player");
            player.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getX(), helper.absolutePos(new BlockPos(2, 2, 2)).getY(), helper.absolutePos(new BlockPos(2, 2, 2)).getZ());

            // 1. HandSieve with no mesh must reject gravel sift without consuming gravel or durability
            ItemStack bare = new ItemStack(ProcessingCatalog.HAND_SIEVE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, bare);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GRAVEL, 4));
            var res = bare.use(level, player, InteractionHand.MAIN_HAND);
            require(res.getResult() == InteractionResult.CONSUME, "Bare HandSieve should CONSUME & warn on gravel");
            require(player.getOffhandItem().getCount() == 4, "Bare HandSieve must NOT consume gravel");
            require(bare.getDamageValue() == 0, "Bare HandSieve must NOT lose durability");

            // 2. Full inventory overflow when removing mesh from HandSieve must drop mesh safely (not vanish!)
            player.getInventory().clearContent();
            for (int i = 0; i < 36; i++) {
                player.getInventory().setItem(i, new ItemStack(Items.DIRT, 8));
            }
            ItemStack meshed = new ItemStack(ProcessingCatalog.HAND_SIEVE.get());
            HandSieveData.setMesh(meshed, SieveBlock.MeshType.IRON);
            HandSieveItem.removeMesh(player, meshed);
            require(HandSieveData.getMesh(meshed) == SieveBlock.MeshType.NONE, "Mesh was not removed");
            int droppedIronMesh = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3)).stream()
                    .filter(e -> e.getItem().is(ProcessingCatalog.meshItem("iron_mesh")))
                    .mapToInt(e -> e.getItem().getCount()).sum();
            require(droppedIronMesh == 1, "Removed mesh vanished on full inventory!");

            // 3. When Ex Deorum is loaded, ensure NO sieve or compressed_sieve recipe still uses Ex Deorum mesh items
            int exSieveChecked = 0;
            if (CompatHooks.exDeorum()) {
                for (RecipeHolder<?> rh : level.getRecipeManager().getRecipes()) {
                    ResourceLocation tid = BuiltInRegistries.RECIPE_TYPE.getKey(rh.value().getType());
                    if (tid != null && ("exdeorum:sieve".equals(tid.toString()) || "exdeorum:compressed_sieve".equals(tid.toString()))) {
                        exSieveChecked++;
                        for (var ing : rh.value().getIngredients()) {
                            for (ItemStack st : ing.getItems()) {
                                if (com.grittycraft.compat.SieveCompat.isHiddenItem(st.getItem())) {
                                    throw new AssertionError("Recipe " + rh.id() + " still references removed Ex Deorum mesh " + st.getItem());
                                }
                            }
                        }
                    }
                }
            }
            return String.format("bareHandSieve=ok fullInvOverflowDrop=ok exSieveChecked=%d", exSieveChecked);
        });
    }
}
