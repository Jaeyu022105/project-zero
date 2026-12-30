package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.client.GlowType;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.mobs.longbeast.LongBeastEntity;
import com.projectzero.mobs.longbeast.LongShape;
import net.minecraft.client.model.geom.ModelLayerLocation;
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
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws every {@link LongBeastEntity} from the pieces in {@link LongRigs}: the head, each body link pointing at the one
 * ahead of it with a second piece turned half way in the bend, the fins and the tail. A {@link Look} says which pieces.
 */
public class LongBeastRenderer extends EntityRenderer<LongBeastEntity> {
    /**
     * @param id     textures/entity/long/&lt;id&gt;.png and its _glow
     * @param band   the piece for the pale rings, or null for a plain body
     * @param organs what shows through the skin, or null; the skin is then drawn see-through
     * @param heart  the organs of the link that holds the heart
     */
    public record Look(String id, ModelLayerLocation head, ModelLayerLocation body, @Nullable ModelLayerLocation band, ModelLayerLocation fin,
                       ModelLayerLocation tail, @Nullable ModelLayerLocation organs, @Nullable ModelLayerLocation heart, int heartLink, int alpha) {}

    public static final Look COIL = new Look("coil", LongRigs.COIL_HEAD, LongRigs.COIL_BODY, LongRigs.COIL_BAND, LongRigs.COIL_FIN, LongRigs.COIL_TAIL, null, null, -1, 255);
    public static final Look VEIL = new Look("veil", LongRigs.VEIL_HEAD, LongRigs.VEIL_BODY, null, LongRigs.VEIL_FIN, LongRigs.VEIL_TAIL,
            LongRigs.VEIL_ORGANS, LongRigs.VEIL_HEART, 4, 120);

    private static final String[] SIDES = {"left", "right"};

    private final Look look;
    private final ResourceLocation texture, glowTexture;
    private final ModelPart headRoot, head, jaw, bodyRoot, finRoot, tailRoot;
    private final @Nullable ModelPart tongue, bandRoot, organsRoot, heartRoot;
    /** Chains that hang: {@code [chain][link]}, and whether the chain hangs from the jaw. */
    private final List<ModelPart[]> hangs = new ArrayList<>();
    private final List<Boolean> hangsFromJaw = new ArrayList<>();
    private final List<ModelPart> frills = new ArrayList<>(), ribs = new ArrayList<>(), tail = new ArrayList<>();
    private final ModelPart[] fins = new ModelPart[2];

    public LongBeastRenderer(EntityRendererProvider.Context ctx, Look look) {
        super(ctx);
        this.look = look;
        this.shadowRadius = 0F;
        texture = ProjectZero.id("textures/entity/long/" + look.id + ".png");
        glowTexture = ProjectZero.id("textures/entity/long/" + look.id + "_glow.png");
        headRoot = ctx.bakeLayer(look.head);
        head = headRoot.getChild("head");
        jaw = head.getChild("jaw");
        tongue = jaw.hasChild("tongue") ? jaw.getChild("tongue") : null;
        bodyRoot = ctx.bakeLayer(look.body);
        bandRoot = look.band == null ? null : ctx.bakeLayer(look.band);
        organsRoot = look.organs == null ? null : ctx.bakeLayer(look.organs);
        heartRoot = look.heart == null ? null : ctx.bakeLayer(look.heart);
        finRoot = ctx.bakeLayer(look.fin);
        tailRoot = ctx.bakeLayer(look.tail);
        for (int s = 0; s < 2; s++) {
            for (ModelPart from : new ModelPart[]{head, jaw}) {
                for (int k = 0; from.hasChild(SIDES[s] + "_hang" + k + "_0"); k++) {
                    List<ModelPart> chain = new ArrayList<>();
                    ModelPart p = from;
                    for (int j = 0; p.hasChild(SIDES[s] + "_hang" + k + "_" + j); j++) chain.add(p = p.getChild(SIDES[s] + "_hang" + k + "_" + j));
                    hangs.add(chain.toArray(ModelPart[]::new));
                    hangsFromJaw.add(from == jaw);
                }
            }
            for (int k = 0; head.hasChild(SIDES[s] + "_frill" + k); k++) frills.add(head.getChild(SIDES[s] + "_frill" + k));
            fins[s] = finRoot.getChild(SIDES[s] + "_fin");
            for (int k = 0; fins[s].hasChild(SIDES[s] + "_rib" + k); k++) ribs.add(fins[s].getChild(SIDES[s] + "_rib" + k));
        }
        ModelPart p = tailRoot.getChild("tip");
        for (int k = 0; p.hasChild("tail" + k); k++) tail.add(p = p.getChild("tail" + k));
    }

    public static EntityRendererProvider<LongBeastEntity> of(Look look) {
        return ctx -> new LongBeastRenderer(ctx, look);
    }

