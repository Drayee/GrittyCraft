package com.grittycraft.material;

import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * By-product items for the elements that have no dedicated ore vein in the mod.
 * They are associated with the existing ore veins (see the lang source tooltip).
 */
public final class ByproductCatalog {
    private static final Map<String, RegistryObject<Item>> BYPRODUCTS = new LinkedHashMap<>();

    public static final RegistryObject<Item> COBALT = reg("cobalt");
    public static final RegistryObject<Item> MOLYBDENUM = reg("molybdenum");
    public static final RegistryObject<Item> VANADIUM = reg("vanadium");
    public static final RegistryObject<Item> MAGNESIUM = reg("magnesium");
    public static final RegistryObject<Item> ANTIMONY = reg("antimony");
    public static final RegistryObject<Item> BISMUTH = reg("bismuth");
    public static final RegistryObject<Item> CADMIUM = reg("cadmium");
    public static final RegistryObject<Item> NIOBIUM = reg("niobium");

    private ByproductCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static RegistryObject<Item> reg(String key) {
        RegistryObject<Item> item = GrittyItems.ITEMS.register(
                key + "_byproduct", () -> new ByproductItem(key, new Item.Properties()));
        BYPRODUCTS.put(key, item);
        return item;
    }

    public static Collection<RegistryObject<Item>> all() {
        return Collections.unmodifiableCollection(BYPRODUCTS.values());
    }
}
