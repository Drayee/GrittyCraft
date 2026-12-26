package com.grittycraft.metallurgy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Matrix4f;

/**
 * Dynamic BlockEntityRenderers for GrittyCraft's foundry:
 * - Uses {@link RenderType#solid()} with FULL_BRIGHT light for opaque molten metal so it never
 *   vanishes behind translucent tank glass or gets depth-sorted out from any angle.
 * - Overrides {@code getRenderBoundingBox} on faucet pouring streams so streams never frustum-cull.
 * - Extends molten stream precisely to the actual inner surface of the target block below.
 * - Matches channel fluid arms directly to the blockstate's 4-way connections.
 */
public final class FoundryRenderers {
    private static final ResourceLocation MOLTEN_STILL =
            ResourceLocation.fromNamespaceAndPath("grittycraft", "block/fluid/molten_metal_still");
    private static final int FULL_BRIGHT = 0x00F000F0;

    private FoundryRenderers() {
    }

    private static TextureAtlasSprite moltenSprite() {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(MOLTEN_STILL);
    }

    private static void drawBox(PoseStack poseStack, VertexConsumer vc, TextureAtlasSprite sprite,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int argb, int light) {
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;
        float a = 1.0F;
        float u0 = sprite.getU0(), u1 = sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        Matrix4f m = poseStack.last().pose();

        // Top (+Y)
        vc.addVertex(m, x0, y1, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        vc.addVertex(m, x0, y1, z1).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        vc.addVertex(m, x1, y1, z0).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        // Bottom (-Y)
        vc.addVertex(m, x0, y0, z1).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        vc.addVertex(m, x1, y0, z0).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        vc.addVertex(m, x1, y0, z1).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, -1, 0);
        // North (-Z)
        vc.addVertex(m, x1, y1, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x1, y0, z0).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x0, y1, z0).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, -1);
        // South (+Z)
        vc.addVertex(m, x0, y1, z1).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(m, x0, y0, z1).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(m, x1, y0, z1).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        // West (-X)
        vc.addVertex(m, x0, y1, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        vc.addVertex(m, x0, y0, z1).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        vc.addVertex(m, x0, y1, z1).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(-1, 0, 0);
        // East (+X)
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        vc.addVertex(m, x1, y0, z1).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        vc.addVertex(m, x1, y0, z0).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
        vc.addVertex(m, x1, y1, z0).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(1, 0, 0);
    }

    public static final class FaucetRenderer implements BlockEntityRenderer<FoundryFaucetBlockEntity> {
        public FaucetRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(FoundryFaucetBlockEntity be, float partialTick, PoseStack poseStack,
                           MultiBufferSource buffers, int packedLight, int packedOverlay) {
            if (!be.isPouring()) {
                return;
            }
            Level level = be.getLevel();
            int dist = be.pourDistance();
            // Compute exact surface height of the receiving block below so the stream never floats in midair.
            float targetSurface = 0.0F;
            if (level != null) {
                BlockState targetState = level.getBlockState(be.getBlockPos().below(dist));
                if (targetState.is(FoundryCatalog.CASTING_TABLE.get())) {
                    targetSurface = 0.99F;
                } else if (targetState.is(FoundryCatalog.SAND_CASTING_BOX.get())) {
                    targetSurface = 0.74F;
                } else if (targetState.is(FoundryCatalog.CASTING_BASIN.get())) {
                    targetSurface = 0.22F;
                } else if (targetState.is(FoundryCatalog.MOLTEN_CHANNEL.get())) {
                    targetSurface = 0.39F;
                } else if (targetState.is(FoundryCatalog.MOLTEN_TANK.get())) {
                    targetSurface = 0.14F;
                } else {
                    targetSurface = 0.50F;
                }
            }
            float bottomY = -dist + targetSurface;

            Direction facing = be.getBlockState().hasProperty(FoundryFaucetBlock.FACING)
                    ? be.getBlockState().getValue(FoundryFaucetBlock.FACING)
                    : Direction.NORTH;
            // Align pouring column with the spout tip opening instead of dead-center back wall.
            float ox = 0.5F + facing.getStepX() * 0.06F;
            float oz = 0.5F + facing.getStepZ() * 0.06F;

            VertexConsumer vc = buffers.getBuffer(RenderType.solid());
            drawBox(poseStack, vc, moltenSprite(),
                    ox - 0.11F, bottomY, oz - 0.11F,
                    ox + 0.11F, 0.44F, oz + 0.11F,
                    be.pourColor(), FULL_BRIGHT);
        }

        @Override
        public AABB getRenderBoundingBox(FoundryFaucetBlockEntity be) {
            return new AABB(be.getBlockPos()).expandTowards(0, -4, 0);
        }
    }

    public static final class ChannelRenderer implements BlockEntityRenderer<MoltenChannelBlockEntity> {
        public ChannelRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(MoltenChannelBlockEntity be, float partialTick, PoseStack poseStack,
                           MultiBufferSource buffers, int packedLight, int packedOverlay) {
            FluidStack fluid = be.buffer().getActiveFluid();
            if (fluid.isEmpty()) {
                return;
            }
            MoltenMetal metal = MoltenMetalCatalog.forFluidStack(fluid);
            int color = metal != null ? metal.color() : 0xFFD94A2B;
            float ratio = Math.min(1.0F, (float) be.buffer().getTotalAmount() / MoltenChannelBlockEntity.CAPACITY_MB);
            float baseY = 0.376F; // Flush on top of channel floor (6/16)
            float topY = baseY + 0.25F * ratio;

            VertexConsumer vc = buffers.getBuffer(RenderType.solid());
            TextureAtlasSprite sprite = moltenSprite();
            drawBox(poseStack, vc, sprite, 0.25F, baseY, 0.25F, 0.75F, topY, 0.75F, color, FULL_BRIGHT);

            BlockState state = be.getBlockState();
            if (state.hasProperty(MoltenChannelBlock.NORTH) && state.getValue(MoltenChannelBlock.NORTH)) {
                drawBox(poseStack, vc, sprite, 0.25F, baseY, 0.0F, 0.75F, topY, 0.25F, color, FULL_BRIGHT);
            }
            if (state.hasProperty(MoltenChannelBlock.SOUTH) && state.getValue(MoltenChannelBlock.SOUTH)) {
                drawBox(poseStack, vc, sprite, 0.25F, baseY, 0.75F, 0.75F, topY, 1.0F, color, FULL_BRIGHT);
            }
            if (state.hasProperty(MoltenChannelBlock.WEST) && state.getValue(MoltenChannelBlock.WEST)) {
                drawBox(poseStack, vc, sprite, 0.0F, baseY, 0.25F, 0.25F, topY, 0.75F, color, FULL_BRIGHT);
            }
            if (state.hasProperty(MoltenChannelBlock.EAST) && state.getValue(MoltenChannelBlock.EAST)) {
                drawBox(poseStack, vc, sprite, 0.75F, baseY, 0.25F, 1.0F, topY, 0.75F, color, FULL_BRIGHT);
            }
        }
    }

    public static final class PipeRenderer implements BlockEntityRenderer<MoltenPipeBlockEntity> {
        public PipeRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(MoltenPipeBlockEntity be, float partialTick, PoseStack poseStack,
                           MultiBufferSource buffers, int packedLight, int packedOverlay) {
            FluidStack fluid = be.buffer().getActiveFluid();
            if (fluid.isEmpty()) {
                return;
            }
            MoltenMetal metal = MoltenMetalCatalog.forFluidStack(fluid);
            int color = metal != null ? metal.color() : 0xFFD94A2B;
            VertexConsumer vc = buffers.getBuffer(RenderType.solid());
            // Crisp glowing sight-glass band flush around the 8x8x8 center pipe hub (0.25..0.75).
            drawBox(poseStack, vc, moltenSprite(), 0.242F, 0.40F, 0.242F, 0.758F, 0.60F, 0.758F, color, FULL_BRIGHT);
        }
    }

    public static final class TankRenderer implements BlockEntityRenderer<MoltenTankBlockEntity> {
        public TankRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(MoltenTankBlockEntity be, float partialTick, PoseStack poseStack,
                           MultiBufferSource buffers, int packedLight, int packedOverlay) {
            if (be.buffer().isEmpty()) {
                return;
            }
            // Use solid() so opaque molten liquid NEVER disappears behind the translucent tank glass!
            VertexConsumer vc = buffers.getBuffer(RenderType.solid());
            TextureAtlasSprite sprite = moltenSprite();
            float y = 0.08F;
            float maxHeight = 0.84F;
            for (FluidStack f : be.buffer().view()) {
                MoltenMetal metal = MoltenMetalCatalog.forFluidStack(f);
                int color = metal != null ? metal.color() : 0xFFD94A2B;
                float h = maxHeight * ((float) f.getAmount() / MoltenTankBlockEntity.CAPACITY_MB);
                if (h > 0.01F) {
                    drawBox(poseStack, vc, sprite, 0.14F, y, 0.14F, 0.86F, Math.min(0.92F, y + h), 0.86F, color, FULL_BRIGHT);
                    y += h;
                }
            }
        }
    }

    public static final class CastingRenderer implements BlockEntityRenderer<CastingBlockEntity> {
        public CastingRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(CastingBlockEntity be, float partialTick, PoseStack poseStack,
                           MultiBufferSource buffers, int packedLight, int packedOverlay) {
            boolean basin = be.mode() == CastingBlock.Mode.BASIN;
            boolean sandBox = be.mode() == CastingBlock.Mode.SAND_BOX;
            var itemRenderer = Minecraft.getInstance().getItemRenderer();

            // 1. Render installed brass cast flush above table top (no sinking/z-fighting).
            ItemStack cast = be.castItem();
            if (!cast.isEmpty() && !basin) {
                poseStack.pushPose();
                poseStack.translate(0.5, 1.032, 0.5);
                poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90.0F));
                poseStack.scale(0.85F, 0.85F, 0.85F);
                itemRenderer.renderStatic(cast, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffers, be.getLevel(), 0);
                poseStack.popPose();
            }

            // 2. Render molten metal pool inside table/basin/sand box.
            FluidStack molten = be.molten();
            if (!molten.isEmpty()) {
                MoltenMetal metal = MoltenMetalCatalog.forFluidStack(molten);
                int color = metal != null ? metal.color() : 0xFFD94A2B;
                float fill = be.fillProgress();
                float cool = be.coolingProgress();
                int r = (int) (((color >> 16) & 0xFF) * (1.0F - cool * 0.35F));
                int g = (int) (((color >> 8) & 0xFF) * (1.0F - cool * 0.35F));
                int b = (int) ((color & 0xFF) * (1.0F - cool * 0.35F));
                int col = 0xFF000000 | (r << 16) | (g << 8) | b;
                VertexConsumer vc = buffers.getBuffer(RenderType.solid());
                if (basin) {
                    drawBox(poseStack, vc, moltenSprite(),
                            0.14F, 0.19F, 0.14F,
                            0.86F, 0.19F + 0.65F * fill, 0.86F,
                            col, cool > 0.6F ? packedLight : FULL_BRIGHT);
                } else {
                    float baseY = sandBox ? 0.752F : 1.005F;
                    drawBox(poseStack, vc, moltenSprite(),
                            0.22F, baseY, 0.22F,
                            0.78F, baseY + 0.075F * fill, 0.78F,
                            col, cool > 0.6F ? packedLight : FULL_BRIGHT);
                }
            }

            // 3. Render finished solidified output item resting cleanly on top!
            ItemStack out = be.outputItem();
            if (!out.isEmpty()) {
                poseStack.pushPose();
                if (basin) {
                    poseStack.translate(0.5, 0.535, 0.5);
                    poseStack.scale(1.35F, 1.35F, 1.35F);
                } else {
                    double itemY = sandBox ? 0.785 : (cast.isEmpty() ? 1.035 : 1.062);
                    poseStack.translate(0.5, itemY, 0.5);
                    poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90.0F));
                    poseStack.scale(0.80F, 0.80F, 0.80F);
                }
                itemRenderer.renderStatic(out, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffers, be.getLevel(), 0);
                poseStack.popPose();
            }
        }
    }
}
