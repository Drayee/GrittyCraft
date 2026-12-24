package com.grittycraft.workbench;

import net.minecraft.world.level.block.Block;

/**
 * Code-driven slot configuration for a workbench.
 * {@code gridSize} is the crafting grid edge: tier 1/2 workbenches use a 2x2 grid, tier 3+ use 3x3.
 * {@code materialSlots} controls top-left horizontal auxiliary material slots (rope, glue, etc.).
 * {@code toolSlots} controls top-right horizontal tool slots.
 */
public record WorkbenchConfig(int materialSlots, int toolSlots, int gridSize) {
    public static final int GRID_SIZE = 9;
    public static final int MAX_MATERIAL_SLOTS = 4;
    public static final int MAX_TOOL_SLOTS = 4;

    public static final WorkbenchConfig DEFAULT = new WorkbenchConfig(2, 1, 3);
    public static final WorkbenchConfig MOUND = new WorkbenchConfig(2, 1, 2);
    public static final WorkbenchConfig TABLE = new WorkbenchConfig(3, 2, 2);
    public static final WorkbenchConfig SMITH_STATION = new WorkbenchConfig(4, 3, 3);
    public static final WorkbenchConfig BASIC_MACHINE = new WorkbenchConfig(4, 3, 3);
    public static final WorkbenchConfig ALLOY_MACHINE = new WorkbenchConfig(4, 4, 3);

    public WorkbenchConfig {
        materialSlots = Math.max(0, Math.min(MAX_MATERIAL_SLOTS, materialSlots));
        toolSlots = Math.max(0, Math.min(MAX_TOOL_SLOTS, toolSlots));
        gridSize = Math.max(2, Math.min(3, gridSize));
    }

    public int gridSlots() {
        return this.gridSize * this.gridSize;
    }

    /** Config for a workbench tier (1= mound, 2= table, 3= smith station, 4= basic machine, 5= alloy machine). */
    public static WorkbenchConfig forTier(int tier) {
        return switch (tier) {
            case 1 -> MOUND;
            case 2 -> TABLE;
            case 3 -> SMITH_STATION;
            case 4 -> BASIC_MACHINE;
            case 5 -> ALLOY_MACHINE;
            default -> DEFAULT;
        };
    }

    public static WorkbenchConfig forBlock(Block block) {
        if (block instanceof com.grittycraft.block.DirtWorkbenchBlock) {
            return MOUND;
        }
        if (block instanceof WorkbenchStationBlock station) {
            return forTier(station.archetype().tier());
        }
        return DEFAULT;
    }
}
