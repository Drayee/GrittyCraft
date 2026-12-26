package com.grittycraft.block;

import com.grittycraft.logic.HungerMechanics;
import com.grittycraft.recipe.WorkbenchExtra;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.Handles;
import com.grittycraft.tool.ModularToolItem;
import com.grittycraft.tool.ToolMaterial;
import com.grittycraft.tool.ToolMaterials;
import com.grittycraft.tool.ToolPartsComponent;
import com.grittycraft.workbench.WorkbenchConfig;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Pure crafting helpers extracted from {@link DirtWorkbenchBlockEntity}:
 * tool slot matching, auxiliary extra checking/consumption, durability damage,
 * hunger deduction, and modular tool part assembly.
 */
final class WorkbenchCraftingHelper {
    private WorkbenchCraftingHelper() {
    }

    static int[] findToolSlots(NonNullList<ItemStack> items, int toolStart,
                               List<TagKey<Item>> tags, WorkbenchConfig config) {
        if (tags.isEmpty()) {
            return new int[0];
        }
        int slotCount = config.toolSlots();
        if (tags.size() > slotCount) {
            return null;
        }
        int[] matched = new int[tags.size()];
        boolean[] used = new boolean[slotCount];
        for (int t = 0; t < tags.size(); t++) {
            TagKey<Item> tag = tags.get(t);
            int found = -1;
            for (int i = 0; i < slotCount; i++) {
                if (used[i]) continue;
                ItemStack stack = items.get(toolStart + i);
                if (!stack.isEmpty() && stack.is(tag)) {
                    found = i;
                    break;
                }
            }
            if (found < 0) {
                return null;
            }
            used[found] = true;
            matched[t] = found;
        }
        return matched;
    }

    static boolean hasExtras(NonNullList<ItemStack> items, int auxStart,
                             List<WorkbenchExtra> extras, WorkbenchConfig config) {
        for (WorkbenchExtra extra : extras) {
            int available = 0;
            for (int i = 0; i < config.materialSlots(); i++) {
                ItemStack stack = items.get(auxStart + i);
                if (!stack.isEmpty() && extra.ingredient().test(stack)) {
                    available += stack.getCount();
                }
            }
            if (available < extra.count()) {
                return false;
            }
        }
        return true;
    }

    static void consumeGridAndExtras(NonNullList<ItemStack> items, int auxStart,
                                     List<WorkbenchExtra> extras, WorkbenchConfig config) {
        int gridSlots = config.gridSlots();
        for (int i = 0; i < gridSlots; i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    items.set(i, ItemStack.EMPTY);
                }
            }
        }
        for (WorkbenchExtra extra : extras) {
            int remaining = extra.count();
            for (int i = 0; i < config.materialSlots() && remaining > 0; i++) {
                ItemStack stack = items.get(auxStart + i);
                if (!stack.isEmpty() && extra.ingredient().test(stack)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                    if (stack.isEmpty()) {
                        items.set(auxStart + i, ItemStack.EMPTY);
                    }
                }
            }
        }
    }

    static void damageTools(NonNullList<ItemStack> items, int toolStart, int[] toolSlots) {
        if (toolSlots == null) {
            return;
        }
        for (int toolSlot : toolSlots) {
            if (toolSlot >= 0) {
                ItemStack tool = items.get(toolStart + toolSlot);
                if (!tool.isEmpty() && tool.isDamageableItem()) {
                    tool.setDamageValue(tool.getDamageValue() + 1);
                    if (tool.getDamageValue() >= tool.getMaxDamage()) {
                        items.set(toolStart + toolSlot, ItemStack.EMPTY);
                    }
                }
            }
        }
    }

    static void deductHunger(Player player, double hungerCost) {
        if (hungerCost <= 0 || player == null || player.isCreative()) {
            return;
        }
        FoodData food = player.getFoodData();
        int whole = (int) Math.floor(hungerCost);
        double frac = hungerCost - whole;
        if (whole > 0) {
            food.setFoodLevel(Math.max(0, food.getFoodLevel() - whole));
        }
        if (frac > 0.0) {
            HungerMechanics.addUnscaledExhaustion(food, (float) (frac * 4.0));
        }
    }

    static ItemStack buildResult(NonNullList<ItemStack> items, ItemStack baseResult, WorkbenchConfig config) {
        ItemStack result = baseResult.copy();
        if (!(result.getItem() instanceof ModularToolItem)) {
            return result;
        }
        ToolMaterial head = null;
        ToolMaterial handle = null;
        ToolMaterial binding = null;
        int gridSlots = config.gridSlots();
        for (int i = 0; i < gridSlots; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (Blades.isBlade(stack)) {
                head = Blades.getMaterial(stack);
            } else if (stack.is(Items.STICK)) {
                handle = ToolMaterials.OAK;
            } else if (Handles.isHandle(stack)) {
                handle = Handles.getMaterial(stack);
            }
            if (stack.is(GrittyItems.GRASS_ROPE.get()) || stack.is(GrittyItems.VINE_ROPE.get())) {
                binding = ToolMaterials.GRASS_ROPE;
            }
        }
        ToolPartsComponent defaults = ToolPartsComponent.DEFAULT;
        ToolPartsComponent parts = new ToolPartsComponent(
                head != null ? head.id() : defaults.head(),
                handle != null ? handle.id() : defaults.handle(),
                binding != null ? binding.id() : defaults.binding()
        );
        return ModularToolItem.createWithParts(result.getItem(), parts);
    }
}
