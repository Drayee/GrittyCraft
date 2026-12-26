package com.grittycraft.menu;

import com.grittycraft.GrittyCraft;
import com.grittycraft.network.SwitchStationPayload;
import com.grittycraft.station.FurnitureCatalog;
import com.grittycraft.station.TableClusterHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared persistent navigation tab bar rendered on top of ANY connected work block UI
 * (workbenches, furnaces, seed extractor, wood disassembler, glue maker, vanilla stations, etc.).
 * Switching between tabs preserves {@link #ACTIVE_STATIONS} so the tab bar never disappears.
 */
@EventBusSubscriber(modid = GrittyCraft.MODID, value = Dist.CLIENT)
public final class StationTabOverlay {
    private static final ResourceLocation TABS_TEX =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_station_tabs.png");

    /** Shared public station queue kept alive while switching between connected work blocks. */
    public static final List<BlockPos> ACTIVE_STATIONS = new ArrayList<>();
    public static BlockPos ACTIVE_POS;

    private static int tabScroll;
    private static int lastTabMaxScroll;
    private static int tabClipX1;
    private static int tabClipX2;
    private static int tabTopY;
    private static boolean switchingTabs;
    private static Component hoveredTabTooltip;

    private StationTabOverlay() {
    }

    public static void setCluster(List<BlockPos> stations, BlockPos activePos) {
        ACTIVE_STATIONS.clear();
        if (stations != null) {
            ACTIVE_STATIONS.addAll(stations);
        }
        ACTIVE_POS = activePos;
        tabScroll = 0;
    }

    public static void clear() {
        ACTIVE_STATIONS.clear();
        ACTIVE_POS = null;
        tabScroll = 0;
        switchingTabs = false;
    }

    public static boolean isCurrentScreenBusy(AbstractContainerScreen<?> screen) {
        if (screen instanceof WorkbenchScreen wb) {
            return wb.getMenu().isActive();
        }
        return false;
    }

    private static boolean isInsideTabBar(double mouseX, double mouseY) {
        return ACTIVE_STATIONS.size() > 1
                && mouseX >= tabClipX1 && mouseX < tabClipX2
                && mouseY >= tabTopY && mouseY < tabTopY + 28;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        Level level = event.getLevel();
        // If clicking a work block sitting on top of a connected table/work table, seed the tab bar
        if (TableClusterHelper.isWorkBlock(level, pos)) {
            BlockPos below = pos.below();
            if (FurnitureCatalog.canConnectTable(level.getBlockState(below))) {
                var cluster = TableClusterHelper.collectCluster(level, below);
                setCluster(cluster.stations(), pos);
            } else if (FurnitureCatalog.canConnectTable(level.getBlockState(pos))) {
                var cluster = TableClusterHelper.collectCluster(level, pos);
                setCluster(cluster.stations(), pos);
            }
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (switchingTabs) {
            switchingTabs = false;
            return;
        }
        if (event.getScreen() instanceof AbstractContainerScreen<?>) {
            clear();
        }
    }

    @SubscribeEvent
    public static void onRenderTooltipPre(RenderTooltipEvent.Pre event) {
        event.getGraphics().flush();
    }

    @SubscribeEvent
    public static void onContainerBackground(ContainerScreenEvent.Render.Background event) {
        hoveredTabTooltip = null;
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        if (ACTIVE_STATIONS.size() <= 1) {
            return;
        }
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        int leftPos = screen.getGuiLeft();
        int topPos = screen.getGuiTop();
        int imageWidth = screen.getXSize();
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();

        tabClipX1 = leftPos + 6;
        tabClipX2 = leftPos + imageWidth - 6;
        tabTopY = topPos - 26;
        int clipW = Math.max(28, tabClipX2 - tabClipX1);
        int totalW = ACTIVE_STATIONS.size() * 30;
        lastTabMaxScroll = Math.max(0, totalW - clipW);
        tabScroll = Math.max(0, Math.min(tabScroll, lastTabMaxScroll));

        boolean busy = isCurrentScreenBusy(screen);

        g.pose().pushPose();
        g.enableScissor(tabClipX1, topPos - 32, tabClipX2, topPos + 2);
        for (int i = 0; i < ACTIVE_STATIONS.size(); i++) {
            BlockPos pos = ACTIVE_STATIONS.get(i);
            boolean active = pos.equals(ACTIVE_POS);
            Block block = level.getBlockState(pos).getBlock();
            int tx = tabClipX1 + i * 30 - tabScroll;
            int ty = active ? topPos - 26 : topPos - 24;
            int th = active ? 30 : 26;
            boolean hovered = !busy && mouseX >= tx && mouseX < tx + 28
                    && mouseY >= ty && mouseY < ty + 26
                    && mouseX >= tabClipX1 && mouseX < tabClipX2;
            int u = active ? 64 : (hovered ? 32 : 0);
            g.blit(TABS_TEX, tx, ty, u, 0, 28, th, 256, 256);
            g.renderItem(new ItemStack(block), tx + 6, ty + 6);
            if (mouseX >= tx && mouseX < tx + 28 && mouseY >= ty && mouseY < ty + 26
                    && mouseX >= tabClipX1 && mouseX < tabClipX2) {
                hoveredTabTooltip = (busy && !active)
                        ? Component.translatable("message.grittycraft.busy_crafting")
                        : block.getName();
            }
        }
        g.flush();
        g.disableScissor();
        g.pose().popPose();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (hoveredTabTooltip != null && event.getScreen() instanceof AbstractContainerScreen<?>) {
            GuiGraphics g = event.getGuiGraphics();
            g.renderTooltip(Minecraft.getInstance().font, hoveredTabTooltip, event.getMouseX(), event.getMouseY());
            hoveredTabTooltip = null;
        }
    }

    @SubscribeEvent
    public static void onMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        if (!isInsideTabBar(event.getMouseX(), event.getMouseY())) {
            return;
        }
        // Block tab switching while workbench is actively crafting
        if (isCurrentScreenBusy(screen)) {
            event.setCanceled(true);
            return;
        }
        for (int i = 0; i < ACTIVE_STATIONS.size(); i++) {
            BlockPos pos = ACTIVE_STATIONS.get(i);
            int tx = tabClipX1 + i * 30 - tabScroll;
            if (event.getMouseX() >= tx && event.getMouseX() < tx + 28) {
                if (!pos.equals(ACTIVE_POS)) {
                    ACTIVE_POS = pos;
                    switchingTabs = true;
                    PacketDistributor.sendToServer(new SwitchStationPayload(pos));
                }
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?>)) {
            return;
        }
        if (isInsideTabBar(event.getMouseX(), event.getMouseY()) && lastTabMaxScroll > 0) {
            tabScroll = Math.max(0, Math.min(lastTabMaxScroll, tabScroll + (event.getScrollDeltaY() < 0 ? 20 : -20)));
            event.setCanceled(true);
        }
    }
}
