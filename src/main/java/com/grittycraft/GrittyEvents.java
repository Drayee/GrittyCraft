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
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;

import java.util.Iterator;
import java.util.Map;

public final class GrittyEvents {
    private GrittyEvents() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(GrittyEvents::onBuildCreativeTabs);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onBlockBreak);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onEntityPlace);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onLootTableLoad);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onDatapackSync);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(GrittyEvents::onPlayerRespawn);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent e) ->
                com.grittycraft.multiblock.MultiblockCommands.register(e.getDispatcher()));
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrindManager.clear(serverPlayer);
        }
    }

    /**
     * Removes every vanilla ({@code minecraft:}) recipe before the recipe list is synced to
     * clients. Only recipes added by mods remain craftable.
     */
    public static void onDatapackSync(net.minecraftforge.event.OnDatapackSyncEvent event) {
        net.minecraft.world.item.crafting.RecipeManager manager =
                event.getPlayerList().getServer().getRecipeManager();
        int total = manager.getRecipes().size();
        java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> kept = manager.getRecipes().stream()
                .filter(holder -> !"minecraft".equals(holder.id().getNamespace()))
                .toList();
        manager.replaceRecipes(kept);
        GrittyCraft.LOGGER.info("Removed {} vanilla recipes, {} recipes remain", total - kept.size(), kept.size());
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
        Iterator<Map.Entry<ItemStack, net.minecraft.world.item.CreativeModeTab.TabVisibility>> iterator =
                event.getEntries().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ItemStack, net.minecraft.world.item.CreativeModeTab.TabVisibility> entry = iterator.next();
            if (RemovedWorkstations.isDisabledItem(entry.getKey().getItem())) {
                iterator.remove();
            }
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

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (event.player instanceof ServerPlayer serverPlayer) {
            GrindManager.tick(serverPlayer);
        }
    }
}
