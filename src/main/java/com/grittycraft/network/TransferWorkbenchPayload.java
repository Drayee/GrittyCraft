package com.grittycraft.network;

import com.grittycraft.GrittyCraft;
import com.grittycraft.menu.WorkbenchMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Serverbound payload sent by JEI's {@code WorkbenchRecipeTransferHandler} so filled
 * workbench ingredients actually exist on the server (including pulls from linked tables).
 */
public record TransferWorkbenchPayload(List<SlotMove> moves) implements CustomPacketPayload {
    public static final Type<TransferWorkbenchPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "transfer_workbench"));

    public record SlotMove(int fromSlot, int toSlot, int count) {
        public static final StreamCodec<RegistryFriendlyByteBuf, SlotMove> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, SlotMove::fromSlot,
                        ByteBufCodecs.VAR_INT, SlotMove::toSlot,
                        ByteBufCodecs.VAR_INT, SlotMove::count,
                        SlotMove::new
                );
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, TransferWorkbenchPayload> STREAM_CODEC =
            StreamCodec.composite(
                    SlotMove.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    TransferWorkbenchPayload::moves,
                    TransferWorkbenchPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, TransferWorkbenchPayload::handle);
    }

    public static void handle(TransferWorkbenchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof WorkbenchMenu menu) || menu.isActive()) {
                return;
            }
            int outIdx = menu.getOutputMenuSlotIndex();
            int totalSlots = menu.slots.size();

            for (SlotMove move : payload.moves()) {
                if (move.count() <= 0
                        || move.fromSlot() < outIdx + 1 || move.fromSlot() >= totalSlots
                        || move.toSlot() < 0 || move.toSlot() >= outIdx) {
                    continue;
                }
                Slot from = menu.getSlot(move.fromSlot());
                Slot to = menu.getSlot(move.toSlot());
                ItemStack source = from.getItem();
                if (source.isEmpty() || source.getCount() < move.count()) {
                    continue;
                }
                ItemStack existing = to.getItem();
                if (existing.isEmpty()) {
                    to.set(source.split(move.count()));
                    from.setChanged();
                    to.setChanged();
                } else if (ItemStack.isSameItemSameComponents(existing, source)
                        && existing.getCount() + move.count() <= existing.getMaxStackSize()) {
                    existing.grow(move.count());
                    source.shrink(move.count());
                    from.setChanged();
                    to.setChanged();
                }
            }
            menu.broadcastChanges();
        });
    }
}
