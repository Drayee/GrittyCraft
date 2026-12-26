package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Automated continuous casting machine: holds up to 1,440 mB of molten metal,
 * continuously solidifies ingots or plates, and inserts outputs into a container below
 * (or pops them into the world).
 */
public class ContinuousCasterBlockEntity extends BlockEntity {
    public static final int CAPACITY_MB = 1440;
    public static final int CAST_TICKS = 40;
    private final MultiFluidBuffer buffer = new MultiFluidBuffer(CAPACITY_MB, this::setChanged);
    private boolean plateMode;
    private int progress;

    public ContinuousCasterBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.CONTINUOUS_CASTER.get(), pos, state);
    }

    public MultiFluidBuffer buffer() {
        return this.buffer;
    }

    public void toggleMode(Player player) {
        this.plateMode = !this.plateMode;
        this.setChanged();
        player.displayClientMessage(Component.literal(
                "§b连铸机模式: §f" + (this.plateMode ? "金属板 (144mB)" : "金属锭 (144mB)")
                        + " §7| 缓存: " + this.buffer.describe()), true);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ContinuousCasterBlockEntity be) {
        FluidStack active = be.buffer.getActiveFluid();
        if (active.isEmpty()) {
            be.progress = 0;
            return;
        }
        MoltenMetal metal = MoltenMetalCatalog.forFluidStack(active);
        String form = be.plateMode ? "plate" : "ingot";
        if (metal == null) {
            return;
        }
        int needed = MoltenMetalCatalog.requiredMbForForm(metal, form);
        if (active.getAmount() < needed) {
            be.progress = 0;
            return;
        }
        ItemStack out = MoltenMetalCatalog.resolveCastOutput(metal, form);
        if (out.isEmpty()) {
            return;
        }
        be.progress += QuenchTroughBlock.hasFilledAdjacent(level, pos) ? 2 : 1;
        if (be.progress >= CAST_TICKS) {
            be.progress = 0;
            be.buffer.drainMolten(metal, needed, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
            if (below != null) {
                ItemStack rem = ItemHandlerHelper.insertItem(below, out, false);
                if (!rem.isEmpty()) {
                    Block.popResource(level, pos.above(), rem);
                }
            } else {
                Block.popResource(level, pos.above(), out);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.buffer.save(tag, registries);
        tag.putBoolean("PlateMode", this.plateMode);
        tag.putInt("Progress", this.progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.buffer.load(tag, registries);
        this.plateMode = tag.getBoolean("PlateMode");
        this.progress = tag.getInt("Progress");
    }
}
