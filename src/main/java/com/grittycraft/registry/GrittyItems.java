package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.item.GrittyTiers;
import com.grittycraft.tool.BladeItem;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.HandleItem;
import com.grittycraft.tool.HandleType;
import com.grittycraft.tool.Handles;
import com.grittycraft.tool.ModularAxeItem;
import com.grittycraft.tool.ModularHoeItem;
import com.grittycraft.tool.ModularPickaxeItem;
import com.grittycraft.tool.ModularShovelItem;
import com.grittycraft.tool.ModularSwordItem;
import com.grittycraft.tool.ModularToolStats;
import com.grittycraft.tool.ToolPartsComponent;
import com.grittycraft.tool.ToolType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class GrittyItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, GrittyCraft.MODID);

    public static final DeferredHolder<Item, Item> DIRT_WORKBENCH = ITEMS.register(
            "dirt_workbench",
            () -> new BlockItem(GrittyBlocks.DIRT_WORKBENCH.get(), new Item.Properties())
    );

    public static final DeferredHolder<Item, Item> GRASS_FIBER = ITEMS.register("grass_fiber", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> GRASS_ROPE = ITEMS.register("grass_rope", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> VINE_ROPE = ITEMS.register("vine_rope", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SPIDER_ROPE = ITEMS.register("spider_rope", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROPE_NET = ITEMS.register("rope_net", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SOFT_BRANCH = ITEMS.register("soft_branch", () -> new HandleItem(HandleType.SOFT, new Item.Properties()));
    public static final DeferredHolder<Item, Item> TREE_RESIN = ITEMS.register("tree_resin", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> BLOOD_GLUE = ITEMS.register("blood_glue", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> GLUE = ITEMS.register("glue", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SAWDUST = ITEMS.register("sawdust", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> STONE_CHUNK = ITEMS.register("stone_chunk", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SANDSTONE_CHUNK = ITEMS.register("sandstone_chunk", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> AXE_BLADE = ITEMS.register("axe_blade", () -> new BladeItem(ToolType.AXE, new Item.Properties()));
    public static final DeferredHolder<Item, Item> SHOVEL_BLADE = ITEMS.register("shovel_blade", () -> new BladeItem(ToolType.SHOVEL, new Item.Properties()));
    public static final DeferredHolder<Item, Item> PICKAXE_BLADE = ITEMS.register("pickaxe_blade", () -> new BladeItem(ToolType.PICKAXE, new Item.Properties()));
    public static final DeferredHolder<Item, Item> HOE_BLADE = ITEMS.register("hoe_blade", () -> new BladeItem(ToolType.HOE, new Item.Properties()));
    public static final DeferredHolder<Item, Item> SPEAR_BLADE = ITEMS.register("spear_blade", () -> new BladeItem(ToolType.SPEAR, new Item.Properties()));
    public static final DeferredHolder<Item, Item> DAGGER_BLADE = ITEMS.register("dagger_blade", () -> new BladeItem(ToolType.DAGGER, new Item.Properties()));
    public static final DeferredHolder<Item, Item> HAMMER_HEAD = ITEMS.register("hammer_head", () -> new BladeItem(ToolType.HAMMER, new Item.Properties()));

    public static final DeferredHolder<Item, Item> FLINT_AXE = ITEMS.register(
            "flint_axe",
            () -> new AxeItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(DiggerItem.createAttributes(GrittyTiers.FLINT, 6.0F, -3.2F)))
    );
    public static final DeferredHolder<Item, Item> FLINT_SHOVEL = ITEMS.register(
            "flint_shovel",
            () -> new ShovelItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(DiggerItem.createAttributes(GrittyTiers.FLINT, 2.5F, -3.0F)))
    );
    public static final DeferredHolder<Item, Item> FLINT_SPEAR = ITEMS.register(
            "flint_spear",
            () -> new SwordItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(SwordItem.createAttributes(GrittyTiers.FLINT, 4, -2.6F)))
    );
    public static final DeferredHolder<Item, Item> FLINT_DAGGER = ITEMS.register(
            "flint_dagger",
            () -> new SwordItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(SwordItem.createAttributes(GrittyTiers.FLINT, 2, -1.8F)))
    );

    public static final DeferredHolder<Item, Item> MODULAR_AXE = ITEMS.register(
            "modular_axe",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.AXE, ToolPartsComponent.DEFAULT);
                return new ModularAxeItem(ToolType.AXE, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> MODULAR_SHOVEL = ITEMS.register(
            "modular_shovel",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.SHOVEL, ToolPartsComponent.DEFAULT);
                return new ModularShovelItem(ToolType.SHOVEL, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> MODULAR_PICKAXE = ITEMS.register(
            "modular_pickaxe",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.PICKAXE, ToolPartsComponent.DEFAULT);
                return new ModularPickaxeItem(ToolType.PICKAXE, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> MODULAR_HOE = ITEMS.register(
            "modular_hoe",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.HOE, ToolPartsComponent.DEFAULT);
                return new ModularHoeItem(ToolType.HOE, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> MODULAR_SPEAR = ITEMS.register(
            "modular_spear",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.SPEAR, ToolPartsComponent.DEFAULT);
                return new ModularSwordItem(ToolType.SPEAR, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> MODULAR_DAGGER = ITEMS.register(
            "modular_dagger",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.DAGGER, ToolPartsComponent.DEFAULT);
                return new ModularSwordItem(ToolType.DAGGER, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> MODULAR_HAMMER = ITEMS.register(
            "modular_hammer",
            () -> {
                ModularToolStats stats = ModularToolStats.compute(ToolType.HAMMER, ToolPartsComponent.DEFAULT);
                return new ModularPickaxeItem(ToolType.HAMMER, new Item.Properties()
                        .stacksTo(1)
                        .durability(stats.maxDamage())
                        .attributes(ModularToolStats.createAttributes(stats)));
            }
    );
    public static final DeferredHolder<Item, Item> ORE_PROSPECTOR = ITEMS.register(
            "ore_prospector",
            () -> new BlockItem(GrittyBlocks.ORE_PROSPECTOR.get(), new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> MAGNETIC_COMPASS = ITEMS.register(
            "magnetic_compass",
            () -> new com.grittycraft.item.MagneticCompassItem(new Item.Properties())
    );

    static {
        Blades.registerBladeItem(ToolType.AXE, AXE_BLADE);
        Blades.registerBladeItem(ToolType.SHOVEL, SHOVEL_BLADE);
        Blades.registerBladeItem(ToolType.PICKAXE, PICKAXE_BLADE);
        Blades.registerBladeItem(ToolType.HOE, HOE_BLADE);
        Blades.registerBladeItem(ToolType.SPEAR, SPEAR_BLADE);
        Blades.registerBladeItem(ToolType.DAGGER, DAGGER_BLADE);
        Blades.registerBladeItem(ToolType.HAMMER, HAMMER_HEAD);
        Handles.registerHandleItem(HandleType.SOFT, SOFT_BRANCH);
    }

    private GrittyItems() {
    }
}
