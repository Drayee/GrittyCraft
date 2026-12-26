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
        MultiblockPattern pattern = !be.getFormedPatternId().isEmpty()
                ? MultiblockDefinitions.get(be.getFormedPatternId())
                : MultiblockDefinitions.forController(controllerBlock);
        if (pattern == null) {
            return;
        }

        Block assemblyBlock = switch (pattern.id()) {
            case "brick_kiln" -> MultiblockCatalog.BRICK_KILN.get();
            case "coke_oven" -> MultiblockCatalog.COKE_OVEN.get();
            case "obsidian_basalt_furnace" -> MultiblockCatalog.OBSIDIAN_BASALT_FURNACE.get();
            case "blast_furnace" -> MultiblockCatalog.BLAST_FURNACE_ASSEMBLY.get();
            case "adv_blast_furnace" -> MultiblockCatalog.ADV_BLAST_FURNACE_ASSEMBLY.get();
            default -> null;
        };
        if (assemblyBlock == null) {
            return;
        }

        Direction facing = be.getFacing();
        Direction back = facing.getOpposite();
        float backDist = (pattern.depth() - 1) / 2.0F - pattern.controllerZ();
        float cx = 0.5F + back.getStepX() * backDist;
        float cz = 0.5F + back.getStepZ() * backDist;

        boolean lit = be.isLit();
        BlockState modelState = assemblyBlock.defaultBlockState();
        if (modelState.hasProperty(MultiblockAssemblyBlock.LIT)) {
            modelState = modelState.setValue(MultiblockAssemblyBlock.LIT, lit);
        }
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModel(modelState);

        poseStack.pushPose();
        // Move to exact center of the base layer (handles both 3x3 and 5x5 footprints).
        poseStack.translate(cx, -pattern.controllerY(), cz);
        float yaw = switch (facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.scale(pattern.width(), pattern.height(), pattern.depth());
        poseStack.translate(-0.5F, 0.0F, -0.5F);

        int light = lit ? 0x00F000F0 : packedLight;

        dispatcher.getModelRenderer().renderModel(
                poseStack.last(),
                bufferSource.getBuffer(RenderType.cutout()),
                modelState,
                model,
                1.0F, 1.0F, 1.0F,
                light,
                OverlayTexture.NO_OVERLAY
        );
        poseStack.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(MultiblockControllerBlockEntity be) {
        return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(5.5, 6.5, 5.5);
    }
}
