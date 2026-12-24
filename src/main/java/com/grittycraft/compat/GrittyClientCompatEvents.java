package com.grittycraft.compat;

import com.grittycraft.GrittyCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side hook that turns the player's inventory crafting area into a 1x1 grid (both the
 * menu slots and the rendered background).
 */
@Mod.EventBusSubscriber(modid = GrittyCraft.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GrittyClientCompatEvents {
    private GrittyClientCompatEvents() {
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof InventoryScreen)
                || event.getNewScreen() instanceof GrittyInventoryScreen) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        GrittyInventoryPatcher.patch(player.inventoryMenu);
        event.setNewScreen(new GrittyInventoryScreen(player));
    }
}
