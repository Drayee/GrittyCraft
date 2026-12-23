package com.grittycraft.menu;

import com.grittycraft.workbench.WorkbenchConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private static final int ARROW_Y = 37;
    private static final int HEADER_H = 12;

    private final WorkbenchTheme theme;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        this(menu, inventory, title, WorkbenchTheme.DIRT);
    }

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title, WorkbenchTheme theme) {
        super(menu, inventory, title);
        this.theme = menu.getWorkbench().getBlockState() != null
                ? WorkbenchTheme.forBlock(menu.getWorkbench().getBlockState().getBlock())
                : theme;
        this.imageWidth = WorkbenchMenu.GUI_WIDTH;
        this.imageHeight = WorkbenchMenu.GUI_HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 3;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 73;
    }

    public WorkbenchTheme theme() {
        return this.theme;
    }

    public static MenuScreens.ScreenConstructor<WorkbenchMenu, WorkbenchScreen> constructor(WorkbenchTheme theme) {
        return (menu, inventory, title) -> new WorkbenchScreen(menu, inventory, title, theme);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;
        WorkbenchConfig config = this.menu.getConfig();
        int toolStart = WorkbenchMenu.GRID_SIZE;
        int toolEnd = toolStart + config.toolSlots();
        int outIndex = this.menu.getOutputMenuSlotIndex();

        // Main panel base + subtle material-specific Vanilla+ texture detail
        if (this.theme.optionalBackgroundTexture() != null) {
            g.blit(this.theme.optionalBackgroundTexture(), x, y, 0, 0, w, h);
        } else {
            drawStyledPanel(g, x, y, w, h, this.theme);
        }

        // Subtle recessed frame around the 3x3 material grid
        drawInsetTray(g, x + WorkbenchMenu.GRID_X - 3, y + WorkbenchMenu.GRID_Y - 3, 60, 60, this.theme);

        // Subtle inset tray around the tool column(s)
        if (config.toolSlots() > 0) {
            int toolCols = config.toolSlots() <= 3 ? 1 : 2;
            int toolTrayW = toolCols * 18 + 4;
            int toolTrayH = Math.min(3, config.toolSlots()) * 18 + 4;
            drawInsetTray(g, x + this.menu.getToolX() - 3, y + WorkbenchMenu.GRID_Y - 3, toolTrayW, toolTrayH, this.theme);
        }

        // Render all slots
        for (int i = 0; i < this.menu.slots.size(); i++) {
            if (i == outIndex) {
                continue;
            }
            Slot slot = this.menu.slots.get(i);
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;

            if (i < WorkbenchMenu.GRID_SIZE && !config.isMaterialSlotEnabled(i)) {
                drawLockedSlot(g, sx, sy, this.theme.panelBg(), this.theme.panelShadow(), this.theme.panelHighlight());
            } else if (i >= toolStart && i < toolEnd) {
                drawRecessedSlot(g, sx, sy, 18, 18, this.theme.slotExtraBg(), this.theme.slotDark(), this.theme.slotLight());
                // Tiny top-right accent bracket marking tool slot
                g.fill(sx + 13, sy + 2, sx + 16, sy + 3, this.theme.accentColor());
                g.fill(sx + 15, sy + 2, sx + 16, sy + 5, this.theme.accentColor());
            } else {
                drawRecessedSlot(g, sx, sy, 18, 18, this.theme.slotBg(), this.theme.slotDark(), this.theme.slotLight());
            }
        }

        // Output slot with crisp accented double border
        Slot outSlot = this.menu.getSlot(outIndex);
        g.fill(x + outSlot.x - 3, y + outSlot.y - 3, x + outSlot.x + 19, y + outSlot.y + 19, this.theme.panelOutline());
        drawRecessedSlot(g, x + outSlot.x - 2, y + outSlot.y - 2, 20, 20,
                this.theme.slotBg(), this.theme.slotDark(), this.theme.slotLight());

        // Progress arrow
        float ratio = 0.0F;
        if (this.menu.isActive()) {
            int total = Math.max(1, this.menu.getTotalTime());
            ratio = Math.min(1.0F, Math.max(0.0F, this.menu.getProgress() / (float) total));
        }
        drawProgressArrow(g, x + this.menu.getArrowX(), y + ARROW_Y, ratio,
                this.theme.arrowEmpty(), this.theme.arrowBorder(), this.theme.arrowFill());
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        boolean darkHeader = this.theme.style() == WorkbenchTheme.Style.EARTH
                || this.theme.style() == WorkbenchTheme.Style.ALLOY;
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, this.theme.titleColor(), darkHeader);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, this.theme.titleColor(), false);
    }

    private static void drawStyledPanel(GuiGraphics g, int x, int y, int w, int h, WorkbenchTheme t) {
        // Outer crisp outline + main fill
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, t.panelOutline());
        g.fill(x, y, x + w, y + h, t.panelBg());

        // Subtle deterministic material grain / pattern (low-contrast so slots stay clean)
        switch (t.style()) {
            case EARTH -> {
                for (int py = HEADER_H + 2; py < h - 3; py += 6) {
                    for (int px = 4; px < w - 4; px += 8) {
                        int hash = (px * 31 + py * 17) & 7;
                        if (hash == 0) {
                            g.fill(x + px, y + py, x + px + 2, y + py + 1, t.grainDark());
                        } else if (hash == 3) {
                            g.fill(x + px + 1, y + py + 2, x + px + 2, y + py + 3, t.grainLight());
                        }
                    }
                }
            }
            case SAND -> {
                // Soft horizontal sedimentary sandstone bands
                for (int py = HEADER_H + 4; py < h - 4; py += 9) {
                    g.fill(x + 2, y + py, x + w - 2, y + py + 1, t.grainLight());
                    g.fill(x + 2, y + py + 4, x + w - 2, y + py + 5, t.grainDark());
                }
            }
            case WOOD -> {
                // Clean horizontal oak plank seams
                for (int py = HEADER_H + 6; py < h - 4; py += 16) {
                    g.fill(x + 2, y + py, x + w - 2, y + py + 1, t.grainDark());
                    g.fill(x + 2, y + py + 1, x + w - 2, y + py + 2, t.grainLight());
                }
            }
            case STONE, BRICK -> {
                // Subtle masonry border blocks along left/right edges
                for (int py = HEADER_H + 8; py < h - 6; py += 12) {
                    g.fill(x + 2, y + py, x + 6, y + py + 1, t.grainDark());
                    g.fill(x + w - 6, y + py + 6, x + w - 2, y + py + 7, t.grainDark());
                }
            }
            case CLAY -> {
                // Smooth pottery sheen band near bottom
                g.fill(x + 2, y + 71, x + w - 2, y + 72, t.grainDark());
                g.fill(x + 2, y + 72, x + w - 2, y + 73, t.grainLight());
            }
            case METAL, ALLOY -> {
                // Brushed horizontal micro-sheen
                for (int py = HEADER_H + 2; py < h - 3; py += 8) {
                    g.fill(x + 2, y + py, x + w - 2, y + py + 1, t.grainLight());
                }
            }
        }

        // Top header bar (distinct material cap: mossy grass on dirt, riveted strip on metal/alloy)
        g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H, t.headerBg());
        g.fill(x + 1, y + HEADER_H, x + w - 1, y + HEADER_H + 1, t.panelShadow());
        g.fill(x + 1, y + HEADER_H + 1, x + w - 1, y + HEADER_H + 2, t.panelHighlight());

        if (t.style() == WorkbenchTheme.Style.EARTH) {
            // Subtle grassy overhang tufts along the bottom of the header bar
            for (int tx = 3; tx < w - 5; tx += 7) {
                int len = ((tx * 13) & 3) == 0 ? 3 : 2;
                g.fill(x + tx, y + HEADER_H - 1, x + tx + 3, y + HEADER_H + len - 1, t.accentColor());
            }
        }

        if (t.style() == WorkbenchTheme.Style.METAL
                || t.style() == WorkbenchTheme.Style.ALLOY
                || t.style() == WorkbenchTheme.Style.WOOD) {
            // 4 crisp corner rivets / pins
            drawRivet(g, x + 3, y + h - 5, t.panelShadow(), t.panelHighlight());
            drawRivet(g, x + w - 5, y + h - 5, t.panelShadow(), t.panelHighlight());
            drawRivet(g, x + w - 6, y + 5, t.panelShadow(), t.accentColor());
        }

        // Subtle cyan/brass accent line for alloy & brass/copper tiers
        if (t.style() == WorkbenchTheme.Style.ALLOY) {
            g.fill(x + 2, y + HEADER_H, x + w - 2, y + HEADER_H + 1, t.accentColor());
        }

        // Classic crisp bevel edges
        g.fill(x, y, x + w - 1, y + 1, t.panelHighlight());
        g.fill(x, y, x + 1, y + h - 1, t.panelHighlight());
        g.fill(x + 1, y + h - 1, x + w, y + h, t.panelShadow());
        g.fill(x + w - 1, y + 1, x + w, y + h, t.panelShadow());
    }

    private static void drawRivet(GuiGraphics g, int x, int y, int dark, int light) {
        g.fill(x, y, x + 2, y + 2, dark);
        g.fill(x, y, x + 1, y + 1, light);
    }

    private static void drawInsetTray(GuiGraphics g, int x, int y, int w, int h, WorkbenchTheme t) {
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

    private static void drawLockedSlot(GuiGraphics g, int x, int y, int panelBg, int dark, int light) {
        int dimBg = (panelBg & 0x00FFFFFF) | 0xFF000000;
        int r = Math.max(0, ((dimBg >> 16) & 0xFF) - 24);
        int gr = Math.max(0, ((dimBg >> 8) & 0xFF) - 24);
        int b = Math.max(0, (dimBg & 0xFF) - 24);
        int lockedBg = 0xFF000000 | (r << 16) | (gr << 8) | b;

        g.fill(x, y, x + 18, y + 18, lockedBg);
        g.fill(x, y, x + 17, y + 1, dark);
        g.fill(x, y, x + 1, y + 17, dark);
        g.fill(x + 1, y + 17, x + 18, y + 18, light);
        g.fill(x + 17, y + 1, x + 18, y + 18, light);
        for (int i = 5; i <= 12; i++) {
            g.fill(x + i, y + i, x + i + 1, y + i + 1, dark);
            g.fill(x + 17 - i, y + i, x + 18 - i, y + i + 1, dark);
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
}
