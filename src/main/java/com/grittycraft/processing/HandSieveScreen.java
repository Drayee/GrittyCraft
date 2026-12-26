package com.grittycraft.processing;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Classic Minecraft vanilla-styled Hand Sieve GUI:
 * <ul>
 *   <li>Top-center input slot (auto-starts sifting on item placement, 10s per item).</li>
 *   <li>Middle 16x16 two-color (gray/white) stone-to-crumbs sieve progress texture.</li>
 *   <li>Right side sieve mesh slot &amp; tier indicator.</li>
 *   <li>Single horizontal bottom row of 9 output slots.</li>
 *   <li>Locks Escape / inventory key (E) / close while actively sifting.</li>
 * </ul>
 */
public class HandSieveScreen extends AbstractContainerScreen<HandSieveMenu> {
    private static final ResourceLocation SIEVE_PROGRESS_TEX =
            ResourceLocation.fromNamespaceAndPath("grittycraft", "textures/gui/hand_sieve_progress.png");

    public HandSieveScreen(HandSieveMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 178;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 84;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Vanilla #C6C6C6 beveled panel
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFFC6C6C6);
        // Outer dark border
        g.fill(x + 1, y, x + this.imageWidth - 1, y + 1, 0xFF000000);
        g.fill(x + 1, y + this.imageHeight - 1, x + this.imageWidth - 1, y + this.imageHeight, 0xFF000000);
        g.fill(x, y + 1, x + 1, y + this.imageHeight - 1, 0xFF000000);
        g.fill(x + this.imageWidth - 1, y + 1, x + this.imageWidth, y + this.imageHeight - 1, 0xFF000000);
        // Top/left white highlight
        g.fill(x + 1, y + 1, x + this.imageWidth - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + this.imageHeight - 2, 0xFFFFFFFF);
        // Bottom/right dark shadow
        g.fill(x + 2, y + this.imageHeight - 3, x + this.imageWidth - 1, y + this.imageHeight - 1, 0xFF555555);
        g.fill(x + this.imageWidth - 3, y + 2, x + this.imageWidth - 1, y + this.imageHeight - 1, 0xFF555555);

        // Top-center input slot (0)
        drawVanillaSlot(g, x + 79, y + 17);
        // Right-side mesh slot (1)
        drawVanillaSlot(g, x + 137, y + 33);

        // Bottom output row (9 slots)
        for (int col = 0; col < HandSieveMenu.OUTPUT_COUNT; col++) {
            drawVanillaSlot(g, x + 7 + col * 18, y + 63);
        }

        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawVanillaSlot(g, x + 7 + col * 18, y + 95 + row * 18);
            }
        }
        // Player hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            drawVanillaSlot(g, x + 7 + col * 18, y + 153);
        }

        // Middle 16x16 two-color (gray/white) stone-blocks-to-crumbs progress icon (no arrow)
        int iconX = x + 80;
        int iconY = y + 41;
        // Faint gray background guide when idle / unfilled
        g.setColor(0.55F, 0.55F, 0.55F, 0.45F);
        g.blit(SIEVE_PROGRESS_TEX, iconX, iconY, 0, 0, 16, 16, 16, 16);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (this.menu.isSifting()) {
            float ratio = Math.min(1.0F, (float) this.menu.getProgress() / HandSieveMenu.SIFT_TICKS);
            int revealH = Math.max(1, (int) Math.ceil(16.0F * ratio));
            g.blit(SIEVE_PROGRESS_TEX, iconX, iconY, 0, 0, 16, revealH, 16, 16);
        }
    }

    private void drawVanillaSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);

        // Remaining time display while sifting
        if (this.menu.isSifting()) {
            int remSec = Math.max(1, (HandSieveMenu.SIFT_TICKS - this.menu.getProgress() + 19) / 20);
            g.drawString(this.font, remSec + "s", 102, 46, 0xFF404040, false);
        }

        // Bottom label
        if (this.menu.isSifting()) {
            g.drawString(this.font, "筛选中...", this.inventoryLabelX, this.inventoryLabelY, 0xFF8B3A00, false);
        } else {
            g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (this.hoveredSlot != null && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty()) {
            if (this.hoveredSlot.index == HandSieveMenu.INPUT_SLOT) {
                g.renderTooltip(this.font, Component.literal("放入沙砾/沙子/泥土等自动筛选（10s/个）"), mouseX, mouseY);
                return;
            } else if (this.hoveredSlot.index == HandSieveMenu.MESH_SLOT) {
                g.renderTooltip(this.font, Component.literal("放入本模组筛网，空闲时可随时取下"), mouseX, mouseY);
                return;
            }
        }
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !this.menu.isSifting();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.menu.isSifting() && this.minecraft != null) {
            if (this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                return true;
            }
            if (keyCode == 256) { // GLFW_KEY_ESCAPE
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (this.menu.isSifting()) {
            return;
        }
        super.onClose();
    }
}
