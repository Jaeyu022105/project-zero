package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.nithrak.NithrakEntity;
import com.projectzero.mobs.nithrak.NithrakRules;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Draws Nithrak, the Root-Gnawer (DESIGN-DOCUMENT §22e) from the pieces in {@link NithrakRig}: the head, body links
 * of three kinds in turn, a pair of digging claws and the crystal mace. The world hides whatever is underground.
 * The violet in its veins beats slowly, faster in later phases, and flares before a strike.
 */
public class NithrakRenderer extends EntityRenderer<NithrakEntity> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/nithrak.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/nithrak_glow.png");
    private static final float SCALE = NithrakRules.PX * 16F;
    private static final String[] SIDES = {"left", "right"};

    private final ModelPart headRoot, head, jaw, clawRoot, tailRoot;
    private final ModelPart[] bodies;
    private final ModelPart[][] beard = new ModelPart[NithrakRig.BEARDS][NithrakRig.BEARD_LINKS];
    private final ModelPart[] arms = new ModelPart[2], fores = new ModelPart[2], palms = new ModelPart[2];

    public NithrakRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
        headRoot = ctx.bakeLayer(NithrakRig.HEAD);
        head = headRoot.getChild("head");
        jaw = head.getChild("jaw");
        for (int b = 0; b < beard.length; b++) {
            ModelPart p = jaw;
            for (int k = 0; k < beard[b].length; k++) beard[b][k] = p = p.getChild("beard" + b + "_" + k);
        }
        bodies = new ModelPart[]{ctx.bakeLayer(NithrakRig.BODY0), ctx.bakeLayer(NithrakRig.BODY1), ctx.bakeLayer(NithrakRig.BODY2)};
        clawRoot = ctx.bakeLayer(NithrakRig.CLAW);
        for (int s = 0; s < 2; s++) {
            arms[s] = clawRoot.getChild(SIDES[s] + "_arm");
            fores[s] = arms[s].getChild(SIDES[s] + "_fore");
            palms[s] = fores[s].getChild(SIDES[s] + "_palm");
        }
        tailRoot = ctx.bakeLayer(NithrakRig.TAIL);
    }

    @Override
    public ResourceLocation getTextureLocation(NithrakEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(NithrakEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial;
        poseHead(e, age, partial);
        poseClaws(e, age);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0F), OverlayTexture.v(e.hurtTime > 0));
        drawAll(e, partial, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay, -1, false);
        if (!e.isDeadOrDying()) {
            boolean flare = e.syncedAttackPhase() == EnemyAttackPhase.SIGNAL || e.syncedAttackPhase() == EnemyAttackPhase.TRANSITION;
            float beat = flare ? 1F : 0.55F + 0.30F * Mth.sin(age * (0.06F + 0.05F * e.bossPhase()));
            int v = Mth.clamp((int) (beat * 255), 0, 255);
            drawAll(e, partial, pose, buffers.getBuffer(GlowType.of(GLOW)), light, OverlayTexture.NO_OVERLAY, 0xFF000000 | v << 16 | v << 8 | v, true);
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    /** One pass over the whole body, skin or glow. */
    private void drawAll(NithrakEntity e, float partial, PoseStack pose, VertexConsumer out, int light, int overlay, int color, boolean glow) {
        Vec3 origin = e.getPosition(partial), ahead = e.headCentre(partial);
        Vec3 dir = Vec3.directionFromRotation(Mth.lerp(partial, e.xRotO, e.getXRot()), Mth.rotLerp(partial, e.yRotO, e.getYRot()));
        // dying: it falls apart from the tail forward
        int shown = !e.isDeadOrDying() ? NithrakRules.LINKS
                : Mth.clamp((int) (NithrakRules.LINKS * (1F - (e.deathTime + partial) / (NithrakRules.DEATH_TICKS * 0.85F))), 0, NithrakRules.LINKS);
        Vec3 up = upright(dir, new Vec3(0, 1, 0), 1.0);
        if (e.deathTime < NithrakRules.DEATH_TICKS * 0.9F) {
            place(pose, ahead.subtract(origin), dir, up, 1F, 1F);
            headRoot.render(pose, out, glow ? LightTexture.FULL_BRIGHT : lightAt(e, ahead, light), overlay, color);
            pose.popPose();
        }
        for (int i = 0; i <= shown; i++) {
            Vec3 at = e.link(i, partial);
            Vec3 d = ahead.subtract(at);
            if (d.lengthSqr() > 1.0E-6) dir = d.normalize();
            up = upright(dir, up, 0.22);
            int lit = glow ? LightTexture.FULL_BRIGHT : lightAt(e, at, light);
            boolean last = i == NithrakRules.LINKS;
            float girth = NithrakRules.girth(Math.min(i, NithrakRules.LINKS - 1));
            place(pose, at.subtract(origin), dir, up, last ? girth * 1.15F : girth, last ? 0.8F : NithrakRules.stretch(i));
            (last ? tailRoot : bodies[i % 3]).render(pose, out, lit, overlay, color);
            if (i == NithrakRules.CLAWS) clawRoot.render(pose, out, lit, overlay, color);
            pose.popPose();
            ahead = at;
        }
    }

    // ---------------------------------------------------------------- placing

    /** {@code up} made square to {@code dir}, eased toward the sky by {@code ease} (less when flying straight up or down). */
    private static Vec3 upright(Vec3 dir, Vec3 up, double ease) {
        Vec3 u = up.subtract(dir.scale(up.dot(dir)));
        Vec3 sky = new Vec3(-dir.x * dir.y, 1 - dir.y * dir.y, -dir.z * dir.y);   // world up, square to dir
        double level = sky.length();
        if (level > 0.05) {
            // near-level parts right themselves fast; a hanging or climbing part keeps the up it was given
            u = u.normalize().scale(1 - ease * level).add(sky.scale(ease));
        }
        if (u.lengthSqr() < 1.0E-5) u = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0).subtract(dir.scale(dir.x)) : sky;
        return u.normalize();
    }

    /** Pushes a pose at {@code off} (blocks from the entity) with the model's nose (-z) along {@code dir} and -y along {@code up}. */
    private static void place(PoseStack pose, Vec3 off, Vec3 dir, Vec3 up, float girth, float length) {
        Vec3 left = up.cross(dir).normalize();
        Matrix3f m = new Matrix3f(
                (float) left.x, (float) left.y, (float) left.z,
                (float) -up.x, (float) -up.y, (float) -up.z,
                (float) -dir.x, (float) -dir.y, (float) -dir.z);
        pose.pushPose();
        pose.translate(off.x, off.y, off.z);
        pose.mulPose(new Quaternionf().setFromNormalized(m));
        pose.scale(SCALE * girth, SCALE * girth, SCALE * length);
    }

    /** Each piece is lit where it is; a piece half in the floor takes the light of the air just above. */
    private static int lightAt(NithrakEntity e, Vec3 at, int fallback) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        if (!e.level().isLoaded(p)) return fallback;
        for (int up = 0; up < 6; up++, p.move(0, 1, 0)) {
            if (!e.level().getBlockState(p).isSolidRender(e.level(), p)) return LevelRenderer.getLightColor(e.level(), p);
        }
        return fallback;
    }

    // ---------------------------------------------------------------- posing

    private void poseHead(NithrakEntity e, float age, float partial) {
        CreatureLife.eyes(headRoot, e, age, 0);
        jaw.resetPose();
        jaw.xRot += e.jawOpen(partial) * 0.72F + 0.03F * Mth.sin(age * 0.06F);
        for (int b = 0; b < beard.length; b++) {
            for (int k = 0; k < beard[b].length; k++) {
                ModelPart p = beard[b][k];
                p.resetPose();
                p.xRot += 0.10F * Mth.sin(age * 0.11F + b * 1.3F - k * 0.8F) - e.swayPitch(k, partial) * Mth.DEG_TO_RAD * 0.5F;
                p.zRot += 0.08F * Mth.sin(age * 0.09F + b * 2.1F - k * 0.7F) + e.swayYaw(k, partial) * Mth.DEG_TO_RAD * 0.5F;
            }
        }
    }

    /** The claws dig in turn while it moves and brace against the root when it is caught. */
    private void poseClaws(NithrakEntity e, float age) {
        boolean caught = e.isCaught();
        for (int s = 0; s < 2; s++) {
            float sgn = s == 0 ? 1F : -1F;
            float dig = caught ? 0.25F * Mth.sin(age * 0.8F) : Mth.sin(age * 0.24F + (s == 0 ? 0F : Mth.PI));
            arms[s].resetPose();
            fores[s].resetPose();
            palms[s].resetPose();
            arms[s].x = sgn * 9.5F;
            arms[s].y = 2.5F;
            arms[s].xRot = (caught ? -0.9F : -0.35F) + 0.55F * dig;
            arms[s].zRot = -sgn * 0.62F;
            fores[s].xRot = -0.55F - 0.35F * dig;
            fores[s].zRot = sgn * 0.45F;
            palms[s].xRot = 0.55F + 0.40F * dig;
        }
    }
}
