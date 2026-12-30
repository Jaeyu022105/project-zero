package com.projectzero.client.shrine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.shrine.ShrineContent;
import com.projectzero.shrine.block.BladeBlockEntity;
import com.projectzero.shrine.block.UnclaimedBladeBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The two great swords standing point down in their stones, and the chains that hold the first one, as this player sees them. */
public class StandingBladeRenderer implements BlockEntityRenderer<BladeBlockEntity> {
    /** The fists of the five haulers, seen from the blade, for a cave that faces north (tools/worldgen/shrines.py, anchors). */
    private static final Vec3[] FISTS = {new Vec3(8, 4, -9), new Vec3(10, 4, 4), new Vec3(0, 4, 11), new Vec3(-10, 4, 4), new Vec3(-8, 4, -9)};
    private final Minecraft mc = Minecraft.getInstance();
    private ItemStack edge, unclaimed;

    public StandingBladeRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override public boolean shouldRenderOffScreen(BladeBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 96; }

    @Override
    public void render(BladeBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return;
        boolean chained = state.is(ShrineContent.SEALED_BLADE.get());
        if (chained ? ClientShrine.taken() : state.getValue(UnclaimedBladeBlock.DRAWN)) return;
        if (edge == null) {
            edge = new ItemStack(ShrineContent.GRAVEBORN_EDGE.get());
            unclaimed = new ItemStack(ShrineContent.UNCLAIMED_BLADE_ITEM.get());
        }
        float turn = 180F - state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot(), time = be.getLevel().getGameTime() + partial;
        int bright = Math.max(LightTexture.block(light), 11);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.pushPose();
        float hum = chained ? Mth.sin(time * 0.6F) * 0.35F * (ClientShrine.holds(0) || ClientShrine.holds(2) ? 1F : 0.2F) : 0F;
        pose.translate(0, 1.55, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(180F + hum));                  // point down
        pose.scale(2.4F, 2.4F, 2.4F);
        mc.getItemRenderer().renderStatic(chained ? edge : unclaimed, ItemDisplayContext.NONE, LightTexture.pack(bright, LightTexture.sky(light)), OverlayTexture.NO_OVERLAY, pose, buffers, be.getLevel(), 0);
        pose.popPose();
        if (chained) for (int i = 0; i < FISTS.length; i++) if (ClientShrine.holds(i)) chain(be, pose, buffers, FISTS[i], time + i * 21, turn);
        pose.popPose();
    }

    /** One chain from the sword's guard to a hauler's fists, hanging a little and trembling. */
    private void chain(BladeBlockEntity be, PoseStack pose, MultiBufferSource buffers, Vec3 to, float time, float turn) {
        Vec3 from = new Vec3(0, 2.2, 0);
        int n = (int) Math.ceil(from.distanceTo(to) / 0.94);
        Vec3 last = from;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n, sag = Math.sin(t * Math.PI);
            Vec3 at = from.lerp(to, t).add(0, -0.9 * sag + 0.05 * sag * Math.sin(time * 0.35 + i), 0);
            Vec3 d = at.subtract(last);
            Vec3 world = last.lerp(at, 0.5).yRot(turn * Mth.DEG_TO_RAD);
            int light = LevelRenderer.getLightColor(be.getLevel(), BlockPos.containing(Vec3.atBottomCenterOf(be.getBlockPos()).add(world)));
            pose.pushPose();
            pose.translate(last.x, last.y, last.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
            pose.mulPose(Axis.XP.rotation((float) Math.atan2(Math.hypot(d.x, d.z), d.y)));
            pose.scale(1.5F, (float) d.length(), 1.5F);
            pose.translate(-0.5, 0, -0.5);
            mc.getBlockRenderer().renderSingleBlock(Blocks.CHAIN.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            last = at;
        }
    }
}
