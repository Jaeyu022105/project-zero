package com.projectzero.client.sea;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One baked piece of a split sea body (a Hollowcry link, a hydra neck link...) with its texture and glow,
 * and the maths to draw it pointing along a direction. Layers come from {@link SeaGiantLayers}
 * ({@code tools/mobs/sea_giants.py}); textures from {@code textures/entity/sea/<id>.png} and {@code <id>_glow.png}.
 */
public final class SeaPiece {
    public final ModelPart root;
    private final ResourceLocation tex, glow;

    public SeaPiece(ModelPart root, String id) {
        this.root = root;
        this.tex = ProjectZero.id("textures/entity/sea/" + id + ".png");
        this.glow = ProjectZero.id("textures/entity/sea/" + id + "_glow.png");
    }

    public static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(ProjectZero.id("sea/" + id), "main");
    }

    public ModelPart part(String name) {
        return root.getChild(name);
    }

    /** Draws the piece at the current pose; the glow layer (full bright) only when {@code glowOn}. */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean glowOn) {
        root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), light, overlay);
        if (glowOn) root.render(pose, buffers.getBuffer(GlowType.of(glow)), 0xF00000, OverlayTexture.NO_OVERLAY);
    }

    /**
     * Turns the pose so the model's front (-z) points along {@code dir} (world space), with the usual entity
     * flip (model y down), then scales the model by {@code scale}. Call with the pose already at the pivot.
     */
    public static void face(PoseStack pose, Vec3 dir, float scale) {
        double h = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG);
        float pitch = (float) Mth.atan2(dir.y, Math.max(1.0E-4, h));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.mulPose(Axis.XP.rotation(-pitch));
        pose.scale(scale, scale, scale);
    }

    /** Direction an entity faces from its body yaw and pitch (MC convention: positive pitch looks down). */
    public static Vec3 facing(float yawDeg, float pitchDeg) {
        float y = yawDeg * Mth.DEG_TO_RAD, p = pitchDeg * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y) * Mth.cos(p), -Mth.sin(p), Mth.cos(y) * Mth.cos(p));
    }
}
