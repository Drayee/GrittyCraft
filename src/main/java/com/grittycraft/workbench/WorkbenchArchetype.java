package com.grittycraft.workbench;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Reusable non-full geometry archetypes for GrittyCraft workbenches.
 * Silhouettes match the Vanilla+ parent JSON templates.
 */
public enum WorkbenchArchetype {
    /** Tier 1: Irregular stepped mound pile (dirt, sand, red sand, clay). */
    MOUND(1, Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(0.5, 3, 0.5, 15.5, 6, 15),
            Block.box(1.5, 6, 1.5, 14.5, 9, 14.5)
    )),

    /** Tier 2: Wooden table with 4 legs, lower shelf, apron, and thick tabletop. */
    TABLE(2, Shapes.or(
            Block.box(1, 0, 1, 3, 12, 3),
            Block.box(13, 0, 1, 15, 12, 3),
            Block.box(1, 0, 13, 3, 12, 15),
            Block.box(13, 0, 13, 15, 12, 15),
            Block.box(2.5, 4.5, 2.5, 13.5, 5.5, 13.5),
            Block.box(1.5, 9.5, 1.5, 14.5, 12, 14.5),
            Block.box(0, 12, 0, 16, 15, 16)
    )),

    /** Tier 3: Rugged stone/brick smithing station. */
    SMITH_STATION(3, Shapes.or(
            Block.box(0.5, 0, 0.5, 15.5, 3, 15.5),
            Block.box(2, 3, 2.5, 14, 10, 13.5),
            Block.box(0, 10, 0.5, 16, 14, 15.5)
    )),

    /** Tier 4: Basic metal machine bench with standard 6x6 power ports. */
    BASIC_MACHINE(4, Shapes.or(
            Block.box(0.5, 0, 0.5, 15.5, 2, 15.5),
            Block.box(1, 2, 1, 15, 10, 15),
            Block.box(0, 10, 0, 16, 13, 16)
    )),

    /** Tier 5: Alloy multi-function machine bench with gantry bridge. */
    ALLOY_MACHINE(5, Shapes.or(
            Block.box(0, 0, 0, 16, 2.5, 16),
            Block.box(1.5, 2.5, 1.5, 14.5, 9, 14.5),
            Block.box(0, 9, 0, 16, 11.5, 16),
            Block.box(1, 11.5, 11, 15, 16, 14)
    ));

    private final int tier;
    private final VoxelShape shape;

    WorkbenchArchetype(int tier, VoxelShape shape) {
        this.tier = tier;
        this.shape = shape;
    }

    /** Workbench tier 1..5 used by workbench recipe tier requirements. */
    public int tier() {
        return this.tier;
    }

    public VoxelShape shape() {
        return this.shape;
    }

    public VoxelShape shapeFor(Direction facing) {
        return this.shape;
    }
}
