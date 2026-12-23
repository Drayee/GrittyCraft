package com.grittycraft.workbench;

import net.minecraft.world.level.block.Block;

/**
 * Code-driven slot configuration for a workbench.
 * Controls how many slots (from top-left) are enabled in the 3x3 material grid
 * and how many tool slots appear on the right side.
 */
public record WorkbenchConfig(int materialSlots, int toolSlots) {
    public static final int GRID_SIZE = 9;
    public static final int MAX_TOOL_SLOTS = 6;

    public static final WorkbenchConfig DEFAULT = new WorkbenchConfig(4, 1);
    public static final WorkbenchConfig MOUND = new WorkbenchConfig(4, 1);
    public static final WorkbenchConfig TABLE = new WorkbenchConfig(6, 2);
    public static final WorkbenchConfig SMITH_STATION = new WorkbenchConfig(9, 3);
    public static final WorkbenchConfig BASIC_MACHINE = new WorkbenchConfig(9, 3);
    public static final WorkbenchConfig ALLOY_MACHINE = new WorkbenchConfig(9, 4);

    public WorkbenchConfig {
        materialSlots = Math.max(0, Math.min(GRID_SIZE, materialSlots));
        toolSlots = Math.max(0, Math.min(MAX_TOOL_SLOTS, toolSlots));
    }

    public boolean isMaterialSlotEnabled(int gridIndex) {
        return gridIndex >= 0 && gridIndex < this.materialSlots;
    }

    public static WorkbenchConfig forBlock(Block block) {
        if (block instanceof WorkbenchStationBlock station) {
            return switch (station.archetype()) {
                case MOUND -> MOUND;
                case TABLE -> TABLE;
                case SMITH_STATION -> SMITH_STATION;
                case BASIC_MACHINE -> BASIC_MACHINE;
                case ALLOY_MACHINE -> ALLOY_MACHINE;
            };
        }
        return DEFAULT;
    }
}
