package com.grittycraft.processing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * One of the 13 sieve mesh items ({@code grittycraft:simple_mesh}, ..., {@code chemical_mesh}).
 * Right-clicking while the other hand holds a {@link HandSieveItem} installs this mesh into it.
 */
public class MeshItem extends Item {
    private final String meshId;

    public MeshItem(String meshId, Properties properties) {
        super(properties);
        this.meshId = meshId;
    }

    /** Mesh item id, for example {@code "simple_mesh"}. */
    public String meshId() {
        return this.meshId;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        if (other.getItem() instanceof HandSieveItem) {
            if (!level.isClientSide) {
                HandSieveItem.installMesh(player, other, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int level = ProcessingCatalog.meshLevel(this);
        if (level > 0) {
            tooltip.add(Component.translatable("tooltip.grittycraft.mesh.level", level).withStyle(ChatFormatting.GRAY));
        }
    }
}
