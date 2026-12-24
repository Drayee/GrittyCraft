package com.grittycraft.compat;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;

/**
 * Player inventory screen whose crafting area is drawn as a 1x1 grid: the vanilla 2x2 grid
 * background is painted over and a single slot frame is drawn for the kept craft slot.
 */
public class GrittyInventoryScreen extends InventoryScreen {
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
    }
}
