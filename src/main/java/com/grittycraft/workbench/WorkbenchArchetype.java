package com.grittycraft.workbench;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Reusable non-full geometry archetypes for GrittyCraft workbenches.
 */
public enum WorkbenchArchetype {
    /** Tier 1: Packed mound pile (dirt, sand, red sand, clay). */
    MOUND(Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(1, 4, 1, 15, 9, 15),
            Block.box(2, 9, 2, 14, 12, 14)
    )),

    /** Tier 2: Wooden table with 4 legs and tabletop. */
    TABLE(Shapes.or(
            Block.box(0, 12, 0, 16, 16, 16),
            Block.box(1, 0, 1, 4, 12, 4),
            Block.box(12, 0, 1, 15, 12, 4),
            Block.box(1, 0, 12, 4, 12, 15),
            Block.box(12, 0, 12, 15, 12, 15),
            Block.box(2, 4, 2, 14, 6, 14)
    )),

    /** Tier 3: Rugged stone/brick smithing station. */
    SMITH_STATION(Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 4, 2, 14, 10, 14),
            Block.box(0, 10, 1, 16, 14, 15)
    )),

    /** Tier 4: Basic metal machine bench with side power port silhouette. */
    BASIC_MACHINE(Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(1, 3, 1, 15, 12, 15),
            Block.box(0, 12, 0, 16, 14, 16),
            Block.box(11, 14, 11, 15, 16, 15)
    )),

    /** Tier 5: Multi-function alloy machine bench with dual power ports. */
    ALLOY_MACHINE(Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(1, 3, 1, 15, 13, 15),
            Block.box(0, 13, 0, 16, 16, 16)
    ));

    private final VoxelShape shape;

    WorkbenchArchetype(VoxelShape shape) {
        this.shape = shape;
    }

    public VoxelShape shape() {
        return this.shape;
    }

    public VoxelShape shapeFor(Direction facing) {
        return this.shape;
    }
}
