package com.grittycraft.cooking;

import com.grittycraft.multiblock.MultiblockCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Interactive stone or iron cooking pot placed over a heat source (campfire, fire, magma, fire ember).
 * <ul>
 *   <li>Right-click with water bucket -> fills pot with water (stage 1).</li>
 *   <li>Right-click with seeds / apple / vegetable / flower over heat -> brews porridge or flower tea!</li>
 *   <li>Right-click cooked pot with a wooden bowl -> scoops out hot porridge / tea!</li>
 * </ul>
 */
public class CookingPotBlock extends Block {
    /** 0=empty, 1=water, 2=seed_porridge, 3=apple_porridge, 4=vegetable_porridge, 5=flower_tea */
    public static final IntegerProperty CONTENT = IntegerProperty.create("content", 0, 5);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 10, 14);
    private final boolean iron;

    public CookingPotBlock(boolean iron, Properties properties) {
        super(properties);
        this.iron = iron;
        this.registerDefaultState(this.stateDefinition.any().setValue(CONTENT, 0));
    }

    public boolean isIron() {
        return this.iron;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CONTENT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(CookingCatalog.POT_STAND.get());
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.core.Direction direction, BlockState neighborState,
                                     net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == net.minecraft.core.Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    public static boolean hasHeatBelow(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(CookingCatalog.POT_STAND.get())) {
            below = level.getBlockState(pos.below(2));
        }
        return below.is(Blocks.CAMPFIRE) || below.is(Blocks.SOUL_CAMPFIRE)
                || below.is(Blocks.FIRE) || below.is(Blocks.SOUL_FIRE)
                || below.is(Blocks.LAVA) || below.is(Blocks.MAGMA_BLOCK)
                || below.is(MultiblockCatalog.FIRE_EMBER.get());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        int content = state.getValue(CONTENT);

        // 1. Fill empty pot with water
        if (content == 0 && stack.is(Items.WATER_BUCKET)) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(CONTENT, 1), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.9F, 1.0F);
                player.displayClientMessage(Component.literal("§b已加水，放在火源上方并投入食材即可烹煮"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // 2. Cook ingredient in water over heat
        if (content == 1) {
            int cooked = resolveRecipe(stack);
            if (cooked > 0) {
                if (!level.isClientSide) {
                    if (!hasHeatBelow(level, pos)) {
                        player.displayClientMessage(Component.literal("§c锅底下方需要热源（营火/火焰/余烬火床）"), true);
                        return ItemInteractionResult.CONSUME;
                    }
                    level.setBlock(pos, state.setValue(CONTENT, cooked), Block.UPDATE_ALL);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                                6, 0.18, 0.1, 0.18, 0.02);
                    }
                    player.displayClientMessage(Component.literal("§a烹煮完成！请用木碗右键盛出"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        // 3. Scoop finished dish with a bowl (iron pot yields 2 servings!)
        if (content >= 2 && stack.is(Items.BOWL)) {
            if (!level.isClientSide) {
                Item dish = dishForContent(content);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                ItemStack out = new ItemStack(dish, this.iron ? 2 : 1);
                if (!player.getInventory().add(out)) {
                    player.drop(out, false);
                }
                level.setBlock(pos, state.setValue(CONTENT, 0), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            int c = state.getValue(CONTENT);
            String msg = switch (c) {
                case 0 -> "§7空锅：用水桶右键加水";
                case 1 -> hasHeatBelow(level, pos)
                        ? "§b热水就绪：投入种子/苹果/蔬菜/花朵烹煮"
                        : "§e已加水，但下方缺少热源（营火/余烬火床）";
                default -> "§a已煮好！手持木碗右键盛出" + (this.iron ? "（铁锅产出 x2）" : "");
            };
            player.displayClientMessage(Component.literal(msg), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static int resolveRecipe(ItemStack stack) {
        if (stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS)
                || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.WHEAT)) {
            return 2;
        }
        if (stack.is(Items.APPLE) || stack.is(Items.SWEET_BERRIES)) {
            return 3;
        }
        if (stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(Items.BEETROOT)) {
            return 4;
        }
        if (stack.is(ItemTags.FLOWERS)) {
            return 5;
        }
        return 0;
    }

    private static Item dishForContent(int content) {
        return switch (content) {
            case 2 -> CookingCatalog.SEED_PORRIDGE.get();
            case 3 -> CookingCatalog.APPLE_PORRIDGE.get();
            case 4 -> CookingCatalog.VEGETABLE_PORRIDGE.get();
            case 5 -> CookingCatalog.FLOWER_TEA.get();
            default -> CookingCatalog.PORRIDGE_BOWL.get();
        };
    }
}
