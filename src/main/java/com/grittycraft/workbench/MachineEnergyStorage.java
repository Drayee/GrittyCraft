package com.grittycraft.workbench;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * NBT-persistent Forge Energy (FE) storage for GrittyCraft industrial machines.
 * Interoperates out-of-the-box with Mekanism, Thermal, Immersive Engineering, Pipez, etc.
 */
public class MachineEnergyStorage extends EnergyStorage {
    private final Runnable onChanged;

    public MachineEnergyStorage(int capacity, int maxReceive, int maxExtract, Runnable onChanged) {
        super(capacity, maxReceive, maxExtract);
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = super.receiveEnergy(maxReceive, simulate);
        if (received > 0 && !simulate && this.onChanged != null) {
            this.onChanged.run();
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        int extracted = super.extractEnergy(maxExtract, simulate);
        if (extracted > 0 && !simulate && this.onChanged != null) {
            this.onChanged.run();
        }
        return extracted;
    }

    public int consumeInternal(int amount) {
        int taken = Math.min(this.energy, Math.max(0, amount));
        if (taken > 0) {
            this.energy -= taken;
            if (this.onChanged != null) {
                this.onChanged.run();
            }
        }
        return taken;
    }

    public void save(CompoundTag tag) {
        tag.putInt("Energy", this.energy);
    }

    public void load(CompoundTag tag) {
        this.energy = Math.max(0, Math.min(this.capacity, tag.getInt("Energy")));
    }
}
