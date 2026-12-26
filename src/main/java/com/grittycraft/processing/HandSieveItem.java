package com.grittycraft.processing;

import com.grittycraft.processing.sieve.SieveDrop;
import com.grittycraft.processing.sieve.SieveLoot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Hand-held sieve. One of the 13 GrittyCraft sieve meshes can be installed into it; the
 * installed mesh is stored in {@link HandSieveData#MESH} and displayed through the
 * {@code grittycraft:mesh} item model override.
 *
 * <p>Installing a mesh:
 * <ul>
 *   <li>hold the hand sieve and right-click while the other hand holds a mesh, or</li>
 *   <li>hold a mesh and right-click while the other hand holds the hand sieve, or</li>
 *   <li>in the inventory, right-click a mesh onto the hand sieve (or right-click the hand
 *       sieve onto a mesh slot).</li>
 * </ul>
 * Removing: sneak + right-click with an empty other hand, or right-click the hand sieve onto
 * an empty inventory slot. The removed mesh is returned to the player.
 */
public class HandSieveItem extends Item {
    public HandSieveItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);

        if (SieveBlock.meshTypeFor(other) != null) {
            if (!level.isClientSide) {
                installMesh(player, stack, other);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player.isShiftKeyDown() && other.isEmpty() && HandSieveData.getMesh(stack) != SieveBlock.MeshType.NONE) {
            if (!level.isClientSide) {
                removeMesh(player, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        // Sift an ingredient held in the other hand.
        if (!other.isEmpty()) {
            SieveBlock.MeshType mesh = HandSieveData.getMesh(stack);
            List<SieveDrop> drops = SieveLoot.matchingDrops(level, mesh, other);
            if (!drops.isEmpty()) {
                if (level instanceof ServerLevel serverLevel) {
                    for (ItemStack out : SieveLoot.rollDrops(serverLevel, drops)) {
                        if (!player.getInventory().add(out)) {
                            player.drop(out, false);
                        }
                    }
                    if (!player.getAbilities().instabuild) {
                        other.shrink(1);
                        EquipmentSlot eqSlot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                        stack.hurtAndBreak(1, player, eqSlot);
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS,
                            0.7F, 0.85F + level.random.nextFloat() * 0.3F);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (SieveLoot.hasInputRecipe(level, other)) {
                if (!level.isClientSide) {
                    Component msg = mesh == SieveBlock.MeshType.NONE
                            ? Component.translatable("message.grittycraft.sieve.no_mesh")
                            : Component.translatable("message.grittycraft.sieve.mesh_too_low");
                    player.displayClientMessage(msg, true);
                }
                return InteractionResultHolder.consume(stack);
            }
        }
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            boolean isMain = (hand == InteractionHand.MAIN_HAND);
            serverPlayer.openMenu(
                    new net.minecraft.world.SimpleMenuProvider(
                            (containerId, inv, p) -> new HandSieveMenu(containerId, inv, isMain),
                            Component.translatable("container.grittycraft.hand_sieve")
                    ),
                    buf -> buf.writeBoolean(isMain)
            );
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * Sifts a siftable block directly in the world (e.g. right-click gravel/sand/dirt with a
     * meshed hand sieve).
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        ItemStack blockStack = new ItemStack(state.getBlock().asItem());
        if (blockStack.isEmpty()) {
            return InteractionResult.PASS;
        }
        ItemStack sieve = context.getItemInHand();
        SieveBlock.MeshType mesh = HandSieveData.getMesh(sieve);
        List<SieveDrop> drops = SieveLoot.matchingDrops(level, mesh, blockStack);
        if (drops.isEmpty()) {
            if (SieveLoot.hasInputRecipe(level, blockStack)) {
                if (!level.isClientSide) {
                    Component msg = mesh == SieveBlock.MeshType.NONE
                            ? Component.translatable("message.grittycraft.sieve.no_mesh")
                            : Component.translatable("message.grittycraft.sieve.mesh_too_low");
                    player.displayClientMessage(msg, true);
                }
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            for (ItemStack out : SieveLoot.rollDrops(serverLevel, drops)) {
                Block.popResource(level, pos.above(), out);
            }
            if (!player.getAbilities().instabuild) {
                level.destroyBlock(pos, false, player);
                EquipmentSlot eqSlot = context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                sieve.hurtAndBreak(1, player, eqSlot);
            }
            level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS,
                    0.7F, 0.85F + level.random.nextFloat() * 0.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Inventory: the cursor holds a mesh and right-clicks the hand sieve slot.
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || SieveBlock.meshTypeFor(other) == null) {
            return false;
        }
        SieveBlock.MeshType previous = HandSieveData.getMesh(stack);
        SieveBlock.MeshType next = SieveBlock.meshTypeFor(other);
        if (previous == next) {
            return true;
        }
        HandSieveData.setMesh(stack, next);
        if (!player.getAbilities().instabuild) {
            other.shrink(1);
        }
        if (previous != SieveBlock.MeshType.NONE) {
            ItemStack old = SieveBlock.meshStack(previous);
            if (other.isEmpty()) {
                access.set(old);
            } else {
                player.getInventory().placeItemBackInInventory(old);
            }
        }
        slot.setChanged();
        playMeshSound(player);
        return true;
    }

    /**
     * Inventory: the cursor holds the hand sieve and right-clicks a mesh slot (install) or an
     * empty slot (remove the installed mesh into that slot).
     */
    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack other = slot.getItem();
        SieveBlock.MeshType mesh = SieveBlock.meshTypeFor(other);
        if (mesh != null) {
            SieveBlock.MeshType previous = HandSieveData.getMesh(stack);
            if (previous == mesh) {
                return true;
            }
            HandSieveData.setMesh(stack, mesh);
            if (!player.getAbilities().instabuild) {
                other.shrink(1);
            }
            if (previous != SieveBlock.MeshType.NONE) {
                player.getInventory().placeItemBackInInventory(SieveBlock.meshStack(previous));
            }
            slot.setChanged();
            playMeshSound(player);
            return true;
        }
        SieveBlock.MeshType current = HandSieveData.getMesh(stack);
        if (other.isEmpty() && current != SieveBlock.MeshType.NONE) {
            ItemStack removed = SieveBlock.meshStack(current);
            if (!slot.mayPlace(removed)) {
                return false;
            }
            HandSieveData.clearMesh(stack);
            slot.set(removed);
            slot.setChanged();
            playMeshSound(player);
            return true;
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SieveBlock.MeshType mesh = HandSieveData.getMesh(stack);
        if (mesh == SieveBlock.MeshType.NONE) {
            tooltip.add(Component.translatable("tooltip.grittycraft.hand_sieve.no_mesh").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.grittycraft.hand_sieve.mesh",
                    Component.translatable("item.grittycraft." + mesh.getSerializedName() + "_mesh"))
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.grittycraft.mesh.level", mesh.level())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * Installs one mesh from {@code meshSource} into the hand sieve, returning the previously
     * installed mesh to the player's inventory. Server side only.
     *
     * @return the previously installed mesh stack, or {@link ItemStack#EMPTY} when none was removed
     */
    public static ItemStack installMesh(Player player, ItemStack sieve, ItemStack meshSource) {
        SieveBlock.MeshType next = SieveBlock.meshTypeFor(meshSource);
        if (next == null) {
            return ItemStack.EMPTY;
        }
        SieveBlock.MeshType previous = HandSieveData.getMesh(sieve);
        if (previous == next) {
            return ItemStack.EMPTY;
        }
        HandSieveData.setMesh(sieve, next);
        if (!player.getAbilities().instabuild) {
            meshSource.shrink(1);
        }
        ItemStack removed = ItemStack.EMPTY;
        if (previous != SieveBlock.MeshType.NONE) {
            removed = SieveBlock.meshStack(previous);
            player.getInventory().placeItemBackInInventory(removed);
        }
        playMeshSound(player);
        return removed;
    }

    /**
     * Removes the installed mesh from the hand sieve and returns it to the player's inventory.
     * Server side only.
     */
    public static ItemStack removeMesh(Player player, ItemStack sieve) {
        SieveBlock.MeshType current = HandSieveData.getMesh(sieve);
        if (current == SieveBlock.MeshType.NONE) {
            return ItemStack.EMPTY;
        }
        HandSieveData.clearMesh(sieve);
        ItemStack removed = SieveBlock.meshStack(current);
        player.getInventory().placeItemBackInInventory(removed);
        playMeshSound(player);
        return removed;
    }

    private static void playMeshSound(Player player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS,
                0.7F, 1.1F + player.level().random.nextFloat() * 0.2F);
    }
}
