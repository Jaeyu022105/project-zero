package com.projectzero.client.transit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.city.transit.ElevatorDoorBlock;
import com.projectzero.city.transit.ElevatorDoorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** One leaf of the doors on a floor, sliding into the wall beside it. */
public class ElevatorDoorRenderer implements BlockEntityRenderer<ElevatorDoorBlockEntity> {
    public ElevatorDoorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(ElevatorDoorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState s = be.getBlockState();
        if (be.getLevel() == null || !(s.getBlock() instanceof ElevatorDoorBlock)) return;
        // Lit by the room it faces, not by the shaft lights behind it.
        int room = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(s.getValue(ElevatorDoorBlock.FACING)));
        float slide = ElevatorRenderer.ease(be.open(partial)) * 0.94F;
        pose.pushPose();
        TransitClient.face(pose, s.getValue(ElevatorDoorBlock.FACING));
        pose.translate(s.getValue(ElevatorDoorBlock.RIGHT) ? slide : -slide, 0, 0);
        TransitClient.draw(pose, buffers, TransitClient.LEAF, room);
        pose.popPose();
    }
}
