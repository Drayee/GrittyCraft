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
    private static final Map<String, Integer> COLORS = new LinkedHashMap<>();

    public static final RegistryObject<Item> COBALT = reg("cobalt", 0xFF4A6FA5);
    public static final RegistryObject<Item> MOLYBDENUM = reg("molybdenum", 0xFF6E7B8B);
    public static final RegistryObject<Item> VANADIUM = reg("vanadium", 0xFF8A8F9A);
    public static final RegistryObject<Item> MAGNESIUM = reg("magnesium", 0xFFC9CDD2);
    public static final RegistryObject<Item> ANTIMONY = reg("antimony", 0xFF9AA0A6);
    public static final RegistryObject<Item> BISMUTH = reg("bismuth", 0xFFB7A6C9);
    public static final RegistryObject<Item> CADMIUM = reg("cadmium", 0xFFD4B25A);
    public static final RegistryObject<Item> NIOBIUM = reg("niobium", 0xFF7A8AA0);
    public static final RegistryObject<Item> NEODYMIUM = reg("neodymium", 0xFF8FA3B8);

    private ByproductCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static RegistryObject<Item> reg(String key, int color) {
        RegistryObject<Item> item = GrittyItems.ITEMS.register(
                key + "_byproduct", () -> new ByproductItem(key, new Item.Properties()));
        BYPRODUCTS.put(key, item);
        COLORS.put(key, color);
        return item;
    }

    public static Collection<RegistryObject<Item>> all() {
        return Collections.unmodifiableCollection(BYPRODUCTS.values());
    }

    public static Collection<Map.Entry<String, RegistryObject<Item>>> entries() {
        return Collections.unmodifiableSet(BYPRODUCTS.entrySet());
    }

    public static int color(String key) {
        return COLORS.getOrDefault(key, 0xFFFFFFFF);
    }
}
