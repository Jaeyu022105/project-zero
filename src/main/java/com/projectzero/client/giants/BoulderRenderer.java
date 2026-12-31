package com.projectzero.client.giants;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.giants.GiantBoulderEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** A lump of eleven blocks of three kinds, set askew, growing out of the ground into the hand and then turning over in flight. */
public class BoulderRenderer extends EntityRenderer<GiantBoulderEntity> {
    /** Middle, size and turn of each lump. */
    private static final float[][] LUMPS = {{0, 0, 0, 1.45F, 0.3F}, {0.55F, 0.2F, 0.1F, 0.95F, 0.7F}, {-0.5F, 0.15F, 0.3F, 1.0F, 1.1F}, {0.1F, 0.6F, -0.2F, 0.95F, 0.4F}, {-0.1F, -0.6F, 0.1F, 0.9F, 0.9F},
            {0.2F, 0.05F, 0.65F, 0.9F, 0.2F}, {-0.15F, -0.05F, -0.65F, 0.95F, 1.3F}, {0.5F, -0.4F, -0.4F, 0.7F, 0.6F}, {-0.55F, 0.5F, -0.35F, 0.65F, 1.0F}, {0.45F, 0.55F, 0.45F, 0.6F, 0.1F}, {-0.5F, -0.45F, 0.45F, 0.65F, 0.5F}};
    private final BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();

    public BoulderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.9F;
    }

    @Override
    public void render(GiantBoulderEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.tickCount + partial, grown = Mth.clamp(t / 14F, 0.15F, 1F), turn = e.held() ? 0 : t * 0.16F;
        pose.pushPose();
        pose.translate(0, e.getBbHeight() / 2, 0);
        pose.mulPose(new Quaternionf().rotationYXZ(e.getId() * 1.3F + turn * 0.4F, turn, 0));
        float s = 1.05F * (1 - (1 - grown) * (1 - grown));
        pose.scale(s, s, s);
        for (int i = 0; i < LUMPS.length; i++) {
            float[] l = LUMPS[i];
            pose.pushPose();
            pose.translate(l[0], l[1], l[2]);
            pose.mulPose(new Quaternionf().rotationXYZ(l[4], l[4] * 1.7F, l[4] * 0.6F));
            pose.scale(l[3], l[3], l[3]);
            pose.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(e.kind().block(i), pose, buffers, e.kind() == GiantBoulderEntity.Kind.MAGMA && i % 3 == 1 ? 0xF000F0 : light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override public ResourceLocation getTextureLocation(GiantBoulderEntity e) { return TextureAtlas.LOCATION_BLOCKS; }
}
