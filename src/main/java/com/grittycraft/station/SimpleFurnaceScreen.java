package com.grittycraft.station;

import com.grittycraft.multiblock.MultiblockFurnaceType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Client screen for all 6 primitive single-block furnaces using the art-side themed panels.
 */
public class SimpleFurnaceScreen extends AbstractContainerScreen<SimpleFurnaceMenu> {
    public SimpleFurnaceScreen(SimpleFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = SimpleFurnaceType.GUI_WIDTH;
        this.imageHeight = SimpleFurnaceType.GUI_HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = SimpleFurnaceType.INV_X;
        this.inventoryLabelY = SimpleFurnaceType.INV_Y - 11;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        SimpleFurnaceType t = this.menu.getFurnaceType();
        int x = this.leftPos;
        int y = this.topPos;

        // 1. Main themed panel (256x256 sheet, 176x166 region)
        g.blit(t.texture, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        // 2. Lit flame from shared furnace widgets (u=1, v=0, 11x14)
        int burn = this.menu.getBurnTime();
        if (burn > 0) {
            int maxBurn = this.menu.getBurnDuration();
            int fh = Math.max(1, Math.min(14, (int) Math.ceil(14.0 * burn / maxBurn)));
            g.blit(MultiblockFurnaceType.WIDGETS_TEXTURE,
                    x + t.flameX, y + t.flameY + (14 - fh),
                    1, 14 - fh, 11, fh, 128, 128);
        }

        // 3. Per-slot mini orange vertical progress bar on each active input slot
        int total = this.menu.getCookTotal();
        for (int i = 0; i < t.inputSlots.length; i++) {
            int sp = this.menu.getSlotProgress(i);
            if (sp > 0) {
                int sh = Math.max(1, Math.min(16, (int) Math.round(16.0 * sp / total)));
                int sx = x + t.inputSlots[i][0] + 16;
                int sy = y + t.inputSlots[i][1] + (16 - sh);
                g.fill(sx, sy, sx + 2, y + t.inputSlots[i][1] + 16, 0xFFFF9828);
            }
        }

        // 4. Progress bar overlay across main arrow (98, 35, 22x15)
        int cook = this.menu.getCookProgress();
        if (cook > 0) {
            int pw = Math.max(1, Math.min(22, (int) Math.round(22.0 * cook / total)));
            // Glowing warm orange arrow fill
            int ax = x + SimpleFurnaceType.ARROW_X;
            int ay = y + SimpleFurnaceType.ARROW_Y;
            g.fill(ax, ay + 5, ax + Math.min(pw, 14), ay + 10, 0xCCFF9828);
            if (pw > 14) {
                int headW = pw - 14;
                for (int i = 0; i < headW; i++) {
                    int spread = Math.max(1, 7 - i);
                    g.fill(ax + 14 + i, ay + 7 - spread, ax + 15 + i, ay + 8 + spread, 0xCCFF9828);
                }
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        SimpleFurnaceType t = this.menu.getFurnaceType();
        g.drawString(this.font, t.displayName, this.titleLabelX, this.titleLabelY, t.titleColor, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, t.titleColor, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        SimpleFurnaceType t = this.menu.getFurnaceType();
        int rx = mouseX - this.leftPos;
        int ry = mouseY - this.topPos;
        if (rx >= t.flameX && rx < t.flameX + 11 && ry >= t.flameY && ry < t.flameY + 14) {
            int burn = this.menu.getBurnTime();
            int pct = this.menu.getBurnDuration() > 0 ? Math.round(burn * 100.0F / this.menu.getBurnDuration()) : 0;
            g.renderTooltip(this.font, Component.literal(burn > 0
                    ? String.format("燃烧中: %.1fs (%d%%)", burn / 20.0F, pct)
                    : "未点燃"), mouseX, mouseY);
        } else if (rx >= SimpleFurnaceType.ARROW_X && rx < SimpleFurnaceType.ARROW_X + 22
                && ry >= SimpleFurnaceType.ARROW_Y && ry < SimpleFurnaceType.ARROW_Y + 15) {
            int cook = this.menu.getCookProgress();
            int total = this.menu.getCookTotal();
            int pct = total > 0 ? Math.round(cook * 100.0F / total) : 0;
            g.renderTooltip(this.font, Component.literal(String.format("熔炼进度: %d%% (%.1f/%.1fs)",
                    pct, cook / 20.0F, total / 20.0F)), mouseX, mouseY);
        }
    }
}
