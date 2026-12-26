package com.grittycraft.machine;

import com.grittycraft.GrittyCraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SeedExtractorScreen extends AbstractContainerScreen<SeedExtractorMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_seed_extractor.png");

    public SeedExtractorScreen(SeedExtractorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        int fillW = Math.round(22 * menu.getProgressRatio());
        if (fillW > 0) {
            drawArrowProgress(g, leftPos + 74, topPos + 35, fillW, 0xFF7BBF4F);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    public static void drawArrowProgress(GuiGraphics g, int x, int y, int fillW, int color) {
        int shaftFill = Math.min(15, fillW);
        if (shaftFill > 0) {
            g.fill(x, y + 5, x + shaftFill, y + 10, color);
        }
        for (int i = 0; i < 7; i++) {
            int colX = x + 15 + i;
            if (colX < x + fillW) {
                g.fill(colX, y + i + 1, colX + 1, y + 14 - i, color);
            }
        }
    }
}
