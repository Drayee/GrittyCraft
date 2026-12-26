package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity backing {@code casting_table}, {@code casting_basin}, and {@code sand_casting_box}.
 * Tracks the installed mold (or packed green sand), incoming molten metal, cooling progress
 * (accelerated 4x when adjacent to a filled {@link QuenchTroughBlock}), and finished output item.
 */
public class CastingBlockEntity extends BlockEntity implements IFluidHandler {
    private ItemStack castItem = ItemStack.EMPTY;
    private ItemStack outputItem = ItemStack.EMPTY;
    private boolean sandPacked;
    private String sandFormKey = "";
    private FluidStack molten = FluidStack.EMPTY;
    private int coolingTicks;
    private int maxCoolingTicks;

    public CastingBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.CASTING_BLOCK.get(), pos, state);
    }

    public CastingBlock.Mode mode() {
        return this.getBlockState().getBlock() instanceof CastingBlock cb ? cb.mode() : CastingBlock.Mode.TABLE;
    }

    public ItemStack castItem() {
        return this.castItem;
    }

    public ItemStack outputItem() {
        return this.outputItem;
    }

    public FluidStack molten() {
        return this.molten;
    }

    public boolean isSandPacked() {
        return this.sandPacked;
    }

    public String sandFormKey() {
        return this.sandFormKey;
    }

    public float fillProgress() {
        if (this.molten.isEmpty()) return 0.0F;
        int req = currentRequiredMb();
        return req <= 0 ? 0.0F : Math.min(1.0F, (float) this.molten.getAmount() / req);
    }

    public float coolingProgress() {
        if (this.maxCoolingTicks <= 0) return 0.0F;
        return 1.0F - Math.min(1.0F, (float) this.coolingTicks / this.maxCoolingTicks);
    }

    @Nullable
    private String activeFormKey() {
        return switch (mode()) {
            case BASIN -> "block";
            case TABLE -> this.castItem.getItem() instanceof CastItem c ? c.formKey() : null;
            case SAND_BOX -> this.sandPacked && !this.sandFormKey.isEmpty() ? this.sandFormKey : null;
        };
    }

    private int currentRequiredMb() {
        String form = activeFormKey();
        if (form == null) return 0;
        MoltenMetal metal = MoltenMetalCatalog.forFluidStack(this.molten);
        return MoltenMetalCatalog.requiredMbForForm(metal, form);
    }

    public boolean interactWithItem(Player player, ItemStack stack, InteractionHand hand) {
        if (this.level == null || this.level.isClientSide) {
            return true;
        }
        // Always allow picking up a finished item first.
        if (!this.outputItem.isEmpty()) {
            giveOrDrop(player, this.outputItem.copy());
            this.outputItem = ItemStack.EMPTY;
            sync();
            return true;
        }

        if (mode() == CastingBlock.Mode.TABLE && this.molten.isEmpty() && this.castItem.isEmpty()) {
            if (stack.getItem() instanceof CastItem) {
                this.castItem = stack.copyWithCount(1);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.level.playSound(null, this.worldPosition, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
                sync();
                return true;
            }
        }

        if (mode() == CastingBlock.Mode.SAND_BOX && this.molten.isEmpty()) {
            if (!this.sandPacked && stack.is(FoundryCatalog.CASTING_SAND.get())) {
                this.sandPacked = true;
                this.sandFormKey = "";
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.level.playSound(null, this.worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
                player.displayClientMessage(Component.literal("§e已填入造型砂，请手持金属锭/板/粒/工具头压印模具"), true);
                sync();
                return true;
            }
            if (this.sandPacked && this.sandFormKey.isEmpty()) {
                String stamped = inferFormFromPattern(stack);
                if (stamped != null) {
                    this.sandFormKey = stamped;
                    this.level.playSound(null, this.worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
                    player.displayClientMessage(Component.literal("§a砂型压印完成: §f" + stamped + "（单次浇筑后消耗砂型）"), true);
                    sync();
                    return true;
                }
            }
        }
        return false;
    }

    public void interactEmpty(Player player) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (!this.outputItem.isEmpty()) {
            giveOrDrop(player, this.outputItem.copy());
            this.outputItem = ItemStack.EMPTY;
            sync();
            return;
        }
        if (this.molten.isEmpty() && !this.castItem.isEmpty() && mode() == CastingBlock.Mode.TABLE) {
            giveOrDrop(player, this.castItem.copy());
            this.castItem = ItemStack.EMPTY;
            sync();
            return;
        }
        String form = activeFormKey();
        if (!this.molten.isEmpty()) {
            MoltenMetal metal = MoltenMetalCatalog.forFluidStack(this.molten);
            player.displayClientMessage(Component.literal(String.format(
                    "§6浇筑中: §f%s %d/%d mB §7(冷却 %.0f%%)",
                    metal != null ? metal.displayName() : "熔融金属",
                    this.molten.getAmount(),
                    currentRequiredMb(),
                    coolingProgress() * 100.0F
            )), true);
        } else if (form != null) {
            player.displayClientMessage(Component.literal("§a已就绪模具: §f" + form + " §7(等待上方龙头/导流槽浇筑)"), true);
        } else if (mode() == CastingBlock.Mode.SAND_BOX) {
            player.displayClientMessage(Component.literal("§7砂型浇筑箱: 先放入造型砂，再手持锭/板/工具头压印"), true);
        } else {
            player.displayClientMessage(Component.literal("§7请先放置黄铜模具（锭模/板模/粒模/工具头模）"), true);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CastingBlockEntity be) {
        if (be.coolingTicks <= 0 || be.molten.isEmpty()) {
            return;
        }
        boolean quenched = QuenchTroughBlock.hasFilledAdjacent(level, pos);
        int step = quenched ? 4 : 1;
        be.coolingTicks = Math.max(0, be.coolingTicks - step);

        if (quenched && level instanceof ServerLevel sl && level.getGameTime() % 6 == 0) {
            sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    2, 0.2, 0.1, 0.2, 0.02);
        }

        if (be.coolingTicks == 0) {
            String form = be.activeFormKey();
            MoltenMetal metal = MoltenMetalCatalog.forFluidStack(be.molten);
            ItemStack result = (form != null && metal != null)
                    ? MoltenMetalCatalog.resolveCastOutput(metal, form)
                    : ItemStack.EMPTY;
            be.molten = FluidStack.EMPTY;
            be.maxCoolingTicks = 0;
            if (!result.isEmpty()) {
                be.outputItem = result;
            }
            if (be.mode() == CastingBlock.Mode.SAND_BOX) {
                be.sandPacked = false;
                be.sandFormKey = "";
            }
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.3F);
            be.sync();
        } else if (be.coolingTicks % 10 == 0) {
            be.sync();
        }
    }

    @Nullable
    private static String inferFormFromPattern(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath();
        if (path.endsWith("_ingot")) return "ingot";
        if (path.endsWith("_plate")) return "plate";
        if (path.endsWith("_nugget")) return "nugget";
        if (path.equals("axe_blade")) return "axe_blade";
        if (path.equals("pickaxe_blade")) return "pickaxe_blade";
        if (path.equals("shovel_blade")) return "shovel_blade";
        if (path.equals("hoe_blade")) return "hoe_blade";
        if (path.equals("spear_blade")) return "spear_blade";
        if (path.equals("dagger_blade")) return "dagger_blade";
        if (path.equals("hammer_head")) return "hammer_head";
        return null;
    }

    private void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState s = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, s, s, Block.UPDATE_CLIENTS);
        }
    }

    // --- IFluidHandler ---
    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        return this.molten;
    }

    @Override
    public int getTankCapacity(int tank) {
        return mode() == CastingBlock.Mode.BASIN ? MoltenMetal.BLOCK_MB : MoltenMetal.BLADE_MB;
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        String form = activeFormKey();
        MoltenMetal metal = MoltenMetalCatalog.forFluidStack(stack);
        if (form == null || metal == null || !this.outputItem.isEmpty()) {
            return false;
        }
        return !MoltenMetalCatalog.resolveCastOutput(metal, form).isEmpty();
    }

    @Override
    public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
        if (resource.isEmpty() || this.coolingTicks > 0 || !isFluidValid(0, resource)) {
            return 0;
        }
        MoltenMetal metal = MoltenMetalCatalog.forFluidStack(resource);
        String form = activeFormKey();
        if (metal == null || form == null) {
            return 0;
        }
        if (!this.molten.isEmpty() && this.molten.getFluid() != metal.stillFluid()) {
            return 0;
        }
        int required = MoltenMetalCatalog.requiredMbForForm(metal, form);
        int free = required - this.molten.getAmount();
        if (free <= 0) {
            return 0;
        }
        int take = Math.min(free, resource.getAmount());
        if (action.execute()) {
            if (this.molten.isEmpty()) {
                this.molten = new FluidStack(metal.stillFluid(), take);
            } else {
                this.molten.grow(take);
            }
            if (this.molten.getAmount() >= required) {
                this.maxCoolingTicks = Math.max(40, required / 4);
                this.coolingTicks = this.maxCoolingTicks;
            }
            sync();
        }
        return take;
    }

    @Override
    public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.castItem.isEmpty()) tag.put("CastItem", this.castItem.save(registries));
        if (!this.outputItem.isEmpty()) tag.put("OutputItem", this.outputItem.save(registries));
        tag.putBoolean("SandPacked", this.sandPacked);
        tag.putString("SandForm", this.sandFormKey);
        if (!this.molten.isEmpty()) tag.put("Molten", this.molten.save(registries));
        tag.putInt("CoolingTicks", this.coolingTicks);
        tag.putInt("MaxCoolingTicks", this.maxCoolingTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.castItem = tag.contains("CastItem") ? ItemStack.parseOptional(registries, tag.getCompound("CastItem")) : ItemStack.EMPTY;
        this.outputItem = tag.contains("OutputItem") ? ItemStack.parseOptional(registries, tag.getCompound("OutputItem")) : ItemStack.EMPTY;
        this.sandPacked = tag.getBoolean("SandPacked");
        this.sandFormKey = tag.getString("SandForm");
        this.molten = tag.contains("Molten") ? FluidStack.parseOptional(registries, tag.getCompound("Molten")) : FluidStack.EMPTY;
        this.coolingTicks = tag.getInt("CoolingTicks");
        this.maxCoolingTicks = tag.getInt("MaxCoolingTicks");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
