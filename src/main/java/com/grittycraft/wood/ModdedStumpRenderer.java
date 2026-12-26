package com.grittycraft.wood;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Renders an external mod log block with {@code grittycraft:block/stump_roots_overlay}
 * drawn flush on all four horizontal sides to represent roots at the base of the trunk.
 */
public class ModdedStumpRenderer implements BlockEntityRenderer<ModdedStumpBlockEntity> {
    private static final ResourceLocation ROOTS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("grittycraft", "block/stump_roots_overlay");

    public ModdedStumpRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ModdedStumpBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ModWoodRegistry.ModWoodEntry entry = ModWoodRegistry.get(be.getWoodId());
        BlockState logState = entry != null ? entry.log().defaultBlockState() : Blocks.OAK_LOG.defaultBlockState();

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModel(logState);

        poseStack.pushPose();
        dispatcher.getModelRenderer().renderModel(
                poseStack.last(),
                bufferSource.getBuffer(RenderType.solid()),
                logState,
                model,
                1.0F, 1.0F, 1.0F,
                packedLight,
                OverlayTexture.NO_OVERLAY
        );

        // Draw root overlay lines flush on all 4 vertical faces
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ROOTS_TEXTURE);
        VertexConsumer vc = bufferSource.getBuffer(RenderType.cutout());
        Matrix4f mat = poseStack.last().pose();
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        float o = 0.004F;

        // North (-Z)
        quad(vc, mat, 1, 0, -o, 0, 0, -o, 0, 1, -o, 1, 1, -o, u0, v1, u1, v0, 0, 0, -1, packedLight);
        // South (+Z)
        quad(vc, mat, 0, 0, 1 + o, 1, 0, 1 + o, 1, 1, 1 + o, 0, 1, 1 + o, u0, v1, u1, v0, 0, 0, 1, packedLight);
        // West (-X)
        quad(vc, mat, -o, 0, 0, -o, 0, 1, -o, 1, 1, -o, 1, 0, u0, v1, u1, v0, -1, 0, 0, packedLight);
        // East (+X)
        quad(vc, mat, 1 + o, 0, 1, 1 + o, 0, 0, 1 + o, 1, 0, 1 + o, 1, 1, u0, v1, u1, v0, 1, 0, 0, packedLight);

        poseStack.popPose();
    }

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz, int light) {
        vc.addVertex(mat, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(mat, x4, y4, z4).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }
}
