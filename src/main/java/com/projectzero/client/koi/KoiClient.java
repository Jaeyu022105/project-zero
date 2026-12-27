package com.projectzero.client.koi;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.koi.KoiContent;
import com.projectzero.koi.PondBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client set-up for the koi and the bamboo tipper (DESIGN-DOCUMENT §46). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KoiClient {
    private KoiClient() {}

    private static final ModelResourceLocation PIPE = new ModelResourceLocation(ProjectZero.id("block/bamboo_tipper_pipe"), "standalone");

    @SubscribeEvent
    public static void onModels(ModelEvent.RegisterAdditional e) {
        e.register(PIPE);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(KoiModel.LAYER, KoiMesh::create);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(KoiContent.KOI.get(), KoiRenderer::new);
        e.registerBlockEntityRenderer(KoiContent.TIPPER_ENTITY.get(), c -> new TipperRenderer());
    }

    /** The pipe on its axle. Its model lies level along north and south, the mouth to the north; the axle is at (8, 9, 8). */
    private static final class TipperRenderer implements BlockEntityRenderer<PondBlocks.TipperEntity> {
        @Override
        public void render(PondBlocks.TipperEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Minecraft mc = Minecraft.getInstance();
            pose.pushPose();
            pose.translate(0.5, 9 / 16.0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(24 - 58 * be.lean(partial)));  // +: mouth up
            pose.translate(-0.5, -9 / 16.0, -0.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                    mc.getModelManager().getModel(PIPE), 1, 1, 1, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
    }
}
