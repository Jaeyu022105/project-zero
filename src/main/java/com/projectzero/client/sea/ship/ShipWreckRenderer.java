package com.projectzero.client.sea.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.sea.ship.ShipKind;
import com.projectzero.sea.ship.ShipPiece;
import com.projectzero.sea.ship.ShipWreckEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws a piece of a broken ship: her own planks, turned the way they lie on the water. */
public final class ShipWreckRenderer extends EntityRenderer<ShipWreckEntity> {
    public ShipWreckRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override public ResourceLocation getTextureLocation(ShipWreckEntity e) { return ShipRenderer.SHEET; }

    @Override
    public void render(ShipWreckEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        ShipPiece piece = e.piece();
        ShipKind kind = e.kind();
        ShipMesh mesh = ShipMesh.of(kind);
        int light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX(), e.getY() + 1.2, e.getZ()));
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(ShipRenderer.SHEET));
        pose.pushPose();
        pose.translate(0, e.getBbHeight() * 0.5, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        float end = e.onEnd(partial);
        pose.mulPose(Axis.XP.rotation(-e.pitch(partial) - (piece == ShipPiece.STERN ? -1 : 1) * end * 1.25F));
        pose.mulPose(Axis.ZP.rotation(e.roll(partial)));
        Vec3 m = piece.middle(kind);
        switch (piece) {
            case PLANK, BARREL -> ShipMesh.drawLoose(piece, kind == ShipKind.LONGSHIP, pose, out, light);
            case MAST -> {
                // lying down, the sail spread on the water behind it
                pose.mulPose(Axis.XP.rotation(Mth.HALF_PI * 0.97F));
                pose.translate(-m.x, -m.y, -m.z);
                mesh.drawPiece(piece, pose, out, light);
                mesh.sail(pose, out, light, 0.85F, 0F, 0.12F, e.tickCount + partial);
            }
            // the sides of the hull fall outward until they lie nearly flat, and make a raft
            case AFT_LEFT, FORE_LEFT, AFT_RIGHT, FORE_RIGHT -> {
                pose.mulPose(Axis.ZP.rotation((piece == ShipPiece.AFT_LEFT || piece == ShipPiece.FORE_LEFT ? -1 : 1) * 0.42F));
                pose.translate(-m.x, -m.y, -m.z);
                mesh.drawPiece(piece, pose, out, light);
            }
            default -> {
                pose.mulPose(Axis.ZP.rotation((piece == ShipPiece.BOW ? 1 : -1) * 0.3F));
                pose.translate(-m.x, -m.y, -m.z);
                mesh.drawPiece(piece, pose, out, light);
            }
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, packedLight);
    }
}
