package com.grittycraft;

import com.grittycraft.logic.GrindManager;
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
        modEventBus.addListener(GrittyEvents::onBuildCreativeTabs);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onEntityPlace);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onLootTableLoad);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(GrittyEvents::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) ->
                com.grittycraft.multiblock.MultiblockCommands.register(e.getDispatcher()));
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrindManager.clear(serverPlayer);
        }
    }

    /**
     * Removes every vanilla ({@code minecraft:}) recipe before the recipe list is synced to
     * clients. Only recipes added by mods remain craftable. Optional-mod compat hooks
     * (e.g. Ex Deorum mesh replacement) run on the remaining list before it is stored.
     */
    public static void onDatapackSync(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        net.minecraft.world.item.crafting.RecipeManager manager =
                event.getPlayerList().getServer().getRecipeManager();
        int total = manager.getRecipes().size();
        java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> kept = new java.util.ArrayList<>();
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : manager.getRecipes()) {
            if (!"minecraft".equals(holder.id().getNamespace())) {
                kept.add(holder);
            }
        }
        kept = com.grittycraft.compat.SieveCompat.transformRecipes(kept);
        manager.replaceRecipes(kept);
        GrittyCraft.LOGGER.info("Filtered {} recipes, {} recipes remain", total - kept.size(), kept.size());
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
                    || com.grittycraft.compat.SieveCompat.isHiddenItem(stack.getItem())) {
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
            if (level.getRandom().nextFloat() < 0.20F) {
                Block.popResource(level, pos, new ItemStack(GrittyItems.GRASS_FIBER.get()));
            }
            if (level.getRandom().nextFloat() < 0.15F) {
                Block.popResource(level, pos, new ItemStack(GrittyItems.BRANCH.get()));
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
        if (RemovedWorkstations.isDisabledLootTable(event.getName())) {
            event.setCanceled(true);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrindManager.tick(serverPlayer);
        }
    }
}
