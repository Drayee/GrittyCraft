package com.grittycraft.worldgen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Renders the vertical downward-pointing prospecting probe and its 3-second, 3-plunge
 * mechanical probing animation with expanding ground seismic pulse rings.
 */
public class ProspectorRenderer implements BlockEntityRenderer<ProspectorBlockEntity> {
    private static final ResourceLocation TEX_FRAME = ResourceLocation.fromNamespaceAndPath("grittycraft", "textures/block/prospector_frame.png");
    private static final ResourceLocation TEX_BRASS = ResourceLocation.fromNamespaceAndPath("grittycraft", "textures/block/prospector_brass.png");
    private static final ResourceLocation TEX_CORE  = ResourceLocation.fromNamespaceAndPath("grittycraft", "textures/block/prospector_core.png");

    private static final float R = 0.36F, G = 0.92F, B = 1.0F;

    public ProspectorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ProspectorBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (be.getLevel() == null) {
            return;
        }
        long now = be.getLevel().getGameTime();
        boolean active = be.isActive();

        // 3-second, 3-plunge downward probing cycle (1 second per plunge)
        float plunge = 0.0F;
        float waveRadius = 0.0F;
        float waveAlpha = 0.0F;
        float corePulse = 0.85F;

        if (active) {
            float progress = be.getProgress(now, partialTick);
            float cycle = (progress * 3.0F) % 1.0F;
            if (cycle < 0.28F) {
                float t = cycle / 0.28F;
                plunge = t * t; // sharp accelerated downward strike
            } else if (cycle < 0.58F) {
                plunge = 1.0F;  // hold at ground impact while emitting seismic wave
                float w = (cycle - 0.28F) / 0.30F;
                waveRadius = 0.16F + w * 0.72F;
                waveAlpha = (1.0F - w) * 0.92F;
                corePulse = 1.0F;
            } else {
                float t = (cycle - 0.58F) / 0.42F;
                plunge = 1.0F - t; // smooth hydraulic retraction
            }
        }

        float drop = plunge * 0.30F; // plunges 0.30 blocks straight down into earth!

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);

        // 1. Render solid 3D downward-pointing probe assembly (always visible, plunges 3x when active!)
        Matrix4f mat = poseStack.last().pose();
        int fullBright = 0x00F000F0;

        // Telescopic steel piston rod from central hub (y=1.28) down to coil (y=0.80 - drop)
        VertexConsumer vcFrame = bufferSource.getBuffer(RenderType.entitySolid(TEX_FRAME));
        addBox(vcFrame, mat, -0.055F, 0.80F - drop, -0.055F, 0.055F, 1.28F, 0.055F, packedLight);
        // Tapered sharp steel drill tip pointing straight down
        addBox(vcFrame, mat, -0.065F, 0.38F - drop, -0.065F, 0.065F, 0.52F - drop, 0.065F, packedLight);
        addBox(vcFrame, mat, -0.032F, 0.26F - drop, -0.032F, 0.032F, 0.38F - drop, 0.032F, packedLight);

        // Brass induction coil sleeve around probe shaft
        VertexConsumer vcBrass = bufferSource.getBuffer(RenderType.entitySolid(TEX_BRASS));
        addBox(vcBrass, mat, -0.115F, 0.64F - drop, -0.115F, 0.115F, 0.86F - drop, 0.115F, packedLight);

        // Glowing cyan quartz sensor core inside probe head
        VertexConsumer vcCore = bufferSource.getBuffer(RenderType.entitySolid(TEX_CORE));
        addBox(vcCore, mat, -0.088F, 0.50F - drop, -0.088F, 0.088F, 0.65F - drop, 0.088F, active ? fullBright : packedLight);

        // 2. Render expanding ground seismic shockwave ring & vertical resonance pulse when active
        if (active) {
            VertexConsumer vcLines = bufferSource.getBuffer(RenderType.lines());
            if (waveAlpha > 0.02F) {
                int segs = 24;
                for (int i = 0; i < segs; i++) {
                    float a0 = i * (float) (Math.PI * 2 / segs);
                    float a1 = (i + 1) * (float) (Math.PI * 2 / segs);
                    line(vcLines, mat,
                            Mth.cos(a0) * waveRadius, 0.05F, Mth.sin(a0) * waveRadius,
                            Mth.cos(a1) * waveRadius, 0.05F, Mth.sin(a1) * waveRadius,
                            R, G, B, waveAlpha);
                    // Inner secondary echo ring
                    float r2 = waveRadius * 0.62F;
                    line(vcLines, mat,
                            Mth.cos(a0) * r2, 0.06F, Mth.sin(a0) * r2,
                            Mth.cos(a1) * r2, 0.06F, Mth.sin(a1) * r2,
                            0.95F, 0.82F, 0.38F, waveAlpha * 0.75F);
                }
            }
            // Subtle downward energy pulse beam from top ring to plunging probe core
            line(vcLines, mat, 0.0F, 1.70F, 0.0F, 0.0F, 0.30F - drop, 0.0F, R, G, B, corePulse * 0.75F);
        }

        poseStack.popPose();
    }

    private static void addBox(VertexConsumer vc, Matrix4f m,
                               float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        // North (-Z)
        quad(vc, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, light);
        // South (+Z)
        quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, light);
        // West (-X)
        quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, light);
        // East (+X)
        quad(vc, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, light);
        // Up (+Y)
        quad(vc, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, light);
        // Down (-Y)
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float nx, float ny, float nz, int light) {
        vc.addVertex(m, x0, y0, z0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }

    private static void line(VertexConsumer vc, Matrix4f matrix,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        vc.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a).setNormal(0.0F, 1.0F, 0.0F);
        vc.addVertex(matrix, x2, y2, z2).setColor(r, g, b, a).setNormal(0.0F, 1.0F, 0.0F);
    }
}
