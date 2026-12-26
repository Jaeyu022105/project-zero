package com.projectzero.client.sea.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.flight.WindField;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.sea.ship.ShipKind;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Draws a {@link ShipEntity}: hull, steering oar and a sail that fills with the wind; and keeps the sea out of the hull. */
public final class ShipRenderer extends EntityRenderer<ShipEntity> {
    static final ResourceLocation SHEET = ProjectZero.id("textures/entity/ship.png");

    public ShipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(ShipEntity ship) { return SHEET; }

    @Override
    public boolean shouldRender(ShipEntity ship, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(ship.getBoundingBoxForCulling());
    }

    @Override
    public void render(ShipEntity ship, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        // the keel may lie in dark water: the light is that over the deck
        int light = LevelRenderer.getLightColor(ship.level(), BlockPos.containing(ship.getX(), ship.getY() + ship.kind.side + 1.5, ship.getZ()));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotation((float) -ship.pitch(partial)));
        pose.mulPose(Axis.ZP.rotation((float) ship.roll(partial)));

        Vec3 w = WindField.direction(ship.level());
        float a = yaw * Mth.DEG_TO_RAD, across = (float) (w.x * Mth.cos(a) + w.z * Mth.sin(a)), along = (float) (-w.x * Mth.sin(a) + w.z * Mth.cos(a));
        // the yard is braced half way between the way she goes and the way it blows
        float brace = Mth.clamp((float) Math.atan2(across, Math.max(along, -0.2F)) * 0.5F, -0.65F, 0.65F);
        float gust = (float) WindField.gust(ship.level(), ship.getX(), ship.getZ(), partial);
        float fill = Mth.clamp(0.62F + 0.38F * along + 0.15F * gust, 0.25F, 1.1F);
        parts(ship.kind, pose, buffers, light, ship.sail(partial), ship.rudder(partial), brace, fill, ship.tickCount + partial);

        ShipMesh mesh = ShipMesh.of(ship.kind);
        VertexConsumer lid = buffers.getBuffer(RenderType.waterMask());
        Matrix4f m = pose.last().pose();
        for (int i = 0; i + 1 < mesh.mouth.length; i++) {
            float[] p = mesh.mouth[i], q = mesh.mouth[i + 1];
            // its face is up: only what is seen from above it is kept free of water
            lid.addVertex(m, -q[0], q[1], q[2]);
            lid.addVertex(m, q[0], q[1], q[2]);
            lid.addVertex(m, p[0], p[1], p[2]);
            lid.addVertex(m, -p[0], p[1], p[2]);
        }
        pose.popPose();
        super.render(ship, yaw, partial, pose, buffers, packedLight);
    }

    static void parts(ShipKind kind, PoseStack pose, MultiBufferSource buffers, int light, float sail, float rudder, float brace, float fill, float time) {
        ShipMesh mesh = ShipMesh.of(kind);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET));
        mesh.draw(pose, out, light);
        pose.pushPose();
        pose.translate(mesh.oarAt.x > 0 ? -mesh.oarAt.x : mesh.oarAt.x, mesh.oarAt.y, mesh.oarAt.z);
        pose.mulPose(Axis.YP.rotation(-rudder * 0.6F));
        mesh.drawOar(pose, out, light);
        pose.popPose();
        mesh.sail(pose, out, light, sail, brace, fill, time);
    }
}
