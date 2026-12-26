package com.grittycraft;

import com.grittycraft.logic.GrindManager;
import com.grittycraft.logic.RemovedVanillaOres;
import com.grittycraft.logic.RemovedWorkstations;
import com.grittycraft.menu.GrindMenu;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Iterator;
import java.util.Map;

public final class GrittyEvents {
    private GrittyEvents() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, GrittyEvents::onBuildCreativeTabs);
        modEventBus.addListener(com.grittycraft.logic.BlockStackLimit::onModifyDefaultComponents);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.logic.HandMiningRestrictions::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.logic.HandMiningRestrictions::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.logic.MonsterHealthScaling::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.logic.MonsterHealthScaling::onLivingExperienceDrop);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.logic.PassiveMobScaling::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.butchery.CorpseButcheryHandler::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(com.grittycraft.compat.ButcheryCompat::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onEntityPlace);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onLootTableLoad);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> {
            com.grittycraft.multiblock.MultiblockCommands.register(e.getDispatcher());
            com.grittycraft.worldgen.OreVeinCommands.register(e.getDispatcher());
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> {
            applyRecipeFilters(e.getServer());
            com.grittycraft.worldgen.OreVeinCommands.runAudit(e.getServer().createCommandSourceStack());
        });
    }

    /**
     * Filters vanilla ({@code minecraft:}) recipes, applies optional-mod compat rewrites
     * (Ex Deorum mesh/ore-chunk takeover, external wood adaptation), and appends generated
     * external-mod woodworking recipes. Idempotent so repeated {@code OnDatapackSyncEvent}
     * calls on player join do not duplicate recipes, while {@code /reload} re-runs cleanly.
     */
    private static void applyRecipeFilters(net.minecraft.server.MinecraftServer server) {
        net.minecraft.world.item.crafting.RecipeManager manager = server.getRecipeManager();
        java.util.Collection<net.minecraft.world.item.crafting.RecipeHolder<?>> current = manager.getRecipes();
        boolean hasMinecraftCrafting = false;
        boolean hasModWood = false;
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : current) {
            String ns = holder.id().getNamespace();
            if ("minecraft".equals(ns) && holder.value().getType() != net.minecraft.world.item.crafting.RecipeType.SMELTING) {
                hasMinecraftCrafting = true;
            } else if ("grittycraft".equals(ns) && holder.id().getPath().startsWith("modwood/")) {
                hasModWood = true;
            }
        }
        com.grittycraft.wood.ModWoodRegistry.scan();
        boolean needsModWood = !com.grittycraft.wood.ModWoodRegistry.all().isEmpty() && !hasModWood;
        if (!hasMinecraftCrafting && !needsModWood) {
            return;
        }
        int total = current.size();
        java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> kept = new java.util.ArrayList<>();
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : current) {
            if ("minecraft".equals(holder.id().getNamespace())) {
                // Keep vanilla smelting recipes (charcoal, food, stone, glass, terracotta, etc.)
                // except ones explicitly replaced by GrittyCraft's timed brick / molten rules.
                if (holder.value().getType() == net.minecraft.world.item.crafting.RecipeType.SMELTING) {
                    String path = holder.id().getPath();
                    if (!path.equals("brick")
                            && !path.startsWith("iron_ingot_from_smelting")
                            && !path.startsWith("copper_ingot_from_smelting")
                            && !path.startsWith("gold_ingot_from_smelting")) {
                        kept.add(holder);
                    }
                }
                continue;
            }
            kept.add(holder);
        }
        kept = removeModdedLogToPlanksRecipes(kept, server.registryAccess());
        kept = com.grittycraft.compat.SieveCompat.transformRecipes(kept, server.registryAccess());
        kept = com.grittycraft.compat.WoodRecipeCompat.transformRecipes(kept);
        if (needsModWood) {
            com.grittycraft.wood.ModWoodRecipes.appendGeneratedRecipes(kept);
        }
        manager.replaceRecipes(kept);
        GrittyCraft.LOGGER.info("Filtered {} recipes, {} recipes remain", total - kept.size(), kept.size());
    }

    /**
     * Removes every external-mod crafting recipe that directly turns a log/stem/wood block
     * into {@code *_planks}, forcing all mods' trees through the chopping block & woodworking flow.
     */
    private static java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> removeModdedLogToPlanksRecipes(
            java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> recipes,
            net.minecraft.core.RegistryAccess registries) {
        java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> out = new java.util.ArrayList<>(recipes.size());
        int removed = 0;
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : recipes) {
            net.minecraft.world.item.crafting.Recipe<?> r = holder.value();
            if (r.getType() == net.minecraft.world.item.crafting.RecipeType.CRAFTING) {
                ItemStack res = r.getResultItem(registries);
                if (!res.isEmpty()) {
                    net.minecraft.resources.ResourceLocation resId =
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(res.getItem());
                    if (resId.getPath().endsWith("_planks") && r.getIngredients().size() == 1) {
                        var ing = r.getIngredients().get(0);
                        boolean isLogInput = false;
                        for (ItemStack s : ing.getItems()) {
                            String p = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
                            if (p.endsWith("_log") || p.endsWith("_stem") || p.endsWith("_wood")
                                    || p.endsWith("_hyphae") || p.equals("bamboo_block")) {
                                isLogInput = true;
                                break;
                            }
                        }
                        if (isLogInput) {
                            removed++;
                            continue;
                        }
                    }
                }
            }
            out.add(holder);
        }
        if (removed > 0) {
            GrittyCraft.LOGGER.info("Removed {} modded log-to-planks recipes", removed);
        }
        return out;
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrindManager.clear(serverPlayer);
            com.grittycraft.compat.GrittyInventoryCraftingManager.onLogout(serverPlayer);
        }
    }

    /**
     * Removes every vanilla ({@code minecraft:}) recipe before the recipe list is synced to
     * clients. Only recipes added by mods remain craftable. Optional-mod compat hooks
     * (e.g. Ex Deorum mesh replacement) run on the remaining list before it is stored.
     */
    public static void onDatapackSync(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        applyRecipeFilters(event.getPlayerList().getServer());
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            com.grittycraft.compat.GrittyInventoryPatcher.patch(serverPlayer.inventoryMenu);
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            com.grittycraft.compat.GrittyInventoryPatcher.patch(serverPlayer.inventoryMenu);
        }
    }

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        java.util.List<ItemStack> toRemove = new java.util.ArrayList<>();
        for (ItemStack stack : event.getSearchEntries()) {
            if (RemovedWorkstations.isDisabledItem(stack.getItem())
                    || RemovedVanillaOres.isDisabledItem(stack.getItem())
                    || com.grittycraft.compat.SieveCompat.isHiddenItem(stack.getItem())
                    || com.grittycraft.compat.ButcheryCompat.isSupersededItem(stack.getItem())) {
                toRemove.add(stack);
            }
        }
        for (ItemStack stack : toRemove) {
            event.remove(stack, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        if (RemovedWorkstations.isDisabledBlock(state.getBlock())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (state.is(BlockTags.LOGS) && isDagger(stack)) {
            if (!level.isClientSide) {
                if (!com.grittycraft.logic.HungerMechanics.hasFood(player, 2)) {
                    player.displayClientMessage(Component.literal("§c饱食度不足（需要 1 格饱食度），无法割取树胶"), true);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.CONSUME);
                    return;
                }
                com.grittycraft.logic.HungerMechanics.consumeFood(player, 2);
                if (!player.isCreative() && stack.isDamageableItem()) {
                    stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                }
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AXE_STRIP,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.2F);
                if (level.getRandom().nextFloat() < 0.10F) {
                    Block.popResource(level, pos.relative(event.getFace() != null ? event.getFace() : net.minecraft.core.Direction.UP),
                            new ItemStack(GrittyItems.TREE_RESIN.get()));
                    player.displayClientMessage(Component.literal("§a成功割取到树胶！"), true);
                } else {
                    player.displayClientMessage(Component.literal("§7未能割取到树胶…"), true);
                }
            }
            player.swing(event.getHand());
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }
        if (com.grittycraft.metallurgy.MortarQuernProcessing.tryProcess(level, pos, state, player, stack)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }
        if (!stack.is(GrittyTags.GRINDING_MATERIALS) || !state.is(GrittyTags.GRINDABLE_BLOCKS)) {
            return;
        }
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        serverPlayer.openMenu(
                new SimpleMenuProvider(
                        (containerId, inventory, p) -> new GrindMenu(containerId, inventory, pos),
                        Component.translatable("container.grittycraft.grind")
                ),
                pos
        );
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getPlayer();
        if (player != null && player.isCreative()) {
            return;
        }
        BlockState state = event.getState();
        BlockPos pos = event.getPos();

        if (state.is(BlockTags.LEAVES)) {
            if (level.getRandom().nextFloat() < 0.15F) {
                Block.popResource(level, pos, new ItemStack(GrittyItems.SOFT_BRANCH.get()));
            }
        } else if (isVineLike(state)) {
            if (level.getRandom().nextFloat() < 0.35F) {
                Block.popResource(level, pos, new ItemStack(GrittyItems.GRASS_FIBER.get()));
            }
        } else if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)) {
            if (level.getRandom().nextFloat() < 0.25F) {
                Block.popResource(level, pos, new ItemStack(GrittyItems.GRASS_FIBER.get()));
            }
        } else if (state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN)) {
            if (level.getRandom().nextFloat() < 0.45F) {
                Block.popResource(level, pos, new ItemStack(GrittyItems.GRASS_FIBER.get()));
            }
        } else if (state.is(Blocks.GRAVEL)) {
            if (level.getRandom().nextFloat() < 0.25F) {
                Block.popResource(level, pos, new ItemStack(Items.FLINT));
            }
        } else if (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)) {
            if (level.getRandom().nextFloat() < 0.10F) {
                Block.popResource(level, pos, new ItemStack(Items.FLINT));
            }
        }
    }

    private static boolean isDagger(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(GrittyItems.FLINT_DAGGER.get())) {
            return true;
        }
        return stack.getItem() instanceof com.grittycraft.tool.ModularSwordItem ms
                && ms.toolType() == com.grittycraft.tool.ToolType.DAGGER;
    }

    private static boolean isVineLike(BlockState state) {
        return state.is(Blocks.VINE)
                || state.is(Blocks.CAVE_VINES)
                || state.is(Blocks.CAVE_VINES_PLANT)
                || state.is(Blocks.TWISTING_VINES)
                || state.is(Blocks.TWISTING_VINES_PLANT)
                || state.is(Blocks.WEEPING_VINES)
                || state.is(Blocks.WEEPING_VINES_PLANT);
    }

    public static void onEntityPlace(BlockEvent.EntityPlaceEvent event) {
        if (RemovedWorkstations.isDisabledBlock(event.getPlacedBlock().getBlock())) {
            event.setCanceled(true);
        }
    }

    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (RemovedWorkstations.isDisabledLootTable(event.getName())
                || RemovedVanillaOres.isDisabledLootTable(event.getName())) {
            event.setCanceled(true);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrindManager.tick(serverPlayer);
            com.grittycraft.compat.GrittyInventoryCraftingManager.tick(serverPlayer);
            com.grittycraft.logic.HungerMechanics.tick(serverPlayer);
        }
    }
}
