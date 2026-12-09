package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.MistDoubleEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Mist Doubles. Houzhan's Phase 2 copies are drawn with his own model in a pale, see-through mist skin
 * ({@code houzhan_mist.png} from {@code tools/mobs/houzhan.py}) so they read as him; a player's Mist
 * Mirror decoy stays a misty human figure.
 */
public class MistDoubleRenderer extends EntityRenderer<MistDoubleEntity> {
    private static final ResourceLocation APE_MIST = ProjectZero.id("textures/entity/houzhan_mist.png");
    private static final ResourceLocation HUMAN_MIST = ProjectZero.id("textures/entity/mist_wraith.png");

    private final ApeMist ape;
    private final HumanMist human;

    public MistDoubleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.ape = new ApeMist(ctx);
        this.human = new HumanMist(ctx);
    }

    @Override
    public void render(MistDoubleEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (entity.isPlayerOwned()) {
            human.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        } else {
            ape.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(MistDoubleEntity entity) {
        return entity.isPlayerOwned() ? HUMAN_MIST : APE_MIST;
    }

    private static final class ApeMist extends MobRenderer<MistDoubleEntity, HouzhanModel<MistDoubleEntity>> {
        ApeMist(EntityRendererProvider.Context ctx) {
            super(ctx, new HouzhanModel<>(ctx.bakeLayer(HouzhanModel.LAYER)), 0.0F);
        }

        @Override
        protected void scale(MistDoubleEntity entity, PoseStack poseStack, float partialTick) {
            float s = com.projectzero.mobs.ape.ApeRules.HOUZHAN_SCALE;
            poseStack.scale(s, s, s);
        }

        @Override
        public ResourceLocation getTextureLocation(MistDoubleEntity entity) {
            return APE_MIST;
        }

        @Override
        protected @Nullable RenderType getRenderType(MistDoubleEntity entity, boolean bodyVisible,
                                                     boolean translucent, boolean glowing) {
            return RenderType.entityTranslucent(APE_MIST);
        }
    }

    private static final class HumanMist extends HumanoidMobRenderer<MistDoubleEntity, HumanoidModel<MistDoubleEntity>> {
        HumanMist(EntityRendererProvider.Context ctx) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.0F);
        }

        @Override
        public ResourceLocation getTextureLocation(MistDoubleEntity entity) {
            return HUMAN_MIST;
        }

        @Override
        protected @Nullable RenderType getRenderType(MistDoubleEntity entity, boolean bodyVisible,
                                                     boolean translucent, boolean glowing) {
            return RenderType.entityTranslucent(HUMAN_MIST);
        }
    }
}
