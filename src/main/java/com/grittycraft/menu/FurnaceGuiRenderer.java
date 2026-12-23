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

        // Low-contrast material-authentic surface so slots & gauges stay crystal clear
        switch (t.style()) {
            case MUD_BRICK, BRICK, COKE_OVEN -> drawSubtleBricks(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.grainLight(), t.grainDark(), t.panelShadow(), 16, 9);
            case STONE_BRICK, SANDSTONE_BRICK -> drawSubtleBricks(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.grainLight(), t.grainDark(), t.panelShadow(), 20, 12);
            case OBSIDIAN -> drawMottledMaterial(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.grainLight(), t.grainDark(), 3);
            case BASALT -> drawMetallicSheen(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.panelHighlight(), t.grainDark());
            case BLAST_FURNACE -> drawMetallicSheen(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.panelHighlight(), t.grainDark());
        }

        // Top header bar
        g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H, t.headerBg());
        if (t.style() == FurnaceTheme.Style.BLAST_FURNACE || t.style() == FurnaceTheme.Style.BASALT) {
            drawMetallicSheen(g, x + 1, y + 1, w - 2, HEADER_H - 1, t.headerBg(), t.panelHighlight(), t.panelShadow());
        }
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

    private static void drawSubtleBricks(GuiGraphics g, int x, int y, int w, int h,
                                         int base, int light, int dark, int shadow,
                                         int brickW, int brickH) {
        int mortar = lerpColor(base, shadow, 0.22F);
        int warmBrick = lerpColor(base, light, 0.26F);
        int coolBrick = lerpColor(base, dark, 0.24F);
        int topEdge = lerpColor(base, light, 0.34F);

        for (int row = 0; row * brickH < h; row++) {
            int by = row * brickH;
            int bh = Math.min(brickH, h - by);
            int offset = (row % 2) * (brickW / 2);
            for (int bx = -offset; bx < w; bx += brickW) {
                int drawX = Math.max(0, bx);
                int drawW = Math.min(w, bx + brickW) - drawX;
                if (drawW <= 0) continue;
                int n = hash2d((bx + 32) / brickW, row) & 3;
                int fill = n == 0 ? warmBrick : (n == 1 ? coolBrick : base);
                g.fill(x + drawX, y + by, x + drawX + drawW, y + by + bh, fill);
                if (bh > 1) {
                    g.fill(x + drawX, y + by, x + drawX + drawW, y + by + 1, topEdge);
                }
                g.fill(x + drawX, y + by + bh - 1, x + drawX + drawW, y + by + bh, mortar);
                if (bx >= 0) {
                    g.fill(x + bx, y + by, x + bx + 1, y + by + bh, mortar);
                }
            }
        }
    }

    private static void drawMottledMaterial(GuiGraphics g, int x, int y, int w, int h,
                                            int base, int light, int dark, int cell) {
        int altLight = lerpColor(base, light, 0.55F);
        int altDark = lerpColor(base, dark, 0.50F);
        for (int py = 0; py < h; py += cell) {
            int rh = Math.min(cell, h - py);
            for (int px = 0; px < w; px += cell) {
                int rw = Math.min(cell, w - px);
                int n = hash2d(px / cell, py / cell) & 7;
                int color = (n == 0 || n == 1) ? altLight : ((n == 2 || n == 3) ? altDark : base);
                if (color != base) {
                    g.fill(x + px, y + py, x + px + rw, y + py + rh, color);
                }
            }
        }
    }

    private static void drawMetallicSheen(GuiGraphics g, int x, int y, int w, int h,
                                          int base, int highlight, int dark) {
        int sheenSoft = lerpColor(base, highlight, 0.24F);
        int sheenPeak = lerpColor(base, highlight, 0.38F);
        int shade = lerpColor(base, dark, 0.18F);
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px += 4) {
                int diag = (px + py * 2) % Math.max(24, w);
                int color = base;
                if (diag >= 14 && diag < 26) color = sheenPeak;
                else if (diag >= 8 && diag < 34) color = sheenSoft;
                else if (diag >= 44 && diag < 56) color = shade;
                if (color != base) {
                    g.fill(x + px, y + py, x + px + Math.min(4, w - px), y + py + 1, color);
                }
            }
        }
    }

    private static int hash2d(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        return n ^ (n >> 16);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = Math.round(ar + (br - ar) * t);
        int gr = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (gr << 8) | bl;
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
