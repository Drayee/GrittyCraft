package com.grittycraft.compat;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Player inventory screen whose crafting area is drawn as a 1x1 timed crafting grid:
 * clicking the output slot starts the 2.0s timer and fills the arrow progress bar;
 * closing the screen cancels the craft and keeps/returns the original input item.
 */
public class GrittyInventoryScreen extends InventoryScreen {
    private boolean crafting;
    private long craftStartMs;
    private ItemStack lastInput = ItemStack.EMPTY;

    public GrittyInventoryScreen(Player player) {
        super(player);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        super.renderBg(g, partialTick, mouseX, mouseY);
        int x = this.leftPos;
        int y = this.topPos;
        // Cover the vanilla 2x2 crafting grid background with panel colour
        g.fill(x + GrittyInventoryPatcher.GRID_LEFT, y + GrittyInventoryPatcher.GRID_TOP,
                x + GrittyInventoryPatcher.GRID_RIGHT, y + GrittyInventoryPatcher.GRID_BOTTOM, 0xFFC6C6C6);
        // Draw one recessed slot frame at the kept craft slot
        int sx = x + GrittyInventoryPatcher.CRAFT_SLOT_X - 1;
        int sy = y + GrittyInventoryPatcher.CRAFT_SLOT_Y - 1;
        g.fill(sx, sy, sx + 18, sy + 18, 0xFFFFFFFF);        // bottom/right highlight
        g.fill(sx, sy, sx + 17, sy + 17, 0xFF373737);        // top/left dark border
        g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B); // recessed interior

        // Reset client progress bar if input changed or emptied
        ItemStack input = this.menu.slots.get(1).getItem();
        ItemStack output = this.menu.slots.get(0).getItem();
        if (input.isEmpty() || output.isEmpty()
                || (!this.lastInput.isEmpty() && !ItemStack.isSameItemSameComponents(this.lastInput, input))) {
            this.crafting = false;
        }
        this.lastInput = input.copy();

        if (this.crafting) {
            long totalMs = GrittyInventoryCraftingManager.DEFAULT_CRAFT_TICKS * 50L;
            long elapsed = System.currentTimeMillis() - this.craftStartMs;
            float ratio = Math.max(0.0F, Math.min(1.0F, (float) elapsed / totalMs));
            int aw = Math.max(1, Math.min(16, Math.round(16.0F * ratio)));
            for (int col = 0; col < aw; col++) {
                int px = x + 135 + col;
                int y1, y2;
                if (col < 10) {
                    y1 = y + 33;
                    y2 = y + 38;
                } else {
                    int step = col - 10; // 0..5 -> narrows from y=30..40 to tip at y=35
                    y1 = y + 30 + step;
                    y2 = y + 41 - step;
                }
                g.fill(px, y1, px + 1, y2, 0xFFFFB74D);
            }
            if (elapsed >= totalMs) {
                this.crafting = false;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int ox = this.leftPos + this.menu.slots.get(0).x;
            int oy = this.topPos + this.menu.slots.get(0).y;
            if (mouseX >= ox && mouseX < ox + 16 && mouseY >= oy && mouseY < oy + 16) {
                ItemStack input = this.menu.slots.get(1).getItem();
                ItemStack output = this.menu.slots.get(0).getItem();
                if (!input.isEmpty() && !output.isEmpty() && !this.crafting) {
                    this.crafting = true;
                    this.craftStartMs = System.currentTimeMillis();
                    this.lastInput = input.copy();
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        this.crafting = false;
        super.onClose();
    }
}
