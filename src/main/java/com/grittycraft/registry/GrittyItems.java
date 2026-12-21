package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.item.GrittyTiers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class GrittyItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, GrittyCraft.MODID);

    public static final RegistryObject<Item> DIRT_WORKBENCH = ITEMS.register(
            "dirt_workbench",
            () -> new BlockItem(GrittyBlocks.DIRT_WORKBENCH.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> GRASS_FIBER = ITEMS.register("grass_fiber", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GRASS_ROPE = ITEMS.register("grass_rope", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BRANCH = ITEMS.register("branch", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> AXE_BLADE = ITEMS.register("axe_blade", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SHOVEL_BLADE = ITEMS.register("shovel_blade", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPEAR_BLADE = ITEMS.register("spear_blade", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DAGGER_BLADE = ITEMS.register("dagger_blade", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> FLINT_AXE = ITEMS.register(
            "flint_axe",
            () -> new AxeItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(DiggerItem.createAttributes(GrittyTiers.FLINT, 6.0F, -3.2F)))
    );
    public static final RegistryObject<Item> FLINT_SHOVEL = ITEMS.register(
            "flint_shovel",
            () -> new ShovelItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(DiggerItem.createAttributes(GrittyTiers.FLINT, 2.5F, -3.0F)))
    );
    public static final RegistryObject<Item> FLINT_SPEAR = ITEMS.register(
            "flint_spear",
            () -> new SwordItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(SwordItem.createAttributes(GrittyTiers.FLINT, 4, -2.6F)))
    );
    public static final RegistryObject<Item> FLINT_DAGGER = ITEMS.register(
            "flint_dagger",
            () -> new SwordItem(GrittyTiers.FLINT, new Item.Properties()
                    .attributes(SwordItem.createAttributes(GrittyTiers.FLINT, 2, -1.8F)))
    );

    private GrittyItems() {
    }
}
