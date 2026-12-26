package com.grittycraft.menu;

import com.grittycraft.GrittyCraft;
import com.grittycraft.logic.GrindManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;

public class GrindScreen extends AbstractContainerScreen<GrindMenu> {
    private static final ResourceLocation PANEL_TEX =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/grind_panel.png");

    private static final int GRID_X = 9;
    private static final int GRID_Y = 54;
    private static final int BTN_W = 77;
    private static final int BTN_H = 22;
    private static final int BTN_STEP_X = 81;
    private static final int BTN_STEP_Y = 25;

    private static final int TITLE_COLOR = 0xFF3A3834;
    private static final int SUB_COLOR = 0xFF524E48;
    private static final int BTN_TEXT = 0xFF2D2B28;
    private static final int BTN_TEXT_HOVER = 0xFF3B260C;

    private int hoveredIndex = -1;

    public GrindScreen(GrindMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 136;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // 1. Vanilla+ chiseled stone main panel
        guiGraphics.blit(PANEL_TEX, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        // 2. Top process banner: [Held Material] + [Target Stone] -> [Hovered Blade Preview]
        ItemStack held = (this.minecraft != null && this.minecraft.player != null)
                ? this.minecraft.player.getMainHandItem()
                : new ItemStack(Items.FLINT);
        if (held.isEmpty()) {
            held = new ItemStack(Items.FLINT);
        }
        guiGraphics.renderItem(held, x + 19, y + 24);
        guiGraphics.renderItemDecorations(this.font, held, x + 19, y + 24);

        ItemStack stoneStack = new ItemStack(Items.COBBLESTONE);
        if (this.minecraft != null && this.minecraft.level != null) {
            BlockState state = this.minecraft.level.getBlockState(this.menu.getPos());
            ItemStack candidate = new ItemStack(state.getBlock().asItem());
            if (!candidate.isEmpty()) {
                stoneStack = candidate;
            }
        }
        guiGraphics.renderItem(stoneStack, x + 57, y + 24);

        String durationText = String.format("%.1fs", GrindManager.GRIND_TICKS / 20.0F);
        guiGraphics.drawString(this.font, durationText, x + 109, y + 29, SUB_COLOR, false);

        // 3. 2x3 carved stone blade tablets
        this.hoveredIndex = -1;
        for (int i = 0; i < GrindMenu.BLADES.size(); i++) {
            int col = i % 2;
            int row = i / 2;
            int bx = x + GRID_X + col * BTN_STEP_X;
            int by = y + GRID_Y + row * BTN_STEP_Y;

            boolean hovered = mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H;
            if (hovered) {
                this.hoveredIndex = i;
            }

            int u = hovered ? 80 : 0;
            guiGraphics.blit(PANEL_TEX, bx, by, u, 140, BTN_W, BTN_H, 256, 256);

            ItemStack bladeStack = GrindManager.createBladeStack(GrindMenu.BLADES.get(i).get(), held);
            guiGraphics.renderItem(bladeStack, bx + 4, by + 3);

            String label = this.font.plainSubstrByWidth(bladeStack.getHoverName().getString(), BTN_W - 26);
            guiGraphics.drawString(this.font, label, bx + 24, by + 7, hovered ? BTN_TEXT_HOVER : BTN_TEXT, false);
        }

        // 4. Live hovered blade preview in top-right output slot
        if (this.hoveredIndex >= 0 && this.hoveredIndex < GrindMenu.BLADES.size()) {
            ItemStack preview = GrindManager.createBladeStack(GrindMenu.BLADES.get(this.hoveredIndex).get(), held);
            guiGraphics.renderItem(preview, x + 139, y + 24);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TITLE_COLOR, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (this.hoveredIndex >= 0 && this.hoveredIndex < GrindMenu.BLADES.size()) {
            ItemStack held = (this.minecraft != null && this.minecraft.player != null)
                    ? this.minecraft.player.getMainHandItem()
                    : new ItemStack(Items.FLINT);
            ItemStack bladeStack = GrindManager.createBladeStack(GrindMenu.BLADES.get(this.hoveredIndex).get(), held);
            List<Component> lines = List.of(
                    bladeStack.getHoverName(),
                    Component.literal(String.format("左键点击开始打磨 (%.1fs)", GrindManager.GRIND_TICKS / 20.0F))
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            for (int i = 0; i < GrindMenu.BLADES.size(); i++) {
                int col = i % 2;
                int row = i / 2;
                int bx = this.leftPos + GRID_X + col * BTN_STEP_X;
                int by = this.topPos + GRID_Y + row * BTN_STEP_Y;
                if (mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
