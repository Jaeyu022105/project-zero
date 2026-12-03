package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.association.board.BountyBoardBlock;
import com.projectzero.association.board.BountyBoardBlockEntity;
import com.projectzero.association.board.BountyRules;
import com.projectzero.association.board.PinnedNotice;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Renders free-pinned, slightly tilted paper notices with colored pins and rank markers onto
 * {@link BountyBoardBlock} panels (DESIGN-DOCUMENT.md §16c).
 * TODO(claude-art): swap notice/pin sprites via {@link BountyBoardArt}.
 */
public class BountyBoardRenderer implements BlockEntityRenderer<BountyBoardBlockEntity> {
    public BountyBoardRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(BountyBoardBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        List<PinnedNotice> notices = be.notices();
        if (notices.isEmpty()) return;

        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof BountyBoardBlock)) return;
        Direction facing = state.getValue(BountyBoardBlock.FACING);

        Level level = be.getLevel();
        int light = level != null
                ? LevelRenderer.getLightColor(level, be.getBlockPos().relative(facing))
                : packedLight;

        pose.pushPose();
        // Rotate around block center so local space matches facing == NORTH (front face at z = 15/16 facing -Z).
        pose.translate(0.5, 0.5, 0.5);
        float yRot = switch (facing) {
            case NORTH -> 0.0F;
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        pose.mulPose(Axis.YP.rotationDegrees(yRot));
        pose.translate(-0.5, -0.5, -0.5);

        float half = (BountyRules.NOTICE_SIZE * 0.5F) / 16.0F;

        // Pass 1: paper quads (never interleave two RenderType buffers from MultiBufferSource).
        VertexConsumer paperBuf = buffers.getBuffer(RenderType.entityCutoutNoCull(BountyBoardArt.NOTICE_ATLAS));
        for (int i = 0; i < notices.size(); i++) {
            PinnedNotice n = notices.get(i);
            QuestTemplate q = QuestService.byId(n.questId());
            float[] uv = BountyBoardArt.noticeUv(q == null ? null : q.type());

            float cx = 1.0F - (n.u() / 16.0F);
            float cy = n.v() / 16.0F;
            float cz = (15.0F / 16.0F) - 0.012F - (i * 0.002F);

            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.mulPose(Axis.ZP.rotationDegrees(n.tiltDeg()));
            drawQuad(paperBuf, pose.last(),
                    half, half, 0.0F,
                    -half, half, 0.0F,
                    -half, -half, 0.0F,
                    half, -half, 0.0F,
                    uv[0], uv[1], uv[2], uv[3],
                    0xFFFFFFFF, light);
            pose.popPose();
        }

        // Pass 2: rank corner markers and colored pin heads.
        VertexConsumer solidBuf = buffers.getBuffer(RenderType.entitySolid(BountyBoardArt.SOLID_WHITE));
        for (int i = 0; i < notices.size(); i++) {
            PinnedNotice n = notices.get(i);
            QuestTemplate q = QuestService.byId(n.questId());

            float cx = 1.0F - (n.u() / 16.0F);
            float cy = n.v() / 16.0F;
            float cz = (15.0F / 16.0F) - 0.012F - (i * 0.002F);

            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.mulPose(Axis.ZP.rotationDegrees(n.tiltDeg()));

            if (q != null) {
                int rankArgb = BountyBoardArt.rankColor(q.minimumRank());
                float bx0 = -half + 0.03F;
                float bx1 = -half + 0.105F;
                float by0 = -half + 0.03F;
                float by1 = -half + 0.105F;
                drawQuad(solidBuf, pose.last(),
                        bx1, by1, -0.003F,
                        bx0, by1, -0.003F,
                        bx0, by0, -0.003F,
                        bx1, by0, -0.003F,
                        0.0F, 0.0F, 1.0F, 1.0F,
                        rankArgb, light);
            }

            int pinArgb = BountyBoardArt.pinColor(n.pinColor());
            float pr = 0.035F;
            float py = half - 0.05F;
            drawQuad(solidBuf, pose.last(),
                    pr, py + pr, -0.006F,
                    -pr, py + pr, -0.006F,
                    -pr, py - pr, -0.006F,
                    pr, py - pr, -0.006F,
                    0.0F, 0.0F, 1.0F, 1.0F,
                    pinArgb, light);

            pose.popPose();
        }

        pose.popPose();
    }

    private static void drawQuad(VertexConsumer buf, PoseStack.Pose mat,
                                 float x0, float y0, float z0,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float x3, float y3, float z3,
                                 float u0, float v0, float u1, float v1,
                                 int argb, int light) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        buf.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, -1.0F);
        buf.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, -1.0F);
        buf.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, -1.0F);
        buf.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(u0, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, -1.0F);
    }
}
