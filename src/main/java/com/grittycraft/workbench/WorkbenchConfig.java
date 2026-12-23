package com.grittycraft.workbench;

import net.minecraft.world.level.block.Block;

/**
 * Code-driven slot configuration for a workbench.
 * The main 3x3 grid is always fully available for crafting recipes.
 * {@code materialSlots} controls top-left horizontal auxiliary material slots (rope, glue, etc.).
 * {@code toolSlots} controls top-right horizontal tool slots.
 */
public record WorkbenchConfig(int materialSlots, int toolSlots) {
    public static final int GRID_SIZE = 9;
    public static final int MAX_MATERIAL_SLOTS = 4;
    public static final int MAX_TOOL_SLOTS = 4;

    public static final WorkbenchConfig DEFAULT = new WorkbenchConfig(2, 1);
    public static final WorkbenchConfig MOUND = new WorkbenchConfig(2, 1);
    public static final WorkbenchConfig TABLE = new WorkbenchConfig(3, 2);
    public static final WorkbenchConfig SMITH_STATION = new WorkbenchConfig(4, 3);
    public static final WorkbenchConfig BASIC_MACHINE = new WorkbenchConfig(4, 3);
    public static final WorkbenchConfig ALLOY_MACHINE = new WorkbenchConfig(4, 4);

    public WorkbenchConfig {
        materialSlots = Math.max(0, Math.min(MAX_MATERIAL_SLOTS, materialSlots));
        toolSlots = Math.max(0, Math.min(MAX_TOOL_SLOTS, toolSlots));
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
