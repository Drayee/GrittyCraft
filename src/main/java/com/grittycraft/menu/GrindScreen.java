package com.grittycraft.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class GrindScreen extends AbstractContainerScreen<GrindMenu> {
    private static final int PANEL_BG = 0xFF3B3029;
    private static final int PANEL_BG_LIGHT = 0xFF4B3E34;
    private static final int ENTRY_BG = 0xFF5A4A3B;
    private static final int ENTRY_HOVER = 0xFF7A634A;
    private static final int TEXT_COLOR = 0xFFF2E6D8;
    private static final int LIST_Y = 26;
    private static final int ENTRY_H = 18;

    public GrindScreen(GrindMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 26 + GrindMenu.BLADES.size() * ENTRY_H + 8;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL_BG);
        guiGraphics.fill(x + 1, y + 1, x + this.imageWidth - 1, y + this.imageHeight - 1, PANEL_BG_LIGHT);
        for (int i = 0; i < GrindMenu.BLADES.size(); i++) {
            int entryY = y + LIST_Y + i * ENTRY_H;
            boolean hovered = mouseX >= x + 6 && mouseX < x + this.imageWidth - 6
                    && mouseY >= entryY && mouseY < entryY + ENTRY_H - 2;
            guiGraphics.fill(x + 6, entryY, x + this.imageWidth - 6, entryY + ENTRY_H - 2, hovered ? ENTRY_HOVER : ENTRY_BG);
            ItemStack stack = new ItemStack(GrindMenu.BLADES.get(i).get());
            guiGraphics.renderItem(stack, x + 10, entryY + 1);
            guiGraphics.drawString(this.font, stack.getHoverName(), x + 32, entryY + 5, TEXT_COLOR, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TEXT_COLOR, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            for (int i = 0; i < GrindMenu.BLADES.size(); i++) {
                int entryY = this.topPos + LIST_Y + i * ENTRY_H;
                if (mouseX >= this.leftPos + 6 && mouseX < this.leftPos + this.imageWidth - 6
                        && mouseY >= entryY && mouseY < entryY + ENTRY_H - 2) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
