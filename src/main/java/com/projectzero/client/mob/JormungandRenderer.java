package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.jormungand.JormungandEntity;
import com.projectzero.mobs.jormungand.JormungandRules;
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
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Draws Jormungand, the World Serpent (DESIGN-DOCUMENT §36n) from the pieces in {@link JormungandRig}: the head, every
 * body link pointing at the one ahead of it, turf on the links that lie as islets, the breast fins and the tail. The
 * runes along the flanks burn brighter the angrier it is.
 */
public class JormungandRenderer extends EntityRenderer<JormungandEntity> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/jormungand.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/jormungand_glow.png");
    private static final float SCALE = JormungandRules.PX * 16F;
    private static final String[] SIDES = {"left", "right"};

    private final ModelPart headRoot, jaw, tongue, tongueTip, bodyRoot, spine, runeRoot, isleRoot, finRoot, tailRoot;
    private final ModelPart[][] frill = new ModelPart[2][3], ribs = new ModelPart[2][4];
    private final ModelPart[][][] weed = new ModelPart[2][3][JormungandRig.WEED_LINKS];
    private final ModelPart[] fins = new ModelPart[2], tail = new ModelPart[JormungandRig.TAIL_LINKS];

    public JormungandRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
        headRoot = ctx.bakeLayer(JormungandRig.HEAD);
        ModelPart head = headRoot.getChild("head");
        jaw = head.getChild("jaw");
        tongue = jaw.getChild("tongue");
        tongueTip = tongue.getChild("tongue2");
        bodyRoot = ctx.bakeLayer(JormungandRig.BODY);
        spine = bodyRoot.getChild("link").getChild("spine");
        runeRoot = ctx.bakeLayer(JormungandRig.RUNE);
        isleRoot = ctx.bakeLayer(JormungandRig.ISLE);
        finRoot = ctx.bakeLayer(JormungandRig.FIN);
        tailRoot = ctx.bakeLayer(JormungandRig.TAIL);
        for (int s = 0; s < 2; s++) {
            for (int k = 0; k < 3; k++) {
                frill[s][k] = head.getChild(SIDES[s] + "_frill" + k);
                ModelPart p = jaw;
                for (int j = 0; j < JormungandRig.WEED_LINKS; j++) weed[s][k][j] = p = p.getChild(SIDES[s] + "_weed" + k + "_" + j);
            }
            fins[s] = finRoot.getChild(SIDES[s] + "_fin");
            for (int k = 0; k < 4; k++) ribs[s][k] = fins[s].getChild(SIDES[s] + "_rib" + k);
        }
        ModelPart p = tailRoot.getChild("tip");
        for (int k = 0; k < tail.length; k++) tail[k] = p = p.getChild("tail" + k);
    }

    @Override
    public ResourceLocation getTextureLocation(JormungandEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(JormungandEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial;
        Vec3 origin = e.getPosition(partial), headAt = e.headCentre(partial);
        Vec3 nose = Vec3.directionFromRotation(Mth.lerp(partial, e.xRotO, e.getXRot()), Mth.rotLerp(partial, e.yRotO, e.getYRot()));
        int overlay = OverlayTexture.pack(OverlayTexture.u(0F), OverlayTexture.v(e.hurtTime > 0));
        int links = JormungandRules.LINKS;
        // dying: it goes to foam from the tail forward
        int shown = e.isDeadOrDying() ? Mth.clamp((int) (links * (1F - (e.deathTime + partial) / (JormungandRules.DEATH_TICKS * 0.85F))), 0, links) : links;

        // ---- skin first, then the glow: one buffer is finished before the next is fetched
        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        poseHead(e, age, partial);
        Vec3 up = RainmaneRenderer.upright(nose, new Vec3(0, 1, 0), 1.0), headUp = up;
        boolean head = e.deathTime < JormungandRules.DEATH_TICKS * 0.9F;
        if (head) {
            place(pose, headAt.subtract(origin), nose, up, 1F, 1F);
            headRoot.render(pose, skin, lightAt(e, headAt, light), overlay);
            pose.popPose();
        }
        Vec3[] at = new Vec3[links + 1], dirs = new Vec3[links + 1], ups = new Vec3[links + 1];
        Vec3 ahead = headAt, dir = nose;
        for (int i = 0; i <= shown; i++) {
            at[i] = e.link(i, partial);
            Vec3 d = ahead.subtract(at[i]);
            if (d.lengthSqr() > 1.0E-6) dir = d.normalize();
            dirs[i] = dir;
            ups[i] = up = RainmaneRenderer.upright(dir, up, 0.22);
            ahead = at[i];
            int lit = lightAt(e, at[i], light);
            if (i == links) {
                for (int k = 0; k < tail.length; k++) {
                    tail[k].resetPose();
                    tail[k].yRot += 0.16F * Mth.sin(age * 0.07F - k * 0.8F);
                    tail[k].xRot += 0.10F * Mth.sin(age * 0.06F - k * 0.7F + 0.9F);
                }
                place(pose, at[i].subtract(origin), dir, up, 0.62F, 0.9F);
                tailRoot.render(pose, skin, lit, overlay);
                pose.popPose();
                break;
            }
            float girth = JormungandRules.girth(i);
            if (i > 0) {
                // a second piece in the bend between two links, turned half way: no gap opens on the outside of a turn
                Vec3 mid = dir.add(dirs[i - 1]);
                mid = mid.lengthSqr() > 1.0E-4 ? mid.normalize() : dir;
                spine.visible = false;
                place(pose, at[i].add(at[i - 1]).scale(0.5).subtract(origin), mid, RainmaneRenderer.upright(mid, up, 0.22),
                        0.5F * (JormungandRules.girth(i) + JormungandRules.girth(i - 1)) * 0.985F, JormungandRules.stretch(i));
                bodyRoot.render(pose, skin, lit, overlay);
                pose.popPose();
                spine.visible = true;
            }
            spine.resetPose();
            spine.zRot += 0.10F * Mth.sin(age * 0.06F - i * 0.4F);
            place(pose, at[i].subtract(origin), dir, up, girth, JormungandRules.stretch(i));
            bodyRoot.render(pose, skin, lit, overlay);
            if (JormungandRules.isle(i)) isleRoot.render(pose, skin, lit, overlay);
            runeRoot.render(pose, skin, lit, overlay);
            if (i == JormungandRules.FINS) {
                poseFins(e, age, partial);
                finRoot.render(pose, skin, lit, overlay);
            }
            pose.popPose();
        }

        // ---- eyes and runes
        float anger = e.anger(partial);
        if (anger > 0.02F && !e.isDeadOrDying()) {
            VertexConsumer glow = buffers.getBuffer(GlowType.of(GLOW));
            place(pose, headAt.subtract(origin), nose, headUp, 1.002F, 1.002F);
            headRoot.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            for (int i = 0; i < shown && i < links; i++) {
                // the light runs down the body like a pulse
                float beat = Mth.clamp(anger * (0.62F + 0.38F * Mth.sin(age * 0.12F - i * 0.35F)), 0F, 1F);
                int c = (int) (beat * 255);
                float girth = JormungandRules.girth(i) * 1.004F;
                place(pose, at[i].subtract(origin), dirs[i], ups[i], girth, JormungandRules.stretch(i));
                runeRoot.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
                pose.popPose();
            }
        }
        if ("venom_breath".equals(e.syncedAttackId()) && e.syncedAttackPhase() == EnemyAttackPhase.STRIKE) {
            drawBreath(e, headAt.add(nose.scale(JormungandRules.MOUTH_FORWARD)).subtract(headUp.scale(1.4)), origin, partial, pose, buffers);
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    /** The venom: a hard yellow-green jet in a wider pale spray, from the fangs to where it lands. */
    private void drawBreath(JormungandEntity e, Vec3 from, Vec3 origin, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 d = e.aim().subtract(from);
        double len = d.length();
        if (len < 1.0) return;
        Vec3 n = d.scale(1.0 / len);
        int height = Mth.ceil(len);
        float grow = Mth.clamp((e.syncedPhaseTick() + partial) / 5F, 0.15F, 1F);
        pose.pushPose();
        pose.translate(from.x - origin.x, from.y - origin.y, from.z - origin.z);
        pose.mulPose(new Quaternionf().rotationTo(0F, 1F, 0F, (float) n.x, (float) n.y, (float) n.z));
        pose.scale(1F, (float) (len / height), 1F);
        pose.translate(-0.5, 0, -0.5);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, -1.6F, e.level().getGameTime() * 6,
                0, height, 0xFFC6EE5A, 0.8F * grow, 1.7F * grow);
        pose.popPose();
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

    /** The body reaches from the depths to high over the ship, so each piece is lit where it is. */
    private static int lightAt(JormungandEntity e, Vec3 at, int fallback) {
        BlockPos p = BlockPos.containing(at);
        return e.level().isLoaded(p) && !e.level().getBlockState(p).isSolidRender(e.level(), p)
                ? LevelRenderer.getLightColor(e.level(), p) : fallback;
    }

    private void poseHead(JormungandEntity e, float age, float partial) {
        float open = e.jawOpen(partial);
        CreatureLife.eyes(headRoot, e, age, 0);
        jaw.resetPose();
        jaw.xRot += open * 0.72F + 0.03F * Mth.sin(age * 0.04F);
        tongue.resetPose();
        tongue.xRot += -open * 0.28F + 0.05F * Mth.sin(age * 0.25F) * open;
        tongueTip.resetPose();
        tongueTip.xRot += 0.22F * Mth.sin(age * 0.45F) * open;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1F : -1F;
            for (int k = 0; k < 3; k++) {
                // the frill spreads with the jaw
                frill[s][k].resetPose();
                frill[s][k].yRot += side * (0.55F * open + 0.05F * Mth.sin(age * 0.07F + k));
                frill[s][k].xRot -= k * 0.16F * open;
                for (int j = 0; j < weed[s][k].length; j++) {
                    ModelPart w = weed[s][k][j];
                    w.resetPose();
                    // it hangs down whatever way the head and the jaw point
                    if (j == 0) w.xRot += rad(Mth.lerp(partial, e.xRotO, e.getXRot())) - open * 0.72F;
                    w.xRot += 0.10F * Mth.sin(age * 0.08F - j * 0.8F + k) + rad(e.swayPitch(j + 1, partial)) * 0.35F
                            + (float) Math.min(0.32, e.swimSpeed() * 0.2);
                    w.zRot += 0.07F * Mth.sin(age * 0.07F - j * 0.6F + k * 2 + s) + rad(e.swayYaw(j + 1, partial)) * 0.35F;
                }
            }
        }
    }

    /** The breast fins row slowly, and fold back when it goes fast. */
    private void poseFins(JormungandEntity e, float age, float partial) {
        float fast = (float) Math.min(1.0, e.swimSpeed() * 0.7);
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1F : -1F;
            fins[s].resetPose();
            fins[s].zRot += side * (0.25F + 0.30F * Mth.sin(age * 0.08F));
            fins[s].yRot += side * -(0.25F + 0.55F * fast);
            for (int k = 0; k < 4; k++) {
                ribs[s][k].resetPose();
                ribs[s][k].zRot += side * 0.10F * Mth.sin(age * 0.08F - 0.5F - k * 0.25F);
            }
        }
    }

    private static float rad(float deg) {
        return deg * Mth.DEG_TO_RAD;
    }
}