    @Override
    public ResourceLocation getTextureLocation(LongBeastEntity entity) {
        return texture;
    }

    @Override
    public void render(LongBeastEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        LongShape shape = e.shape;
        float age = e.tickCount + partial, unit = shape.px() * 16F * e.bodySize();
        Vec3 origin = e.getPosition(partial), headAt = e.headCentre(partial);
        Vec3 nose = Vec3.directionFromRotation(Mth.lerp(partial, e.xRotO, e.getXRot()), Mth.rotLerp(partial, e.yRotO, e.getYRot()));
        int links = shape.links(), shown = e.shownLinks(partial);

        // ---- where every piece goes
        Vec3[] at = new Vec3[links + 1], dirs = new Vec3[links + 1], ups = new Vec3[links + 1];
        int[] lit = new int[links + 1];
        Vec3 headUp = RainmaneRenderer.upright(nose, new Vec3(0, 1, 0), 1.0), up = headUp, ahead = headAt, dir = nose;
        for (int i = 0; i <= links; i++) {
            at[i] = e.link(i, partial);
            Vec3 d = ahead.subtract(at[i]);
            if (d.lengthSqr() > 1.0E-6) dir = d.normalize();
            dirs[i] = dir;
            ups[i] = up = RainmaneRenderer.upright(dir, up, 0.22);
            ahead = at[i];
            lit[i] = lightAt(e, at[i], light);
        }
        poseHead(e, age, partial);
        poseFins(e, age);
        for (int k = 0; k < tail.size(); k++) {
            tail.get(k).resetPose();
            tail.get(k).yRot += 0.17F * Mth.sin(age * 0.09F - k * 0.8F);
            tail.get(k).xRot += 0.08F * Mth.sin(age * 0.06F - k * 0.7F + 0.9F);
        }

        // ---- the organs first: the skin over them is glass
        float beat = 1F + 0.10F * Math.max(0F, Mth.sin(age * 0.22F)) * (1F + e.anger(partial));
        if (organsRoot != null) {
            VertexConsumer in = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            for (int i = 0; i < Math.min(shown, links); i++) {
                ModelPart part = i == look.heartLink && heartRoot != null ? heartRoot : organsRoot;
                float girth = shape.girth(i) * (part == heartRoot ? beat : 1F);
                place(pose, at[i].subtract(origin), dirs[i], ups[i], unit * girth, unit * shape.stretch(i));
                part.render(pose, in, lit[i], OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            drawGlow(e, age, partial, pose, buffers, origin, headAt, nose, headUp, at, dirs, ups, unit, beat, shown);
        }

        // ---- the skin
        int overlay = OverlayTexture.pack(OverlayTexture.u(0F), OverlayTexture.v(e.hurtTime > 0));
        int tint = FastColor.ARGB32.color(look.alpha, 255, 255, 255);
        VertexConsumer skin = buffers.getBuffer(look.alpha < 255 ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture));
        if (e.headShown()) {
            place(pose, headAt.subtract(origin), nose, headUp, unit, unit);
            headRoot.render(pose, skin, lightAt(e, headAt, light), overlay, FastColor.ARGB32.color(Math.min(255, look.alpha + 70), 255, 255, 255));
            pose.popPose();
        }
        for (int i = 0; i <= shown; i++) {
            if (i == links) {
                place(pose, at[i].subtract(origin), dirs[i], ups[i], unit * 0.62F * Mth.clamp(shape.thinTail() * 2.4F, 0.6F, 1F), unit * 0.9F);
                tailRoot.render(pose, skin, lit[i], overlay, tint);
                pose.popPose();
                break;
            }
            ModelPart part = bandRoot != null && i % 3 == 2 ? bandRoot : bodyRoot, crest = part.getChild("link").getChild("sail");
            if (i > 0 && look.alpha == 255) {
                // a second piece in the bend between two links, turned half way: no gap opens on the outside of a turn
                Vec3 mid = dirs[i].add(dirs[i - 1]);
                mid = mid.lengthSqr() > 1.0E-4 ? mid.normalize() : dirs[i];
                crest.visible = false;
                place(pose, at[i].add(at[i - 1]).scale(0.5).subtract(origin), mid, RainmaneRenderer.upright(mid, ups[i], 0.22),
                        unit * 0.5F * (shape.girth(i) + shape.girth(i - 1)) * 0.985F, unit * shape.stretch(i));
                part.render(pose, skin, lit[i], overlay, tint);
                pose.popPose();
                crest.visible = true;
            }
            crest.resetPose();
            crest.zRot += 0.13F * Mth.sin(age * 0.07F - i * 0.45F);
            place(pose, at[i].subtract(origin), dirs[i], ups[i], unit * shape.girth(i), unit * shape.stretch(i));
            part.render(pose, skin, lit[i], overlay, tint);
            if (i == shape.fins()) finRoot.render(pose, skin, lit[i], overlay, tint);
            pose.popPose();
        }
        if (organsRoot == null) drawGlow(e, age, partial, pose, buffers, origin, headAt, nose, headUp, at, dirs, ups, unit, beat, shown);
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private void drawGlow(LongBeastEntity e, float age, float partial, PoseStack pose, MultiBufferSource buffers, Vec3 origin, Vec3 headAt, Vec3 nose, Vec3 headUp,
                          Vec3[] at, Vec3[] dirs, Vec3[] ups, float unit, float beat, int shown) {
        float anger = e.anger(partial);
        if (anger < 0.02F || e.isDeadOrDying()) return;
        VertexConsumer glow = buffers.getBuffer(GlowType.of(glowTexture));
        place(pose, headAt.subtract(origin), nose, headUp, unit * 1.002F, unit * 1.002F);
        headRoot.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        if (organsRoot == null) return;
        for (int i = 0; i < Math.min(shown, e.shape.links()); i++) {
            // the light runs down the body like a pulse
            float run = Mth.clamp((0.45F + 0.55F * anger) * (0.55F + 0.45F * Mth.sin(age * 0.16F - i * 0.4F)), 0F, 1F);
            int c = (int) (run * 255);
            ModelPart part = i == look.heartLink && heartRoot != null ? heartRoot : organsRoot;
            float girth = e.shape.girth(i) * 1.004F * (part == heartRoot ? beat : 1F);
            place(pose, at[i].subtract(origin), dirs[i], ups[i], unit * girth, unit * e.shape.stretch(i));
            part.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
            pose.popPose();
        }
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
        pose.scale(girth, girth, length);
    }

    /** The body reaches from the depths to high over the ground, so each piece is lit where it is. */
    private static int lightAt(LongBeastEntity e, Vec3 at, int fallback) {
        BlockPos p = BlockPos.containing(at);
        return e.level().isLoaded(p) && !e.level().getBlockState(p).isSolidRender(e.level(), p)
                ? LevelRenderer.getLightColor(e.level(), p) : fallback;
    }

    private void poseHead(LongBeastEntity e, float age, float partial) {
        float open = e.jawOpen(partial), pitch = Mth.lerp(partial, e.xRotO, e.getXRot()) * Mth.DEG_TO_RAD;
        CreatureLife.eyes(headRoot, e, age, 0);
        jaw.resetPose();
        jaw.xRot += open * 0.72F + 0.03F * Mth.sin(age * 0.04F);
        if (tongue != null) {
            tongue.resetPose();
            tongue.xRot += -open * 0.28F + 0.05F * Mth.sin(age * 0.25F) * open;
        }
        for (int k = 0; k < frills.size(); k++) {
            float side = k < frills.size() / 2 ? 1F : -1F;
            frills.get(k).resetPose();
            frills.get(k).yRot += side * (0.50F * open + 0.05F * Mth.sin(age * 0.07F + k));
        }
        float stream = (float) Math.min(0.32, e.swimSpeed() * 0.2);
        for (int h = 0; h < hangs.size(); h++) {
            ModelPart[] chain = hangs.get(h);
            for (int j = 0; j < chain.length; j++) {
                ModelPart w = chain[j];
                w.resetPose();
                // it hangs down whatever way the head and the jaw point
                if (j == 0) w.xRot += pitch - (hangsFromJaw.get(h) ? open * 0.72F : 0F);
                w.xRot += 0.10F * Mth.sin(age * 0.08F - j * 0.8F + h) + e.swayPitch(Math.min(4, j + 1), partial) * Mth.DEG_TO_RAD * 0.35F + stream;
                w.zRot += 0.08F * Mth.sin(age * 0.07F - j * 0.6F + h * 2) + e.swayYaw(Math.min(4, j + 1), partial) * Mth.DEG_TO_RAD * 0.35F;
            }
        }
    }

    /** The breast fins row slowly, and fold back when it goes fast. */
    private void poseFins(LongBeastEntity e, float age) {
        float fast = (float) Math.min(1.0, e.swimSpeed() * 0.7);
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1F : -1F;
            fins[s].resetPose();
            fins[s].zRot += side * (0.25F + 0.30F * Mth.sin(age * 0.08F));
            fins[s].yRot += side * -(0.25F + 0.55F * fast);
        }
        for (int k = 0; k < ribs.size(); k++) {
            float side = k < ribs.size() / 2 ? 1F : -1F;
            ribs.get(k).resetPose();
            ribs.get(k).zRot += side * 0.10F * Mth.sin(age * 0.08F - 0.5F - k * 0.25F);
        }
    }
}
