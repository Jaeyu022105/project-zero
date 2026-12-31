package com.projectzero.client.wave;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.gates.red.mob.Hung;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** A wave mob that hangs from cables (§28b): draws the model, then a square cable for each {@link Hung.Strand}. */
public class HungRenderer<T extends Mob & WaveAnimated> extends WaveRenderer<T> {
    private static final ResourceLocation CABLE = ProjectZero.id("textures/block/hung_cable.png");

    public HungRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String id, WaveRig rig, float shadow, float scale, boolean alt) {
        super(ctx, layer, id, rig, shadow, scale, alt);
    }

    @Override
    public void render(T e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        if (!(e instanceof Hung h)) return;
        Vec3 at = e.getPosition(partial);
        VertexConsumer out = null;
        for (Hung.Strand s : h.strands(partial)) {
            if (out == null) out = buffers.getBuffer(RenderType.entityCutoutNoCull(CABLE));
            cable(pose, out, s.from().subtract(at), s.to().subtract(at), s.width() * 0.5F, light);
        }
    }

    private static void cable(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, float w, int light) {
        Vec3 d = b.subtract(a), n = d.normalize();
        Vec3 u = n.cross(Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(w), v = n.cross(u).normalize().scale(w);
        Vec3[] ring = {u.add(v), u.subtract(v), u.scale(-1).subtract(v), v.subtract(u)};
        int parts = Mth.ceil(d.length() / 4);
        for (int p = 0; p < parts; p++) {
            Vec3 lo = a.add(d.scale(p / (double) parts)), hi = a.add(d.scale((p + 1) / (double) parts));
            for (int i = 0; i < 4; i++) {
                Vec3 k0 = ring[i], k1 = ring[(i + 1) % 4], face = k0.add(k1).normalize();
                float u0 = 6.5F / 16, u1 = 9.5F / 16;
                corner(pose, out, lo.add(k0), u0, 4, face, light);
                corner(pose, out, lo.add(k1), u1, 4, face, light);
                corner(pose, out, hi.add(k1), u1, 0, face, light);
                corner(pose, out, hi.add(k0), u0, 0, face, light);
            }
        }
    }

    private static void corner(PoseStack pose, VertexConsumer out, Vec3 p, float u, float v, Vec3 n, int light) {
        out.addVertex(pose.last(), (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), (float) n.x, (float) n.y, (float) n.z);
    }
}
