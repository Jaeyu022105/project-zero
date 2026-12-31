package com.projectzero.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The book on a lectern: under the open sky the wind lifts its pages and turns one over now and then (DESIGN-DOCUMENT.md §48). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LecternPages implements BlockEntityRenderer<LecternBlockEntity> {
    private final BookModel book;

    private LecternPages(BlockEntityRendererProvider.Context context) { book = new BookModel(context.bakeLayer(ModelLayers.BOOK)); }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockEntityType.LECTERN, LecternPages::new);
    }

    @Override
    public void render(LecternBlockEntity lectern, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState s = lectern.getBlockState();
        if (!s.getValue(LecternBlock.HAS_BOOK)) return;
        float right = 0.1F, left = 0.9F;
        if (ClientConfig.BLOCK_MOTION.get() && lectern.getLevel() != null) {
            float open = lectern.getLevel().getBrightness(LightLayer.SKY, lectern.getBlockPos().above()) / 15F;
            float time = lectern.getLevel().getGameTime() % 24000 + partial + (lectern.getBlockPos().hashCode() & 1023);
            right += (0.03F + 0.03F * Mth.sin(time * 0.31F)) * open;
            left -= (0.03F + 0.03F * Mth.sin(time * 0.27F + 1.3F)) * open;
            // one page in nine seconds or so, and only out of doors
            float turn = time % 183F / 14F;
            if (open > 0.5F && turn < 1F) right = Mth.lerp(turn * turn * (3 - 2 * turn), right, left);
        }
        pose.pushPose();
        pose.translate(0.5F, 1.0625F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-s.getValue(LecternBlock.FACING).getClockWise().toYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(67.5F));
        pose.translate(0F, -0.125F, 0F);
        book.setupAnim(0F, right, left, 1.2F);
        VertexConsumer out = EnchantTableRenderer.BOOK_LOCATION.buffer(buffers, RenderType::entitySolid);
        book.renderToBuffer(pose, out, light, overlay);
        pose.popPose();
    }
}
