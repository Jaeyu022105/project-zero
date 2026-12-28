package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.rainmane.RainmaneEntity;
import com.projectzero.mobs.rainmane.RainmaneRules;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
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
 * Draws Rainmane, the Sky River (DESIGN-DOCUMENT §26g) from the pieces in {@link RainmaneRig}: the head, every body
 * link pointing at the one ahead of it, two pairs of clawed legs, the flame plume and the pearl under its chin.
 *
 * <p>Each link's "up" is carried over from the link ahead and eased back toward the sky, so the back stays on top
 * in level flight and the body does not flip when it climbs straight up or loops. Hair, whiskers, legs and plume
 * lag through the entity's spring chains, with a slow wave on top.
 */
public class RainmaneRenderer extends EntityRenderer<RainmaneEntity> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/rainmane.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/rainmane_glow.png");
    private static final float SCALE = RainmaneRules.PX * 16F;
    private static final String[] SIDES = {"left", "right"};

    private final ModelPart headRoot, head, jaw, tongue, beard;
    private final ModelPart[][] whiskers = new ModelPart[2][RainmaneRig.WHISKER_LINKS];
    private final ModelPart[][][] mane = new ModelPart[2][RainmaneRig.MANE_ROWS][5];
    private final ModelPart[] maneTop = new ModelPart[RainmaneRig.MANE_ROWS];
    private final ModelPart[] brows = new ModelPart[2], ears = new ModelPart[2], jawLocks = new ModelPart[2];
    private final ModelPart bodyRoot, fin, legRoot, tailRoot, pearlRoot, pearl;
    private final ModelPart[] pearlFlames = new ModelPart[4];
    private final ModelPart[] plume = new ModelPart[RainmaneRig.PLUME_LINKS];
    private final Leg[] legs = new Leg[2];

    private static final class Leg {
        final ModelPart upper, lower, foot, elbowA, elbowB;
        final ModelPart[] toes = new ModelPart[5], claws = new ModelPart[5], tips = new ModelPart[5];

        Leg(ModelPart root, String side) {
            upper = root.getChild(side + "_upper");
            lower = upper.getChild(side + "_lower");
            foot = lower.getChild(side + "_foot");
            elbowA = upper.getChild(side + "_elbow_a");
            elbowB = upper.getChild(side + "_elbow_b");
            for (int k = 0; k < 5; k++) {
                toes[k] = foot.getChild(side + "_toe" + k);
                claws[k] = toes[k].getChild(side + "_claw" + k);
                tips[k] = claws[k].getChild(side + "_clawtip" + k);
            }
        }
    }

    public RainmaneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
        headRoot = ctx.bakeLayer(RainmaneRig.HEAD);
        head = headRoot.getChild("head");
        jaw = head.getChild("jaw");
        tongue = jaw.getChild("tongue");
        beard = jaw.getChild("beard");
        for (int s = 0; s < 2; s++) {
            String side = SIDES[s];
            ModelPart p = head;
            for (int k = 0; k < RainmaneRig.WHISKER_LINKS; k++) whiskers[s][k] = p = p.getChild(side + "_whisker" + k);
            for (int r = 0; r < RainmaneRig.MANE_ROWS; r++) {
                for (int k = 0; k < 5; k++) mane[s][r][k] = head.getChild(side + "_mane" + r + "_" + k);
            }
            brows[s] = head.getChild(side + "_brow");
            ears[s] = head.getChild(side + "_ear");
            jawLocks[s] = jaw.getChild(side + "_jaw_lock");
        }
        for (int r = 0; r < maneTop.length; r++) maneTop[r] = head.getChild("mane_top" + r);
        bodyRoot = ctx.bakeLayer(RainmaneRig.BODY);
        fin = bodyRoot.getChild("link").getChild("fin");
        legRoot = ctx.bakeLayer(RainmaneRig.LEG);
        for (int s = 0; s < 2; s++) legs[s] = new Leg(legRoot, SIDES[s]);
        tailRoot = ctx.bakeLayer(RainmaneRig.TAIL);
        ModelPart p = tailRoot.getChild("tip");
        for (int k = 0; k < plume.length; k++) plume[k] = p = p.getChild("plume" + k);
        pearlRoot = ctx.bakeLayer(RainmaneRig.PEARL);
        pearl = pearlRoot.getChild("pearl");
        for (int k = 0; k < pearlFlames.length; k++) pearlFlames[k] = pearlRoot.getChild("flame" + k);
    }

    @Override
    public ResourceLocation getTextureLocation(RainmaneEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(RainmaneEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial;
        Vec3 origin = e.getPosition(partial);
        Vec3 headAt = e.headCentre(partial);
        Vec3 nose = Vec3.directionFromRotation(Mth.lerp(partial, e.xRotO, e.getXRot()), Mth.rotLerp(partial, e.yRotO, e.getYRot()));
        boolean red = e.hurtTime > 0;
        int overlay = OverlayTexture.pack(OverlayTexture.u(0F), OverlayTexture.v(red));
        // dying: it dissolves into rain from the tail forward
        int shown = e.isDeadOrDying()
                ? Mth.clamp((int) (RainmaneRules.LINKS * (1F - (e.deathTime + partial) / (RainmaneRules.DEATH_TICKS * 0.85F))), 0, RainmaneRules.LINKS)
                : RainmaneRules.LINKS;

        // ---- skin pass: fetch one buffer and finish with it before the glow pass fetches the next
        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        poseHead(e, age, partial);
        Vec3 up = upright(nose, new Vec3(0, 1, 0), 1.0);
        if (e.deathTime < RainmaneRules.DEATH_TICKS * 0.9F) {
            place(pose, headAt.subtract(origin), nose, up, 1F, 1F);
            headRoot.render(pose, skin, lightAt(e, headAt, light), overlay);
            pose.popPose();
        }

        Vec3 ahead = headAt;
        Vec3 dir = nose;
        for (int i = 0; i <= shown && i <= RainmaneRules.LINKS; i++) {
            Vec3 at = e.link(i, partial);
            Vec3 d = ahead.subtract(at);
            if (d.lengthSqr() > 1.0E-6) dir = d.normalize();
            up = upright(dir, up, 0.22);
            int lit = lightAt(e, at, light);
            if (i == RainmaneRules.LINKS) {
                posePlume(e, age, partial);
                float g = RainmaneRules.girth(i - 1) * 1.9F;
                place(pose, at.subtract(origin), dir, up, g, 0.85F);
                tailRoot.render(pose, skin, lit, overlay);
                pose.popPose();
                break;
            }
            float girth = RainmaneRules.girth(i);
            // the flame fin leans with the wave and is tallest over the shoulders
            fin.resetPose();
            fin.xRot += 0.10F * Mth.sin(age * 0.16F - i * 0.5F);
            fin.zRot += 0.16F * Mth.sin(age * 0.11F - i * 0.4F);
            place(pose, at.subtract(origin), dir, up, girth, RainmaneRules.stretch(i));
            bodyRoot.render(pose, skin, lit, overlay);
            pose.popPose();
            if (i == RainmaneRules.FRONT_LEGS || i == RainmaneRules.HIND_LEGS) {
                boolean front = i == RainmaneRules.FRONT_LEGS;
                poseLegs(e, age, partial, front);
                place(pose, at.subtract(origin), dir, up, front ? 1.0F : 1.06F, front ? 1.0F : 1.06F);
                legRoot.render(pose, skin, lit, overlay);
                pose.popPose();
            }
            ahead = at;
        }

        // ---- glow pass: eyes and the pearl
        if (!e.isDeadOrDying()) {
            Vec3 headUp = upright(nose, new Vec3(0, 1, 0), 1.0);
            Vec3 pearlAt = headAt.add(nose.scale(1.6)).subtract(headUp.scale(3.1 + 0.18 * Mth.sin(age * 0.09F)));
            float pulse = 1F + 0.10F * Mth.sin(age * 0.14F) + 0.45F * e.jawOpen(partial);
            pearl.resetPose();
            pearl.zRot = age * 0.05F;
            for (int k = 0; k < pearlFlames.length; k++) {
                pearlFlames[k].resetPose();
                pearlFlames[k].xRot += 0.16F * Mth.sin(age * 0.31F + k * 1.9F);
                pearlFlames[k].zScale = 1F + 0.22F * Mth.sin(age * 0.23F + k * 1.3F);
            }
            place(pose, pearlAt.subtract(origin), nose, headUp, 0.8F * pulse, 0.8F * pulse);
            pearlRoot.render(pose, skin, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            VertexConsumer glow = buffers.getBuffer(GlowType.of(GLOW));
            pearlRoot.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            place(pose, headAt.subtract(origin), nose, headUp, 1.002F, 1.002F);
            headRoot.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            if ("river_breath".equals(e.syncedAttackId()) && e.syncedAttackPhase() == EnemyAttackPhase.STRIKE) {
                drawBreath(e, headAt.add(nose.scale(RainmaneRules.MOUTH_FORWARD)).subtract(headUp.scale(0.4)), origin, partial, pose, buffers);
            }
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    /** The river: a bright core of water in a wide pale sheath, scrolling from the mouth to where it lands. */
    private void drawBreath(RainmaneEntity e, Vec3 from, Vec3 origin, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 d = e.aim().subtract(from);
        double len = d.length();
        if (len < 1.0) return;
        Vec3 n = d.scale(1.0 / len);
        int height = Mth.ceil(len);
        float grow = Mth.clamp((e.syncedPhaseTick() + partial) / 4F, 0.15F, 1F);
        pose.pushPose();
        pose.translate(from.x - origin.x, from.y - origin.y, from.z - origin.z);
        pose.mulPose(new Quaternionf().rotationTo(0F, 1F, 0F, (float) n.x, (float) n.y, (float) n.z));
        pose.scale(1F, (float) (len / height), 1F);
        pose.translate(-0.5, 0, -0.5);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, -1.6F, e.level().getGameTime() * 6,
                0, height, 0xFFBDEBFF, 0.55F * grow, 1.15F * grow);
        pose.popPose();
    }

    // ---------------------------------------------------------------- placing

    /** {@code up} made square to {@code dir}, eased toward the sky by {@code ease} (less when flying straight up or down). */
    static Vec3 upright(Vec3 dir, Vec3 up, double ease) {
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

    /** A 64-block body crosses light and shade, so each piece is lit where it is. */
    private static int lightAt(RainmaneEntity e, Vec3 at, int fallback) {
        BlockPos p = BlockPos.containing(at);
        return e.level().isLoaded(p) && !e.level().getBlockState(p).isSolidRender(e.level(), p)
                ? LevelRenderer.getLightColor(e.level(), p) : fallback;
    }

    // ---------------------------------------------------------------- posing

    private void poseHead(RainmaneEntity e, float age, float partial) {
        float open = e.jawOpen(partial);
        float fast = (float) Math.min(1.0, e.flightSpeed());
        CreatureLife.eyes(headRoot, e, age, 0);
        jaw.resetPose();
        jaw.xRot += open * 0.62F + 0.05F * Mth.sin(age * 0.05F);
        tongue.resetPose();
        tongue.xRot += -open * 0.22F + 0.05F * Mth.sin(age * 0.3F) * open;
        beard.resetPose();
        beard.xRot += 0.10F * Mth.sin(age * 0.10F) + 0.75F * fast + rad(e.swayPitch(2, partial)) * 0.5F;
        beard.yRot += rad(e.swayYaw(2, partial)) * 0.5F;
        for (int s = 0; s < 2; s++) {
            float sgn = s == 0 ? 1F : -1F;
            for (int k = 0; k < whiskers[s].length; k++) {
                ModelPart w = whiskers[s][k];
                w.resetPose();
                float grow = 0.45F + k * 0.09F;
                w.yRot += rad(e.swayYaw(k + 2, partial)) * 0.18F + 0.15F * grow * Mth.sin(age * 0.12F - k * 0.75F) * sgn
                        - sgn * fast * (k == 0 ? 0.40F : 0.012F);
                w.xRot += rad(e.swayPitch(k + 2, partial)) * -0.18F + 0.17F * grow * Mth.sin(age * 0.10F - k * 0.7F + s * 1.1F);
            }
            for (int r = 0; r < mane[s].length; r++) {
                for (int k = 0; k < 5; k++) {
                    hair(e, mane[s][r][k], age, partial, k * 0.9F + r * 1.7F + s * 2.3F, fast);
                }
            }
            hair(e, brows[s], age, partial, s * 1.5F, fast * 0.5F);
            hair(e, jawLocks[s], age, partial, 4F + s, fast);
            ears[s].resetPose();
            ears[s].yRot += sgn * (0.10F * Mth.sin(age * 0.07F) - 0.35F * open - 0.25F * fast);
        }
        for (int r = 0; r < maneTop.length; r++) hair(e, maneTop[r], age, partial, 6F + r, fast);
    }

    /** A lock of hair: flares at rest, lies flat with speed, whips behind turns. */
    private static void hair(RainmaneEntity e, ModelPart p, float age, float partial, float seed, float fast) {
        p.resetPose();
        p.xRot = p.xRot * (1F - 0.45F * fast) + 0.09F * Mth.sin(age * 0.13F + seed) - rad(e.swayPitch(1, partial)) * 0.35F;
        p.yRot = p.yRot * (1F - 0.45F * fast) + 0.08F * Mth.sin(age * 0.11F + seed * 1.6F) + rad(e.swayYaw(1, partial)) * 0.35F;
    }

    private void posePlume(RainmaneEntity e, float age, float partial) {
        for (int k = 0; k < plume.length; k++) {
            plume[k].resetPose();
            plume[k].yRot += 0.20F * Mth.sin(age * 0.15F - k * 0.8F);
            plume[k].xRot += 0.17F * Mth.sin(age * 0.12F - k * 0.7F + 0.9F);
        }
    }

    /**
     * Legs: swept back and paddling in flight, lowered as if to stand when it slows, thrown forward with the claws
     * spread for a rake, then the claws close as they come through.
     */
    private void poseLegs(RainmaneEntity e, float age, float partial, boolean front) {
        float reach = e.clawReach(partial) * (front ? 1F : 0.85F);
        float fast = Mth.clamp((float) e.flightSpeed() * 1.7F, 0F, 1F);
        float lag = rad(e.legSwing(partial));
        boolean strike = "claw_rake".equals(e.syncedAttackId()) && e.syncedAttackPhase() == EnemyAttackPhase.STRIKE;
        float close = strike ? 0.5F + 0.5F * Mth.sin((e.syncedPhaseTick() + partial) * 0.55F + (front ? 0F : 2F)) : 0F;
        for (int s = 0; s < 2; s++) {
            Leg l = legs[s];
            float sgn = s == 0 ? 1F : -1F;
            float paddle = Mth.sin(age * 0.11F + (s == 0 ? 0F : Mth.PI) + (front ? 0F : 1.2F));
            l.upper.resetPose();
            l.lower.resetPose();
            l.foot.resetPose();
            l.upper.x = sgn * 8.2F;
            l.upper.y = 4.5F;
            // +x turns a hanging leg back toward the tail
            float upper = Mth.lerp(fast, 0.25F, 0.95F) + 0.22F * paddle + lag * 0.8F;
            float lower = Mth.lerp(fast, -0.55F, 0.35F) + 0.20F * Mth.sin(age * 0.11F + (s == 0 ? -0.8F : Mth.PI - 0.8F)) + lag * 0.5F;
            float foot = Mth.lerp(fast, 0.35F, 0.85F) + 0.12F * paddle;
            l.upper.xRot = Mth.lerp(reach, upper, -0.55F + close * 0.75F);
            l.lower.xRot = Mth.lerp(reach, lower, -0.35F + close * 0.25F);
            l.foot.xRot = Mth.lerp(reach, foot, -0.35F + close * 0.9F);
            l.upper.zRot = -sgn * Mth.lerp(reach, 0.42F, 0.30F);
            l.lower.zRot = sgn * 0.22F;
            for (int k = 0; k < 5; k++) {
                float curl = Mth.lerp(reach, 0.32F + 0.10F * Mth.sin(age * 0.09F + k), -0.30F + close * 0.95F);
                l.toes[k].resetPose();
                l.claws[k].resetPose();
                l.tips[k].resetPose();
                l.toes[k].xRot += curl * 0.7F;
                l.claws[k].xRot += curl * 0.6F;
                if (k < 4) l.toes[k].yRot *= 1F + 0.5F * reach;
            }
            l.elbowA.resetPose();
            l.elbowB.resetPose();
            l.elbowA.xRot += 0.15F * Mth.sin(age * 0.17F + s) - lag * 0.5F;
            l.elbowB.xRot += 0.15F * Mth.sin(age * 0.15F + s + 1F) - lag * 0.5F;
        }
    }

    private static float rad(float deg) {
        return deg * Mth.DEG_TO_RAD;
    }
}
