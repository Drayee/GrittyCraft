package com.grittycraft.multiblock;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Client screen for all 4 multiblock furnaces using the art-side GUI textures
 * and {@code gui_furnace_widgets.png} sprite sheet.
 */
public class MultiblockFurnaceScreen extends AbstractContainerScreen<MultiblockFurnaceMenu> {
    public MultiblockFurnaceScreen(MultiblockFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        MultiblockFurnaceType type = menu.getFurnaceType();
        this.imageWidth = type.width;
        this.imageHeight = type.height;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = type.invX;
        this.inventoryLabelY = type.invY - 11;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        MultiblockFurnaceType t = this.menu.getFurnaceType();
        int x = this.leftPos;
        int y = this.topPos;

        // 1. Main panel background (256x256 texture sheet)
        g.blit(t.texture, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        // 2. Lit flame (u=1, v=0, 11x14 in 128x128 widgets)
        int fuel = this.menu.getFuelTicks();
        if (fuel > 0) {
            int maxFuel = this.menu.getMaxFuelTicks();
            int fh = Math.max(1, Math.min(14, (int) Math.ceil(14.0 * fuel / maxFuel)));
            g.blit(MultiblockFurnaceType.WIDGETS_TEXTURE,
                    x + t.flameX, y + t.flameY + (14 - fh),
                    1, 14 - fh, 11, fh, 128, 128);
        }

        // 3. Temperature gradient bar (u=20, v=0, 8x74 in 128x128 widgets)
        if (t.tempX >= 0) {
            int heat = this.menu.getHeat();
            int maxHeat = this.menu.getMaxHeat();
            if (heat > MultiblockControllerBlockEntity.AMBIENT_HEAT) {
                float ratio = Math.min(1.0F, (float) (heat - MultiblockControllerBlockEntity.AMBIENT_HEAT)
                        / Math.max(1, maxHeat - MultiblockControllerBlockEntity.AMBIENT_HEAT));
                int bh = Math.max(1, Math.round(t.tempH * ratio));
                int vOff = 74 - bh;
                g.blit(MultiblockFurnaceType.WIDGETS_TEXTURE,
                        x + t.tempX, y + t.tempY + (t.tempH - bh),
                        20, vOff, t.tempW, bh, 128, 128);
            }
        }

        // 4. FE Energy bar (u=32, v=0, 10x74 in 128x128 widgets, Adv Blast Furnace only)
        if (t.hasEnergy()) {
            int energy = this.menu.getEnergyStored();
            int maxEnergy = this.menu.getMaxEnergyStored();
            if (energy > 0) {
                int eh = Math.max(1, Math.min(t.energyH, (int) Math.round(t.energyH * (double) energy / maxEnergy)));
                int vOff = 74 - eh;
                g.blit(MultiblockFurnaceType.WIDGETS_TEXTURE,
                        x + t.energyX, y + t.energyY + (t.energyH - eh),
                        32, vOff, t.energyW, eh, 128, 128);
            }
        }

        // 5. Per-slot smelt progress bars (crisp vertical orange fill + horizontal arrow progress on coke oven)
        int maxPct = 0;
        for (int i = 0; i < t.oreSlots.length; i++) {
            int pct = this.menu.getSlotProgressPercent(i);
            if (pct > maxPct) {
                maxPct = pct;
            }
            if (pct > 0) {
                int ph = Math.max(2, Math.min(16, (int) Math.round(16.0 * pct / 100.0)));
                int bx = x + t.oreSlots[i][0] + 18;
                int by = y + t.oreSlots[i][1] + (16 - ph);
                g.fill(bx, by, bx + 2, by + ph, 0xFFFF9E2C);
                g.blit(MultiblockFurnaceType.WIDGETS_TEXTURE, bx, by, 46, 16 - ph, 2, ph, 128, 128);
            }
        }
        if (t == MultiblockFurnaceType.COKE_OVEN && maxPct > 0) {
            int aw = Math.max(1, Math.min(16, (int) Math.round(16.0 * maxPct / 100.0)));
            for (int col = 0; col < aw; col++) {
                int px = x + 69 + col;
                int y1, y2;
                if (col < 10) {
                    y1 = y + 38;
                    y2 = y + 43;
                } else {
                    int step = col - 10; // 0..5 -> head narrows from y=35..45 down to y=40
                    y1 = y + 35 + step;
                    y2 = y + 46 - step;
                }
                g.fill(px, y1, px + 1, y2, 0xFFFFB74D);
            }
        }

        // 6. Flux gauge bar (u=52, v=0, 2x16 in 128x128 widgets)
        if (t.hasFlux()) {
            int flux = this.menu.getFluxCharge();
            if (flux > 0) {
                int fh = Math.max(1, Math.min(16, (int) Math.round(16.0 * flux / this.menu.getMaxFluxCharge())));
                int bx = x + t.fluxX + 18;
                int by = y + t.fluxY + (16 - fh);
                g.blit(MultiblockFurnaceType.WIDGETS_TEXTURE, bx, by, 52, 16 - fh, 2, fh, 128, 128);
            }
        }

        // 7. Molten metal tank (single metal only — rendered with molten color + surface glow + tick marks)
        if (t.hasTank()) {
            int amt = this.menu.getTankAmount();
            int cap = this.menu.getTankCapacity();
            int color = this.menu.getTankColor();
            if (amt > 0 && color != 0) {
                int mh = Math.max(2, Math.min(t.tankH, (int) Math.round(t.tankH * (double) amt / cap)));
                int tx1 = x + t.tankX;
                int ty1 = y + t.tankY + (t.tankH - mh);
                int tx2 = tx1 + t.tankW;
                int ty2 = y + t.tankY + t.tankH;
                int fullColor = 0xFF000000 | (color & 0x00FFFFFF);
                if (t == MultiblockFurnaceType.COKE_OVEN) {
                    mh = Math.max(3, Math.min(t.tankH, (int) Math.round(t.tankH * (double) amt / cap)));
                    ty1 = y + t.tankY + (t.tankH - mh);
                    g.fill(tx1, ty1, tx2, ty2, 0xFF3E2918);
                    net.minecraft.resources.ResourceLocation tex = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                            com.grittycraft.GrittyCraft.MODID, "textures/block/fluid/creosote_still.png");
                    for (int tileY = ty1; tileY < ty2; tileY += 16) {
                        int h = Math.min(16, ty2 - tileY);
                        for (int tileX = tx1; tileX < tx2; tileX += 16) {
                            int w = Math.min(16, tx2 - tileX);
                            g.blit(tex, tileX, tileY, 0, 0, w, h, 16, 16);
                        }
                    }
                    g.fill(tx1, ty1, tx2, ty1 + 1, 0x66D4A373);
                } else {
                    g.fill(tx1, ty1, tx2, ty2, fullColor);
                    // Subtle bright molten surface highlight
                    g.fill(tx1, ty1, tx2, ty1 + 1, 0x55FFFFFF);
                }
                // Redraw side tick marks over the molten fill for crisp readability
                for (int ty = y + t.tankY + 8; ty < ty2 - 2; ty += 10) {
                    g.fill(tx1, ty, tx1 + 4, ty + 1, 0x66000000);
                    g.fill(tx2 - 4, ty, tx2, ty + 1, 0x66000000);
                }
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.menu.getFurnaceType().displayName, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        renderGaugeTooltips(g, mouseX, mouseY);
    }

    private void renderGaugeTooltips(GuiGraphics g, int mouseX, int mouseY) {
        MultiblockFurnaceType t = this.menu.getFurnaceType();
        int rx = mouseX - this.leftPos;
        int ry = mouseY - this.topPos;

        if (t.tempX >= 0 && inBox(rx, ry, t.tempX, t.tempY, t.tempW, t.tempH)) {
            g.renderComponentTooltip(this.font, List.of(
                    Component.literal("§6炉温: §f" + this.menu.getHeat() + " K / " + this.menu.getMaxHeat() + " K"),
                    Component.literal("§7需达到矿物熔点才可熔炼")
            ), mouseX, mouseY);
        } else if (t.hasEnergy() && inBox(rx, ry, t.energyX, t.energyY, t.energyW, t.energyH)) {
            g.renderComponentTooltip(this.font, List.of(
                    Component.literal("§b电力: §f" + this.menu.getEnergyStored() + " / " + this.menu.getMaxEnergyStored() + " FE"),
                    Component.literal("§7电弧加热，免燃料也可保持高温")
            ), mouseX, mouseY);
        } else if (t.hasTank() && inBox(rx, ry, t.tankX, t.tankY, t.tankW, t.tankH)) {
            List<Component> lines = new ArrayList<>();
            int amt = this.menu.getTankAmount();
            if (t == MultiblockFurnaceType.COKE_OVEN) {
                lines.add(Component.literal("§6杂酚油: §f" + amt + " / " + this.menu.getTankCapacity() + " mB"));
                lines.add(Component.literal("§7炼焦自动产生，下方槽位放入空桶可自动灌满"));
            } else {
                if (amt <= 0) {
                    lines.add(Component.literal("§7熔融金属池：空 (0 / " + this.menu.getTankCapacity() + " mB)"));
                } else {
                    var metal = this.menu.getController().getTankMetal();
                    String name = metal != null ? metal.displayName() : "熔融金属";
                    lines.add(Component.literal("§6" + name + ": §f" + amt + " / " + this.menu.getTankCapacity() + " mB"));
                }
                lines.add(Component.literal("§e仅限冶炼单种矿物，不可合金"));
                lines.add(Component.literal("§7通过出铁口接龙头/导流槽/管道导出"));
            }
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        } else if (t.hasFlux() && inBox(rx, ry, t.fluxX + 17, t.fluxY, 4, 16)) {
            g.renderComponentTooltip(this.font, List.of(
                    Component.literal("§b熔剂储备: §f" + this.menu.getFluxCharge() + " / " + this.menu.getMaxFluxCharge()),
                    Component.literal("§7有熔剂时矿石冶炼产率 +50%")
            ), mouseX, mouseY);
        }
    }

    private static boolean inBox(int rx, int ry, int x, int y, int w, int h) {
        return rx >= x && rx < x + w && ry >= y && ry < y + h;
    }
}
