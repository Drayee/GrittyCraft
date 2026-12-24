package com.grittycraft.tool;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Unified blade API.
 *
 * <p>A blade is an {@link ItemStack} whose item is a {@link BladeItem}. The blade type is given by the
 * item, and the blade material is stored in {@link ModularToolData#BLADE_MATERIAL} as a
 * {@link ToolMaterial} id. A stack without that component is treated as flint, which keeps old
 * stacks and the grinding output valid.
 *
 * <p>To add a new blade material, register a {@link ToolMaterial} supporting
 * {@link ToolPartType#HEAD} through {@link ToolMaterials#register(ToolMaterial)}; every blade type can
 * then be created with that material via {@link #create(ToolType, ToolMaterial)}.
 */
public final class Blades {
    private static final Map<ToolType, Supplier<? extends Item>> BLADE_ITEMS = new EnumMap<>(ToolType.class);

    private Blades() {
    }

    public static void registerBladeItem(ToolType type, Supplier<? extends Item> item) {
        BLADE_ITEMS.put(type, item);
    }

    public static boolean isBlade(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BladeItem;
    }

    public static boolean isBlade(ItemStack stack, ToolType type) {
        return getType(stack).map(found -> found == type).orElse(false);
    }

    public static Optional<ToolType> getType(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof BladeItem blade) {
            return Optional.of(blade.bladeType());
        }
        return Optional.empty();
    }

    /** Material id of the blade; falls back to flint for blades without a valid component. */
    public static ResourceLocation getMaterialId(ItemStack stack) {
        if (isBlade(stack)) {
            ResourceLocation id = stack.get(ModularToolData.BLADE_MATERIAL.get());
            if (id != null && ToolMaterials.get(id) != null) {
                return id;
            }
        }
        return ToolMaterials.FLINT_ID;
    }

    public static ToolMaterial getMaterial(ItemStack stack) {
        return ToolMaterials.getOrDefault(getMaterialId(stack), ToolPartType.HEAD);
    }

    public static boolean isBladeOf(ItemStack stack, ToolMaterial material) {
        return isBlade(stack) && getMaterialId(stack).equals(material.id());
    }

    public static Optional<Item> findBladeItem(ToolType type) {
        Supplier<? extends Item> supplier = BLADE_ITEMS.get(type);
        return supplier == null ? Optional.empty() : Optional.of(supplier.get());
    }

    public static ItemStack create(ToolType type, ToolMaterial material) {
        Item item = findBladeItem(type).orElseThrow(
                () -> new IllegalStateException("No blade item registered for " + type));
        return withMaterial(new ItemStack(item), material);
    }

    public static ItemStack create(ToolType type, ResourceLocation materialId) {
        ToolMaterial material = ToolMaterials.get(materialId);
        if (material == null) {
            throw new IllegalArgumentException("Unknown tool material: " + materialId);
        }
        return create(type, material);
    }

    /** Returns a copy of the blade with the given material set; non-blade stacks are returned unchanged. */
    public static ItemStack withMaterial(ItemStack stack, ToolMaterial material) {
        ItemStack copy = stack.copy();
        if (isBlade(copy)) {
            if (material.supports(ToolPartType.HEAD)) {
                copy.set(ModularToolData.BLADE_MATERIAL.get(), material.id());
            }
        }
        return copy;
    }

    public static Component getDisplayName(ItemStack stack) {
        ToolType type = getType(stack).orElse(ToolType.AXE);
        ToolMaterial material = getMaterial(stack);
        return Component.translatable(
                "item.grittycraft.blade." + type.id(),
                Component.translatable(material.translationKey())
        );
    }

    public static void appendTooltips(ItemStack stack, List<Component> tooltip) {
        ToolMaterial material = getMaterial(stack);
        tooltip.add(Component.translatable(
                "tooltip.grittycraft.blade.material",
                Component.translatable(material.translationKey())
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.grittycraft.blade.stats",
                material.durability(),
                String.format("%.1f", material.miningSpeed()),
                String.format("%.1f", material.attackDamage())
        ).withStyle(ChatFormatting.DARK_GRAY));
    }
}
