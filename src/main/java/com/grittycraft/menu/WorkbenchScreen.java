package com.grittycraft.menu;

import com.grittycraft.workbench.WorkbenchConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private static final int HEADER_H = 12;

    private final WorkbenchTheme theme;
    private final WorkbenchLinkedPanels linkedPanels = new WorkbenchLinkedPanels();
    private boolean consumedLinkedClick;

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
        this.inventoryLabelY = 103;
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
        this.linkedPanels.refreshCluster(this.menu);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;
        WorkbenchConfig config = this.menu.getConfig();
        int auxStart = this.menu.getAuxMenuStart();
        int auxEnd = auxStart + config.materialSlots();
        int toolStart = this.menu.getToolMenuStart();
        int toolEnd = toolStart + config.toolSlots();
        int outIndex = this.menu.getOutputMenuSlotIndex();

        // Main panel base + subtle material-specific Vanilla+ texture detail
        if (this.theme.optionalBackgroundTexture() != null) {
            g.blit(this.theme.optionalBackgroundTexture(), x, y, 0, 0, w, h);
        } else {
            drawStyledPanel(g, x, y, w, h, this.theme);
        }

        // Top row inset trays: aux materials (top-left) and tools (top-right)
        if (config.materialSlots() > 0) {
            drawInsetTray(g, x + WorkbenchMenu.AUX_START_X - 3, y + WorkbenchMenu.TOP_ROW_Y - 3,
                    config.materialSlots() * 18 + 4, 22, this.theme);
        }
        if (config.toolSlots() > 0) {
            drawInsetTray(g, x + this.menu.getToolStartX() - 3, y + WorkbenchMenu.TOP_ROW_Y - 3,
                    config.toolSlots() * 18 + 4, 22, this.theme);
        }

        // Subtle horizontal divider between top prep row and main 3x3 crafting area
        g.fill(x + 6, y + 40, x + w - 6, y + 41, this.theme.panelShadow());
        g.fill(x + 6, y + 41, x + w - 6, y + 42, this.theme.panelHighlight());

        // Crafting grid recessed tray sized by workbench tier (2x2 or 3x3)
        int traySize = this.menu.getGridSize() * 18 + 6;
        drawInsetTray(g, x + WorkbenchMenu.GRID_X - 3, y + WorkbenchMenu.GRID_Y - 3, traySize, traySize, this.theme);

        // Render only native workbench & player inventory slots (skip off-screen linked slots)
        int linkedStart = this.menu.getLinkedStorageStart();
        for (int i = 0; i < this.menu.slots.size() && i < linkedStart; i++) {
            if (i == outIndex) {
                continue;
            }
            Slot slot = this.menu.slots.get(i);
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;

            if (i >= auxStart && i < auxEnd) {
                // Aux material slot (rope/glue) with subtle soft bottom-left dot
                drawRecessedSlot(g, sx, sy, 18, 18, this.theme.slotExtraBg(), this.theme.slotDark(), this.theme.slotLight());
                g.fill(sx + 2, sy + 14, sx + 4, sy + 16, this.theme.slotLight());
            } else if (i >= toolStart && i < toolEnd) {
                // Tool slot with tiny top-right accent bracket
                drawRecessedSlot(g, sx, sy, 18, 18, this.theme.slotExtraBg(), this.theme.slotDark(), this.theme.slotLight());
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
        drawProgressArrow(g, x + WorkbenchMenu.ARROW_X, y + WorkbenchMenu.ARROW_Y, ratio,
                this.theme.arrowEmpty(), this.theme.arrowBorder(), this.theme.arrowFill());

        // Side-docked industrial FE power port gauge for T4 metal & T5 alloy workbenches
        if (this.menu.isPoweredMachine()) {
            this.drawPowerPortTab(g, x + w + 2, y + 12, this.theme);
        }

        // Render linked tabletop storage panel & top station tabs beneath carried cursor stack
        this.linkedPanels.render(g, this.menu, x, y, w, h, this.height, mouseX, mouseY);
    }

    private void drawPowerPortTab(GuiGraphics g, int px, int py, WorkbenchTheme t) {
        int tw = 22;
        int th = 66;
        g.fill(px - 1, py - 1, px + tw + 1, py + th + 1, t.panelOutline());
        g.fill(px, py, px + tw, py + th, t.panelBg());
        g.fill(px, py, px + tw - 1, py + 1, t.panelHighlight());
        g.fill(px, py, px + 1, py + th - 1, t.panelHighlight());
        g.fill(px + 1, py + th - 1, px + tw, py + th, t.panelShadow());
        g.fill(px + tw - 1, py + 1, px + tw, py + th, t.panelShadow());

        // Recessed vertical FE gauge well
        int bx = px + 6;
        int by = py + 13;
        int bw = 10;
        int bh = 46;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, t.slotDark());
        g.fill(bx, by, bx + bw, by + bh, 0xFF14171A);
        g.fill(bx, by + bh, bx + bw + 1, by + bh + 1, t.slotLight());
        g.fill(bx + bw, by, bx + bw + 1, by + bh + 1, t.slotLight());

        int max = Math.max(1, this.menu.getMaxEnergyStored());
        int stored = Math.max(0, Math.min(max, this.menu.getEnergyStored()));
        int fillH = Math.round((bh - 2) * (stored / (float) max));
        int fillColor = t.style() == WorkbenchTheme.Style.ALLOY ? 0xFF38E0B0 : 0xFFE89C4F;
        if (fillH > 0) {
            g.fill(bx + 1, by + bh - 1 - fillH, bx + bw - 1, by + bh - 1, fillColor);
        }
        // Subtle segment ticks
        for (int ty = by + 11; ty < by + bh - 4; ty += 11) {
            g.fill(bx + 1, ty, bx + bw - 1, ty + 1, 0x55000000);
        }
    }

    private ItemStack currentPreview() {
        int outIndex = this.menu.getOutputMenuSlotIndex();
        if (!this.menu.getSlot(outIndex).getItem().isEmpty() || this.menu.isActive()) {
            return ItemStack.EMPTY;
        }
        if (this.minecraft == null || this.minecraft.level == null) {
            return ItemStack.EMPTY;
        }
        return this.menu.getWorkbench().getPreviewResult(this.minecraft.level);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        ItemStack preview = this.currentPreview();
        if (!preview.isEmpty()) {
            Slot outSlot = this.menu.getSlot(this.menu.getOutputMenuSlotIndex());
            int ox = this.leftPos + outSlot.x;
            int oy = this.topPos + outSlot.y;
            // Draw subtle highlight behind the preview item, then render item without count overlay
            g.fill(ox, oy, ox + 16, oy + 16, 0x3338E0B0);
            g.renderFakeItem(preview, ox, oy);
            g.flush();
        }

        if (this.menu.isPoweredMachine()) {
            int px = this.leftPos + this.imageWidth + 2;
            int py = this.topPos + 12;
            if (mouseX >= px && mouseX < px + 22 && mouseY >= py && mouseY < py + 66) {
                g.renderTooltip(
                        this.font,
                        Component.translatable(
                                "tooltip.grittycraft.energy",
                                this.menu.getEnergyStored(),
                                Math.max(this.menu.getMaxEnergyStored(), com.grittycraft.workbench.AlloyWorkbenchBlockEntity.DEFAULT_CAPACITY)
                        ),
                        mouseX,
                        mouseY
                );
                return;
            }
        }

        if (!preview.isEmpty()) {
            Slot outSlot = this.menu.getSlot(this.menu.getOutputMenuSlotIndex());
            int ox = this.leftPos + outSlot.x;
            int oy = this.topPos + outSlot.y;
            if (mouseX >= ox && mouseX < ox + 16 && mouseY >= oy && mouseY < oy + 16) {
                List<Component> lines = new ArrayList<>(preview.getTooltipLines(
                        Item.TooltipContext.of(this.minecraft.level),
                        this.minecraft.player,
                        TooltipFlag.NORMAL
                ));
                g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
                return;
            }
        }

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (!this.linkedPanels.renderTooltips(g, this.font, this.menu, mouseX, mouseY)) {
            this.renderTooltip(g, mouseX, mouseY);
        }
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.linkedPanels.mouseClickedScrollbar(mouseX, mouseY, button)) {
            return true;
        }
        Slot linkedSlot = this.linkedPanels.findLinkedSlotAt(this.menu, mouseX, mouseY);
        if (linkedSlot != null) {
            net.minecraft.world.inventory.ClickType clickType = hasShiftDown()
                    ? net.minecraft.world.inventory.ClickType.QUICK_MOVE
                    : net.minecraft.world.inventory.ClickType.PICKUP;
            this.slotClicked(linkedSlot, linkedSlot.index, button, clickType);
            this.consumedLinkedClick = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        if (this.linkedPanels.isInsideLeftPanel(mouseX, mouseY)) {
            return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.linkedPanels.mouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.linkedPanels.mouseReleased(button);
        if (this.consumedLinkedClick) {
            this.consumedLinkedClick = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.linkedPanels.mouseScrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !this.menu.isActive();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.menu.isActive()
                && this.minecraft != null
                && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (this.menu.isActive()) {
            return;
        }
        super.onClose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        boolean darkHeader = this.theme.style() == WorkbenchTheme.Style.EARTH
                || this.theme.style() == WorkbenchTheme.Style.ALLOY;
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, this.theme.titleColor(), darkHeader);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, this.theme.titleColor(), false);
        if (this.menu.isPoweredMachine()) {
            g.drawString(this.font, "FE", this.imageWidth + 7, 15, this.theme.titleColor(), darkHeader);
        }
    }

    private static void drawStyledPanel(GuiGraphics g, int x, int y, int w, int h, WorkbenchTheme t) {
        // Outer crisp outline + main fill
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, t.panelOutline());
        g.fill(x, y, x + w, y + h, t.panelBg());

        // Material-authentic procedural background (kept calm under slots via inset trays)
        switch (t.style()) {
            case EARTH, SAND, CLAY -> drawMottledMaterial(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.grainLight(), t.grainDark(), t.style() == WorkbenchTheme.Style.SAND ? 2 : 3);
            case WOOD -> {
                for (int py = HEADER_H + 1; py < h - 1; py++) {
                    int plank = (py - HEADER_H) / 14;
                    int shade = (plank % 2 == 0) ? t.grainLight() : t.grainDark();
                    if ((py - HEADER_H) % 14 == 0) {
                        g.fill(x + 1, y + py, x + w - 1, y + py + 1, lerpColor(t.panelBg(), t.panelShadow(), 0.28F));
                    } else if ((py - HEADER_H) % 7 == 3) {
                        g.fill(x + 1, y + py, x + w - 1, y + py + 1, lerpColor(t.panelBg(), shade, 0.25F));
                    }
                }
            }
            case STONE, BRICK -> drawSubtleBricks(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.grainLight(), t.grainDark(), t.panelShadow(),
                    t.style() == WorkbenchTheme.Style.STONE ? 20 : 16,
                    t.style() == WorkbenchTheme.Style.STONE ? 12 : 9);
            case METAL, ALLOY -> drawMetallicSheen(g, x + 1, y + HEADER_H + 1, w - 2, h - HEADER_H - 2,
                    t.panelBg(), t.panelHighlight(), t.grainDark(), t.style() == WorkbenchTheme.Style.ALLOY);
        }

        // Top header bar (matches material style)
        g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H, t.headerBg());
        if (t.style() == WorkbenchTheme.Style.METAL || t.style() == WorkbenchTheme.Style.ALLOY) {
            drawMetallicSheen(g, x + 1, y + 1, w - 2, HEADER_H - 1,
                    t.headerBg(), t.panelHighlight(), t.panelShadow(), t.style() == WorkbenchTheme.Style.ALLOY);
        } else if (t.style() == WorkbenchTheme.Style.EARTH) {
            drawMottledMaterial(g, x + 1, y + 1, w - 2, HEADER_H - 1,
                    t.headerBg(), t.accentColor(), lerpColor(t.headerBg(), t.panelOutline(), 0.25F), 2);
            for (int tx = 3; tx < w - 5; tx += 7) {
                int len = ((tx * 13) & 3) == 0 ? 3 : 2;
                g.fill(x + tx, y + HEADER_H - 1, x + tx + 3, y + HEADER_H + len - 1, t.accentColor());
            }
        }
        g.fill(x + 1, y + HEADER_H, x + w - 1, y + HEADER_H + 1, t.panelShadow());
        g.fill(x + 1, y + HEADER_H + 1, x + w - 1, y + HEADER_H + 2, t.panelHighlight());

        if (t.style() == WorkbenchTheme.Style.METAL
                || t.style() == WorkbenchTheme.Style.ALLOY
                || t.style() == WorkbenchTheme.Style.WOOD) {
            drawRivet(g, x + 3, y + h - 5, t.panelShadow(), t.panelHighlight());
            drawRivet(g, x + w - 5, y + h - 5, t.panelShadow(), t.panelHighlight());
            drawRivet(g, x + w - 6, y + 5, t.panelShadow(), t.accentColor());
        }

        if (t.style() == WorkbenchTheme.Style.ALLOY) {
            g.fill(x + 2, y + HEADER_H, x + w - 2, y + HEADER_H + 1, t.accentColor());
        }

        // Crisp bevel border
        g.fill(x, y, x + w - 1, y + 1, t.panelHighlight());
        g.fill(x, y, x + 1, y + h - 1, t.panelHighlight());
        g.fill(x + 1, y + h - 1, x + w, y + h, t.panelShadow());
        g.fill(x + w - 1, y + 1, x + w, y + h, t.panelShadow());
    }

    /** Organic mottled raw-material noise (dirt/sand/red_sand/clay) using 2x2 pixel clusters. */
    private static void drawMottledMaterial(GuiGraphics g, int x, int y, int w, int h,
                                            int base, int light, int dark, int cell) {
        int altLight = lerpColor(base, light, 0.55F);
        int altDark = lerpColor(base, dark, 0.50F);
        int speckleDark = lerpColor(base, dark, 0.78F);
        for (int py = 0; py < h; py += cell) {
            int rh = Math.min(cell, h - py);
            for (int px = 0; px < w; px += cell) {
                int rw = Math.min(cell, w - px);
                int n = hash2d(px / cell, py / cell);
                int color = switch (n & 7) {
                    case 0, 1 -> altLight;
                    case 2, 3 -> altDark;
                    case 4 -> speckleDark;
                    default -> base;
                };
                if (color != base) {
                    g.fill(x + px, y + py, x + px + rw, y + py + rh, color);
                }
            }
        }
    }

    /** Low-contrast running-bond brick wall so slots and 3x3 grid stay effortless to read. */
    private static void drawSubtleBricks(GuiGraphics g, int x, int y, int w, int h,
                                         int base, int light, int dark, int shadow,
                                         int brickW, int brickH) {
        int mortar = lerpColor(base, shadow, 0.22F);
        int warmBrick = lerpColor(base, light, 0.26F);
        int coolBrick = lerpColor(base, dark, 0.24F);
        int topEdge = lerpColor(base, light, 0.35F);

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

    /** Brushed diagonal metallic sheen with soft specular highlight bands. */
    private static void drawMetallicSheen(GuiGraphics g, int x, int y, int w, int h,
                                          int base, int highlight, int dark, boolean coolAccent) {
        int sheenSoft = lerpColor(base, highlight, 0.28F);
        int sheenPeak = lerpColor(base, highlight, coolAccent ? 0.42F : 0.50F);
        int shade = lerpColor(base, dark, 0.20F);
        for (int py = 0; py < h; py++) {
            int rowBrush = (py % 4 == 0) ? 1 : 0;
            for (int px = 0; px < w; px += 4) {
                int diag = (px + py * 2) % Math.max(24, w);
                int color = base;
                if (diag >= 14 && diag < 26) {
                    color = sheenPeak;
                } else if (diag >= 8 && diag < 34) {
                    color = sheenSoft;
                } else if (diag >= 44 && diag < 56) {
                    color = shade;
                } else if (rowBrush == 1) {
                    color = lerpColor(base, highlight, 0.12F);
                }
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
