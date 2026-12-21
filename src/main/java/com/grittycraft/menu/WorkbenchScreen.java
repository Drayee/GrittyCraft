package com.grittycraft.menu;

import com.grittycraft.recipe.WorkbenchRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private static final int PANEL_BG = 0xFF3B3029;
    private static final int PANEL_BG_LIGHT = 0xFF4B3E34;
    private static final int SLOT_BG = 0xFF8B8B8B;
    private static final int SLOT_BORDER = 0xFF373737;
    private static final int TEXT_COLOR = 0xFFF2E6D8;
    private static final int MUTED_COLOR = 0xFFB9A995;
    private static final int HIGHLIGHT_COLOR = 0xFF6B563F;
    private static final int BUTTON_DISABLED = 0xFF5A5148;
    private static final int BUTTON_ENABLED = 0xFF8A6A45;
    private static final int BUTTON_CANCEL = 0xFF7A4A3A;
    private static final int PROGRESS_BG = 0xFF2A211C;
    private static final int PROGRESS_FILL = 0xFFD9A441;

    private static final int RECIPE_PANEL_X = 194;
    private static final int RECIPE_PANEL_Y = 8;
    private static final int RECIPE_PANEL_W = 124;
    private static final int RECIPE_PANEL_H = 184;
    private static final int RECIPE_LIST_Y = 24;
    private static final int RECIPE_ENTRY_H = 24;

    private static final int START_BTN_X = 25;
    private static final int START_BTN_Y = 90;
    private static final int CANCEL_BTN_X = 81;
    private static final int CANCEL_BTN_Y = 90;
    private static final int BTN_W = 50;
    private static final int BTN_H = 16;

    private final List<RecipeHolder<WorkbenchRecipe>> recipes = new ArrayList<>();
    private int selectedIndex = -1;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 200;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 18;
        this.inventoryLabelY = 110;
    }

    @Override
    protected void init() {
        super.init();
        if (this.minecraft != null && this.minecraft.level != null) {
            this.recipes.clear();
            this.recipes.addAll(WorkbenchMenu.sortedRecipes(this.minecraft.level));
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.fill(x, y, x + 190, y + this.imageHeight, PANEL_BG);
        guiGraphics.fill(x + 1, y + 1, x + 189, y + this.imageHeight - 1, PANEL_BG_LIGHT);
        guiGraphics.fill(x + RECIPE_PANEL_X, y + RECIPE_PANEL_Y, x + RECIPE_PANEL_X + RECIPE_PANEL_W, y + RECIPE_PANEL_Y + RECIPE_PANEL_H, PANEL_BG);
        guiGraphics.fill(x + RECIPE_PANEL_X + 1, y + RECIPE_PANEL_Y + 1, x + RECIPE_PANEL_X + RECIPE_PANEL_W - 1, y + RECIPE_PANEL_Y + RECIPE_PANEL_H - 1, PANEL_BG_LIGHT);

        for (net.minecraft.world.inventory.Slot slot : this.menu.slots) {
            guiGraphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, SLOT_BORDER);
            guiGraphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, SLOT_BG);
        }

        int progressX = x + 25;
        int progressY = y + 78;
        int progressW = 92;
        int progressH = 8;
        guiGraphics.fill(progressX, progressY, progressX + progressW, progressY + progressH, PROGRESS_BG);
        if (this.menu.isActive()) {
            int total = Math.max(1, this.menu.getTotalTime());
            int width = Math.min(progressW - 2, Math.round((progressW - 2) * (this.menu.getProgress() / (float) total)));
            if (width > 0) {
                guiGraphics.fill(progressX + 1, progressY + 1, progressX + 1 + width, progressY + progressH - 1, PROGRESS_FILL);
            }
        }

        boolean active = this.menu.isActive();
        boolean canStart = !active && this.canStart();
        drawButton(guiGraphics, x + START_BTN_X, y + START_BTN_Y, canStart ? BUTTON_ENABLED : BUTTON_DISABLED);
        drawButton(guiGraphics, x + CANCEL_BTN_X, y + CANCEL_BTN_Y, active ? BUTTON_CANCEL : BUTTON_DISABLED);

        int maxEntries = Math.min(this.recipes.size(), 7);
        for (int i = 0; i < maxEntries; i++) {
            RecipeHolder<WorkbenchRecipe> holder = this.recipes.get(i);
            int entryY = y + RECIPE_LIST_Y + i * RECIPE_ENTRY_H;
            boolean hovered = mouseX >= x + RECIPE_PANEL_X + 2 && mouseX < x + RECIPE_PANEL_X + RECIPE_PANEL_W - 2
                    && mouseY >= entryY && mouseY < entryY + RECIPE_ENTRY_H - 2;
            if (hovered || i == this.selectedIndex) {
                guiGraphics.fill(x + RECIPE_PANEL_X + 2, entryY, x + RECIPE_PANEL_X + RECIPE_PANEL_W - 2, entryY + RECIPE_ENTRY_H - 2, HIGHLIGHT_COLOR);
            }
            ItemStack result = holder.value().result();
            guiGraphics.renderItem(result, x + RECIPE_PANEL_X + 5, entryY + 3);
            String name = result.getHoverName().getString();
            guiGraphics.drawString(this.font, name, x + RECIPE_PANEL_X + 25, entryY + 3, TEXT_COLOR, false);
            String time = String.format("%.1fs", holder.value().time() / 20.0F);
            guiGraphics.drawString(this.font, time, x + RECIPE_PANEL_X + 25, entryY + 12, MUTED_COLOR, false);
            if (!holder.value().extras().isEmpty()) {
                guiGraphics.drawString(this.font, "＋", x + RECIPE_PANEL_X + 102, entryY + 3, MUTED_COLOR, false);
            }
        }
    }

    private static void drawButton(GuiGraphics guiGraphics, int x, int y, int color) {
        guiGraphics.fill(x - 1, y - 1, x + BTN_W + 1, y + BTN_H + 1, SLOT_BORDER);
        guiGraphics.fill(x, y, x + BTN_W, y + BTN_H, color);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.grittycraft.start"), START_BTN_X + 15, START_BTN_Y + 4, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.grittycraft.cancel"), CANCEL_BTN_X + 15, CANCEL_BTN_Y + 4, TEXT_COLOR, false);
        if (this.menu.isActive()) {
            int total = Math.max(1, this.menu.getTotalTime());
            int percent = Math.min(100, Math.round(100.0F * this.menu.getProgress() / total));
            guiGraphics.drawString(this.font, percent + "%", 121, 78, MUTED_COLOR, false);
        }
        guiGraphics.drawString(this.font, Component.translatable("gui.grittycraft.recipes"), this.imageWidth - 118, 13, TEXT_COLOR, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int hoveredRecipe = this.getHoveredRecipeIndex(mouseX, mouseY);
        if (hoveredRecipe >= 0 && hoveredRecipe < this.recipes.size()) {
            WorkbenchRecipe recipe = this.recipes.get(hoveredRecipe).value();
            List<Component> lines = new ArrayList<>();
            lines.add(recipe.result().getHoverName());
            lines.add(Component.translatable("tooltip.grittycraft.time", String.format("%.1f", recipe.time() / 20.0F)));
            for (WorkbenchRecipe.ExtraIngredient extra : recipe.extras()) {
                ItemStack[] items = extra.ingredient().getItems();
                Component name = items.length > 0 ? items[0].getHoverName() : Component.empty();
                lines.add(Component.translatable("tooltip.grittycraft.extra", name, extra.count()));
            }
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            int hoveredRecipe = this.getHoveredRecipeIndex(mouseX, mouseY);
            if (hoveredRecipe >= 0 && hoveredRecipe < this.recipes.size()) {
                this.selectedIndex = hoveredRecipe;
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.BUTTON_SELECT_RECIPE + hoveredRecipe);
                return true;
            }
            if (this.isHovering(mouseX, mouseY, START_BTN_X, START_BTN_Y, BTN_W, BTN_H)) {
                if (!this.menu.isActive() && this.canStart()) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.BUTTON_START);
                }
                return true;
            }
            if (this.isHovering(mouseX, mouseY, CANCEL_BTN_X, CANCEL_BTN_Y, BTN_W, BTN_H)) {
                if (this.menu.isActive()) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.BUTTON_CANCEL);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isHovering(double mouseX, double mouseY, int localX, int localY, int width, int height) {
        return mouseX >= this.leftPos + localX && mouseX < this.leftPos + localX + width
                && mouseY >= this.topPos + localY && mouseY < this.topPos + localY + height;
    }

    private int getHoveredRecipeIndex(double mouseX, double mouseY) {
        int count = Math.min(this.recipes.size(), 7);
        for (int i = 0; i < count; i++) {
            int entryY = this.topPos + RECIPE_LIST_Y + i * RECIPE_ENTRY_H;
            if (mouseX >= this.leftPos + RECIPE_PANEL_X + 2 && mouseX < this.leftPos + RECIPE_PANEL_X + RECIPE_PANEL_W - 2
                    && mouseY >= entryY && mouseY < entryY + RECIPE_ENTRY_H - 2) {
                return i;
            }
        }
        return -1;
    }

    private boolean canStart() {
        if (this.menu.getSlot(WorkbenchMenu.OUTPUT_SLOT).hasItem()) {
            return false;
        }
        return this.findMatchingRecipe().isPresent();
    }

    private Optional<RecipeHolder<WorkbenchRecipe>> findMatchingRecipe() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return Optional.empty();
        }
        List<ItemStack> grid = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            grid.add(this.menu.getSlot(i).getItem());
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        for (RecipeHolder<WorkbenchRecipe> holder : this.recipes) {
            WorkbenchRecipe recipe = holder.value();
            if (recipe.matches(input, this.minecraft.level) && this.hasExtras(recipe)) {
                return Optional.of(holder);
            }
        }
        return Optional.empty();
    }

    private boolean hasExtras(WorkbenchRecipe recipe) {
        for (WorkbenchRecipe.ExtraIngredient extra : recipe.extras()) {
            int available = 0;
            for (int slot = WorkbenchMenu.EXTRA_START; slot < WorkbenchMenu.EXTRA_START + WorkbenchMenu.EXTRA_COUNT; slot++) {
                ItemStack stack = this.menu.getSlot(slot).getItem();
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
}
