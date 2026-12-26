package com.grittycraft.station;

import com.grittycraft.GrittyCraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Client screen for {@link TableStorageMenu}: renders 27 slots directly from
 * {@code gui_table_storage.png} (176x166), or stretches to 54 slots (176x220)
 * by repeating the 3-row band when a work table's top is clear.
 */
public class TableStorageScreen extends AbstractContainerScreen<TableStorageMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_table_storage.png");

    public TableStorageScreen(TableStorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        int rows = menu.getRows();
        this.imageHeight = rows == 6 ? 220 : 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 18 + rows * 18 + 2;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        if (this.menu.getRows() == 6) {
            // Top header + first 3 rows (0..71)
            g.blit(TEXTURE, x, y, 0, 0, this.imageWidth, 71, 256, 256);
            // Extra 3 rows (17..71)
            g.blit(TEXTURE, x, y + 71, 0, 17, this.imageWidth, 54, 256, 256);
            // Player inventory + bottom border (71..166)
            g.blit(TEXTURE, x, y + 125, 0, 71, this.imageWidth, 95, 256, 256);
        } else {
            g.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}
