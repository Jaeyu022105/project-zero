package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.slime.AbstractCoreSlimeEntity;
import com.projectzero.mobs.slime.SlimeKind;
import com.projectzero.mobs.slime.SlimeRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Placeholder renderer for core slimes: renders an opaque orbiting inner core inside a
 * translucent squash-and-stretch outer jelly cube so players can aim Blunt hits at the core.
 *
 * <p>TODO(claude-art): replace with custom 3D slime models & per-kind core/jelly textures.
 */
public class CoreSlimeRenderer extends EntityRenderer<AbstractCoreSlimeEntity> {
    public static final ResourceLocation MANA_TEX = ProjectZero.id("textures/entity/mana_slime.png");
    public static final ResourceLocation BRINE_TEX = ProjectZero.id("textures/entity/brine_slime.png");
    public static final ResourceLocation SULFUR_TEX = ProjectZero.id("textures/entity/sulfur_slime.png");
    public static final ResourceLocation BOG_TEX = ProjectZero.id("textures/entity/bog_slime.png");
    public static final ResourceLocation RIME_TEX = ProjectZero.id("textures/entity/rime_slime.png");

    public CoreSlimeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.45F;
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractCoreSlimeEntity entity) {
        return switch (entity.slimeKind()) {
            case MANA -> MANA_TEX;
            case BRINE -> BRINE_TEX;
            case SULFUR -> SULFUR_TEX;
            case BOG -> BOG_TEX;
            case RIME -> RIME_TEX;
        };
    }

    @Override
    public void render(AbstractCoreSlimeEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float size = SlimeRules.sizeForTier(entity.splitTier());
        this.shadowRadius = size * 0.42F;
        CoreSlimePoses.Squash sq = CoreSlimePoses.computeSquash(entity, partialTick);
        SlimeKind kind = entity.slimeKind();
        ResourceLocation tex = getTextureLocation(entity);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F),
                OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));

        // 1. Opaque inner moving core
        Vec3 coreOff = entity.coreLocalOffset(partialTick);
        float coreHalf = size * 0.22F;
        poseStack.pushPose();
        poseStack.translate(coreOff.x, size * 0.5F + coreOff.y, coreOff.z);
        VertexConsumer coreConsumer = buffer.getBuffer(RenderType.entitySolid(tex));
        int coreRgb = kind.coreColor();
        drawCube(poseStack.last(), coreConsumer, coreHalf,
                (coreRgb >> 16) & 0xFF, (coreRgb >> 8) & 0xFF, coreRgb & 0xFF, 255,
                overlay, 0x00F000F0);
        poseStack.popPose();

        // 2. Translucent outer jelly body
        float half = size * 0.5F;
        poseStack.pushPose();
        poseStack.translate(0.0, half * sq.sy(), 0.0);
        poseStack.scale(sq.sx(), sq.sy(), sq.sz());
        VertexConsumer bodyConsumer = buffer.getBuffer(RenderType.entityTranslucent(tex));
        int bodyRgb = kind.bodyColor();
        drawCube(poseStack.last(), bodyConsumer, half,
                (bodyRgb >> 16) & 0xFF, (bodyRgb >> 8) & 0xFF, bodyRgb & 0xFF, 160,
                overlay, packedLight);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void drawCube(PoseStack.Pose pose, VertexConsumer vc, float h,
                                 int r, int g, int b, int a, int overlay, int light) {
        Matrix4f m = pose.pose();
        // +Y (top)
        quad(m, pose, vc, -h, h, -h, -h, h, h, h, h, h, h, h, -h, 0, 1, 0, r, g, b, a, overlay, light);
        // -Y (bottom)
        quad(m, pose, vc, -h, -h, h, -h, -h, -h, h, -h, -h, h, -h, h, 0, -1, 0, r, g, b, a, overlay, light);
        // +Z (south)
        quad(m, pose, vc, -h, h, h, -h, -h, h, h, -h, h, h, h, h, 0, 0, 1, r, g, b, a, overlay, light);
        // -Z (north)
        quad(m, pose, vc, h, h, -h, h, -h, -h, -h, -h, -h, -h, h, -h, 0, 0, -1, r, g, b, a, overlay, light);
        // +X (east)
        quad(m, pose, vc, h, h, h, h, -h, h, h, -h, -h, h, h, -h, 1, 0, 0, r, g, b, a, overlay, light);
        // -X (west)
        quad(m, pose, vc, -h, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -1, 0, 0, r, g, b, a, overlay, light);
    }

    private static void quad(Matrix4f m, PoseStack.Pose pose, VertexConsumer vc,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float nx, float ny, float nz,
                             int r, int g, int b, int a, int overlay, int light) {
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x4, y4, z4).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
