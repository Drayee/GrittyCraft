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
 * Unified handle API, mirroring {@link Blades}.
 *
 * <p>A handle is an {@link ItemStack} whose item is a {@link HandleItem}. The handle kind is given
 * by the item ({@link HandleType}), and the handle material is stored in
 * {@link ModularToolData#HANDLE_MATERIAL} as a {@link ToolMaterial} id. A stack without that
 * component is treated as branch material, which keeps old stacks and existing recipes valid.
 *
 * <p>To add a new handle material, register a {@link ToolMaterial} supporting
 * {@link ToolPartType#HANDLE} through {@link ToolMaterials#register(ToolMaterial)}; every handle
 * kind can then be created with that material via {@link #create(HandleType, ToolMaterial)}.
 */
public final class Handles {
    private static final Map<HandleType, Supplier<? extends Item>> HANDLE_ITEMS = new EnumMap<>(HandleType.class);

    private Handles() {
    }

    public static void registerHandleItem(HandleType type, Supplier<? extends Item> item) {
        HANDLE_ITEMS.put(type, item);
    }

    public static boolean isHandle(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof HandleItem;
    }

    public static boolean isHandle(ItemStack stack, HandleType type) {
        return getType(stack).map(found -> found == type).orElse(false);
    }

    public static Optional<HandleType> getType(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof HandleItem handle) {
            return Optional.of(handle.handleType());
        }
        return Optional.empty();
    }

    /**
     * Material id of the handle; a vanilla stick counts as an oak wooden handle,
     * handles without a valid component fall back to branch material.
     */
    public static ResourceLocation getMaterialId(ItemStack stack) {
        if (!stack.isEmpty() && stack.is(net.minecraft.world.item.Items.STICK)) {
            return ToolMaterials.OAK_ID;
        }
        if (isHandle(stack)) {
            ResourceLocation id = stack.get(ModularToolData.HANDLE_MATERIAL.get());
            if (id != null && ToolMaterials.get(id) != null) {
                return id;
            }
        }
        return ToolMaterials.SOFT_BRANCH_ID;
    }

    public static ToolMaterial getMaterial(ItemStack stack) {
        return ToolMaterials.getOrDefault(getMaterialId(stack), ToolPartType.HANDLE);
    }

    public static boolean isHandleOf(ItemStack stack, ToolMaterial material) {
        return isHandle(stack) && getMaterialId(stack).equals(material.id());
    }

    public static Optional<Item> findHandleItem(HandleType type) {
        Supplier<? extends Item> supplier = HANDLE_ITEMS.get(type);
        return supplier == null ? Optional.empty() : Optional.of(supplier.get());
    }

    public static ItemStack create(HandleType type, ToolMaterial material) {
        Item item = findHandleItem(type).orElseThrow(
                () -> new IllegalStateException("No handle item registered for " + type));
        return withMaterial(new ItemStack(item), material);
    }

    public static ItemStack create(HandleType type, ResourceLocation materialId) {
        ToolMaterial material = ToolMaterials.get(materialId);
        if (material == null) {
            throw new IllegalArgumentException("Unknown tool material: " + materialId);
        }
        return create(type, material);
    }

    /** Returns a copy of the handle with the given material set; non-handle stacks are returned unchanged. */
    public static ItemStack withMaterial(ItemStack stack, ToolMaterial material) {
        ItemStack copy = stack.copy();
        if (isHandle(copy)) {
            if (material.supports(ToolPartType.HANDLE)) {
                copy.set(ModularToolData.HANDLE_MATERIAL.get(), material.id());
            }
        }
        return copy;
    }

    public static Component getDisplayName(ItemStack stack) {
        HandleType type = getType(stack).orElse(HandleType.SOFT);
        ToolMaterial material = getMaterial(stack);
        return Component.translatable(
                "item.grittycraft.handle." + type.id(),
                Component.translatable(material.translationKey())
        );
    }

    public static void appendTooltips(ItemStack stack, List<Component> tooltip) {
        ToolMaterial material = getMaterial(stack);
        tooltip.add(Component.translatable(
                "tooltip.grittycraft.handle.material",
                Component.translatable(material.translationKey())
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.grittycraft.handle.stats",
                String.format("%.2f", material.durabilityMultiplier()),
                String.format("%.2f", material.speedMultiplier()),
                String.format("%+.2f", material.attackSpeedBonus())
        ).withStyle(ChatFormatting.DARK_GRAY));
    }
}
