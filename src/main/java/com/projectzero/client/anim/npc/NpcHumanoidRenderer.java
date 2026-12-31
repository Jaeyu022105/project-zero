package com.projectzero.client.anim.npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.client.anim.Joints;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;

/**
 * Shared base renderer for all Project Zero humanoid NPCs using the jointed {@link NpcHumanoidModel}
 * ({@link Joints#PLAYER} and {@link Joints#PLAYER_SLIM}). Supports per-entity wide/slim switching
 * (e.g. Receptionist, Ysolde, Tamsin) and whole-body perch pitch/roll (lying in the grass, dozing
 * on haystacks) while keeping every NPC's existing skins intact.
 */
public abstract class NpcHumanoidRenderer<T extends PathfinderMob>
        extends HumanoidMobRenderer<T, NpcHumanoidModel<T>> {

    private final NpcHumanoidModel<T> wideModel;
    private final NpcHumanoidModel<T> slimModel;

    protected NpcHumanoidRenderer(EntityRendererProvider.Context ctx, boolean defaultSlim) {
        super(ctx, new NpcHumanoidModel<>(
                ctx.bakeLayer(defaultSlim ? Joints.PLAYER_SLIM : Joints.PLAYER), defaultSlim), 0.5F);
        if (defaultSlim) {
            this.slimModel = this.model;
            this.wideModel = new NpcHumanoidModel<>(ctx.bakeLayer(Joints.PLAYER), false);
        } else {
            this.wideModel = this.model;
            this.slimModel = new NpcHumanoidModel<>(ctx.bakeLayer(Joints.PLAYER_SLIM), true);
        }
        addLayer(new com.projectzero.client.manners.FaceLayer<>(this));
    }

    /** Override to return true for slim-armed NPCs (e.g., Ysolde, Receptionist, Tamsin). */
    protected boolean isSlim(T entity) {
        return this.model == this.slimModel;
    }

    /** The body somebody is drawn with, for peoples that are not built like humans. */
    protected NpcHumanoidModel<T> modelFor(T entity) {
        return isSlim(entity) ? slimModel : wideModel;
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        this.model = modelFor(entity);
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    /** The player model asks for see-through skins, whose faces are sorted for every person and frame. None of these is. */
    @Override
    protected @Nullable RenderType getRenderType(T entity, boolean visible, boolean ghost, boolean glowing) {
        return visible ? RenderType.entityCutoutNoCull(getTextureLocation(entity)) : super.getRenderType(entity, false, ghost, glowing);
    }

    @Override
    protected void setupRotations(T entity, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, pose, bob, yBodyRot, partialTick, scale);
        NpcHumanoidModel.BlendState st = NpcHumanoidModel.stateOf(entity);
        if (Math.abs(st.lastWholePitchDeg) > 0.1F) {
            // Pivot gently near the ground when lying back in grass or reclining against hay.
            pose.translate(0.0, 0.18, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(st.lastWholePitchDeg));
        }
        if (Math.abs(st.lastWholeRollDeg) > 0.1F) {
            pose.mulPose(Axis.ZP.rotationDegrees(st.lastWholeRollDeg));
        }
    }
}
