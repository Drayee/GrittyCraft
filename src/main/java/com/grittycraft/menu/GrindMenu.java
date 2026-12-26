package com.grittycraft.menu;

import com.grittycraft.logic.GrindManager;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyMenus;
import com.grittycraft.registry.GrittyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

public class GrindMenu extends AbstractContainerMenu {
    public static final List<Supplier<Item>> BLADES = List.of(
            GrittyItems.AXE_BLADE,
            GrittyItems.SHOVEL_BLADE,
            GrittyItems.PICKAXE_BLADE,
            GrittyItems.HOE_BLADE,
            GrittyItems.SPEAR_BLADE,
            GrittyItems.DAGGER_BLADE
    );

    private static final double MAX_DISTANCE_SQR = 36.0D;
    private final BlockPos pos;

    public GrindMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(GrittyMenus.GRIND.get(), containerId);
        this.pos = pos;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer serverPlayer) || id < 0 || id >= BLADES.size()) {
            return false;
        }
        ItemStack held = serverPlayer.getMainHandItem();
        if (!held.is(GrittyTags.GRINDING_MATERIALS)) {
            serverPlayer.displayClientMessage(Component.translatable("message.grittycraft.need_flint"), true);
            return false;
        }
        BlockState state = serverPlayer.level().getBlockState(this.pos);
        if (!state.is(GrittyTags.GRINDABLE_BLOCKS)
                || serverPlayer.distanceToSqr(Vec3.atCenterOf(this.pos)) > MAX_DISTANCE_SQR) {
            serverPlayer.displayClientMessage(Component.translatable("message.grittycraft.grind_no_stone"), true);
            return false;
        }
        Item blade = BLADES.get(id).get();
        if (!GrindManager.start(serverPlayer, this.pos, blade, held)) {
            return false;
        }
        held.shrink(1);
        serverPlayer.displayClientMessage(Component.translatable("message.grittycraft.grinding_started"), true);
        serverPlayer.closeContainer();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockState(this.pos).is(GrittyTags.GRINDABLE_BLOCKS)
                && player.distanceToSqr(Vec3.atCenterOf(this.pos)) <= MAX_DISTANCE_SQR;
    }
}
