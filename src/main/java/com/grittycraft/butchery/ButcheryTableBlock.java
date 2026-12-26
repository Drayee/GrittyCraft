package com.grittycraft.butchery;

import com.grittycraft.compat.ButcheryCompat;
import com.grittycraft.logic.HungerMechanics;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.tool.ModularSwordItem;
import com.grittycraft.tool.ToolType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Built-in butchery table block: place a {@link CorpseItem}, then right-click with a
 * dagger/knife/axe to carve it.
 * <ul>
 *   <li>Mob corpse: yields 5x–10x of every stored drop (+ bonus bone / blood glue).</li>
 *   <li>Player corpse: restores 1x of every stored player item + 4–8 rotten flesh + 1–3 bone.</li>
 * </ul>
 */
public class ButcheryTableBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ButcheryTableBlock> CODEC = simpleCodec(ButcheryTableBlock::new);
    public static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);

    public ButcheryTableBlock(Properties properties) {
        super(properties);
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
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ButcheryTableBlockEntity(pos, state);
    }

    private static boolean isCarvingTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(GrittyItems.FLINT_DAGGER.get()) || stack.is(ItemTags.AXES) || stack.getItem() instanceof AxeItem) {
            return true;
        }
        return stack.getItem() instanceof ModularSwordItem ms && ms.toolType() == ToolType.DAGGER;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (ButcheryCompat.isLoaded()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof ButcheryTableBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!be.hasCorpse() && stack.is(ButcheryCatalog.CORPSE.get())) {
            if (!level.isClientSide) {
                be.setCorpse(stack.copyWithCount(1));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.7F, 0.9F);
                player.displayClientMessage(Component.literal("§e已放置尸体，手持匕首或斧头右键分尸"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (be.hasCorpse() && isCarvingTool(stack)) {
            if (!level.isClientSide) {
                if (!HungerMechanics.hasFood(player, 2)) {
                    player.displayClientMessage(Component.literal("§c饱食度不足（需要 1 格饱食度），无法分尸"), true);
                    return ItemInteractionResult.CONSUME;
                }
                HungerMechanics.consumeFood(player, 2);
                if (!player.isCreative() && stack.isDamageableItem()) {
                    stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                }
                carveCorpse(level, pos, be.takeCorpse(), player);
            }
            player.swing(hand);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (ButcheryCompat.isLoaded()) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof ButcheryTableBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (be.hasCorpse() && player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                ItemStack corpse = be.takeCorpse();
                if (!player.getInventory().add(corpse)) {
                    player.drop(corpse, false);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal(
                    be.hasCorpse() ? "§e手持匕首/斧头右键分尸，Shift+空手右键取回尸体" : "§7手持尸体右键放置到分尸台上"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void carveCorpse(Level level, BlockPos pos, ItemStack corpse, Player player) {
        RandomSource rand = level.getRandom();
        List<ItemStack> drops = CorpseItem.readDrops(corpse, level.registryAccess());
        BlockPos dropPos = pos.above();

        if (CorpseItem.isPlayerCorpse(corpse)) {
            // Player corpse: restore 1x player inventory + 4-8 rotten flesh + 1-3 bone
            for (ItemStack s : drops) {
                Block.popResource(level, dropPos, s.copy());
            }
            Block.popResource(level, dropPos, new ItemStack(Items.ROTTEN_FLESH, 4 + rand.nextInt(5)));
            Block.popResource(level, dropPos, new ItemStack(Items.BONE, 1 + rand.nextInt(3)));
            player.displayClientMessage(Component.literal("§a已拆解玩家尸体，物品已全部掉落"), true);
        } else {
            // Mob corpse: multiply drops by 5x - 10x!
            int mult = 5 + rand.nextInt(6);
            for (ItemStack s : drops) {
                int total = s.getCount() * mult;
                while (total > 0) {
                    int chunk = Math.min(s.getMaxStackSize(), total);
                    ItemStack out = s.copyWithCount(chunk);
                    Block.popResource(level, dropPos, out);
                    total -= chunk;
                }
            }
            if (rand.nextFloat() < 0.40F) {
                Block.popResource(level, dropPos, new ItemStack(Items.BONE, 1 + rand.nextInt(2)));
            }
            if (rand.nextFloat() < 0.30F) {
                Block.popResource(level, dropPos, new ItemStack(GrittyItems.BLOOD_GLUE.get(), 1));
            }
            player.displayClientMessage(Component.literal("§a分尸完成！（掉落倍率 ×" + mult + "）"), true);
        }

        level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.BLOCKS, 0.9F, 0.9F);
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 0.6F, 0.8F);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    12, 0.25, 0.15, 0.25, 0.05);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ButcheryTableBlockEntity be && be.hasCorpse()) {
            Block.popResource(level, pos, be.takeCorpse());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
