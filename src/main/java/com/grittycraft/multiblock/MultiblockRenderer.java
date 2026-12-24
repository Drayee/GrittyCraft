package com.grittycraft.multiblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A2 BlockEntityRenderer: renders the unified non-full sculptural multiblock model
 * scaled cleanly across the exact 3x3x3 / 3x3x4 / 3x3x5 footprint when formed.
 */
public class MultiblockRenderer implements BlockEntityRenderer<MultiblockControllerBlockEntity> {
    public MultiblockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MultiblockControllerBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.isFormed()) {
            return;
        }
        Block controllerBlock = be.getBlockState().getBlock();
        MultiblockPattern pattern = MultiblockDefinitions.forController(controllerBlock);
        if (pattern == null) {
            return;
        }

        Block assemblyBlock;
        float scaleY;
        switch (pattern.id()) {
            case "brick_kiln" -> {
                assemblyBlock = MultiblockCatalog.BRICK_KILN.get();
                scaleY = 3.0F;
            }
            case "blast_furnace" -> {
                assemblyBlock = MultiblockCatalog.BLAST_FURNACE_ASSEMBLY.get();
                scaleY = 4.0F;
            }
            case "adv_blast_furnace" -> {
                assemblyBlock = MultiblockCatalog.ADV_BLAST_FURNACE_ASSEMBLY.get();
                scaleY = 5.0F;
            }
            default -> {
                return;
            }
        }

        Direction facing = be.getFacing();
        Direction back = facing.getOpposite();
        float cx = 0.5F + back.getStepX();
        float cz = 0.5F + back.getStepZ();

        BlockState modelState = assemblyBlock.defaultBlockState();
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModel(modelState);

        poseStack.pushPose();
        // Move to exact center of the 3x3 base layer (controller is at y=1, front center).
        poseStack.translate(cx, -1.0F, cz);
        float yaw = switch (facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.scale(3.0F, scaleY, 3.0F);
        poseStack.translate(-0.5F, 0.0F, -0.5F);

        dispatcher.getModelRenderer().renderModel(
                poseStack.last(),
                bufferSource.getBuffer(RenderType.cutout()),
                modelState,
                model,
                1.0F, 1.0F, 1.0F,
                packedLight,
                OverlayTexture.NO_OVERLAY
        );
        poseStack.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
