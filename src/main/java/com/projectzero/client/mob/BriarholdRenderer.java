package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.towers.TowerRules;
import com.projectzero.towers.boss.BriarholdEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Placeholder renderer for Briarhold, the Tower's Heart (DESIGN-DOCUMENT.md §21c).
 * Reuses the baked {@link RootwalkerModel#LAYER} skeleton through {@link TreantModel}
 * at Briarhold's scale, with hunched rooted posture on bars 1–2, walking stride on bar 3,
 * and an open chest glow during Seed Bloom.
 *
 * <p>TODO(claude-art): build dedicated 3D hunched thorned-vine + cracked green-gold seed-core model and textures.
 */
public class BriarholdRenderer extends MobRenderer<BriarholdEntity, BriarholdRenderer.BriarholdPlaceholderModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/rootwalker.png");
    private static final RenderType GLOW = RenderType.eyes(ProjectZero.id("textures/entity/rootwalker_eyes.png"));

    public BriarholdRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BriarholdPlaceholderModel(ctx.bakeLayer(RootwalkerModel.LAYER)),
                1.0F * TowerRules.BRIARHOLD_SCALE);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, BriarholdEntity entity,
                               float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                               float netHeadYaw, float headPitch) {
                int rgb = entity.isSeedCoreExposed()
                        ? FastColor.ARGB32.color(255, 195, 255, 110)
                        : FastColor.ARGB32.color(185, 110, 210, 85);
                VertexConsumer vc = buffer.getBuffer(GLOW);
                this.getParentModel().renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, rgb);
            }
        });
    }

    @Override
    protected void scale(BriarholdEntity entity, PoseStack poseStack, float partialTick) {
        float s = TowerRules.BRIARHOLD_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(BriarholdEntity entity) {
        return TEXTURE;
    }

    /** Zero-geometry adapter reusing {@link RootwalkerModel#LAYER} for Briarhold animations. */
    public static final class BriarholdPlaceholderModel extends TreantModel<BriarholdEntity> {
        public BriarholdPlaceholderModel(ModelPart root) {
            super(root, root.getChild("hips").getChild("torso").getChild("chest").getChild("head"));
        }

        @Override
        public void setupAnim(BriarholdEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            this.root.getAllParts().forEach(ModelPart::resetPose);

            float breathe = Mth.sin(ageInTicks * 0.08F);
            // Hunched vine posture while rooted; straightens and walks on Bar 3.
            if (!entity.isUnrooted()) {
                torso.xRot += 0.24F + breathe * 0.03F;
                chest.xRot += 0.14F;
                leftThigh.xRot -= 0.15F;
                rightThigh.xRot -= 0.15F;
                leftThigh.zRot -= 0.18F;
                rightThigh.zRot += 0.18F;
            } else {
                torso.xRot += 0.10F + breathe * 0.04F;
                walk(limbSwing, limbSwingAmount, 0.55F, 0.55F);
            }

            head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.65F;
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;

            // Open chest arms wide while Seed Bloom core is exposed.
            if (entity.isSeedCoreExposed()) {
                chest.xRot -= 0.28F;
                leftArm.zRot -= 0.75F;
                rightArm.zRot += 0.75F;
                leftArm.xRot -= 0.35F;
                rightArm.xRot -= 0.35F;
                jaw.xRot += 0.35F;
            }

            // Five-phase attack poses on existing TreantModel bones.
            EnemyAttackPhase phase = entity.syncedAttackPhase();
            String atk = entity.syncedAttackId();
            if (phase != EnemyAttackPhase.IDLE) {
                float p = Math.min(1.0F, entity.syncedPhaseTick() / 12.0F);
                switch (phase) {
                    case WINDUP, SIGNAL -> {
                        if ("thorn_lash".equals(atk)) {
                            torso.yRot -= 0.55F * p;
                            rightArm.xRot -= 1.15F * p;
                            rightArm.zRot += 0.65F * p;
                        } else if ("root_spears".equals(atk) || "bramble_wall".equals(atk)) {
                            leftArm.xRot -= 1.4F * p;
                            rightArm.xRot -= 1.4F * p;
                            torso.xRot -= 0.18F * p;
                        } else {
                            leftArm.zRot -= 0.5F * p;
                            rightArm.zRot += 0.5F * p;
                        }
                    }
                    case STRIKE, END_POSE -> {
                        if ("thorn_lash".equals(atk)) {
                            torso.yRot += 0.75F;
                            rightArm.xRot -= 0.9F;
                            rightArm.yRot -= 0.85F;
                        } else if ("root_spears".equals(atk) || "bramble_wall".equals(atk)) {
                            leftArm.xRot -= 0.45F;
                            rightArm.xRot -= 0.45F;
                            torso.xRot += 0.38F;
                        }
                    }
                    case STAGGER -> {
                        torso.xRot += 0.35F;
                        head.xRot += 0.30F;
                        leftArm.xRot += 0.25F;
                        rightArm.xRot += 0.25F;
                    }
                    case TRANSITION -> {
                        torso.xRot -= 0.25F;
                        leftArm.xRot -= 1.35F;
                        rightArm.xRot -= 1.35F;
                        jaw.xRot += 0.45F;
                    }
                    default -> {}
                }
            }
        }
    }
}
