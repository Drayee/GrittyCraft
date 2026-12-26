package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.station.ChoppingBlock;
import com.grittycraft.station.StationCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registers non-full wood stump blocks for all 11 Minecraft wood types,
 * reusing {@code grittycraft:block/template_chopping_block} with native vanilla log/stem textures.
 */
public final class StumpCatalog {
    public static final VoxelShape SHAPE = Shapes.block();

    public record WoodDef(String id, MapColor color, SoundType sound) {
    }

    public static final List<WoodDef> WOODS = List.of(
            new WoodDef("oak", MapColor.WOOD, SoundType.WOOD),
            new WoodDef("spruce", MapColor.PODZOL, SoundType.WOOD),
            new WoodDef("birch", MapColor.SAND, SoundType.WOOD),
            new WoodDef("jungle", MapColor.DIRT, SoundType.WOOD),
            new WoodDef("acacia", MapColor.COLOR_ORANGE, SoundType.WOOD),
            new WoodDef("dark_oak", MapColor.COLOR_BROWN, SoundType.WOOD),
            new WoodDef("mangrove", MapColor.COLOR_RED, SoundType.WOOD),
            new WoodDef("cherry", MapColor.TERRACOTTA_WHITE, SoundType.CHERRY_WOOD),
            new WoodDef("crimson", MapColor.CRIMSON_STEM, SoundType.NETHER_WOOD),
            new WoodDef("warped", MapColor.WARPED_STEM, SoundType.NETHER_WOOD)
    );

    private static final List<DeferredHolder<Block, Block>> ALL_BLOCKS = new ArrayList<>();
    private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();
    private static final java.util.Map<String, DeferredHolder<Block, Block>> BY_WOOD = new java.util.LinkedHashMap<>();

    private StumpCatalog() {
    }

    public static void init() {
        for (WoodDef wood : WOODS) {
            String regName = wood.id() + "_stump";
            DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                    regName,
                    () -> new StumpBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(wood.color())
                                    .sound(wood.sound())
                                    .strength(2.0F, 2.5F)
                            )
            );
            DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                    regName,
                    () -> new BlockItem(block.get(), new Item.Properties())
            );
            ALL_BLOCKS.add(block);
            ALL_ITEMS.add(item);
            BY_WOOD.put(wood.id(), block);
        }
    }

    /**
     * Resolves the matching species stump block for a vanilla log/stem block state,
     * or returns {@code null} if no matching stump exists.
     */
    public static Block forLog(BlockState logState) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(logState.getBlock());
        String path = id.getPath();
        if (path.startsWith("stripped_")) {
            path = path.substring("stripped_".length());
        }
        for (String suffix : new String[]{"_log", "_wood", "_stem", "_hyphae"}) {
            if (path.endsWith(suffix)) {
                path = path.substring(0, path.length() - suffix.length());
                break;
            }
        }
        DeferredHolder<Block, Block> holder = BY_WOOD.get(path);
        return holder != null ? holder.get() : null;
    }

    public static List<DeferredHolder<Block, Block>> allBlocks() {
        return Collections.unmodifiableList(ALL_BLOCKS);
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }

    private static final TagKey<Item> AXE_TOOL_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/axe"));

    private static final class StumpBlock extends Block {
        private StumpBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hitResult) {
            if (stack.is(AXE_TOOL_TAG) && level.isEmptyBlock(pos.above())) {
                if (!level.isClientSide) {
                    BlockState choppingBlock = StationCatalog.CHOPPING_BLOCK.get().defaultBlockState()
                            .setValue(ChoppingBlock.FACING, player.getDirection().getOpposite());
                    level.setBlock(pos, choppingBlock, Block.UPDATE_ALL);
                    if (!player.isCreative() && stack.isDamageableItem()) {
                        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                        stack.hurtAndBreak(1, player, slot);
                    }
                    level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 0.9F);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
    }
}
