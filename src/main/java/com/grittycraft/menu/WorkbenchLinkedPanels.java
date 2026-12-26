package com.grittycraft.menu;

import com.grittycraft.GrittyCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Renders the interactive, scrollable linked tabletop/drawer storage panel
 * ({@code gui_table_extension.png}) backed by real server-synced {@link WorkbenchMenu} slots.
 *
 * <p>Top station navigation tabs are now owned by {@link StationTabOverlay} so they persist
 * across ALL connected work block UIs (not just {@link WorkbenchScreen}).
 */
public final class WorkbenchLinkedPanels {
    private static final ResourceLocation EXT_TEX =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_table_extension.png");

    private int scrollRow;
    private int scrollCol;
    private int lastTotalRows;
    private int lastVisibleRows;
    private int lastMaxScrollCol;

    private boolean draggingVScroll;
    private boolean draggingHScroll;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int gridX;
    private int gridY;
    private int visibleCols;
    private int visibleRows;
    private int totalCols = 4;
    private int vTrackX;
    private int vTrackH;
    private int hTrackY;
    private int hTrackW;

    public void refreshCluster(WorkbenchMenu menu) {
        if (menu == null) {
            return;
        }
        StationTabOverlay.setCluster(menu.getClusterStations(), menu.getWorkbench().getBlockPos());
    }

    public void render(GuiGraphics g, WorkbenchMenu menu, int leftPos, int topPos,
                       int imageWidth, int imageHeight, int screenHeight, int mouseX, int mouseY) {
        renderLeftExtension(g, menu, leftPos, topPos, imageHeight, screenHeight, mouseX, mouseY);
    }

