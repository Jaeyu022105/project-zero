package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.charybdis.CharybdisEntity;
import com.projectzero.mobs.charybdis.CharybdisRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Draws Charybdis (DESIGN-DOCUMENT §36o) from the pieces in {@link CharybdisRig}: the ring of the lip, two rows of teeth
 * that turn against each other, the gullet going down into the dark, the shell round it with its eyes and wrecks, six
 * arms, and the column of water when she gives the sea back.
 */
public class CharybdisRenderer extends EntityRenderer<CharybdisEntity> {
    static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/charybdis.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/charybdis_glow.png");
    private static final ResourceLocation WATER = ResourceLocation.withDefaultNamespace("block/water_flow");
    private static final float SCALE = CharybdisRules.PX * 16F;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private final ModelPart lip, teeth, gullet, mantle, wreck, eye, ball, arm, club;

    public CharybdisRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
        lip = ctx.bakeLayer(CharybdisRig.LIP);
        teeth = ctx.bakeLayer(CharybdisRig.TEETH);
        gullet = ctx.bakeLayer(CharybdisRig.GULLET);
        mantle = ctx.bakeLayer(CharybdisRig.MANTLE);
        wreck = ctx.bakeLayer(CharybdisRig.WRECK);
        eye = ctx.bakeLayer(CharybdisRig.EYE);
        ball = eye.getChild("stalk").getChild("ball");
        arm = ctx.bakeLayer(CharybdisRig.ARM);
        club = ctx.bakeLayer(CharybdisRig.CLUB);
    }

    @Override
    public ResourceLocation getTextureLocation(CharybdisEntity entity) { return TEXTURE; }

    @Override
    public void render(CharybdisEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial;
        Vec3 origin = e.getPosition(partial), maw = e.maw(partial), c = maw.subtract(origin);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0F), OverlayTexture.v(e.hurtTime > 0));
        int lit = lightAt(e, maw.add(0, 3, 0), light);
        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        body(e, c, age, partial, pose, skin, lit, overlay, -1, false);
        for (int k = 0; k < CharybdisRules.ARMS; k++) arm(e, k, origin, partial, age, pose, skin, light, overlay);

        // eyes, and what burns down her throat
        float anger = e.anger(partial);
        if (anger > 0.02F) {
            int b = (int) (255 * Mth.clamp(anger * (0.80F + 0.20F * Mth.sin(age * 0.13F)), 0F, 1F));
            body(e, c, age, partial, pose, buffers.getBuffer(GlowType.of(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(255, b, b, b), true);
        }
        depth(c.add(0, -9.6, 0), anger, age, pose, buffers.getBuffer(RenderType.debugQuads()));
        float column = e.column(partial);
        if (column > 0) column(c, column, age, pose, buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)));
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private void body(CharybdisEntity e, Vec3 c, float age, float partial, PoseStack pose, VertexConsumer to, int light, int overlay, int color, boolean glow) {
        float gape = e.gape(partial), grind = e.grind(partial);
        int n = CharybdisRules.LIPS;
        for (int k = 0; k < n; k++) {
            double a = k * Math.PI * 2 / n;
            // the lip heaves as it breathes, and rolls back when the maw opens
            double heave = 0.22 * Math.sin(age * 0.05 + k * 1.35), tilt = 0.42 - 0.85 * gape + 0.06 * Math.sin(age * 0.05 + k * 1.35 + 0.8);
            ring(pose, c, a, CharybdisRules.LIP_RADIUS + 0.5 * gape, heave, tilt, 1F, 1F);
            if (!glow) lip.render(pose, to, light, overlay, color);
            pose.popPose();
            ring(pose, c, a, CharybdisRules.LIP_RADIUS - 0.7, -0.9, 0, 1F, 1F);
            gullet.render(pose, to, light, overlay, color);
            pose.popPose();
            if (!glow) {
                ring(pose, c, a, CharybdisRules.LIP_RADIUS + 1.6, -1.0 - 0.5 * (k % 2), -0.62 + 0.03 * Math.sin(age * 0.04 + k), 1F, 1F);
                mantle.render(pose, to, light, overlay, color);
                if (k % 5 == 2) wreck.render(pose, to, light, overlay, color);
                pose.popPose();
            }
        }
        for (int row = 0; row < 2; row++) {
            double r = row == 0 ? 6.9 : 5.3;
            int many = row == 0 ? 14 : 11;
            for (int k = 0; k < many; k++) {
                ring(pose, c, k * Math.PI * 2 / many + (row == 0 ? grind : -1.35F * grind), r - 0.5 + 0.8 * gape, -1.7 - 2.1 * row, 0.5 - 0.9 * gape, 1F, 1F);
                teeth.render(pose, to, light, overlay, color);
                pose.popPose();
            }
        }
        Vec3 origin = e.getPosition(partial);
        Player near = e.level().getNearestPlayer(origin.x, origin.y, origin.z, 90, false);
        for (int k = 0; k < CharybdisRules.EYES; k++) {
            double a = k * Math.PI * 2 / CharybdisRules.EYES + 0.55 + 0.05 * Math.sin(age * 0.03 + k * 2);
            Vec3 at = c.add(Math.cos(a) * 11.6, 2.2 + 0.25 * Math.sin(age * 0.06 + k), Math.sin(a) * 11.6);
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            ball.resetPose();
            float shut = blink(age, k);
            Vec3 to3 = near == null ? out : near.getEyePosition(partial).subtract(origin.add(at)).normalize();
            Vec3 left = UP.cross(out);
            ball.yRot = (float) Mth.clamp(-Math.atan2(to3.dot(left), Math.max(0.15, to3.dot(out))), -0.9, 0.9);
            ball.xRot = (float) Mth.clamp(-Math.asin(Mth.clamp(to3.y, -1, 1)), -1.0, 0.4);
            ball.yScale = 1F - 0.85F * shut;
            place(pose, at, out, UP, 1.15F, 1.15F);
            eye.render(pose, to, light, overlay, color);
            pose.popPose();
        }
    }

    private static float blink(float age, int k) {
        float t = (age + k * 37) % (90 + k * 13);
        return t < 6 ? 1F - Math.abs(t - 3) / 3F : 0F;
    }

    private void arm(CharybdisEntity e, int k, Vec3 origin, float partial, float age, PoseStack pose, VertexConsumer skin, int light, int overlay) {
        int links = CharybdisRules.ARM_LINKS;
        Vec3 before = e.armRoot(k, partial), h = e.arm(k, links, partial).subtract(before).multiply(1, 0, 1);
        if (h.lengthSqr() < 0.01) h = new Vec3(1, 0, 0);
        Vec3 side = h.normalize().cross(UP), dir = UP, last = before;
        for (int i = 0; i <= links; i++) {
            Vec3 at = e.arm(k, i, partial), next = i < links ? e.arm(k, i + 1, partial) : at.add(dir);
            Vec3 d = next.subtract(last);
            if (d.lengthSqr() > 1.0E-6) dir = d.normalize();
            Vec3 up = side.cross(dir);
            if (up.lengthSqr() < 1.0E-4) up = UP;
            up = up.normalize();
            int lit = lightAt(e, at, light);
            // the muscle tightens in slow waves toward the tip
            float girth = CharybdisRules.girth(Math.min(i, links - 1)) * (1F + 0.05F * Mth.sin(age * 0.09F - i * 0.7F + k));
            if (i == links) {
                place(pose, at.subtract(origin), dir, up, 0.62F, 0.66F);
                club.render(pose, skin, lit, overlay);
                pose.popPose();
                break;
            }
            if (i > 0) {
                // a second piece in the bend between two links, so no gap opens on its outside
                place(pose, at.add(last).scale(0.5).subtract(origin), at.subtract(last).normalize(), up, girth * 0.97F, CharybdisRules.stretch(i) * 0.9F);
                arm.render(pose, skin, lit, overlay);
                pose.popPose();
            }
            place(pose, at.subtract(origin), dir, up, girth, CharybdisRules.stretch(i));
            arm.render(pose, skin, lit, overlay);
            pose.popPose();
            last = at;
        }
    }

    /** The bottom of her throat: nothing but dark, and an ember turning in it. */
    private static void depth(Vec3 c, float anger, float age, PoseStack pose, VertexConsumer to) {
        PoseStack.Pose p = pose.last();
        int sides = 14, rings = 4;
        for (int r = 0; r < rings; r++) {
            for (int k = 0; k < sides; k++) {
                for (int q = 0; q < 4; q++) {
                    int dr = q == 1 || q == 2 ? 1 : 0, dk = q >= 2 ? 1 : 0;
                    double t = (r + dr) / (double) rings, a = (k + dk) * Math.PI * 2 / sides;
                    double hot = Math.pow(1 - t, 1.6) * (0.55 + 0.45 * Math.sin(2 * a - age * 0.12 + t * 5)) * (0.25 + 0.75 * anger);
                    to.addVertex(p, (float) (c.x + Math.cos(a) * t * 8), (float) (c.y - 2.5 * (1 - t)), (float) (c.z + Math.sin(a) * t * 8))
                            .setColor((int) (14 + 230 * hot), (int) (5 + 92 * hot * hot), (int) (12 + 30 * hot), 255);
                }
            }
        }
    }

    /** A tube of water, wide at the foot, drawn in and flaring where it breaks. */
    private static void column(Vec3 c, float up, float age, PoseStack pose, VertexConsumer to) {
        TextureAtlasSprite s = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(WATER);
        PoseStack.Pose p = pose.last();
        int sides = 12, rows = 14;
        double high = CharybdisRules.SPEW_HEIGHT * up;
        for (int shell = 0; shell < 2; shell++) {
            for (int y = 0; y < rows; y++) {
                for (int k = 0; k < sides; k++) {
                    for (int q = 0; q < 4; q++) {
                        int dy = q == 1 || q == 2 ? 1 : 0, dk = q >= 2 ? 1 : 0;
                        double t = (y + dy) / (double) rows, a = (k + dk) * Math.PI * 2 / sides + t * 1.4 + age * 0.09 * (shell == 0 ? 1 : -1);
                        double r = (6.4 - 2.2 * Math.sin(t * Math.PI) + 9 * t * t * t * t + 0.5 * Math.sin(age * 0.5 - t * 14 + k)) * (shell == 0 ? 1 : 0.62);
                        int alpha = (int) ((shell == 0 ? 215 : 250) * Math.min(1, (1 - t) * 4) * Math.min(1, up * 2));
                        int white = shell == 0 ? FastColor.ARGB32.color(alpha, 200, 232, 240) : FastColor.ARGB32.color(alpha, 250, 255, 255);
                        to.addVertex(p, (float) (c.x + Math.cos(a) * r), (float) (c.y - 1 + t * high), (float) (c.z + Math.sin(a) * r)).setColor(white)
                                .setUv(s.getU(dk * 0.5F), s.getV(0.5F * dy)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                                .setNormal(p, 0F, 1F, 0F);
                    }
                }
            }
        }
    }

    /** A pose on a ring round the maw, facing out; {@code tilt} lifts its outer edge. */
    private static void ring(PoseStack pose, Vec3 c, double a, double r, double y, double tilt, float girth, float length) {
        Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
        double cos = Math.cos(tilt), sin = Math.sin(tilt);
        place(pose, c.add(out.x * r, y, out.z * r), new Vec3(out.x * cos, sin, out.z * cos), new Vec3(-out.x * sin, cos, -out.z * sin), girth, length);
    }

    /** Pushes a pose at {@code off} with the model's front (-z) along {@code dir} and its top (-y) along {@code up}. */
    static void place(PoseStack pose, Vec3 off, Vec3 dir, Vec3 up, float girth, float length) {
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

    /** Each piece is lit where it is; down in the pit a little of the sky always reaches her. */
    private static int lightAt(CharybdisEntity e, Vec3 at, int fallback) {
        BlockPos p = BlockPos.containing(at);
        if (!e.level().isLoaded(p) || e.level().getBlockState(p).isSolidRender(e.level(), p)) return fallback;
        int l = LevelRenderer.getLightColor(e.level(), p);
        return LightTexture.pack(LightTexture.block(l), Math.max(LightTexture.sky(l), 9));
    }
}
