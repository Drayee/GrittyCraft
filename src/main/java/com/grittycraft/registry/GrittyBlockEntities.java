package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.workbench.AlloyWorkbenchBlockEntity;
import com.grittycraft.workbench.WorkbenchCatalog;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class GrittyBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GrittyCraft.MODID);

    private static Set<RegistryObject<Block>> poweredWorkbenches() {
        return Set.of(
                WorkbenchCatalog.COPPER_WORKBENCH,
                WorkbenchCatalog.TIN_WORKBENCH,
                WorkbenchCatalog.BRONZE_WORKBENCH,
                WorkbenchCatalog.IRON_WORKBENCH,
                WorkbenchCatalog.STEEL_WORKBENCH,
                WorkbenchCatalog.BRASS_WORKBENCH,
                WorkbenchCatalog.SILVER_WORKBENCH,
                WorkbenchCatalog.GOLD_WORKBENCH,
                WorkbenchCatalog.LEAD_WORKBENCH,
                WorkbenchCatalog.NICKEL_WORKBENCH,
                WorkbenchCatalog.ALLOY_WORKBENCH
        );
    }

    public static final RegistryObject<BlockEntityType<DirtWorkbenchBlockEntity>> DIRT_WORKBENCH =
            BLOCK_ENTITIES.register("dirt_workbench", () -> {
                Set<RegistryObject<Block>> powered = poweredWorkbenches();
                List<Block> validBlocks = new ArrayList<>();
                validBlocks.add(GrittyBlocks.DIRT_WORKBENCH.get());
                WorkbenchCatalog.allBlocks().forEach(holder -> {
                    if (!powered.contains(holder)) {
                        validBlocks.add(holder.get());
                    }
                });
                return BlockEntityType.Builder
                        .of(DirtWorkbenchBlockEntity::new, validBlocks.toArray(Block[]::new))
                        .build(null);
            });

    public static final RegistryObject<BlockEntityType<AlloyWorkbenchBlockEntity>> ALLOY_WORKBENCH =
            BLOCK_ENTITIES.register("alloy_workbench", () -> {
                List<Block> powered = new ArrayList<>();
                poweredWorkbenches().forEach(holder -> powered.add(holder.get()));
                return BlockEntityType.Builder
                        .of(AlloyWorkbenchBlockEntity::new, powered.toArray(Block[]::new))
                        .build(null);
            });

    private GrittyBlockEntities() {
    }
}
