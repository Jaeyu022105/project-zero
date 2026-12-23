package com.projectzero.client.magic.glyph;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.combat.enemy.glyph.EnemyGlyph;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Magic circles threaded on a monster's weapon, hand or lantern (DESIGN-DOCUMENT §38). It asks the posed model where
 * the part is, so the circle follows every swing. The part's longest side is the axis; {@code along} runs from the end
 * at the grip to the tip.
 */
public class GlyphWeaponLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final GlyphBatch BATCH = new GlyphBatch();

    public GlyphWeaponLayer(LivingEntityRenderer<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch) {
        boolean any = false;
        for (ClientGlyphs.Cast c : ClientGlyphs.casts()) {
            if (c.m.entity() != e.getId()) continue;
            for (EnemyGlyph g : c.m.glyphs()) {
                if (g.at() != EnemyGlyph.At.WEAPON) continue;
                GlyphRenderer.Phase p = GlyphRenderer.Phase.of(c, g, partial);
                if (p == null) continue;
                Socket s = find(getParentModel(), pose, g.part());
                if (s == null) continue;
                draw(c, g, p, s);
                any = true;
            }
        }
        if (any) BATCH.flush(buffers);
    }

    private static void draw(ClientGlyphs.Cast c, EnemyGlyph g, GlyphRenderer.Phase p, Socket s) {
        GlyphBatch.Art art = GlyphBatch.art(g.style().isEmpty() ? c.m.look().style() : g.style());
        PoseStack at = new PoseStack();
        at.mulPose(s.frame);
        for (int i = 0; i < g.count(); i++) {
            // The rings run up the weapon while it is raised and shoot off its tip when it strikes.
            float run = g.along() - i * g.dist() / Math.max(0.1F, s.length) - (1F - p.grow()) * 0.5F, fling = p.out() > 0F ? p.out() * 1.4F : 0F;
            at.pushPose();
            at.translate(0, 0, s.length * run + fling);
            at.mulPose(Axis.XP.rotationDegrees(g.tilt()));
            float r = g.radius() * p.swell() * (1F - 0.16F * i), b = p.bright();
            int core = c.m.look().core(), edge = c.m.look().edge();
            if (r < 0.8F) BATCH.sign(art, at, r, p.t() * (i % 2 == 0 ? 5F : -5F), Mth.clamp(p.grow() * 1.5F - i * 0.2F, 0F, 1F), p.shatter(), core, edge, b);
            else BATCH.circle(art, at, r, p.t() * (i % 2 == 0 ? 2F : -2F), Mth.clamp(p.grow() * 1.5F - i * 0.2F, 0F, 1F), p.charge(), 0F, 0F, p.shatter(), core, edge, b);
            at.popPose();
        }
    }

    /** A frame at the grip end of a part, its z axis along the part, unscaled, and how long the part is in blocks. */
    private record Socket(Matrix4f frame, float length) {}

    private static @Nullable Socket find(EntityModel<?> model, PoseStack pose, String part) {
        float[] lo = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE}, hi = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        Matrix4f[] found = new Matrix4f[1];
        ModelPart.Visitor visit = (p, path, index, cube) -> {
            if (!path.endsWith("/" + part) && !path.equals(part)) return;
            found[0] = new Matrix4f(p.pose());
            lo[0] = Math.min(lo[0], cube.minX); lo[1] = Math.min(lo[1], cube.minY); lo[2] = Math.min(lo[2], cube.minZ);
            hi[0] = Math.max(hi[0], cube.maxX); hi[1] = Math.max(hi[1], cube.maxY); hi[2] = Math.max(hi[2], cube.maxZ);
        };
        if (model instanceof HierarchicalModel<?> h) h.root().visit(pose, visit);
        else if (model instanceof HumanoidModel<?> h) {
            ModelPart arm = part.endsWith("_l") ? h.leftArm : h.rightArm;
            PoseStack at = new PoseStack();
            at.mulPose(pose.last().pose());
            arm.visit(at, (p, path, index, cube) -> {
                if (path.isEmpty()) visit.visit(p, part, index, cube);
            });
        }
        if (found[0] == null) return null;
        int axis = 0;
        for (int i = 1; i < 3; i++) if (hi[i] - lo[i] > hi[axis] - lo[axis]) axis = i;
        boolean forward = Math.abs(hi[axis]) >= Math.abs(lo[axis]);                       // the tip is the end farther from the joint
        float[] grip = new float[3], tip = new float[3];
        for (int i = 0; i < 3; i++) grip[i] = tip[i] = (lo[i] + hi[i]) / 2;
        grip[axis] = forward ? lo[axis] : hi[axis];
        tip[axis] = forward ? hi[axis] : lo[axis];
        Vector3f a = found[0].transformPosition(grip[0] / 16F, grip[1] / 16F, grip[2] / 16F, new Vector3f());
        Vector3f b = found[0].transformPosition(tip[0] / 16F, tip[1] / 16F, tip[2] / 16F, new Vector3f());
        Vector3f d = b.sub(a, new Vector3f());
        float length = d.length();
        if (length < 1.0E-4F) return null;
        return new Socket(new Matrix4f().translation(a).rotate(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), d.div(length))), length);
    }
}
