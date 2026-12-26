package com.grittycraft.metallurgy;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tinkers'-style multi-fluid tank storing multiple molten metals simultaneously
 * up to a shared total capacity (in mB). The fluid at index 0 is the active pouring fluid;
 * calling {@link #cycleActive()} moves the bottom metal to the back so players can pick
 * which molten metal pours out of the tap hole!
 */
public class MultiFluidBuffer implements IFluidHandler {
    private final int maxTotalMb;
    private final Runnable onChanged;
    private final List<FluidStack> fluids = new ArrayList<>();

    public MultiFluidBuffer(int maxTotalMb, Runnable onChanged) {
        this.maxTotalMb = maxTotalMb;
        this.onChanged = onChanged;
    }

    public int getTotalAmount() {
        int sum = 0;
        for (FluidStack f : this.fluids) {
            sum += f.getAmount();
        }
        return sum;
    }

    public int getFreeSpace() {
        return Math.max(0, this.maxTotalMb - getTotalAmount());
    }

    public int getMaxTotalMb() {
        return this.maxTotalMb;
    }

    public boolean isEmpty() {
        return this.fluids.isEmpty();
    }

    public List<FluidStack> view() {
        return Collections.unmodifiableList(this.fluids);
    }

    public FluidStack getActiveFluid() {
        return this.fluids.isEmpty() ? FluidStack.EMPTY : this.fluids.get(0);
    }

    public void cycleActive() {
        if (this.fluids.size() > 1) {
            FluidStack first = this.fluids.remove(0);
            this.fluids.add(first);
            this.onChanged.run();
        }
    }

    public int getAmountOf(MoltenMetal metal) {
        for (FluidStack f : this.fluids) {
            if (f.getFluid() == metal.stillFluid()) {
                return f.getAmount();
            }
        }
        return 0;
    }

    public int addMolten(MoltenMetal metal, int amountMb, FluidAction action) {
        if (metal == null || amountMb <= 0) {
            return 0;
        }
        return fill(new FluidStack(metal.stillFluid(), amountMb), action);
    }

    public int drainMolten(MoltenMetal metal, int amountMb, FluidAction action) {
        if (metal == null || amountMb <= 0) {
            return 0;
        }
        for (int i = 0; i < this.fluids.size(); i++) {
            FluidStack f = this.fluids.get(i);
            if (f.getFluid() == metal.stillFluid()) {
                int take = Math.min(f.getAmount(), amountMb);
                if (action.execute()) {
                    if (take >= f.getAmount()) {
                        this.fluids.remove(i);
                    } else {
                        f.shrink(take);
                    }
                    this.onChanged.run();
                }
                return take;
            }
        }
        return 0;
    }

    /** Attempts one pass of molten alloying if compatible metals and sufficient heat exist. */
    public boolean tryAlloy(int currentHeat) {
        for (MoltenMetalCatalog.AlloyRecipe recipe : MoltenMetalCatalog.ALLOY_RECIPES) {
            if (currentHeat < recipe.minHeat()) {
                continue;
            }
            boolean hasAll = true;
            for (MoltenMetalCatalog.FluidEntry in : recipe.inputs()) {
                if (getAmountOf(in.metal()) < in.amountMb()) {
                    hasAll = false;
                    break;
                }
            }
            if (!hasAll) {
                continue;
            }
            int consumedSum = 0;
            for (MoltenMetalCatalog.FluidEntry in : recipe.inputs()) {
                consumedSum += in.amountMb();
            }
            if (getFreeSpace() + consumedSum < recipe.resultMb()) {
                continue;
            }
            for (MoltenMetalCatalog.FluidEntry in : recipe.inputs()) {
                drainMolten(in.metal(), in.amountMb(), FluidAction.EXECUTE);
            }
            addMolten(recipe.result(), recipe.resultMb(), FluidAction.EXECUTE);
            return true;
        }
        return false;
    }

    @Override
    public int getTanks() {
        return Math.max(1, this.fluids.size());
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        if (tank >= 0 && tank < this.fluids.size()) {
            return this.fluids.get(tank);
        }
        return FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return this.maxTotalMb;
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        return MoltenMetalCatalog.forFluidStack(stack) != null;
    }

    @Override
    public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
        if (resource.isEmpty() || MoltenMetalCatalog.forFluidStack(resource) == null) {
            return 0;
        }
        int free = getFreeSpace();
        int toFill = Math.min(free, resource.getAmount());
        if (toFill <= 0) {
            return 0;
        }
        if (action.execute()) {
            MoltenMetal metal = MoltenMetalCatalog.forFluidStack(resource);
            for (FluidStack existing : this.fluids) {
                if (metal != null && existing.getFluid() == metal.stillFluid()) {
                    existing.grow(toFill);
                    this.onChanged.run();
                    return toFill;
                }
            }
            FluidStack copy = new FluidStack(metal != null ? metal.stillFluid() : resource.getFluid(), toFill);
            this.fluids.add(copy);
            this.onChanged.run();
        }
        return toFill;
    }

    @Override
    public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
        if (resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        for (int i = 0; i < this.fluids.size(); i++) {
            FluidStack existing = this.fluids.get(i);
            if (existing.getFluid() == resource.getFluid()) {
                int take = Math.min(existing.getAmount(), resource.getAmount());
                FluidStack result = new FluidStack(existing.getFluid(), take);
                if (action.execute()) {
                    if (take >= existing.getAmount()) {
                        this.fluids.remove(i);
                    } else {
                        existing.shrink(take);
                    }
                    this.onChanged.run();
                }
                return result;
            }
        }
        return FluidStack.EMPTY;
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
        if (this.fluids.isEmpty() || maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack first = this.fluids.get(0);
        int take = Math.min(first.getAmount(), maxDrain);
        FluidStack result = new FluidStack(first.getFluid(), take);
        if (action.execute()) {
            if (take >= first.getAmount()) {
                this.fluids.remove(0);
            } else {
                first.shrink(take);
            }
            this.onChanged.run();
        }
        return result;
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (FluidStack f : this.fluids) {
            if (!f.isEmpty()) {
                list.add(f.save(registries));
            }
        }
        tag.put("MoltenFluids", list);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        this.fluids.clear();
        if (tag.contains("MoltenFluids", Tag.TAG_LIST)) {
            ListTag list = tag.getList("MoltenFluids", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                FluidStack stack = FluidStack.parseOptional(registries, list.getCompound(i));
                if (!stack.isEmpty()) {
                    this.fluids.add(stack);
                }
            }
        }
    }

    public String describe() {
        if (this.fluids.isEmpty()) {
            return "空";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < this.fluids.size(); i++) {
            FluidStack f = this.fluids.get(i);
            MoltenMetal m = MoltenMetalCatalog.forFluidStack(f);
            if (i > 0) sb.append(", ");
            if (i == 0) sb.append("▸");
            sb.append(m != null ? m.displayName() : "液体").append(" ").append(f.getAmount()).append("mB");
        }
        return sb.toString();
    }
}
