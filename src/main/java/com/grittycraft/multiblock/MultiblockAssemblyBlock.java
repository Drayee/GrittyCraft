package com.grittycraft.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Placement blueprint block for the 4 multiblock assembly showcase blocks:
 * placing the block directly builds the full 3D multiblock structure facing the player
 * and immediately forms it into A2 unified mode (when a controller is present).
 */
public class MultiblockAssemblyBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String patternId;

    public MultiblockAssemblyBlock(String patternId, Properties properties) {
        super(properties);
        this.patternId = patternId;
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        MultiblockPattern pattern = MultiblockDefinitions.get(this.patternId);
        if (pattern == null) {
            return;
        }
        Direction facing = placer != null ? placer.getDirection().getOpposite() : Direction.NORTH;
        // Shift controller 1 block above the placed position so layer y=0 rests flush on the ground.
        // Also shift 1 block backward so the front face stands right at the clicked spot.
        BlockPos controllerPos = pos.above(1);
        pattern.place(serverLevel, controllerPos, facing);

        if (serverLevel.getBlockEntity(controllerPos) instanceof MultiblockControllerBlockEntity controller) {
            boolean formed = controller.formIfValid(this.patternId);
            if (placer instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal(formed
                        ? "§a已生成并成型多方块: §f" + this.patternId + " (" + pattern.dimensionsLabel() + ")"
                        : "§a已生成多方块结构: §f" + this.patternId + " (" + pattern.dimensionsLabel() + ")"), true);
            }
        } else if (placer instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.literal(
                    "§a已生成多方块结构: §f" + this.patternId + " (" + pattern.dimensionsLabel() + ")"), true);
        }
    }
}
