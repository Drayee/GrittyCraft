package com.grittycraft.station;

import com.grittycraft.GrittyCraft;
import com.grittycraft.logic.HungerMechanics;
import com.grittycraft.registry.GrittyItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive chopping block (stump):
 * - Right-click with any log to place it on the stump.
 * - Right-click the placed log with an axe ({@code #grittycraft:tools/axe}) to split it into
 *   2 matching planks + 50% chance for 1 sawdust ({@code grittycraft:sawdust}).
 * - Right-click with an empty hand to retrieve the placed log.
 */
public class ChoppingBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ChoppingBlock> CODEC = simpleCodec(ChoppingBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 5, 15);
    private static final TagKey<Item> AXE_TOOL_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/axe"));

    public ChoppingBlock(Properties properties) {
        super(properties.noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChoppingBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof ChoppingBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 1. Place a log onto an empty chopping block
        if (!be.hasLog() && isSupportedLog(stack)) {
            if (!level.isClientSide) {
                be.setLog(stack);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // 2. Chop the placed log with an axe -> 2 matching planks + 50% chance of 1 sawdust (costs 1 drumstick = 2 food)
        if (be.hasLog() && stack.is(AXE_TOOL_TAG)) {
            if (!level.isClientSide) {
                if (!HungerMechanics.hasFood(player, 2)) {
                    player.displayClientMessage(Component.literal("§c饱食度不足（需要 1 格饱食度），无法劈砍木头"), true);
                    return ItemInteractionResult.CONSUME;
                }
                ItemStack log = be.takeLog();
                Item planks = resolvePlanksForLog(log);
                Block.popResource(level, pos.above(), new ItemStack(planks, 2));
                if (level.getRandom().nextFloat() < 0.5F) {
                    Block.popResource(level, pos.above(), new ItemStack(GrittyItems.SAWDUST.get(), 1));
                }
                HungerMechanics.consumeFood(player, 2);
                if (!player.isCreative() && stack.isDamageableItem()) {
                    EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                    stack.hurtAndBreak(1, player, slot);
                }
                level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 0.95F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof ChoppingBlockEntity be && be.hasLog()) {
            if (!level.isClientSide) {
                ItemStack log = be.takeLog();
                if (!player.getInventory().add(log)) {
                    Block.popResource(level, pos.above(), log);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ChoppingBlockEntity be && be.hasLog()) {
            Block.popResource(level, pos, be.takeLog());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static boolean isSupportedLog(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ItemTags.LOGS) || stack.is(Items.BAMBOO_BLOCK) || stack.is(Items.STRIPPED_BAMBOO_BLOCK));
    }

    private static Item resolvePlanksForLog(ItemStack log) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(log.getItem());
        String path = id.getPath();
        // Strip optional prefixes/suffixes (stripped_*, *_log, *_wood, *_stem, *_hyphae, *_block)
        if (path.startsWith("stripped_")) {
            path = path.substring("stripped_".length());
        }
        for (String suffix : new String[]{"_log", "_wood", "_stem", "_hyphae", "_block"}) {
            if (path.endsWith(suffix)) {
                path = path.substring(0, path.length() - suffix.length());
                break;
            }
        }
        Item planks = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path + "_planks"));
        return planks == Items.AIR ? Items.OAK_PLANKS : planks;
    }
}
