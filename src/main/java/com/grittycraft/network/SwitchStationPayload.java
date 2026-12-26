package com.grittycraft.network;

import com.grittycraft.GrittyCraft;
import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.station.TableStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Lightweight serverbound payload to switch between connected work block stations
 * from ANY open container screen (workbench, furnace, seed extractor, wood disassembler,
 * glue maker, vanilla crafting table, etc.).
 */
public record SwitchStationPayload(BlockPos targetPos) implements CustomPacketPayload {
    public static final Type<SwitchStationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "switch_station"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwitchStationPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    SwitchStationPayload::targetPos,
                    SwitchStationPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, SwitchStationPayload::handle);
    }

    public static void handle(SwitchStationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            // Block switching away while a workbench is actively crafting
            if (player.containerMenu instanceof WorkbenchMenu wb && wb.isActive()) {
                return;
            }
            BlockPos targetPos = payload.targetPos();
            Level level = player.level();
            if (!level.isLoaded(targetPos)
                    || player.distanceToSqr(Vec3.atCenterOf(targetPos)) > 64.0D) {
                return;
            }
            BlockState state = level.getBlockState(targetPos);
            BlockEntity be = level.getBlockEntity(targetPos);
            if (be instanceof TableStorageBlockEntity storage && !storage.canOpenGui()) {
                return;
            }
            MenuProvider provider = be instanceof MenuProvider mp
                    ? mp
                    : state.getMenuProvider(level, targetPos);
            if (provider != null) {
                player.openMenu(provider, targetPos);
            }
        });
    }
}
