package com.grittycraft.machine;

import com.grittycraft.GrittyCraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class GlueMakerScreen extends AbstractContainerScreen<GlueMakerMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_glue_maker.png");

    public GlueMakerScreen(GlueMakerMenu menu, Inventory inv, Component title) {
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

        // Water tank fill (14, 20, 16x52) from sprite (180, 20, 16x52)
        int waterH = Math.round(52 * (menu.getWaterMb() / (float) GlueMakerBlockEntity.MAX_WATER_MB));
        if (waterH > 0) {
            int offset = 52 - waterH;
            g.blit(TEXTURE, leftPos + 14, topPos + 20 + offset, 180, 20 + offset, 16, waterH, 256, 256);
        }

        // Progress arrow (85, 37, 22x15) from sprite (180, 0, 22x15)
        int fillW = Math.round(22 * menu.getProgressRatio());
        if (fillW > 0) {
            g.blit(TEXTURE, leftPos + 85, topPos + 37, 180, 0, fillW, 15, 256, 256);
        }

        // Active stirring icon (90, 56, 12x12) from sprite (180, 76, 12x12)
        if (menu.isCooking()) {
            g.blit(TEXTURE, leftPos + 90, topPos + 56, 180, 76, 12, 12, 256, 256);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + 14 && mouseX < leftPos + 30 && mouseY >= topPos + 20 && mouseY < topPos + 72) {
            g.renderTooltip(font, Component.literal(menu.getWaterMb() + " / " + GlueMakerBlockEntity.MAX_WATER_MB + " mB"), mouseX, mouseY);
            return;
        }
        renderTooltip(g, mouseX, mouseY);
    }
}
