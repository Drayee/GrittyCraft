package com.grittycraft.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Pure client-side Vanilla+ furnace UI renderer (176x166 layout).
 * Contains zero container/ticking/recipe logic so it can be reused directly once
 * FurnaceMenu / FurnaceBlockEntity are wired up.
 */
public final class FurnaceGuiRenderer {
    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 166;
    public static final int HEADER_H = 12;

    // Standard furnace slot coordinates (relative to GUI top-left)
    public static final int TEMP_BAR_X = 22;
    public static final int TEMP_BAR_Y = 17;
    public static final int TEMP_BAR_W = 8;
    public static final int TEMP_BAR_H = 52;

    public static final int INPUT_X = 52;
    public static final int INPUT_Y = 17;
    public static final int FLAME_X = 54;
    public static final int FLAME_Y = 36;
    public static final int FUEL_X = 52;
    public static final int FUEL_Y = 53;

    public static final int ARROW_X = 80;
    public static final int ARROW_Y = 36;
    public static final int OUTPUT_X = 114;
    public static final int OUTPUT_Y = 35;
    public static final int BYPRODUCT_X = 144;
    public static final int BYPRODUCT_Y = 35;

    public static final int INV_X = 8;
    public static final int INV_Y = 84;
    public static final int HOTBAR_Y = 142;

    private FurnaceGuiRenderer() {
    }

