package com.projectzero.client.reach;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.client.GlowType;
import com.projectzero.client.anim.npc.NpcHumanoidModel;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.client.wave.WaveClient;
import com.projectzero.reach.Realm;
import com.projectzero.reach.folk.ReachFolkEntity;
import com.projectzero.reach.folk.ReachRole;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Arrays;
import java.util.stream.IntStream;

/** The people of the hidden realms and the ones who know about them: skins from tools/textures/reach_folk_skins.py, wings and horns from tools/mobs/reach_beasts.py. */
final class ReachFolkRenderer extends NpcHumanoidRenderer<ReachFolkEntity> {
    private static final ResourceLocation[][] SKINS = Arrays.stream(ReachRole.values()).map(r -> IntStream.range(0, r.looks)
            .mapToObj(i -> ProjectZero.id("textures/entity/reach/" + r.key() + "_" + i + ".png")).toArray(ResourceLocation[]::new)).toArray(ResourceLocation[][]::new);

    ReachFolkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
        addLayer(new Dress(this, ctx));
    }

    /** Which looks have the narrow arms is fixed with the skins. */
    @Override
    protected boolean isSlim(ReachFolkEntity e) {
        return switch (e.role()) {
            case CLEANER, FIRST_OFFICER, ANGEL_ELDER, ANGEL_TRADER, DEVIL_TRADER -> true;
            case ANGEL, DEVIL -> e.look() == 1;
            default -> false;
        };
    }

    @Override public ResourceLocation getTextureLocation(ReachFolkEntity e) { return SKINS[e.role().ordinal()][e.look()]; }

    @Override
    protected void scale(ReachFolkEntity e, PoseStack pose, float partial) {
        super.scale(e, pose, partial);
        float s = e.role().realm == null ? 1F : e.role().elder() ? 1.12F : e.role().keeper() ? 1.18F : 1.05F;
        pose.scale(s, s, s);
    }

    private static final class Dress extends RenderLayer<ReachFolkEntity, NpcHumanoidModel<ReachFolkEntity>> {
        private final ModelPart angel, devil;

        Dress(ReachFolkRenderer parent, EntityRendererProvider.Context ctx) {
            super(parent);
            angel = ctx.bakeLayer(WaveClient.layer("angel_dress"));
            devil = ctx.bakeLayer(WaveClient.layer("devil_dress"));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ReachFolkEntity e, float swing, float amount, float partial, float age, float yaw, float pitch) {
            Realm realm = e.role().realm;
            if (realm == null || e.isInvisible()) return;
            boolean above = realm == Realm.UPPER;
            ModelPart root = above ? angel : devil, back = root.getChild("back"), crown = root.getChild("crown");
            root.getAllParts().forEach(ModelPart::resetPose);
            float t = age + e.getId() * 17F, walk = Math.min(1F, amount);
            if (above) {
                float open = Mth.sin(t * 0.05F) * 0.05F + walk * 0.12F + Math.max(0F, Mth.sin(t * 0.013F) - 0.94F) * 4F;
                for (int s = 1; s >= -1; s -= 2) {
                    ModelPart w = back.getChild(s > 0 ? "wing_l" : "wing_r");
                    w.yRot += s * open;
                    w.zRot -= s * open * 0.6F;
                }
                crown.y += Mth.sin(t * 0.06F) * 0.25F;
            } else {
                ModelPart tail = back;
                for (int i = 1; i <= 5 && tail.hasChild("tail" + i); i++) {
                    tail = tail.getChild("tail" + i);
                    tail.yRot += Mth.sin(t * 0.07F - i * 0.7F) * (0.10F + walk * 0.10F);
                    tail.xRot += Mth.sin(t * 0.043F - i) * 0.05F;
                }
            }
            String id = above ? "angel_dress" : "devil_dress";
            draw(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ProjectZero.id("textures/entity/wave/" + id + ".png"))), light, back, crown);
            draw(pose, buffers.getBuffer(GlowType.of(ProjectZero.id("textures/entity/wave/" + id + "_glow.png"))), 0xF00000, back, crown);
        }

        private void draw(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer to, int light, ModelPart back, ModelPart crown) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            back.render(pose, to, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            crown.render(pose, to, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
