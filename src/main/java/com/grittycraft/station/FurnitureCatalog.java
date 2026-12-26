package com.grittycraft.station;

import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.workbench.WorkbenchStationBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registers the glue maker, base wooden furniture, and all 10 wood-type variants (50 blocks)
 * per {@code docs/handoff/ART_TO_CODE_HANDOFF.md}.
 */
public final class FurnitureCatalog {
    public static final VoxelShape TABLE_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
    public static final VoxelShape GLUE_MAKER_SHAPE = Block.box(1.5, 0.0, 0.4, 14.5, 12.2, 14.0);
    public static final VoxelShape CABINET_SHAPE = Block.box(0.4, 0.0, 0.4, 15.6, 15.6, 15.6);
    public static final VoxelShape CHAIR_SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    public static final VoxelShape BENCH_SHAPE = Block.box(1.0, 0.0, 3.5, 15.0, 8.6, 12.5);

    public static final String[] WOOD_TYPES = {
            "oak", "spruce", "birch", "jungle", "acacia",
            "dark_oak", "mangrove", "cherry", "crimson", "warped"
    };

    private static final List<DeferredHolder<Block, Block>> ALL_BLOCKS = new ArrayList<>();

    public static final DeferredHolder<Block, Block> GLUE_MAKER = regBlock("glue_maker",
            () -> new GlueMakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.0F).noOcclusion()
                    .lightLevel(state -> state.getValue(GlueMakerBlock.STAGE) >= 1 ? 8 : 0)));

    public static final DeferredHolder<Block, Block> SEED_EXTRACTOR = regBlock("seed_extractor",
            () -> new com.grittycraft.machine.MachineBlocks.SeedExtractorBlock(woodProps(2.2F)));

    public static final DeferredHolder<Block, Block> WOOD_DISASSEMBLER = regBlock("wood_disassembler",
            () -> new com.grittycraft.machine.MachineBlocks.WoodDisassemblerBlock(woodProps(2.4F)));

    public static final DeferredHolder<Block, Block> WOODEN_TABLE = regBlock("wooden_table",
            () -> new WoodenTableBlock(woodProps(1.8F)));

    public static final DeferredHolder<Block, Block> WOODEN_CABINET = regBlock("wooden_cabinet",
            () -> new ShapedFacingBlock(CABINET_SHAPE, woodProps(2.0F)));

    public static final DeferredHolder<Block, Block> WORK_TABLE = regBlock("work_table",
            () -> new WorkTableBlock(woodProps(2.2F)));

    public static final DeferredHolder<Block, Block> WOODEN_CHAIR = regBlock("wooden_chair",
            () -> new ShapedFacingBlock(CHAIR_SHAPE, woodProps(1.5F)));

    public static final DeferredHolder<Block, Block> WOODEN_BENCH = regBlock("wooden_bench",
            () -> new ShapedFacingBlock(BENCH_SHAPE, woodProps(1.6F)));

    static {
        for (String w : WOOD_TYPES) {
            regBlock(w + "_table", () -> new WoodenTableBlock(woodProps(1.8F)));
            regBlock(w + "_work_table", () -> new WorkTableBlock(woodProps(2.2F)));
            regBlock(w + "_cabinet", () -> new ShapedFacingBlock(CABINET_SHAPE, woodProps(2.0F)));
            regBlock(w + "_chair", () -> new ShapedFacingBlock(CHAIR_SHAPE, woodProps(1.5F)));
            regBlock(w + "_bench", () -> new ShapedFacingBlock(BENCH_SHAPE, woodProps(1.6F)));
        }
    }

    private FurnitureCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    public static List<DeferredHolder<Block, Block>> allBlocks() {
        return Collections.unmodifiableList(ALL_BLOCKS);
    }

    private static BlockBehaviour.Properties woodProps(float strength) {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .sound(SoundType.WOOD)
                .strength(strength)
                .noOcclusion();
    }

    /** Connects any wooden table / work table variant to each other and to any workbench station. */
    public static boolean canConnectTable(BlockState neighbor) {
        Block b = neighbor.getBlock();
        return b instanceof WoodenTableBlock
                || b instanceof WorkTableBlock
                || b instanceof WorkbenchStationBlock;
    }

    private static DeferredHolder<Block, Block> regBlock(String name, java.util.function.Supplier<Block> factory) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(name, factory);
        GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL_BLOCKS.add(block);
        return block;
    }

    /** Simple horizontal-facing non-full furniture block with custom {@link VoxelShape}. */
    public static class ShapedFacingBlock extends HorizontalDirectionalBlock {
        public static final MapCodec<ShapedFacingBlock> CODEC = simpleCodec(p -> new ShapedFacingBlock(CABINET_SHAPE, p));
        private final VoxelShape shape;

        public ShapedFacingBlock(VoxelShape shape, Properties properties) {
            super(properties);
            this.shape = shape;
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
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return this.shape;
        }
    }

    /** Three-stage glue maker matching {@code blockstates/glue_maker.json}: {@code stage=0..2}. */
    public static class GlueMakerBlock extends HorizontalDirectionalBlock implements EntityBlock {
        public static final MapCodec<GlueMakerBlock> CODEC = simpleCodec(GlueMakerBlock::new);
        public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);

        public GlueMakerBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any()
                    .setValue(FACING, Direction.NORTH)
                    .setValue(STAGE, 0));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, STAGE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(STAGE, 0);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return GLUE_MAKER_SHAPE;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new com.grittycraft.machine.GlueMakerBlockEntity(pos, state);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
                Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
            if (level.isClientSide || type != com.grittycraft.registry.GrittyBlockEntities.GLUE_MAKER.get()) {
                return null;
            }
            return (lvl, p, st, be) -> com.grittycraft.machine.GlueMakerBlockEntity.serverTick(
                    lvl, p, st, (com.grittycraft.machine.GlueMakerBlockEntity) be);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hitResult) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof com.grittycraft.machine.GlueMakerBlockEntity be) {
                player.openMenu(be, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hitResult) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof com.grittycraft.machine.GlueMakerBlockEntity be) {
                player.openMenu(be, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
            if (!state.is(newState.getBlock())
                    && level.getBlockEntity(pos) instanceof com.grittycraft.machine.GlueMakerBlockEntity be) {
                be.dropContents();
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    /** Multipart table with 4 horizontal connection properties and 3D tabletop clutter ({@code clutter=0..3}). */
    public static class WoodenTableBlock extends Block implements EntityBlock {
        public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
        public static final BooleanProperty EAST = BlockStateProperties.EAST;
        public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
        public static final BooleanProperty WEST = BlockStateProperties.WEST;
        public static final IntegerProperty CLUTTER = IntegerProperty.create("clutter", 0, 3);

        public WoodenTableBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any()
                    .setValue(NORTH, false).setValue(EAST, false)
                    .setValue(SOUTH, false).setValue(WEST, false)
                    .setValue(CLUTTER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(NORTH, EAST, SOUTH, WEST, CLUTTER);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Level level = ctx.getLevel();
            BlockPos pos = ctx.getClickedPos();
            return this.defaultBlockState()
                    .setValue(NORTH, canConnectTable(level.getBlockState(pos.north())))
                    .setValue(EAST, canConnectTable(level.getBlockState(pos.east())))
                    .setValue(SOUTH, canConnectTable(level.getBlockState(pos.south())))
                    .setValue(WEST, canConnectTable(level.getBlockState(pos.west())))
                    .setValue(CLUTTER, 0);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                         LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
            if (dir == Direction.UP && !level.isClientSide()
                    && level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage) {
                storage.onTopStateChanged();
            }
            if (dir.getAxis().isHorizontal()) {
                return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir), canConnectTable(neighborState));
            }
            return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return TABLE_SHAPE;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TableStorageBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hitResult) {
            if (level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage && storage.canOpenGui()) {
                if (!level.isClientSide) {
                    player.openMenu(storage, pos);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hitResult) {
            if (level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage && storage.canOpenGui()) {
                if (!level.isClientSide) {
                    player.openMenu(storage, pos);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage) {
                storage.dropContents();
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    /** Multipart workbench-style table with {@code facing}, 4 connections, {@code clutter=0..3}, and {@code drawer=0..2}. */
    public static class WorkTableBlock extends HorizontalDirectionalBlock implements EntityBlock {
        public static final MapCodec<WorkTableBlock> CODEC = simpleCodec(WorkTableBlock::new);
        public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
        public static final BooleanProperty EAST = BlockStateProperties.EAST;
        public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
        public static final BooleanProperty WEST = BlockStateProperties.WEST;
        public static final IntegerProperty CLUTTER = IntegerProperty.create("clutter", 0, 3);
        public static final IntegerProperty DRAWER = IntegerProperty.create("drawer", 0, 2);

        public WorkTableBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any()
                    .setValue(FACING, Direction.NORTH)
                    .setValue(NORTH, false).setValue(EAST, false)
                    .setValue(SOUTH, false).setValue(WEST, false)
                    .setValue(CLUTTER, 0)
                    .setValue(DRAWER, 0));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, NORTH, EAST, SOUTH, WEST, CLUTTER, DRAWER);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Level level = ctx.getLevel();
            BlockPos pos = ctx.getClickedPos();
            return this.defaultBlockState()
                    .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                    .setValue(NORTH, canConnectTable(level.getBlockState(pos.north())))
                    .setValue(EAST, canConnectTable(level.getBlockState(pos.east())))
                    .setValue(SOUTH, canConnectTable(level.getBlockState(pos.south())))
                    .setValue(WEST, canConnectTable(level.getBlockState(pos.west())))
                    .setValue(CLUTTER, 0)
                    .setValue(DRAWER, 0);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                         LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
            if (dir == Direction.UP && !level.isClientSide()
                    && level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage) {
                storage.onTopStateChanged();
            }
            if (dir.getAxis().isHorizontal()) {
                return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir), canConnectTable(neighborState));
            }
            return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return TABLE_SHAPE;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TableStorageBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hitResult) {
            if (level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage && storage.canOpenGui()) {
                if (!level.isClientSide) {
                    player.openMenu(storage, pos);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hitResult) {
            if (level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage && storage.canOpenGui()) {
                if (!level.isClientSide) {
                    player.openMenu(storage, pos);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage) {
                storage.dropContents();
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }
}
