package com.grittycraft.station;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the placed log sitting on top of the chopping block stump (top surface y = 5/16).
 */
public class ChoppingBlockRenderer implements BlockEntityRenderer<ChoppingBlockEntity> {
    public ChoppingBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ChoppingBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.hasLog()) {
            return;
        }
        ItemStack log = be.getLog();
        poseStack.pushPose();
        // Stump top is at y = 5/16 (0.3125); ItemDisplayContext.FIXED scales a block item by 0.5 (half-height = 0.25).
        poseStack.translate(0.5D, 0.3125D + 0.25D, 0.5D);
        poseStack.scale(1.0F, 1.0F, 1.0F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                log,
                ItemDisplayContext.FIXED,
                packedLight,
                packedOverlay,
                poseStack,
                bufferSource,
                be.getLevel(),
                0
        );
        poseStack.popPose();
    }
}
