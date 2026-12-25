package com.grittycraft.worldgen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/**
 * Renders the 10-second prospecting animation: a rotating cyan sensor ring, vertical scan
 * pillars, a descending scan plane and a pulsing core beam.
 */
public class ProspectorRenderer implements BlockEntityRenderer<ProspectorBlockEntity> {
    private static final float R = 0.42F, G = 0.92F, B = 1.0F;

    public ProspectorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ProspectorBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.isActive() || be.getLevel() == null) {
            return;
        }
        long now = be.getLevel().getGameTime();
        float progress = be.getProgress(now, partialTick);
        float angle = (now + partialTick) * 0.09F;
        float alpha = 0.55F + 0.35F * Mth.sin((now + partialTick) * 0.35F);

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lines());
        var matrix = poseStack.last().pose();

        // Rotating outer ring around the top of the 1x1x2 device.
        float ringY = 2.15F;
        float radius = 0.62F;
        int segments = 16;
        for (int i = 0; i < segments; i++) {
            float a0 = angle + i * (float) (Math.PI * 2 / segments);
            float a1 = angle + (i + 1) * (float) (Math.PI * 2 / segments);
            line(vc, matrix,
                    Mth.cos(a0) * radius, ringY, Mth.sin(a0) * radius,
                    Mth.cos(a1) * radius, ringY, Mth.sin(a1) * radius,
                    R, G, B, alpha);
        }

        // Descending scan plane sweeping from top to bottom over 10 seconds.
        float planeY = Mth.lerp(progress, 2.05F, 0.15F);
        float half = 0.48F;
        float brightness = 0.85F - 0.35F * progress;
        line(vc, matrix, -half, planeY, -half, half, planeY, -half, R, G, B, brightness);
        line(vc, matrix, half, planeY, -half, half, planeY, half, R, G, B, brightness);
        line(vc, matrix, half, planeY, half, -half, planeY, half, R, G, B, brightness);
        line(vc, matrix, -half, planeY, half, -half, planeY, -half, R, G, B, brightness);

        // Four vertical guide pillars and central scan beam.
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                line(vc, matrix, sx * half, 0.05F, sz * half, sx * half, 2.05F, sz * half,
                        R, G, B, alpha * 0.45F);
            }
        }
        line(vc, matrix, 0.0F, 1.1F, 0.0F, 0.0F, planeY, 0.0F, 0.35F, 0.75F, 1.0F, 0.9F);
        poseStack.popPose();
    }

    private static void line(VertexConsumer vc, org.joml.Matrix4f matrix,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        vc.addVertex(matrix, x1, y1, z1);
        vc.setColor(r, g, b, a);
        vc.setNormal(0.0F, 1.0F, 0.0F);
        vc.addVertex(matrix, x2, y2, z2);
        vc.setColor(r, g, b, a);
        vc.setNormal(0.0F, 1.0F, 0.0F);
    }
}