    public boolean renderTooltips(GuiGraphics g, Font font, WorkbenchMenu menu, int mouseX, int mouseY) {
        Slot hovered = findLinkedSlotAt(menu, mouseX, mouseY);
        if (hovered != null && hovered.hasItem()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                List<Component> lines = hovered.getItem().getTooltipLines(
                        Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL);
                g.renderComponentTooltip(font, lines, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    public Slot findLinkedSlotAt(WorkbenchMenu menu, double mouseX, double mouseY) {
        int count = menu.getLinkedStorageCount();
        if (count <= 0 || this.visibleCols <= 0 || this.visibleRows <= 0) {
            return null;
        }
        int clipX2 = this.gridX + this.visibleCols * 18;
        int clipY2 = this.gridY + this.visibleRows * 18;
        if (mouseX < this.gridX || mouseX >= clipX2 || mouseY < this.gridY || mouseY >= clipY2) {
            return null;
        }
        int col = (int) ((mouseX - this.gridX) / 18.0) + this.scrollCol;
        int row = (int) ((mouseY - this.gridY) / 18.0) + this.scrollRow;
        if (col < 0 || col >= this.totalCols || row < 0) {
            return null;
        }
        int localIdx = row * this.totalCols + col;
        if (localIdx < 0 || localIdx >= count) {
            return null;
        }
        return menu.getSlot(menu.getLinkedStorageStart() + localIdx);
    }

    /** Handles pressing the left panel scrollbars. Returns {@code true} if consumed. */
    public boolean mouseClickedScrollbar(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        if (this.lastTotalRows > this.lastVisibleRows && this.vTrackH > 0
                && mouseX >= this.vTrackX && mouseX < this.vTrackX + 10
                && mouseY >= this.gridY && mouseY < this.gridY + this.vTrackH) {
            this.draggingVScroll = true;
            updateVScrollFromMouse(mouseY);
            return true;
        }
        if (this.lastMaxScrollCol > 0 && this.hTrackW > 0
                && mouseX >= this.gridX && mouseX < this.gridX + this.hTrackW
                && mouseY >= this.hTrackY && mouseY < this.hTrackY + 10) {
            this.draggingHScroll = true;
            updateHScrollFromMouse(mouseX);
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        if (this.draggingVScroll) {
            updateVScrollFromMouse(mouseY);
            return true;
        }
        if (this.draggingHScroll) {
            updateHScrollFromMouse(mouseX);
            return true;
        }
        return false;
    }

    public void mouseReleased(int button) {
        if (button == 0) {
            this.draggingVScroll = false;
            this.draggingHScroll = false;
        }
    }

    private void updateVScrollFromMouse(double mouseY) {
        int maxRow = Math.max(0, this.lastTotalRows - this.lastVisibleRows);
        if (maxRow <= 0 || this.vTrackH <= 18) {
            return;
        }
        double ratio = (mouseY - this.gridY - 9.0) / (this.vTrackH - 18.0);
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        this.scrollRow = (int) Math.round(ratio * maxRow);
    }

    private void updateHScrollFromMouse(double mouseX) {
        if (this.lastMaxScrollCol <= 0 || this.hTrackW <= 18) {
            return;
        }
        double ratio = (mouseX - this.gridX - 9.0) / (this.hTrackW - 18.0);
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        this.scrollCol = (int) Math.round(ratio * this.lastMaxScrollCol);
    }

    public boolean isInsideLeftPanel(double mouseX, double mouseY) {
        return this.visibleCols > 0 && this.visibleRows > 0
                && mouseX >= this.panelX && mouseX < this.panelX + this.panelW
                && mouseY >= this.panelY && mouseY < this.panelY + this.panelH;
    }

    private void renderLeftExtension(GuiGraphics g, WorkbenchMenu menu, int leftPos, int topPos,
                                     int imageHeight, int screenHeight, int mouseX, int mouseY) {
        int slotCount = menu.getLinkedStorageCount();
        if (slotCount <= 0) {
            this.visibleCols = 0;
            this.visibleRows = 0;
            return;
        }
        int availLeftW = leftPos - 6;
        if (availLeftW < 54) {
            this.visibleCols = 0;
            this.visibleRows = 0;
            return;
        }
        this.totalCols = 4;
        int totalRows = Math.max(1, (slotCount + this.totalCols - 1) / this.totalCols);
        this.visibleCols = Math.max(2, Math.min(4, (availLeftW - 18) / 18));
        int availH = Math.min(imageHeight, screenHeight - 24);
        this.visibleRows = Math.min(totalRows, Math.max(3, (availH - 28) / 18));
        this.lastTotalRows = totalRows;
        this.lastVisibleRows = this.visibleRows;

        int maxScrollRow = Math.max(0, totalRows - this.visibleRows);
        this.scrollRow = Math.max(0, Math.min(this.scrollRow, maxScrollRow));
        int maxScrollCol = Math.max(0, this.totalCols - this.visibleCols);
        this.lastMaxScrollCol = maxScrollCol;
        this.scrollCol = Math.max(0, Math.min(this.scrollCol, maxScrollCol));

        this.panelW = this.visibleCols * 18 + (maxScrollRow > 0 ? 22 : 12);
        this.panelH = this.visibleRows * 18 + (maxScrollCol > 0 ? 30 : 20);
        this.panelX = leftPos - this.panelW - 2;
        this.panelY = topPos + 10;

        g.fill(this.panelX, this.panelY, this.panelX + this.panelW, this.panelY + this.panelH, 0xFFC6C6C6);
        g.fill(this.panelX, this.panelY, this.panelX + this.panelW - 1, this.panelY + 1, 0xFFFFFFFF);
        g.fill(this.panelX, this.panelY, this.panelX + 1, this.panelY + this.panelH - 1, 0xFFFFFFFF);
        g.fill(this.panelX, this.panelY + this.panelH - 1, this.panelX + this.panelW, this.panelY + this.panelH, 0xFF555555);
        g.fill(this.panelX + this.panelW - 1, this.panelY, this.panelX + this.panelW, this.panelY + this.panelH, 0xFF555555);

        this.gridX = this.panelX + 6;
        this.gridY = this.panelY + 12;
        int clipX2 = this.gridX + this.visibleCols * 18;
        int clipY2 = this.gridY + this.visibleRows * 18;
        Font font = Minecraft.getInstance().font;
        int startIdx = menu.getLinkedStorageStart();

        g.pose().pushPose();
        g.enableScissor(this.gridX, this.gridY, clipX2, clipY2);
        // Pass 1: slot backgrounds
        for (int r = this.scrollRow; r < Math.min(totalRows, this.scrollRow + this.visibleRows + 1); r++) {
            for (int c = this.scrollCol; c < Math.min(this.totalCols, this.scrollCol + this.visibleCols + 1); c++) {
                int localIdx = r * this.totalCols + c;
                if (localIdx >= slotCount) {
                    continue;
                }
                int sx = this.gridX + (c - this.scrollCol) * 18;
                int sy = this.gridY + (r - this.scrollRow) * 18;
                g.blit(EXT_TEX, sx, sy, 0, 60, 18, 18, 256, 256);
            }
        }
        // Pass 2: items & hover highlights
        for (int r = this.scrollRow; r < Math.min(totalRows, this.scrollRow + this.visibleRows + 1); r++) {
            for (int c = this.scrollCol; c < Math.min(this.totalCols, this.scrollCol + this.visibleCols + 1); c++) {
                int localIdx = r * this.totalCols + c;
                if (localIdx >= slotCount) {
                    continue;
                }
                int sx = this.gridX + (c - this.scrollCol) * 18;
                int sy = this.gridY + (r - this.scrollRow) * 18;
                ItemStack st = menu.getSlot(startIdx + localIdx).getItem();
                if (!st.isEmpty()) {
                    g.renderItem(st, sx + 1, sy + 1);
                    g.renderItemDecorations(font, st, sx + 1, sy + 1);
                }
                if (mouseX >= sx + 1 && mouseX < sx + 17 && mouseY >= sy + 1 && mouseY < sy + 17
                        && mouseX < clipX2 && mouseY < clipY2) {
                    g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x80FFFFFF);
                }
            }
        }
        g.flush();
        g.disableScissor();
        g.pose().popPose();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (maxScrollRow > 0) {
            this.vTrackX = clipX2 + 2;
            this.vTrackH = this.visibleRows * 18;
            g.fill(this.vTrackX, this.gridY, this.vTrackX + 10, this.gridY + this.vTrackH, 0xFF3A3A3A);
            int thumbH = 18;
            int thumbY = this.gridY + 1 + (int) Math.round(
                    (this.vTrackH - thumbH - 2) * ((double) this.scrollRow / maxScrollRow));
            boolean hovered = this.draggingVScroll || (mouseX >= this.vTrackX && mouseX < this.vTrackX + 10
                    && mouseY >= thumbY && mouseY < thumbY + thumbH);
            g.blit(EXT_TEX, this.vTrackX + 1, thumbY, hovered ? 122 : 110, 0, 8, thumbH, 256, 256);
        } else {
            this.vTrackH = 0;
        }

        if (maxScrollCol > 0) {
            this.hTrackY = clipY2 + 2;
            this.hTrackW = this.visibleCols * 18;
            g.fill(this.gridX, this.hTrackY, this.gridX + this.hTrackW, this.hTrackY + 10, 0xFF3A3A3A);
            int thumbW = 18;
            int thumbX = this.gridX + 1 + (int) Math.round(
                    (this.hTrackW - thumbW - 2) * ((double) this.scrollCol / maxScrollCol));
            boolean hovered = this.draggingHScroll || (mouseX >= thumbX && mouseX < thumbX + thumbW
                    && mouseY >= this.hTrackY && mouseY < this.hTrackY + 10);
            g.blit(EXT_TEX, thumbX, this.hTrackY + 1, hovered ? 118 : 96, 50, thumbW, 8, 256, 256);
        } else {
            this.hTrackW = 0;
        }
    }

    /** Context-aware mouse wheel scrolling for the left linked storage panel. */
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (isInsideLeftPanel(mouseX, mouseY) && this.lastTotalRows > this.lastVisibleRows) {
            int max = this.lastTotalRows - this.lastVisibleRows;
            this.scrollRow = Math.max(0, Math.min(max, this.scrollRow + (delta < 0 ? 1 : -1)));
            return true;
        }
        return false;
    }
}
