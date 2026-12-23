package com.grittycraft.menu;

import com.grittycraft.recipe.WorkbenchRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    // Recipe book sidebar (left side, collapsible like vanilla crafting table)
    private static final int BOOK_W = 128;
    private static final int BOOK_H = 192;
    private static final int BOOK_X = 0;
    private static final int BOOK_Y = 4;
    private static final int RECIPE_LIST_Y = 24;
    private static final int RECIPE_ENTRY_H = 23;
    private static final int MAX_VISIBLE_RECIPES = 7;

    // Main crafting panel (right side, matching classic MC inventory width)
    private static final int MAIN_X = 134;
    private static final int MAIN_Y = 0;
    private static final int MAIN_W = 190;
    private static final int MAIN_H = 200;

    private static final int BOOK_TOGGLE_X = MAIN_X + MAIN_W - 26;
    private static final int BOOK_TOGGLE_Y = 6;
    private static final int BOOK_TOGGLE_W = 18;
    private static final int BOOK_TOGGLE_H = 14;

    private static final int START_BTN_X = MAIN_X + 18;
    private static final int START_BTN_Y = 86;
    private static final int CANCEL_BTN_X = MAIN_X + 74;
    private static final int CANCEL_BTN_Y = 86;
    private static final int BTN_W = 50;
    private static final int BTN_H = 16;

    private static final int ARROW_X = MAIN_X + 109;
    private static final int ARROW_Y = 44;

    private final WorkbenchTheme theme;
    private final List<RecipeHolder<WorkbenchRecipe>> recipes = new ArrayList<>();
    private boolean bookOpen = true;
    private int selectedIndex = -1;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        this(menu, inventory, title, WorkbenchTheme.DIRT);
    }

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title, WorkbenchTheme theme) {
        super(menu, inventory, title);
        this.theme = menu.getWorkbench().getBlockState() != null
                ? WorkbenchTheme.forBlock(menu.getWorkbench().getBlockState().getBlock())
                : theme;
        this.imageWidth = MAIN_X + MAIN_W;
        this.imageHeight = MAIN_H;
        this.titleLabelX = MAIN_X + 10;
        this.titleLabelY = 8;
        this.inventoryLabelX = MAIN_X + 18;
        this.inventoryLabelY = 109;
    }

    public WorkbenchTheme theme() {
        return this.theme;
    }

    public static MenuScreens.ScreenConstructor<WorkbenchMenu, WorkbenchScreen> constructor(WorkbenchTheme theme) {
        return (menu, inventory, title) -> new WorkbenchScreen(menu, inventory, title, theme);
    }

    @Override
    protected void init() {
        super.init();
        this.reloadRecipes();
    }

    protected void reloadRecipes() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.recipes.clear();
            this.recipes.addAll(WorkbenchMenu.sortedRecipes(this.minecraft.level));
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        if (this.bookOpen) {
            drawBevelPanel(g, x + BOOK_X, y + BOOK_Y, BOOK_W, BOOK_H,
                    this.theme.bookBg(), this.theme.bookHighlight(), this.theme.bookShadow(), this.theme.panelOutline());
            this.renderRecipeList(g, x, y, mouseX, mouseY);
        }

        if (this.theme.optionalBackgroundTexture() != null) {
            g.blit(this.theme.optionalBackgroundTexture(), x + MAIN_X, y + MAIN_Y, 0, 0, MAIN_W, MAIN_H);
        } else {
            drawBevelPanel(g, x + MAIN_X, y + MAIN_Y, MAIN_W, MAIN_H,
                    this.theme.panelBg(), this.theme.panelHighlight(), this.theme.panelShadow(), this.theme.panelOutline());
        }

        // Slots (recessed vanilla bevel)
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            boolean isExtra = i >= WorkbenchMenu.EXTRA_START && i < WorkbenchMenu.EXTRA_START + WorkbenchMenu.EXTRA_COUNT;
            int bg = isExtra ? this.theme.slotExtraBg() : this.theme.slotBg();
            drawRecessedSlot(g, x + slot.x - 1, y + slot.y - 1, 18, 18, bg, this.theme.slotDark(), this.theme.slotLight());
        }

        // Output slot gets a classic slightly thicker accent rim
        Slot outSlot = this.menu.getSlot(WorkbenchMenu.OUTPUT_SLOT);
        g.fill(x + outSlot.x - 3, y + outSlot.y - 3, x + outSlot.x + 19, y + outSlot.y + 19, this.theme.slotDark());
        drawRecessedSlot(g, x + outSlot.x - 2, y + outSlot.y - 2, 20, 20, this.theme.slotBg(), this.theme.slotDark(), this.theme.slotLight());

        // "+" between 3x3 grid and extra slots
        g.drawString(this.font, "+", x + MAIN_X + 74, y + 46, this.theme.mutedColor(), false);

        // Vanilla-style thick progress arrow
        float ratio = 0.0F;
        if (this.menu.isActive()) {
            int total = Math.max(1, this.menu.getTotalTime());
            ratio = Math.min(1.0F, Math.max(0.0F, this.menu.getProgress() / (float) total));
        }
        drawProgressArrow(g, x + ARROW_X, y + ARROW_Y, ratio,
                this.theme.arrowEmpty(), this.theme.arrowBorder(), this.theme.arrowFill());

        // Buttons
        boolean active = this.menu.isActive();
        boolean canStart = !active && this.canStart();
        boolean hoverStart = this.isOverLocal(mouseX, mouseY, START_BTN_X, START_BTN_Y, BTN_W, BTN_H);
        boolean hoverCancel = this.isOverLocal(mouseX, mouseY, CANCEL_BTN_X, CANCEL_BTN_Y, BTN_W, BTN_H);
        boolean hoverToggle = this.isOverLocal(mouseX, mouseY, BOOK_TOGGLE_X, BOOK_TOGGLE_Y, BOOK_TOGGLE_W, BOOK_TOGGLE_H);

        drawStoneButton(g, x + START_BTN_X, y + START_BTN_Y, BTN_W, BTN_H,
                !canStart ? this.theme.buttonDisabled() : (hoverStart ? this.theme.buttonHover() : this.theme.buttonBg()));
        drawStoneButton(g, x + CANCEL_BTN_X, y + CANCEL_BTN_Y, BTN_W, BTN_H,
                !active ? this.theme.buttonDisabled() : (hoverCancel ? this.theme.buttonCancelHover() : this.theme.buttonBg()));
        drawStoneButton(g, x + BOOK_TOGGLE_X, y + BOOK_TOGGLE_Y, BOOK_TOGGLE_W, BOOK_TOGGLE_H,
                hoverToggle ? this.theme.buttonHover() : (this.bookOpen ? this.theme.bookEntrySelected() : this.theme.buttonBg()));
    }

    private void renderRecipeList(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int maxEntries = Math.min(this.recipes.size(), MAX_VISIBLE_RECIPES);
        for (int i = 0; i < maxEntries; i++) {
            RecipeHolder<WorkbenchRecipe> holder = this.recipes.get(i);
            int entryX = x + BOOK_X + 6;
            int entryY = y + RECIPE_LIST_Y + i * RECIPE_ENTRY_H;
            int entryW = BOOK_W - 12;
            int entryH = RECIPE_ENTRY_H - 2;
            boolean hovered = mouseX >= entryX && mouseX < entryX + entryW
                    && mouseY >= entryY && mouseY < entryY + entryH;
            boolean selected = i == this.selectedIndex;

            int bg = (hovered || selected) ? this.theme.bookEntrySelected() : this.theme.bookEntryBg();
            drawBevelPanel(g, entryX, entryY, entryW, entryH, bg,
                    this.theme.slotLight(), this.theme.slotDark(), 0);

            ItemStack result = holder.value().result();
            g.renderItem(result, entryX + 3, entryY + 2);
            String name = result.getHoverName().getString();
            g.drawString(this.font, name, entryX + 23, entryY + 2, 0xFFFFFFFF, true);
            String time = String.format("%.1fs", holder.value().time() / 20.0F);
            g.drawString(this.font, time, entryX + 23, entryY + 11, 0xFFE6E6E6, false);
            if (!holder.value().extras().isEmpty()) {
                g.drawString(this.font, "+", entryX + entryW - 9, entryY + 2, 0xFFE8E2A8, true);
            }
        }
    }

    private static void drawBevelPanel(GuiGraphics g, int x, int y, int w, int h,
                                       int bg, int light, int dark, int outline) {
        if (outline != 0) {
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, outline);
        }
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w - 1, y + 1, light);
        g.fill(x, y, x + 1, y + h - 1, light);
        g.fill(x + 1, y + h - 1, x + w, y + h, dark);
        g.fill(x + w - 1, y + 1, x + w, y + h, dark);
    }

    private static void drawRecessedSlot(GuiGraphics g, int x, int y, int w, int h,
                                         int bg, int dark, int light) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w - 1, y + 1, dark);
        g.fill(x, y, x + 1, y + h - 1, dark);
        g.fill(x + 1, y + h - 1, x + w, y + h, light);
        g.fill(x + w - 1, y + 1, x + w, y + h, light);
    }

    private void drawStoneButton(GuiGraphics g, int x, int y, int w, int h, int bg) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, this.theme.panelOutline());
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w - 1, y + 1, this.theme.buttonLight());
        g.fill(x, y, x + 1, y + h - 1, this.theme.buttonLight());
        g.fill(x + 1, y + h - 1, x + w, y + h, this.theme.buttonDark());
        g.fill(x + w - 1, y + 1, x + w, y + h, this.theme.buttonDark());
    }

    private static void drawProgressArrow(GuiGraphics g, int x, int y, float ratio,
                                          int empty, int border, int fill) {
        // Shaft: 16x6, Head: 7px tapered rightwards (total 23x14)
        g.fill(x, y + 4, x + 16, y + 10, border);
        g.fill(x + 1, y + 5, x + 16, y + 9, empty);
        for (int i = 0; i < 7; i++) {
            int colX = x + 15 + i;
            int top = y + i;
            int bot = y + 14 - i;
            g.fill(colX, top, colX + 1, bot, border);
            if (bot - top > 2 && i < 6) {
                g.fill(colX, top + 1, colX + 1, bot - 1, empty);
            }
        }
        int fillW = Math.round(22 * ratio);
        if (fillW > 0) {
            int shaftFill = Math.min(15, fillW);
            g.fill(x + 1, y + 5, x + 1 + shaftFill, y + 9, fill);
            for (int i = 0; i < 6; i++) {
                int colX = x + 15 + i;
                if (colX < x + 1 + fillW) {
                    g.fill(colX, y + i + 1, colX + 1, y + 13 - i, fill);
                }
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, this.theme.titleColor(), false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, this.theme.titleColor(), false);
        g.drawString(this.font, Component.translatable("gui.grittycraft.start"), START_BTN_X + 14, START_BTN_Y + 4, 0xFFFFFFFF, true);
        g.drawString(this.font, Component.translatable("gui.grittycraft.cancel"), CANCEL_BTN_X + 14, CANCEL_BTN_Y + 4, 0xFFFFFFFF, true);
        g.drawString(this.font, this.bookOpen ? "«" : "»", BOOK_TOGGLE_X + 6, BOOK_TOGGLE_Y + 3, 0xFFFFFFFF, true);

        if (this.menu.isActive()) {
            int total = Math.max(1, this.menu.getTotalTime());
            int percent = Math.min(100, Math.round(100.0F * this.menu.getProgress() / total));
            g.drawString(this.font, percent + "%", ARROW_X + 1, ARROW_Y + 17, this.theme.mutedColor(), false);
        } else {
            g.drawString(this.font, Component.translatable("gui.grittycraft.recipes"), BOOK_X + 10, 11, this.bookOpen ? 0xFFFFFFFF : 0x00000000, this.bookOpen);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        if (this.bookOpen) {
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
                g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.isOverLocal(mouseX, mouseY, BOOK_TOGGLE_X, BOOK_TOGGLE_Y, BOOK_TOGGLE_W, BOOK_TOGGLE_H)) {
                this.bookOpen = !this.bookOpen;
                return true;
            }
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                if (this.bookOpen) {
                    int hoveredRecipe = this.getHoveredRecipeIndex(mouseX, mouseY);
                    if (hoveredRecipe >= 0 && hoveredRecipe < this.recipes.size()) {
                        this.selectedIndex = hoveredRecipe;
                        this.minecraft.gameMode.handleInventoryButtonClick(
                                this.menu.containerId,
                                WorkbenchMenu.BUTTON_SELECT_RECIPE + hoveredRecipe
                        );
                        return true;
                    }
                }
                if (this.isOverLocal(mouseX, mouseY, START_BTN_X, START_BTN_Y, BTN_W, BTN_H)) {
                    if (!this.menu.isActive() && this.canStart()) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.BUTTON_START);
                    }
                    return true;
                }
                if (this.isOverLocal(mouseX, mouseY, CANCEL_BTN_X, CANCEL_BTN_Y, BTN_W, BTN_H)) {
                    if (this.menu.isActive()) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.BUTTON_CANCEL);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isOverLocal(double mouseX, double mouseY, int localX, int localY, int width, int height) {
        return mouseX >= this.leftPos + localX && mouseX < this.leftPos + localX + width
                && mouseY >= this.topPos + localY && mouseY < this.topPos + localY + height;
    }

    private int getHoveredRecipeIndex(double mouseX, double mouseY) {
        int count = Math.min(this.recipes.size(), MAX_VISIBLE_RECIPES);
        for (int i = 0; i < count; i++) {
            int entryX = this.leftPos + BOOK_X + 6;
            int entryY = this.topPos + RECIPE_LIST_Y + i * RECIPE_ENTRY_H;
            if (mouseX >= entryX && mouseX < entryX + BOOK_W - 12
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
