package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** The animal's own markings over its hide ({@link com.projectzero.mobs.drake.WyrmGenes}, tools/mobs/wyrm_marks.py). */
public class WyrmMarksLayer extends RenderLayer<AbstractWyrmEntity, WyrmModel> {
    private final ResourceLocation[] marks = new ResourceLocation[3];

    public WyrmMarksLayer(RenderLayerParent<AbstractWyrmEntity, WyrmModel> parent, String kind) {
        super(parent);
        for (int i = 0; i < 3; i++) marks[i] = ProjectZero.id("textures/entity/wyrm/" + kind + "_marks_" + i + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractWyrmEntity e, float limbSwing,
                       float limbSwingAmount, float partial, float age, float yaw, float pitch) {
        int m = e.genes().marks();
        if (m == 0 || e.isInvisible()) return;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(marks[m - 1])), light,
                LivingEntityRenderer.getOverlayCoords(e, 0F), -1);
    }
}