    /**
     * Renders the complete furnace background, slots, gauges, and labels.
     *
     * @param burnRatio  0..1 remaining fuel flame ratio
     * @param smeltRatio 0..1 progress arrow ratio
     * @param tempRatio  0..1 temperature gauge ratio (used when theme.showTemperatureBar() is true)
     */
    public static void renderBackground(GuiGraphics g, int x, int y, FurnaceTheme t,
                                        float burnRatio, float smeltRatio, float tempRatio) {
        drawStyledPanel(g, x, y, GUI_WIDTH, GUI_HEIGHT, t);

        // Input / flame / fuel column tray
        drawInsetTray(g, x + INPUT_X - 4, y + INPUT_Y - 3, 24, 58, t);
        drawRecessedSlot(g, x + INPUT_X - 1, y + INPUT_Y - 1, 18, 18, t.slotBg(), t.slotDark(), t.slotLight());
        drawRecessedSlot(g, x + FUEL_X - 1, y + FUEL_Y - 1, 18, 18, t.slotBg(), t.slotDark(), t.slotLight());
        drawFlame(g, x + FLAME_X, y + FLAME_Y, clamp01(burnRatio), t.flameEmpty(), t.flameOuter(), t.flameInner());

        // Optional temperature gauge (Brick, Obsidian, Basalt, Coke Oven, Blast Furnace)
        if (t.showTemperatureBar()) {
            drawTemperatureBar(g, x + TEMP_BAR_X, y + TEMP_BAR_Y, TEMP_BAR_W, TEMP_BAR_H, clamp01(tempRatio), t);
        }

        // Progress arrow
        drawProgressArrow(g, x + ARROW_X, y + ARROW_Y, clamp01(smeltRatio),
                t.arrowEmpty(), t.arrowBorder(), t.arrowFill());

        // Output slot (accent double frame)
        g.fill(x + OUTPUT_X - 3, y + OUTPUT_Y - 3, x + OUTPUT_X + 19, y + OUTPUT_Y + 19, t.panelOutline());
        drawRecessedSlot(g, x + OUTPUT_X - 2, y + OUTPUT_Y - 2, 20, 20, t.slotBg(), t.slotDark(), t.slotLight());

        // Optional byproduct slot (Coke Oven / Blast Furnace)
        if (t.showByproductSlot()) {
            drawRecessedSlot(g, x + BYPRODUCT_X - 1, y + BYPRODUCT_Y - 1, 18, 18, t.slotBg(), t.slotDark(), t.slotLight());
            g.fill(x + BYPRODUCT_X + 12, y + BYPRODUCT_Y + 1, x + BYPRODUCT_X + 15, y + BYPRODUCT_Y + 2, t.accentColor());
            g.fill(x + BYPRODUCT_X + 14, y + BYPRODUCT_Y + 1, x + BYPRODUCT_X + 15, y + BYPRODUCT_Y + 4, t.accentColor());
        }

        // Player inventory & hotbar slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawRecessedSlot(g, x + INV_X + col * 18 - 1, y + INV_Y + row * 18 - 1,
                        18, 18, t.slotBg(), t.slotDark(), t.slotLight());
            }
        }
        for (int col = 0; col < 9; col++) {
            drawRecessedSlot(g, x + INV_X + col * 18 - 1, y + HOTBAR_Y - 1,
                    18, 18, t.slotBg(), t.slotDark(), t.slotLight());
        }
    }

    public static void renderLabels(GuiGraphics g, Font font, int x, int y,
                                    Component title, Component invTitle, FurnaceTheme t) {
        boolean darkTheme = t.style() == FurnaceTheme.Style.MUD_BRICK
                || t.style() == FurnaceTheme.Style.BRICK
                || t.style() == FurnaceTheme.Style.OBSIDIAN
                || t.style() == FurnaceTheme.Style.BASALT
                || t.style() == FurnaceTheme.Style.COKE_OVEN
                || t.style() == FurnaceTheme.Style.BLAST_FURNACE;
        g.drawString(font, title, x + 8, y + 3, t.titleColor(), darkTheme);
        g.drawString(font, invTitle, x + 8, y + 73, t.titleColor(), false);
    }

    private static void drawStyledPanel(GuiGraphics g, int x, int y, int w, int h, FurnaceTheme t) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, t.panelOutline());
        g.fill(x, y, x + w, y + h, t.panelBg());

        // Subtle masonry / material surface grain
        switch (t.style()) {
            case MUD_BRICK, BRICK, COKE_OVEN -> {
                for (int py = HEADER_H + 6; py < h - 4; py += 12) {
                    g.fill(x + 2, y + py, x + w - 2, y + py + 1, t.grainDark());
                    int offset = ((py / 12) % 2) * 8;
                    for (int px = 10 + offset; px < w - 6; px += 16) {
                        g.fill(x + px, y + py - 11, x + px + 1, y + py, t.grainDark());
                    }
                }
            }
            case STONE_BRICK, SANDSTONE_BRICK -> {
                for (int py = HEADER_H + 8; py < h - 6; py += 14) {
                    g.fill(x + 2, y + py, x + 7, y + py + 1, t.grainDark());
                    g.fill(x + w - 7, y + py + 7, x + w - 2, y + py + 8, t.grainDark());
                }
            }
            case OBSIDIAN -> {
                for (int py = HEADER_H + 4; py < h - 4; py += 10) {
                    for (int px = 6; px < w - 6; px += 14) {
                        if (((px * 19 + py * 7) & 3) == 0) {
                            g.fill(x + px, y + py, x + px + 3, y + py + 1, t.grainLight());
                        }
                    }
                }
            }
            case BASALT, BLAST_FURNACE -> {
                for (int px = 6; px < w - 6; px += 12) {
                    g.fill(x + px, y + HEADER_H + 2, x + px + 1, y + h - 3, t.grainDark());
                }
            }
        }

        // Top header bar
        g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H, t.headerBg());
        g.fill(x + 1, y + HEADER_H, x + w - 1, y + HEADER_H + 1, t.panelShadow());
        g.fill(x + 1, y + HEADER_H + 1, x + w - 1, y + HEADER_H + 2, t.panelHighlight());

        if (t.style() == FurnaceTheme.Style.COKE_OVEN || t.style() == FurnaceTheme.Style.BLAST_FURNACE) {
            g.fill(x + 2, y + HEADER_H, x + w - 2, y + HEADER_H + 1, t.accentColor());
            drawRivet(g, x + 3, y + h - 5, t.panelShadow(), t.panelHighlight());
            drawRivet(g, x + w - 5, y + h - 5, t.panelShadow(), t.panelHighlight());
            drawRivet(g, x + w - 6, y + 5, t.panelShadow(), t.accentColor());
        }

        // Outer crisp bevel
        g.fill(x, y, x + w - 1, y + 1, t.panelHighlight());
        g.fill(x, y, x + 1, y + h - 1, t.panelHighlight());
        g.fill(x + 1, y + h - 1, x + w, y + h, t.panelShadow());
        g.fill(x + w - 1, y + 1, x + w, y + h, t.panelShadow());
    }

    private static void drawTemperatureBar(GuiGraphics g, int x, int y, int w, int h, float ratio, FurnaceTheme t) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, t.panelOutline());
        g.fill(x, y, x + w, y + h, t.flameEmpty());
        // Graduation ticks
        for (int ty = 8; ty < h; ty += 8) {
            g.fill(x, y + ty, x + 2, y + ty + 1, t.panelShadow());
            g.fill(x + w - 2, y + ty, x + w, y + ty + 1, t.panelShadow());
        }
        int fillH = Math.round((h - 2) * ratio);
        for (int i = 0; i < fillH; i++) {
            int rowY = y + h - 2 - i;
            float frac = i / (float) Math.max(1, h - 2);
            int color = frac < 0.4F ? t.tempLow() : (frac < 0.78F ? t.tempMid() : t.tempHigh());
            g.fill(x + 1, rowY, x + w - 1, rowY + 1, color);
        }
    }

    private static void drawFlame(GuiGraphics g, int x, int y, float ratio, int empty, int outer, int inner) {
        // 12x13 crisp pixel flame silhouette
        int[] widths = {2, 2, 4, 6, 8, 8, 10, 10, 10, 10, 8, 6, 4};
        int filledRows = Math.round(widths.length * ratio);
        for (int r = 0; r < widths.length; r++) {
            int w = widths[r];
            int sx = x + (12 - w) / 2;
            int sy = y + r;
            int rowFromBottom = widths.length - 1 - r;
            if (rowFromBottom < filledRows) {
                g.fill(sx, sy, sx + w, sy + 1, outer);
                if (w >= 6 && rowFromBottom >= 1 && rowFromBottom <= 6) {
                    int iw = Math.max(2, w - 4);
                    int isx = x + (12 - iw) / 2;
                    g.fill(isx, sy, isx + iw, sy + 1, inner);
                }
            } else {
                g.fill(sx, sy, sx + w, sy + 1, empty);
            }
        }
    }

    private static void drawProgressArrow(GuiGraphics g, int x, int y, float ratio,
                                          int empty, int border, int fill) {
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

    private static void drawInsetTray(GuiGraphics g, int x, int y, int w, int h, FurnaceTheme t) {
        g.fill(x, y, x + w, y + h, t.grainDark());
        g.fill(x, y, x + w - 1, y + 1, t.panelShadow());
        g.fill(x, y, x + 1, y + h - 1, t.panelShadow());
        g.fill(x + 1, y + h - 1, x + w, y + h, t.panelHighlight());
        g.fill(x + w - 1, y + 1, x + w, y + h, t.panelHighlight());
    }

    private static void drawRecessedSlot(GuiGraphics g, int x, int y, int w, int h,
                                         int bg, int dark, int light) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w - 1, y + 1, dark);
        g.fill(x, y, x + 1, y + h - 1, dark);
        g.fill(x + 1, y + h - 1, x + w, y + h, light);
        g.fill(x + w - 1, y + 1, x + w, y + h, light);
    }

    private static void drawRivet(GuiGraphics g, int x, int y, int dark, int light) {
        g.fill(x, y, x + 2, y + 2, dark);
        g.fill(x, y, x + 1, y + 1, light);
    }

    private static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }
}
