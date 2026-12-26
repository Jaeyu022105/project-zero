package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Bloodmoon Warg (DESIGN-DOCUMENT §22f): a heavy-shouldered wolf-beast built in {@code tools/mobs/warg.py}
 * (edit there and re-run; it rewrites the GENERATED block and the texture). Poses in {@link WargPoses}.
 * It trots at walking pace and gallops when it runs; its mane, neck and brush tail lag behind turns
 * ({@link SecondaryMotion}). It carries its head low when it has a target.
 */
public class WargModel extends HierarchicalModel<WargEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("warg"), "main");

    final ModelPart root;
    final ModelPart chest, loins, neck, head, jaw, leftEar, rightEar;
    final ModelPart leftFront, rightFront, leftFrontShin, rightFrontShin;
    final ModelPart leftThigh, rightThigh, leftShank, rightShank;
    final ModelPart[] tail = new ModelPart[4];
    final ModelPart[] mane = new ModelPart[4];

    public WargModel(ModelPart root) {
        this.root = root;
        chest = root.getChild("chest");
        loins = chest.getChild("loins");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftFront = chest.getChild("left_front_leg");
        rightFront = chest.getChild("right_front_leg");
        leftFrontShin = leftFront.getChild("left_front_shin");
        rightFrontShin = rightFront.getChild("right_front_shin");
        leftThigh = loins.getChild("left_thigh");
        rightThigh = loins.getChild("right_thigh");
        leftShank = leftThigh.getChild("left_shank");
        rightShank = rightThigh.getChild("right_shank");
        ModelPart seg = loins;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
        for (int i = 0; i < mane.length; i++) {
            mane[i] = chest.getChild("mane_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/warg.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-4.8F, -5.6F, -6.5F, 9.6F, 9.6F, 7F)
                        .texOffs(35, 0).mirror(false).addBox(-4.2F, -5.2F, -0.5F, 8.4F, 9F, 6.4F)
                        .texOffs(33, 18).mirror(false).addBox(-3.4F, 3.6F, -6.4F, 6.8F, 2.4F, 6.6F)
                        .texOffs(207, 18).mirror(false).addBox(-2.6F, 3.4F, 0F, 5.2F, 1.6F, 5.6F)
                        .texOffs(128, 0).mirror(false).addBox(-4.2F, -6.4F, -5F, 8.4F, 1.8F, 10.6F),
                PartPose.offsetAndRotation(0F, 8.5F, -4F, -0.08F, 0F, 0F));
        p_chest.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(160, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.202F, 2.4F)
                        .texOffs(123, 83).mirror(false).addBox(-0.232F, 1.858F, -0.768F, 0.464F, 1.582F, 1.536F),
                PartPose.offsetAndRotation(4.58F, -2.6F, -5F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(169, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.202F, 2.4F)
                        .texOffs(130, 83).mirror(false).addBox(-0.232F, 1.858F, -0.768F, 0.464F, 1.582F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, -2.6F, -5F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(178, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.918F, 2.4F)
                        .texOffs(128, 70).mirror(false).addBox(-0.232F, 2.462F, -0.768F, 0.464F, 2.098F, 1.536F),
                PartPose.offsetAndRotation(4.58F, -2.6F, -2.911F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(187, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.918F, 2.4F)
                        .texOffs(135, 70).mirror(false).addBox(-0.232F, 2.462F, -0.768F, 0.464F, 2.098F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, -2.6F, -2.911F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(196, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.679F, 2.4F)
                        .texOffs(137, 83).mirror(false).addBox(-0.232F, 2.261F, -0.768F, 0.464F, 1.926F, 1.536F),
                PartPose.offsetAndRotation(4.58F, -2.6F, -0.822F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(205, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.679F, 2.4F)
                        .texOffs(144, 83).mirror(false).addBox(-0.232F, 2.261F, -0.768F, 0.464F, 1.926F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, -2.6F, -0.822F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(214, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.441F, 2.4F)
                        .texOffs(151, 83).mirror(false).addBox(-0.232F, 2.059F, -0.768F, 0.464F, 1.754F, 1.536F),
                PartPose.offsetAndRotation(4.58F, -2.6F, 1.267F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(223, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.441F, 2.4F)
                        .texOffs(158, 83).mirror(false).addBox(-0.232F, 2.059F, -0.768F, 0.464F, 1.754F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, -2.6F, 1.267F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(232, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.202F, 2.4F)
                        .texOffs(165, 83).mirror(false).addBox(-0.232F, 1.858F, -0.768F, 0.464F, 1.582F, 1.536F),
                PartPose.offsetAndRotation(4.58F, -2.6F, 3.356F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(241, 48).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.202F, 2.4F)
                        .texOffs(172, 83).mirror(false).addBox(-0.232F, 1.858F, -0.768F, 0.464F, 1.582F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, -2.6F, 3.356F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(0, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.441F, 2.4F)
                        .texOffs(179, 83).mirror(false).addBox(-0.232F, 2.059F, -0.768F, 0.464F, 1.754F, 1.536F),
                PartPose.offsetAndRotation(4.58F, 0.4F, -3.956F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(9, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.441F, 2.4F)
                        .texOffs(186, 83).mirror(false).addBox(-0.232F, 2.059F, -0.768F, 0.464F, 1.754F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, 0.4F, -3.956F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(18, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.202F, 2.4F)
                        .texOffs(193, 83).mirror(false).addBox(-0.232F, 1.858F, -0.768F, 0.464F, 1.582F, 1.536F),
                PartPose.offsetAndRotation(4.58F, 0.4F, -1.867F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(27, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.202F, 2.4F)
                        .texOffs(200, 83).mirror(false).addBox(-0.232F, 1.858F, -0.768F, 0.464F, 1.582F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, 0.4F, -1.867F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(36, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.918F, 2.4F)
                        .texOffs(142, 70).mirror(false).addBox(-0.232F, 2.462F, -0.768F, 0.464F, 2.098F, 1.536F),
                PartPose.offsetAndRotation(4.58F, 0.4F, 0.222F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(45, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.918F, 2.4F)
                        .texOffs(149, 70).mirror(false).addBox(-0.232F, 2.462F, -0.768F, 0.464F, 2.098F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, 0.4F, 0.222F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(54, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.679F, 2.4F)
                        .texOffs(207, 83).mirror(false).addBox(-0.232F, 2.261F, -0.768F, 0.464F, 1.926F, 1.536F),
                PartPose.offsetAndRotation(4.58F, 0.4F, 2.311F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(63, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.679F, 2.4F)
                        .texOffs(214, 83).mirror(false).addBox(-0.232F, 2.261F, -0.768F, 0.464F, 1.926F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, 0.4F, 2.311F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(72, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.441F, 2.4F)
                        .texOffs(221, 83).mirror(false).addBox(-0.232F, 2.059F, -0.768F, 0.464F, 1.754F, 1.536F),
                PartPose.offsetAndRotation(4.58F, 0.4F, 4.4F, 0.8F, 0F, -0.18F));
        p_chest.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(81, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.441F, 2.4F)
                        .texOffs(228, 83).mirror(false).addBox(-0.232F, 2.059F, -0.768F, 0.464F, 1.754F, 1.536F),
                PartPose.offsetAndRotation(-4.58F, 0.4F, 4.4F, 0.8F, 0F, 0.18F));
        p_chest.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(156, 70).mirror(false).addBox(-1.4F, 0F, -0.65F, 2.8F, 2.944F, 1.3F)
                        .texOffs(235, 83).mirror(false).addBox(-0.812F, 2.484F, -0.416F, 1.624F, 2.116F, 0.832F),
                PartPose.offsetAndRotation(-2.6F, 1.6F, -6.6F, 0.3F, 0F, 0.13F));
        p_chest.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(90, 56).mirror(false).addBox(-1.4F, 0F, -0.65F, 2.8F, 3.84F, 1.3F)
                        .texOffs(242, 83).mirror(false).addBox(-0.812F, 3.24F, -0.416F, 1.624F, 2.76F, 0.832F),
                PartPose.offsetAndRotation(0F, 1.6F, -6.6F, 0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(167, 70).mirror(false).addBox(-1.4F, 0F, -0.65F, 2.8F, 2.944F, 1.3F)
                        .texOffs(249, 83).mirror(false).addBox(-0.812F, 2.484F, -0.416F, 1.624F, 2.116F, 0.832F),
                PartPose.offsetAndRotation(2.6F, 1.6F, -6.6F, 0.3F, 0F, -0.13F));
        PartDefinition p_mane_0 = p_chest.addOrReplaceChild("mane_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.8F, -6F, -0.45F, 0F, 0F));
        p_mane_0.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(178, 70).mirror(false).addBox(-1F, -2.765F, -0.65F, 2F, 2.765F, 1.3F)
                        .texOffs(28, 99).mirror(false).addBox(-0.58F, -4.32F, -0.416F, 1.16F, 1.987F, 0.832F),
                PartPose.offsetAndRotation(-2.4F, 0.88F, 0F, -0.42F, 0F, -0.45F));
        p_mane_0.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(101, 56).mirror(false).addBox(-1F, -3.456F, -0.65F, 2F, 3.456F, 1.3F)
                        .texOffs(0, 89).mirror(false).addBox(-0.58F, -5.4F, -0.416F, 1.16F, 2.484F, 0.832F),
                PartPose.offsetAndRotation(-0.9F, 0.58F, 0F, -0.42F, 0F, -0.14F));
        p_mane_0.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(110, 56).mirror(false).addBox(-1F, -3.249F, -0.65F, 2F, 3.249F, 1.3F)
                        .texOffs(7, 89).mirror(false).addBox(-0.58F, -5.076F, -0.416F, 1.16F, 2.335F, 0.832F),
                PartPose.offsetAndRotation(0.9F, 0.58F, 0F, -0.42F, 0F, 0.14F));
        p_mane_0.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(187, 70).mirror(false).addBox(-1F, -2.765F, -0.65F, 2F, 2.765F, 1.3F)
                        .texOffs(35, 99).mirror(false).addBox(-0.58F, -4.32F, -0.416F, 1.16F, 1.987F, 0.832F),
                PartPose.offsetAndRotation(2.4F, 0.88F, 0F, -0.42F, 0F, 0.45F));
        PartDefinition p_mane_1 = p_chest.addOrReplaceChild("mane_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.8F, -3F, -0.45F, 0F, 0F));
        p_mane_1.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(196, 70).mirror(false).addBox(-1F, -2.56F, -0.65F, 2F, 2.56F, 1.3F)
                        .texOffs(42, 99).mirror(false).addBox(-0.58F, -4F, -0.416F, 1.16F, 1.84F, 0.832F),
                PartPose.offsetAndRotation(-2.4F, 0.88F, 0F, -0.42F, 0F, -0.45F));
        p_mane_1.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(119, 56).mirror(false).addBox(-1F, -3.2F, -0.65F, 2F, 3.2F, 1.3F)
                        .texOffs(14, 89).mirror(false).addBox(-0.58F, -5F, -0.416F, 1.16F, 2.3F, 0.832F),
                PartPose.offsetAndRotation(-0.9F, 0.58F, 0F, -0.42F, 0F, -0.14F));
        p_mane_1.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(128, 56).mirror(false).addBox(-1F, -3.008F, -0.65F, 2F, 3.008F, 1.3F)
                        .texOffs(21, 89).mirror(false).addBox(-0.58F, -4.7F, -0.416F, 1.16F, 2.162F, 0.832F),
                PartPose.offsetAndRotation(0.9F, 0.58F, 0F, -0.42F, 0F, 0.14F));
        p_mane_1.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(205, 70).mirror(false).addBox(-1F, -2.56F, -0.65F, 2F, 2.56F, 1.3F)
                        .texOffs(49, 99).mirror(false).addBox(-0.58F, -4F, -0.416F, 1.16F, 1.84F, 0.832F),
                PartPose.offsetAndRotation(2.4F, 0.88F, 0F, -0.42F, 0F, 0.45F));
        PartDefinition p_mane_2 = p_chest.addOrReplaceChild("mane_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.8F, 0F, -0.45F, 0F, 0F));
        p_mane_2.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(214, 70).mirror(false).addBox(-1F, -2.15F, -0.65F, 2F, 2.15F, 1.3F)
                        .texOffs(56, 99).mirror(false).addBox(-0.58F, -3.36F, -0.416F, 1.16F, 1.546F, 0.832F),
                PartPose.offsetAndRotation(-2.4F, 0.88F, 0F, -0.42F, 0F, -0.45F));
        p_mane_2.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(223, 70).mirror(false).addBox(-1F, -2.688F, -0.65F, 2F, 2.688F, 1.3F)
                        .texOffs(63, 99).mirror(false).addBox(-0.58F, -4.2F, -0.416F, 1.16F, 1.932F, 0.832F),
                PartPose.offsetAndRotation(-0.9F, 0.58F, 0F, -0.42F, 0F, -0.14F));
        p_mane_2.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(232, 70).mirror(false).addBox(-1F, -2.527F, -0.65F, 2F, 2.527F, 1.3F)
                        .texOffs(70, 99).mirror(false).addBox(-0.58F, -3.948F, -0.416F, 1.16F, 1.816F, 0.832F),
                PartPose.offsetAndRotation(0.9F, 0.58F, 0F, -0.42F, 0F, 0.14F));
        p_mane_2.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(241, 70).mirror(false).addBox(-1F, -2.15F, -0.65F, 2F, 2.15F, 1.3F)
                        .texOffs(77, 99).mirror(false).addBox(-0.58F, -3.36F, -0.416F, 1.16F, 1.546F, 0.832F),
                PartPose.offsetAndRotation(2.4F, 0.88F, 0F, -0.42F, 0F, 0.45F));
        PartDefinition p_mane_3 = p_chest.addOrReplaceChild("mane_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.8F, 3F, -0.45F, 0F, 0F));
        p_mane_3.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(28, 89).mirror(false).addBox(-1F, -1.638F, -0.65F, 2F, 1.638F, 1.3F)
                        .texOffs(84, 99).mirror(false).addBox(-0.58F, -2.56F, -0.416F, 1.16F, 1.178F, 0.832F),
                PartPose.offsetAndRotation(-2.4F, 0.88F, 0F, -0.42F, 0F, -0.45F));
        p_mane_3.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(0, 77).mirror(false).addBox(-1F, -2.048F, -0.65F, 2F, 2.048F, 1.3F)
                        .texOffs(91, 99).mirror(false).addBox(-0.58F, -3.2F, -0.416F, 1.16F, 1.472F, 0.832F),
                PartPose.offsetAndRotation(-0.9F, 0.58F, 0F, -0.42F, 0F, -0.14F));
        p_mane_3.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(37, 89).mirror(false).addBox(-1F, -1.925F, -0.65F, 2F, 1.925F, 1.3F)
                        .texOffs(98, 99).mirror(false).addBox(-0.58F, -3.008F, -0.416F, 1.16F, 1.384F, 0.832F),
                PartPose.offsetAndRotation(0.9F, 0.58F, 0F, -0.42F, 0F, 0.14F));
        p_mane_3.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(46, 89).mirror(false).addBox(-1F, -1.638F, -0.65F, 2F, 1.638F, 1.3F)
                        .texOffs(105, 99).mirror(false).addBox(-0.58F, -2.56F, -0.416F, 1.16F, 1.178F, 0.832F),
                PartPose.offsetAndRotation(2.4F, 0.88F, 0F, -0.42F, 0F, 0.45F));
        p_chest.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(194, 0).mirror(false).addBox(-1.2F, -1.8F, -2.4F, 2.4F, 6.6F, 5F),
                PartPose.offsetAndRotation(3.9F, -3.6F, -3.4F, 0.2F, 0F, -0.1F));
        PartDefinition p_left_ruff = p_chest.addOrReplaceChild("left_ruff", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.4F, -2.6F, -5.4F, 0F, -0.2F, -0.2F));
        p_left_ruff.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(137, 56).mirror(false).addBox(-0.6F, 0F, -1.1F, 1.2F, 2.944F, 2.2F)
                        .texOffs(9, 77).mirror(false).addBox(-0.348F, 2.484F, -0.704F, 0.696F, 2.116F, 1.408F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0.75F, 0F, -0.4F));
        p_left_ruff.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(148, 56).mirror(false).addBox(-0.6F, 0F, -1.1F, 1.2F, 2.944F, 2.2F)
                        .texOffs(16, 77).mirror(false).addBox(-0.348F, 2.484F, -0.704F, 0.696F, 2.116F, 1.408F),
                PartPose.offsetAndRotation(0F, 0.3F, 0.5F, 0.75F, 0F, -0.4F));
        p_left_ruff.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(159, 56).mirror(false).addBox(-0.6F, 0F, -1.1F, 1.2F, 2.944F, 2.2F)
                        .texOffs(23, 77).mirror(false).addBox(-0.348F, 2.484F, -0.704F, 0.696F, 2.116F, 1.408F),
                PartPose.offsetAndRotation(0F, 2F, 1F, 0.75F, 0F, -0.4F));
        p_chest.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(211, 0).mirror().addBox(-1.2F, -1.8F, -2.4F, 2.4F, 6.6F, 5F),
                PartPose.offsetAndRotation(-3.9F, -3.6F, -3.4F, 0.2F, 0F, 0.1F));
        PartDefinition p_right_ruff = p_chest.addOrReplaceChild("right_ruff", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.4F, -2.6F, -5.4F, 0F, 0.2F, 0.2F));
        p_right_ruff.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(170, 56).mirror(false).addBox(-0.6F, 0F, -1.1F, 1.2F, 2.944F, 2.2F)
                        .texOffs(30, 77).mirror(false).addBox(-0.348F, 2.484F, -0.704F, 0.696F, 2.116F, 1.408F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0.75F, 0F, 0.4F));
        p_right_ruff.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(181, 56).mirror(false).addBox(-0.6F, 0F, -1.1F, 1.2F, 2.944F, 2.2F)
                        .texOffs(37, 77).mirror(false).addBox(-0.348F, 2.484F, -0.704F, 0.696F, 2.116F, 1.408F),
                PartPose.offsetAndRotation(0F, 0.3F, 0.5F, 0.75F, 0F, 0.4F));
        p_right_ruff.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(192, 56).mirror(false).addBox(-0.6F, 0F, -1.1F, 1.2F, 2.944F, 2.2F)
                        .texOffs(44, 77).mirror(false).addBox(-0.348F, 2.484F, -0.704F, 0.696F, 2.116F, 1.408F),
                PartPose.offsetAndRotation(0F, 2F, 1F, 0.75F, 0F, 0.4F));
        PartDefinition p_loins = p_chest.addOrReplaceChild("loins", CubeListBuilder.create()
                        .texOffs(169, 0).mirror(false).addBox(-3.5F, -3.8F, 0F, 7F, 7.4F, 5F)
                        .texOffs(68, 0).mirror(false).addBox(-4.1F, -4.2F, 4F, 8.2F, 7.8F, 5.4F)
                        .texOffs(232, 18).mirror(false).addBox(-3.2F, -3.4F, 9F, 6.4F, 5.6F, 1.6F)
                        .texOffs(0, 18).mirror(false).addBox(-3.2F, -4.9F, 0.2F, 6.4F, 1.4F, 9F)
                        .texOffs(42, 39).mirror(false).addBox(-2.6F, 3.2F, 0.2F, 5.2F, 1F, 6F),
                PartPose.offsetAndRotation(0F, -1F, 5F, 0.16F, 0F, 0F));
        p_loins.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(203, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.092F, 2.4F)
                        .texOffs(55, 89).mirror(false).addBox(-0.232F, 1.765F, -0.768F, 0.464F, 1.503F, 1.536F),
                PartPose.offsetAndRotation(3.48F, -2F, 0.4F, 0.8F, 0F, -0.2F));
        p_loins.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(212, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.092F, 2.4F)
                        .texOffs(62, 89).mirror(false).addBox(-0.232F, 1.765F, -0.768F, 0.464F, 1.503F, 1.536F),
                PartPose.offsetAndRotation(-3.48F, -2F, 0.4F, 0.8F, 0F, 0.2F));
        p_loins.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(221, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.772F, 2.4F)
                        .texOffs(69, 89).mirror(false).addBox(-0.232F, 2.339F, -0.768F, 0.464F, 1.993F, 1.536F),
                PartPose.offsetAndRotation(3.48F, -2F, 1.84F, 0.8F, 0F, -0.2F));
        p_loins.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(230, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.772F, 2.4F)
                        .texOffs(76, 89).mirror(false).addBox(-0.232F, 2.339F, -0.768F, 0.464F, 1.993F, 1.536F),
                PartPose.offsetAndRotation(-3.48F, -2F, 1.84F, 0.8F, 0F, 0.2F));
        p_loins.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(239, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.545F, 2.4F)
                        .texOffs(83, 89).mirror(false).addBox(-0.232F, 2.148F, -0.768F, 0.464F, 1.83F, 1.536F),
                PartPose.offsetAndRotation(3.48F, -2F, 3.28F, 0.8F, 0F, -0.2F));
        p_loins.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(248, 56).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.545F, 2.4F)
                        .texOffs(90, 89).mirror(false).addBox(-0.232F, 2.148F, -0.768F, 0.464F, 1.83F, 1.536F),
                PartPose.offsetAndRotation(-3.48F, -2F, 3.28F, 0.8F, 0F, 0.2F));
        p_loins.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(0, 63).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.319F, 2.4F)
                        .texOffs(97, 89).mirror(false).addBox(-0.232F, 1.956F, -0.768F, 0.464F, 1.666F, 1.536F),
                PartPose.offsetAndRotation(3.48F, 0.8F, 1.12F, 0.8F, 0F, -0.2F));
        p_loins.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(9, 63).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.319F, 2.4F)
                        .texOffs(104, 89).mirror(false).addBox(-0.232F, 1.956F, -0.768F, 0.464F, 1.666F, 1.536F),
                PartPose.offsetAndRotation(-3.48F, 0.8F, 1.12F, 0.8F, 0F, 0.2F));
        p_loins.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(18, 63).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.092F, 2.4F)
                        .texOffs(111, 89).mirror(false).addBox(-0.232F, 1.765F, -0.768F, 0.464F, 1.503F, 1.536F),
                PartPose.offsetAndRotation(3.48F, 0.8F, 2.56F, 0.8F, 0F, -0.2F));
        p_loins.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(27, 63).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.092F, 2.4F)
                        .texOffs(118, 89).mirror(false).addBox(-0.232F, 1.765F, -0.768F, 0.464F, 1.503F, 1.536F),
                PartPose.offsetAndRotation(-3.48F, 0.8F, 2.56F, 0.8F, 0F, 0.2F));
        p_loins.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(36, 63).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.772F, 2.4F)
                        .texOffs(125, 89).mirror(false).addBox(-0.232F, 2.339F, -0.768F, 0.464F, 1.993F, 1.536F),
                PartPose.offsetAndRotation(3.48F, 0.8F, 4F, 0.8F, 0F, -0.2F));
        p_loins.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(45, 63).mirror(false).addBox(-0.4F, 0F, -1.2F, 0.8F, 2.772F, 2.4F)
                        .texOffs(132, 89).mirror(false).addBox(-0.232F, 2.339F, -0.768F, 0.464F, 1.993F, 1.536F),
                PartPose.offsetAndRotation(-3.48F, 0.8F, 4F, 0.8F, 0F, 0.2F));
        p_loins.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(139, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(112, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(-0.81F, -4.202F, 0.6F, -1.1F, 0F, -0.15F));
        p_loins.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(148, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(119, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(0.81F, -4.202F, 0.6F, -1.1F, 0F, 0.15F));
        p_loins.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(157, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(126, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(-0.81F, -4.202F, 2.55F, -1.1F, 0F, -0.15F));
        p_loins.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(166, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(133, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(0.81F, -4.202F, 2.55F, -1.1F, 0F, 0.15F));
        p_loins.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(175, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(140, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(-0.81F, -4.202F, 4.5F, -1.1F, 0F, -0.15F));
        p_loins.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(184, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(147, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(0.81F, -4.202F, 4.5F, -1.1F, 0F, 0.15F));
        p_loins.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(193, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(154, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(-0.81F, -4.202F, 6.45F, -1.1F, 0F, -0.15F));
        p_loins.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(202, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(161, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(0.81F, -4.202F, 6.45F, -1.1F, 0F, 0.15F));
        p_loins.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(211, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(168, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(-0.81F, -4.202F, 8.4F, -1.1F, 0F, -0.15F));
        p_loins.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(220, 89).mirror(false).addBox(-0.9F, -1.564F, -0.6F, 1.8F, 1.564F, 1.2F)
                        .texOffs(175, 99).mirror(false).addBox(-0.522F, -2.444F, -0.384F, 1.044F, 1.124F, 0.768F),
                PartPose.offsetAndRotation(0.81F, -4.202F, 8.4F, -1.1F, 0F, 0.15F));
        PartDefinition p_left_thigh = p_loins.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(62, 18).mirror(false).addBox(-2.1F, 0F, -3F, 4.2F, 3.624F, 6F)
                        .texOffs(0, 30).mirror(false).addBox(-1.6F, 2.824F, -2F, 3.2F, 3.624F, 4F),
                PartPose.offsetAndRotation(3.2F, 0.4F, 6.6F, -0.52F, 0F, 0F));
        PartDefinition p_left_shank = p_left_thigh.addOrReplaceChild("left_shank", CubeListBuilder.create()
                        .texOffs(17, 30).mirror(false).addBox(-1.45F, 0F, -1.7F, 2.9F, 3.312F, 3.4F)
                        .texOffs(67, 39).mirror(false).addBox(-1.05F, 2.512F, -1.1F, 2.1F, 3.312F, 2.2F),
                PartPose.offsetAndRotation(0F, 6.249F, 0F, 1.16F, 0F, 0F));
        PartDefinition p_d69 = p_left_shank.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(54, 63).mirror(false).addBox(-1F, 0F, -1.1F, 2F, 2.687F, 2.2F)
                        .texOffs(51, 77).mirror(false).addBox(-1F, 1.887F, -1F, 2F, 2.687F, 2F),
                PartPose.offsetAndRotation(0F, 5.624F, 0F, -0.88F, 0F, 0F));
        p_d69.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(60, 77).mirror(false).addBox(-1.47F, 0F, -1.71F, 2.94F, 1.5F, 2.85F)
                        .texOffs(229, 89).mirror(false).addBox(-1.69F, 0.42F, -2.518F, 0.755F, 1.08F, 1.9F)
                        .texOffs(182, 99).mirror(false).addBox(-1.505F, 0.87F, -3.397F, 0.385F, 0.63F, 1.1F)
                        .texOffs(236, 89).mirror(false).addBox(-0.815F, 0.42F, -2.688F, 0.755F, 1.08F, 1.9F)
                        .texOffs(189, 99).mirror(false).addBox(-0.63F, 0.87F, -3.569F, 0.385F, 0.63F, 1.1F)
                        .texOffs(243, 89).mirror(false).addBox(0.06F, 0.42F, -2.688F, 0.755F, 1.08F, 1.9F)
                        .texOffs(196, 99).mirror(false).addBox(0.245F, 0.87F, -3.569F, 0.385F, 0.63F, 1.1F)
                        .texOffs(250, 89).mirror(false).addBox(0.935F, 0.42F, -2.518F, 0.755F, 1.08F, 1.9F)
                        .texOffs(203, 99).mirror(false).addBox(1.12F, 0.87F, -3.397F, 0.385F, 0.63F, 1.1F),
                PartPose.offsetAndRotation(0F, 4.374F, 0F, 0.16F, 0F, 0F));
        p_left_shank.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(210, 99).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.792F, 0.7F)
                        .texOffs(217, 99).mirror(false).addBox(-0.464F, 1.512F, -0.224F, 0.928F, 1.288F, 0.448F),
                PartPose.offsetAndRotation(0F, 1.8F, 1F, 0.4F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(73, 77).mirror(false).addBox(-1.1F, 0F, -0.55F, 2.2F, 2.816F, 1.1F)
                        .texOffs(0, 94).mirror(false).addBox(-0.638F, 2.376F, -0.352F, 1.276F, 2.024F, 0.704F),
                PartPose.offsetAndRotation(0F, 2F, 2.4F, 0.75F, 0F, 0F));
        PartDefinition p_right_thigh = p_loins.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(85, 18).mirror().addBox(-2.1F, 0F, -3F, 4.2F, 3.624F, 6F)
                        .texOffs(32, 30).mirror().addBox(-1.6F, 2.824F, -2F, 3.2F, 3.624F, 4F),
                PartPose.offsetAndRotation(-3.2F, 0.4F, 6.6F, -0.52F, 0F, 0F));
        PartDefinition p_right_shank = p_right_thigh.addOrReplaceChild("right_shank", CubeListBuilder.create()
                        .texOffs(49, 30).mirror().addBox(-1.45F, 0F, -1.7F, 2.9F, 3.312F, 3.4F)
                        .texOffs(80, 39).mirror().addBox(-1.05F, 2.512F, -1.1F, 2.1F, 3.312F, 2.2F),
                PartPose.offsetAndRotation(0F, 6.249F, 0F, 1.16F, 0F, 0F));
        PartDefinition p_d73 = p_right_shank.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(65, 63).mirror().addBox(-1F, 0F, -1.1F, 2F, 2.687F, 2.2F)
                        .texOffs(84, 77).mirror().addBox(-1F, 1.887F, -1F, 2F, 2.687F, 2F),
                PartPose.offsetAndRotation(0F, 5.624F, 0F, -0.88F, 0F, 0F));
        p_d73.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(93, 77).mirror().addBox(-1.47F, 0F, -1.71F, 2.94F, 1.5F, 2.85F)
                        .texOffs(7, 94).mirror().addBox(-1.69F, 0.42F, -2.518F, 0.755F, 1.08F, 1.9F)
                        .texOffs(222, 99).mirror().addBox(-1.505F, 0.87F, -3.397F, 0.385F, 0.63F, 1.1F)
                        .texOffs(14, 94).mirror().addBox(-0.815F, 0.42F, -2.688F, 0.755F, 1.08F, 1.9F)
                        .texOffs(229, 99).mirror().addBox(-0.63F, 0.87F, -3.569F, 0.385F, 0.63F, 1.1F)
                        .texOffs(21, 94).mirror().addBox(0.06F, 0.42F, -2.688F, 0.755F, 1.08F, 1.9F)
                        .texOffs(236, 99).mirror().addBox(0.245F, 0.87F, -3.569F, 0.385F, 0.63F, 1.1F)
                        .texOffs(28, 94).mirror().addBox(0.935F, 0.42F, -2.518F, 0.755F, 1.08F, 1.9F)
                        .texOffs(243, 99).mirror().addBox(1.12F, 0.87F, -3.397F, 0.385F, 0.63F, 1.1F),
                PartPose.offsetAndRotation(0F, 4.374F, 0F, 0.16F, 0F, 0F));
        p_right_shank.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(250, 99).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.792F, 0.7F)
                        .texOffs(0, 104).mirror(false).addBox(-0.464F, 1.512F, -0.224F, 0.928F, 1.288F, 0.448F),
                PartPose.offsetAndRotation(0F, 1.8F, 1F, 0.4F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(106, 77).mirror(false).addBox(-1.1F, 0F, -0.55F, 2.2F, 2.816F, 1.1F)
                        .texOffs(35, 94).mirror(false).addBox(-0.638F, 2.376F, -0.352F, 1.276F, 2.024F, 0.704F),
                PartPose.offsetAndRotation(0F, 2F, 2.4F, 0.75F, 0F, 0F));
        PartDefinition p_tail1 = p_loins.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(108, 18).mirror(false).addBox(-1.064F, -1.064F, 0F, 2.128F, 2.128F, 6F),
                PartPose.offsetAndRotation(0F, -2.6F, 9.6F, -0.65F, 0F, 0F));
        p_tail1.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(93, 39).mirror(false).addBox(-0.56F, -0.56F, 0F, 1.12F, 1.12F, 4.462F)
                        .texOffs(42, 94).mirror(false).addBox(-0.308F, -0.308F, 4.208F, 0.616F, 0.616F, 2.167F),
                PartPose.offsetAndRotation(0F, -0.84F, 0.9F, 0.42F, 0F, 0F));
        p_tail1.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(64, 30).mirror(false).addBox(-0.56F, -0.56F, 0F, 1.12F, 1.12F, 5.25F)
                        .texOffs(51, 94).mirror(false).addBox(-0.308F, -0.308F, 4.95F, 0.616F, 0.616F, 2.55F),
                PartPose.offsetAndRotation(0.727F, -0.42F, 0.9F, 0.21F, 0.364F, 0F));
        p_tail1.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(108, 39).mirror(false).addBox(-0.56F, -0.56F, 0F, 1.12F, 1.12F, 4.462F)
                        .texOffs(60, 94).mirror(false).addBox(-0.308F, -0.308F, 4.208F, 0.616F, 0.616F, 2.167F),
                PartPose.offsetAndRotation(0.727F, 0.42F, 0.9F, -0.21F, 0.364F, 0F));
        p_tail1.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(81, 30).mirror(false).addBox(-0.56F, -0.56F, 0F, 1.12F, 1.12F, 5.25F)
                        .texOffs(69, 94).mirror(false).addBox(-0.308F, -0.308F, 4.95F, 0.616F, 0.616F, 2.55F),
                PartPose.offsetAndRotation(0F, 0.84F, 0.9F, -0.42F, 0F, 0F));
        p_tail1.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(123, 39).mirror(false).addBox(-0.56F, -0.56F, 0F, 1.12F, 1.12F, 4.462F)
                        .texOffs(78, 94).mirror(false).addBox(-0.308F, -0.308F, 4.208F, 0.616F, 0.616F, 2.167F),
                PartPose.offsetAndRotation(-0.727F, 0.42F, 0.9F, -0.21F, -0.364F, 0F));
        p_tail1.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(98, 30).mirror(false).addBox(-0.56F, -0.56F, 0F, 1.12F, 1.12F, 5.25F)
                        .texOffs(87, 94).mirror(false).addBox(-0.308F, -0.308F, 4.95F, 0.616F, 0.616F, 2.55F),
                PartPose.offsetAndRotation(-0.727F, -0.42F, 0.9F, 0.21F, -0.364F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(127, 18).mirror(false).addBox(-1.368F, -1.368F, 0F, 2.736F, 2.736F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.25F, 0F, 0F));
        p_tail2.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(138, 39).mirror(false).addBox(-0.72F, -0.72F, 0F, 1.44F, 1.44F, 4.091F)
                        .texOffs(5, 104).mirror(false).addBox(-0.396F, -0.396F, 3.857F, 0.792F, 0.792F, 1.987F),
                PartPose.offsetAndRotation(0F, -1.08F, 0.825F, 0.42F, 0F, 0F));
        p_tail2.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(153, 39).mirror(false).addBox(-0.72F, -0.72F, 0F, 1.44F, 1.44F, 4.812F)
                        .texOffs(96, 94).mirror(false).addBox(-0.396F, -0.396F, 4.538F, 0.792F, 0.792F, 2.338F),
                PartPose.offsetAndRotation(0.935F, -0.54F, 0.825F, 0.21F, 0.364F, 0F));
        p_tail2.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(168, 39).mirror(false).addBox(-0.72F, -0.72F, 0F, 1.44F, 1.44F, 4.091F)
                        .texOffs(12, 104).mirror(false).addBox(-0.396F, -0.396F, 3.857F, 0.792F, 0.792F, 1.987F),
                PartPose.offsetAndRotation(0.935F, 0.54F, 0.825F, -0.21F, 0.364F, 0F));
        p_tail2.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(183, 39).mirror(false).addBox(-0.72F, -0.72F, 0F, 1.44F, 1.44F, 4.812F)
                        .texOffs(105, 94).mirror(false).addBox(-0.396F, -0.396F, 4.538F, 0.792F, 0.792F, 2.338F),
                PartPose.offsetAndRotation(0F, 1.08F, 0.825F, -0.42F, 0F, 0F));
        p_tail2.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(198, 39).mirror(false).addBox(-0.72F, -0.72F, 0F, 1.44F, 1.44F, 4.091F)
                        .texOffs(19, 104).mirror(false).addBox(-0.396F, -0.396F, 3.857F, 0.792F, 0.792F, 1.987F),
                PartPose.offsetAndRotation(-0.935F, 0.54F, 0.825F, -0.21F, -0.364F, 0F));
        p_tail2.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(213, 39).mirror(false).addBox(-0.72F, -0.72F, 0F, 1.44F, 1.44F, 4.812F)
                        .texOffs(114, 94).mirror(false).addBox(-0.396F, -0.396F, 4.538F, 0.792F, 0.792F, 2.338F),
                PartPose.offsetAndRotation(-0.935F, -0.54F, 0.825F, 0.21F, -0.364F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(146, 18).mirror(false).addBox(-1.52F, -1.52F, 0F, 3.04F, 3.04F, 5F),
                PartPose.offsetAndRotation(0F, 0F, 5.1F, -0.15F, 0F, 0F));
        p_tail3.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(76, 63).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 3.719F)
                        .texOffs(26, 104).mirror(false).addBox(-0.44F, -0.44F, 3.506F, 0.88F, 0.88F, 1.806F),
                PartPose.offsetAndRotation(0F, -1.2F, 0.75F, 0.42F, 0F, 0F));
        p_tail3.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(228, 39).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 4.375F)
                        .texOffs(123, 94).mirror(false).addBox(-0.44F, -0.44F, 4.125F, 0.88F, 0.88F, 2.125F),
                PartPose.offsetAndRotation(1.039F, -0.6F, 0.75F, 0.21F, 0.364F, 0F));
        p_tail3.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(89, 63).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 3.719F)
                        .texOffs(33, 104).mirror(false).addBox(-0.44F, -0.44F, 3.506F, 0.88F, 0.88F, 1.806F),
                PartPose.offsetAndRotation(1.039F, 0.6F, 0.75F, -0.21F, 0.364F, 0F));
        p_tail3.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(0, 48).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 4.375F)
                        .texOffs(132, 94).mirror(false).addBox(-0.44F, -0.44F, 4.125F, 0.88F, 0.88F, 2.125F),
                PartPose.offsetAndRotation(0F, 1.2F, 0.75F, -0.42F, 0F, 0F));
        p_tail3.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(102, 63).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 3.719F)
                        .texOffs(40, 104).mirror(false).addBox(-0.44F, -0.44F, 3.506F, 0.88F, 0.88F, 1.806F),
                PartPose.offsetAndRotation(-1.039F, 0.6F, 0.75F, -0.21F, -0.364F, 0F));
        p_tail3.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(15, 48).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 4.375F)
                        .texOffs(141, 94).mirror(false).addBox(-0.44F, -0.44F, 4.125F, 0.88F, 0.88F, 2.125F),
                PartPose.offsetAndRotation(-1.039F, -0.6F, 0.75F, 0.21F, -0.364F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(115, 30).mirror(false).addBox(-1.292F, -1.292F, 0F, 2.584F, 2.584F, 4.5F),
                PartPose.offsetAndRotation(0F, 0F, 4.6F, -0.1F, 0F, 0F));
        p_tail4.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(115, 63).mirror(false).addBox(-0.68F, -0.68F, 0F, 1.36F, 1.36F, 3.347F)
                        .texOffs(47, 104).mirror(false).addBox(-0.374F, -0.374F, 3.156F, 0.748F, 0.748F, 1.626F),
                PartPose.offsetAndRotation(0F, -1.02F, 0.675F, 0.42F, 0F, 0F));
        p_tail4.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(128, 63).mirror(false).addBox(-0.68F, -0.68F, 0F, 1.36F, 1.36F, 3.937F)
                        .texOffs(54, 104).mirror(false).addBox(-0.374F, -0.374F, 3.713F, 0.748F, 0.748F, 1.913F),
                PartPose.offsetAndRotation(0.883F, -0.51F, 0.675F, 0.21F, 0.364F, 0F));
        p_tail4.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(141, 63).mirror(false).addBox(-0.68F, -0.68F, 0F, 1.36F, 1.36F, 3.347F)
                        .texOffs(61, 104).mirror(false).addBox(-0.374F, -0.374F, 3.156F, 0.748F, 0.748F, 1.626F),
                PartPose.offsetAndRotation(0.883F, 0.51F, 0.675F, -0.21F, 0.364F, 0F));
        p_tail4.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(154, 63).mirror(false).addBox(-0.68F, -0.68F, 0F, 1.36F, 1.36F, 3.937F)
                        .texOffs(68, 104).mirror(false).addBox(-0.374F, -0.374F, 3.713F, 0.748F, 0.748F, 1.913F),
                PartPose.offsetAndRotation(0F, 1.02F, 0.675F, -0.42F, 0F, 0F));
        p_tail4.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(167, 63).mirror(false).addBox(-0.68F, -0.68F, 0F, 1.36F, 1.36F, 3.347F)
                        .texOffs(75, 104).mirror(false).addBox(-0.374F, -0.374F, 3.156F, 0.748F, 0.748F, 1.626F),
                PartPose.offsetAndRotation(-0.883F, 0.51F, 0.675F, -0.21F, -0.364F, 0F));
        p_tail4.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(180, 63).mirror(false).addBox(-0.68F, -0.68F, 0F, 1.36F, 1.36F, 3.937F)
                        .texOffs(82, 104).mirror(false).addBox(-0.374F, -0.374F, 3.713F, 0.748F, 0.748F, 1.913F),
                PartPose.offsetAndRotation(-0.883F, -0.51F, 0.675F, 0.21F, -0.364F, 0F));
        PartDefinition p_left_front_leg = p_chest.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(165, 18).mirror(false).addBox(-2.1F, 0F, -2.5F, 4.2F, 3.617F, 5F)
                        .texOffs(132, 30).mirror(false).addBox(-1.6F, 2.817F, -1.8F, 3.2F, 3.617F, 3.6F),
                PartPose.offsetAndRotation(3.6F, 1.2F, -3.2F, 0.5F, 0F, 0F));
        PartDefinition p_left_front_shin = p_left_front_leg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(149, 30).mirror(false).addBox(-1.5F, 0F, -1.6F, 3F, 3.334F, 3.2F)
                        .texOffs(30, 48).mirror(false).addBox(-1.15F, 2.534F, -1.2F, 2.3F, 3.334F, 2.4F),
                PartPose.offsetAndRotation(0F, 6.234F, 0F, -0.76F, 0F, 0F));
        PartDefinition p_d101 = p_left_front_shin.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(117, 77).mirror(false).addBox(-1.15F, 0F, -1.2F, 2.3F, 1.492F, 2.4F)
                        .texOffs(130, 77).mirror(false).addBox(-1.25F, 0.692F, -1.3F, 2.5F, 1.492F, 2.6F),
                PartPose.offsetAndRotation(0F, 5.668F, 0F, 0.48F, 0F, 0F));
        p_d101.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(193, 63).mirror(false).addBox(-1.68F, 0F, -1.89F, 3.36F, 1.7F, 3.15F)
                        .texOffs(143, 77).mirror(false).addBox(-1.94F, 0.476F, -2.783F, 0.88F, 1.224F, 2.1F)
                        .texOffs(89, 104).mirror(false).addBox(-1.72F, 0.986F, -3.823F, 0.44F, 0.714F, 1.3F)
                        .texOffs(152, 77).mirror(false).addBox(-0.94F, 0.476F, -2.972F, 0.88F, 1.224F, 2.1F)
                        .texOffs(96, 104).mirror(false).addBox(-0.72F, 0.986F, -4.011F, 0.44F, 0.714F, 1.3F)
                        .texOffs(161, 77).mirror(false).addBox(0.06F, 0.476F, -2.972F, 0.88F, 1.224F, 2.1F)
                        .texOffs(103, 104).mirror(false).addBox(0.28F, 0.986F, -4.011F, 0.44F, 0.714F, 1.3F)
                        .texOffs(170, 77).mirror(false).addBox(1.06F, 0.476F, -2.783F, 0.88F, 1.224F, 2.1F)
                        .texOffs(110, 104).mirror(false).addBox(1.28F, 0.986F, -3.823F, 0.44F, 0.714F, 1.3F),
                PartPose.offsetAndRotation(0F, 1.984F, 0F, -0.14F, 0F, 0F));
        p_left_front_shin.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(117, 104).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.536F, 0.7F)
                        .texOffs(124, 104).mirror(false).addBox(-0.464F, 1.296F, -0.224F, 0.928F, 1.104F, 0.448F),
                PartPose.offsetAndRotation(0F, 0.8F, 1.2F, 0.5F, 0F, 0F));
        p_left_front_shin.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(129, 104).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.536F, 0.7F)
                        .texOffs(136, 104).mirror(false).addBox(-0.464F, 1.296F, -0.224F, 0.928F, 1.104F, 0.448F),
                PartPose.offsetAndRotation(0F, 2.5F, 1.2F, 0.5F, 0F, 0F));
        p_left_front_leg.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(150, 94).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.176F, 1F)
                        .texOffs(141, 104).mirror(false).addBox(-0.58F, 1.836F, -0.32F, 1.16F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(0F, 4F, 1.6F, 0.7F, 0F, 0F));
        PartDefinition p_right_front_leg = p_chest.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(186, 18).mirror().addBox(-2.1F, 0F, -2.5F, 4.2F, 3.617F, 5F)
                        .texOffs(164, 30).mirror().addBox(-1.6F, 2.817F, -1.8F, 3.2F, 3.617F, 3.6F),
                PartPose.offsetAndRotation(-3.6F, 1.2F, -3.2F, 0.5F, 0F, 0F));
        PartDefinition p_right_front_shin = p_right_front_leg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(181, 30).mirror().addBox(-1.5F, 0F, -1.6F, 3F, 3.334F, 3.2F)
                        .texOffs(43, 48).mirror().addBox(-1.15F, 2.534F, -1.2F, 2.3F, 3.334F, 2.4F),
                PartPose.offsetAndRotation(0F, 6.234F, 0F, -0.76F, 0F, 0F));
        PartDefinition p_d106 = p_right_front_shin.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(179, 77).mirror().addBox(-1.15F, 0F, -1.2F, 2.3F, 1.492F, 2.4F)
                        .texOffs(192, 77).mirror().addBox(-1.25F, 0.692F, -1.3F, 2.5F, 1.492F, 2.6F),
                PartPose.offsetAndRotation(0F, 5.668F, 0F, 0.48F, 0F, 0F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(210, 63).mirror().addBox(-1.68F, 0F, -1.89F, 3.36F, 1.7F, 3.15F)
                        .texOffs(205, 77).mirror().addBox(-1.94F, 0.476F, -2.783F, 0.88F, 1.224F, 2.1F)
                        .texOffs(148, 104).mirror().addBox(-1.72F, 0.986F, -3.823F, 0.44F, 0.714F, 1.3F)
                        .texOffs(214, 77).mirror().addBox(-0.94F, 0.476F, -2.972F, 0.88F, 1.224F, 2.1F)
                        .texOffs(155, 104).mirror().addBox(-0.72F, 0.986F, -4.011F, 0.44F, 0.714F, 1.3F)
                        .texOffs(223, 77).mirror().addBox(0.06F, 0.476F, -2.972F, 0.88F, 1.224F, 2.1F)
                        .texOffs(162, 104).mirror().addBox(0.28F, 0.986F, -4.011F, 0.44F, 0.714F, 1.3F)
                        .texOffs(232, 77).mirror().addBox(1.06F, 0.476F, -2.783F, 0.88F, 1.224F, 2.1F)
                        .texOffs(169, 104).mirror().addBox(1.28F, 0.986F, -3.823F, 0.44F, 0.714F, 1.3F),
                PartPose.offsetAndRotation(0F, 1.984F, 0F, -0.14F, 0F, 0F));
        p_right_front_shin.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(176, 104).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.536F, 0.7F)
                        .texOffs(183, 104).mirror(false).addBox(-0.464F, 1.296F, -0.224F, 0.928F, 1.104F, 0.448F),
                PartPose.offsetAndRotation(0F, 0.8F, 1.2F, 0.5F, 0F, 0F));
        p_right_front_shin.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(188, 104).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.536F, 0.7F)
                        .texOffs(195, 104).mirror(false).addBox(-0.464F, 1.296F, -0.224F, 0.928F, 1.104F, 0.448F),
                PartPose.offsetAndRotation(0F, 2.5F, 1.2F, 0.5F, 0F, 0F));
        p_right_front_leg.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(157, 94).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.176F, 1F)
                        .texOffs(200, 104).mirror(false).addBox(-0.58F, 1.836F, -0.32F, 1.16F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(0F, 4F, 1.6F, 0.7F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(99, 0).mirror(false).addBox(-3.2F, -3.4F, -6F, 6.4F, 6.6F, 7F)
                        .texOffs(196, 30).mirror(false).addBox(-2.4F, 2.4F, -5.6F, 4.8F, 1.6F, 6F),
                PartPose.offsetAndRotation(0F, -2F, -6F, 0.35F, 0F, 0F));
        PartDefinition p_neck_mane = p_neck.addOrReplaceChild("neck_mane", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, -1.6F, 0F, 0F, 0F));
        p_neck_mane.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(241, 77).mirror(false).addBox(-1.25F, -2.258F, -0.6F, 2.5F, 2.258F, 1.2F)
                        .texOffs(207, 104).mirror(false).addBox(-0.725F, -3.528F, -0.384F, 1.45F, 1.623F, 0.768F),
                PartPose.offsetAndRotation(-2.461F, 2.199F, 0F, -0.7F, 0F, -2.3F));
        p_neck_mane.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(0, 83).mirror(false).addBox(-1.25F, -2.688F, -0.6F, 2.5F, 2.688F, 1.2F)
                        .texOffs(214, 104).mirror(false).addBox(-0.725F, -4.2F, -0.384F, 1.45F, 1.932F, 0.768F),
                PartPose.offsetAndRotation(-3.261F, 0.507F, 0F, -0.7F, 0F, -1.725F));
        p_neck_mane.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(11, 83).mirror(false).addBox(-1.25F, -2.258F, -0.6F, 2.5F, 2.258F, 1.2F)
                        .texOffs(221, 104).mirror(false).addBox(-0.725F, -3.528F, -0.384F, 1.45F, 1.623F, 0.768F),
                PartPose.offsetAndRotation(-3.012F, -1.348F, 0F, -0.7F, 0F, -1.15F));
        p_neck_mane.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(22, 83).mirror(false).addBox(-1.25F, -2.688F, -0.6F, 2.5F, 2.688F, 1.2F)
                        .texOffs(228, 104).mirror(false).addBox(-0.725F, -4.2F, -0.384F, 1.45F, 1.932F, 0.768F),
                PartPose.offsetAndRotation(-1.795F, -2.769F, 0F, -0.7F, 0F, -0.575F));
        p_neck_mane.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(33, 83).mirror(false).addBox(-1.25F, -2.258F, -0.6F, 2.5F, 2.258F, 1.2F)
                        .texOffs(235, 104).mirror(false).addBox(-0.725F, -3.528F, -0.384F, 1.45F, 1.623F, 0.768F),
                PartPose.offsetAndRotation(0F, -3.3F, 0F, -0.7F, 0F, 0F));
        p_neck_mane.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(44, 83).mirror(false).addBox(-1.25F, -2.688F, -0.6F, 2.5F, 2.688F, 1.2F)
                        .texOffs(242, 104).mirror(false).addBox(-0.725F, -4.2F, -0.384F, 1.45F, 1.932F, 0.768F),
                PartPose.offsetAndRotation(1.795F, -2.769F, 0F, -0.7F, 0F, 0.575F));
        p_neck_mane.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(55, 83).mirror(false).addBox(-1.25F, -2.258F, -0.6F, 2.5F, 2.258F, 1.2F)
                        .texOffs(249, 104).mirror(false).addBox(-0.725F, -3.528F, -0.384F, 1.45F, 1.623F, 0.768F),
                PartPose.offsetAndRotation(3.012F, -1.348F, 0F, -0.7F, 0F, 1.15F));
        p_neck_mane.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(66, 83).mirror(false).addBox(-1.25F, -2.688F, -0.6F, 2.5F, 2.688F, 1.2F)
                        .texOffs(0, 108).mirror(false).addBox(-0.725F, -4.2F, -0.384F, 1.45F, 1.932F, 0.768F),
                PartPose.offsetAndRotation(3.261F, 0.507F, 0F, -0.7F, 0F, 1.725F));
        p_neck_mane.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(77, 83).mirror(false).addBox(-1.25F, -2.258F, -0.6F, 2.5F, 2.258F, 1.2F)
                        .texOffs(7, 108).mirror(false).addBox(-0.725F, -3.528F, -0.384F, 1.45F, 1.623F, 0.768F),
                PartPose.offsetAndRotation(2.461F, 2.199F, 0F, -0.7F, 0F, 2.3F));
        p_neck_mane.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(14, 108).mirror(false).addBox(-1.15F, -1.828F, -0.5F, 2.3F, 1.828F, 1F)
                        .texOffs(23, 108).mirror(false).addBox(-0.667F, -2.856F, -0.32F, 1.334F, 1.314F, 0.64F),
                PartPose.offsetAndRotation(-2.728F, 1.248F, -3F, -0.85F, 0F, -2F));
        p_neck_mane.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(164, 94).mirror(false).addBox(-1.15F, -2.176F, -0.5F, 2.3F, 2.176F, 1F)
                        .texOffs(30, 108).mirror(false).addBox(-0.667F, -3.4F, -0.32F, 1.334F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(-2.916F, -0.706F, -3F, -0.85F, 0F, -1.333F));
        p_neck_mane.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(37, 108).mirror(false).addBox(-1.15F, -1.828F, -0.5F, 2.3F, 1.828F, 1F)
                        .texOffs(46, 108).mirror(false).addBox(-0.667F, -2.856F, -0.32F, 1.334F, 1.314F, 0.64F),
                PartPose.offsetAndRotation(-1.855F, -2.358F, -3F, -0.85F, 0F, -0.667F));
        p_neck_mane.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(173, 94).mirror(false).addBox(-1.15F, -2.176F, -0.5F, 2.3F, 2.176F, 1F)
                        .texOffs(53, 108).mirror(false).addBox(-0.667F, -3.4F, -0.32F, 1.334F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(0F, -3F, -3F, -0.85F, 0F, 0F));
        p_neck_mane.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(60, 108).mirror(false).addBox(-1.15F, -1.828F, -0.5F, 2.3F, 1.828F, 1F)
                        .texOffs(69, 108).mirror(false).addBox(-0.667F, -2.856F, -0.32F, 1.334F, 1.314F, 0.64F),
                PartPose.offsetAndRotation(1.855F, -2.358F, -3F, -0.85F, 0F, 0.667F));
        p_neck_mane.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(182, 94).mirror(false).addBox(-1.15F, -2.176F, -0.5F, 2.3F, 2.176F, 1F)
                        .texOffs(76, 108).mirror(false).addBox(-0.667F, -3.4F, -0.32F, 1.334F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(2.916F, -0.706F, -3F, -0.85F, 0F, 1.333F));
        p_neck_mane.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(83, 108).mirror(false).addBox(-1.15F, -1.828F, -0.5F, 2.3F, 1.828F, 1F)
                        .texOffs(92, 108).mirror(false).addBox(-0.667F, -2.856F, -0.32F, 1.334F, 1.314F, 0.64F),
                PartPose.offsetAndRotation(2.728F, 1.248F, -3F, -0.85F, 0F, 2F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(228, 0).mirror(false).addBox(-3.3F, -3.4F, -5.4F, 6.6F, 6F, 6F)
                        .texOffs(227, 63).mirror(false).addBox(-2.4F, -4.1F, -4.4F, 4.8F, 1F, 4.2F)
                        .texOffs(56, 48).mirror(false).addBox(-2.9F, 2F, -4.8F, 5.8F, 1.2F, 4.8F)
                        .texOffs(79, 48).mirror(false).addBox(-2.4F, -1.5F, -7.2F, 4.8F, 3.7F, 2.8F)
                        .texOffs(96, 48).mirror(false).addBox(-2F, -1.325F, -9.4F, 4F, 3.2F, 2.8F)
                        .texOffs(0, 70).mirror(false).addBox(-1.6F, -1.15F, -11.6F, 3.2F, 2.7F, 2.8F)
                        .texOffs(191, 94).mirror(false).addBox(-1.045F, -1.535F, -12.425F, 2.09F, 1.32F, 1.32F)
                        .texOffs(17, 112).mirror(false).addBox(0.242F, -1.04F, -12.535F, 0.55F, 0.462F, 0.3F)
                        .texOffs(22, 112).mirror().addBox(-0.792F, -1.04F, -12.535F, 0.55F, 0.462F, 0.3F)
                        .texOffs(99, 108).mirror(false).addBox(-0.22F, -0.27F, -11.8F, 0.44F, 1.82F, 0.4F)
                        .texOffs(219, 30).mirror(false).addBox(1.25F, 0.8F, -11.5F, 0.5F, 0.95F, 6.072F)
                        .texOffs(27, 112).mirror(false).addBox(0.15F, 1.45F, -11.55F, 0.45F, 0.7F, 0.45F)
                        .texOffs(32, 112).mirror(false).addBox(0.75F, 1.45F, -11.55F, 0.4F, 0.6F, 0.45F)
                        .texOffs(37, 112).mirror(false).addBox(1.05F, 1.45F, -9.9F, 0.5F, 0.95F, 0.6F)
                        .texOffs(42, 112).mirror(false).addBox(1.237F, 1.45F, -8.533F, 0.5F, 0.61F, 0.6F)
                        .texOffs(47, 112).mirror(false).addBox(1.423F, 1.45F, -7.167F, 0.5F, 0.792F, 0.6F)
                        .texOffs(52, 112).mirror(false).addBox(1.61F, 1.45F, -5.8F, 0.5F, 0.499F, 0.6F)
                        .texOffs(236, 30).mirror().addBox(-1.75F, 0.8F, -11.5F, 0.5F, 0.95F, 6.072F)
                        .texOffs(57, 112).mirror().addBox(-0.6F, 1.45F, -11.55F, 0.45F, 0.7F, 0.45F)
                        .texOffs(62, 112).mirror().addBox(-1.15F, 1.45F, -11.55F, 0.4F, 0.6F, 0.45F)
                        .texOffs(67, 112).mirror().addBox(-1.55F, 1.45F, -9.9F, 0.5F, 0.95F, 0.6F)
                        .texOffs(72, 112).mirror().addBox(-1.737F, 1.45F, -8.533F, 0.5F, 0.61F, 0.6F)
                        .texOffs(77, 112).mirror().addBox(-1.923F, 1.45F, -7.167F, 0.5F, 0.792F, 0.6F)
                        .texOffs(82, 112).mirror().addBox(-2.11F, 1.45F, -5.8F, 0.5F, 0.499F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, -5.5F, -0.32F, 0F, 0F));
        p_head.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(15, 70).mirror(false).addBox(-1.9F, 0F, -3.9F, 3.8F, 1.8F, 4F),
                PartPose.offsetAndRotation(0F, -3.9F, -3.6F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(0, 39).mirror(false).addBox(-1.024F, -0.35F, -6.7F, 2.048F, 0.9F, 7F),
                PartPose.offsetAndRotation(0F, -1.75F, -4.6F, 0.053F, 0F, 0F));
        p_head.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(87, 112).mirror(false).addBox(-1.99F, -0.5F, -0.35F, 3.98F, 0.9F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.45F, -5.8F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(98, 112).mirror(false).addBox(-1.79F, -0.5F, -0.35F, 3.58F, 0.9F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.25F, -7.1F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(109, 112).mirror(false).addBox(-1.59F, -0.5F, -0.35F, 3.18F, 0.9F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.05F, -8.4F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(104, 108).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 1.14F, 0.75F)
                        .texOffs(120, 112).mirror(false).addBox(-0.225F, 0.95F, -0.225F, 0.45F, 0.95F, 0.45F),
                PartPose.offsetAndRotation(1.1F, 1.35F, -10.9F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(109, 108).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 1.14F, 0.75F)
                        .texOffs(125, 112).mirror(false).addBox(-0.225F, 0.95F, -0.225F, 0.45F, 0.95F, 0.45F),
                PartPose.offsetAndRotation(-1.1F, 1.35F, -10.9F, 0F, 0F, 0F));
        PartDefinition p_d134 = p_head.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(114, 108).mirror(false).addBox(-1.275F, -0.95F, -0.3F, 2.55F, 2F, 1F)
                        .texOffs(123, 108).mirror(false).addBox(-0.875F, -0.6F, -0.65F, 1.75F, 1.2F, 0.6F)
                        .texOffs(130, 108).mirror(false).addBox(-0.21F, -0.6F, -0.75F, 0.42F, 1.2F, 0.3F),
                PartPose.offsetAndRotation(2.05F, -1.95F, -5.6F, 0F, -0.3F, -0.3F));
        p_d134.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(202, 94).mirror(false).addBox(-1.015F, 0F, -0.64F, 2.03F, 1.48F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.74F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(135, 108).mirror(false).addBox(-1.575F, -0.75F, -0.95F, 3.15F, 1F, 1.9F)
                        .texOffs(148, 108).mirror(false).addBox(-0.975F, -1.25F, -0.4F, 2.15F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(2.05F, -2.9F, -5.7F, 0.12F, -0.3F, -0.4F));
        p_head.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(32, 70).mirror(false).addBox(-0.6F, -1.1F, -0.4F, 1.2F, 2.2F, 2.508F)
                        .texOffs(213, 94).mirror(false).addBox(-0.4F, -0.7F, 2.28F, 0.8F, 1.4F, 1.52F),
                PartPose.offsetAndRotation(3F, -1.6F, -3.8F, 0.225F, 0.42F, 0F));
        p_head.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(43, 70).mirror(false).addBox(-0.6F, -1.1F, -0.4F, 1.2F, 2.2F, 2.904F)
                        .texOffs(220, 94).mirror(false).addBox(-0.4F, -0.7F, 2.64F, 0.8F, 1.4F, 1.76F),
                PartPose.offsetAndRotation(3F, 0.2F, -3.8F, -0.045F, 0.42F, 0F));
        p_head.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(54, 70).mirror(false).addBox(-0.6F, -1.1F, -0.4F, 1.2F, 2.2F, 2.376F)
                        .texOffs(227, 94).mirror(false).addBox(-0.4F, -0.7F, 2.16F, 0.8F, 1.4F, 1.44F),
                PartPose.offsetAndRotation(3F, 1.8F, -3.8F, -0.36F, 0.42F, 0F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(88, 83).mirror(false).addBox(-1.2F, -2.2F, -0.55F, 2.4F, 2.6F, 1.1F)
                        .texOffs(159, 108).mirror(false).addBox(-0.864F, -3.36F, -0.462F, 1.728F, 1.44F, 0.924F)
                        .texOffs(130, 112).mirror(false).addBox(-0.432F, -4F, -0.352F, 0.864F, 0.96F, 0.704F)
                        .texOffs(234, 94).mirror(false).addBox(-0.672F, -2.64F, -0.67F, 1.344F, 2.48F, 0.3F),
                PartPose.offsetAndRotation(2.2F, -3.4F, -1.8F, -0.35F, -0.3F, 0.32F));
        p_left_ear.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(166, 108).mirror(false).addBox(-0.36F, -1.024F, -0.25F, 0.72F, 1.024F, 0.5F)
                        .texOffs(135, 112).mirror(false).addBox(-0.209F, -1.6F, -0.16F, 0.418F, 0.736F, 0.32F),
                PartPose.offsetAndRotation(-0.48F, 0.2F, -0.55F, -0.35F, 0F, -0.25F));
        p_left_ear.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(171, 108).mirror(false).addBox(-0.36F, -1.024F, -0.25F, 0.72F, 1.024F, 0.5F)
                        .texOffs(140, 112).mirror(false).addBox(-0.209F, -1.6F, -0.16F, 0.418F, 0.736F, 0.32F),
                PartPose.offsetAndRotation(0.48F, 0.2F, -0.55F, -0.35F, 0F, 0.25F));
        PartDefinition p_d141 = p_head.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(176, 108).mirror().addBox(-1.275F, -0.95F, -0.3F, 2.55F, 2F, 1F)
                        .texOffs(185, 108).mirror().addBox(-0.875F, -0.6F, -0.65F, 1.75F, 1.2F, 0.6F)
                        .texOffs(192, 108).mirror().addBox(-0.21F, -0.6F, -0.75F, 0.42F, 1.2F, 0.3F),
                PartPose.offsetAndRotation(-2.05F, -1.95F, -5.6F, 0F, 0.3F, 0.3F));
        p_d141.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(241, 94).mirror(false).addBox(-1.015F, 0F, -0.64F, 2.03F, 1.48F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.74F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(197, 108).mirror().addBox(-1.575F, -0.75F, -0.95F, 3.15F, 1F, 1.9F)
                        .texOffs(210, 108).mirror().addBox(-0.975F, -1.25F, -0.4F, 2.15F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-2.05F, -2.9F, -5.7F, 0.12F, 0.3F, 0.4F));
        p_head.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(65, 70).mirror().addBox(-0.6F, -1.1F, -0.4F, 1.2F, 2.2F, 2.508F)
                        .texOffs(0, 99).mirror().addBox(-0.4F, -0.7F, 2.28F, 0.8F, 1.4F, 1.52F),
                PartPose.offsetAndRotation(-3F, -1.6F, -3.8F, 0.225F, -0.42F, 0F));
        p_head.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(76, 70).mirror().addBox(-0.6F, -1.1F, -0.4F, 1.2F, 2.2F, 2.904F)
                        .texOffs(7, 99).mirror().addBox(-0.4F, -0.7F, 2.64F, 0.8F, 1.4F, 1.76F),
                PartPose.offsetAndRotation(-3F, 0.2F, -3.8F, -0.045F, -0.42F, 0F));
        p_head.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(87, 70).mirror().addBox(-0.6F, -1.1F, -0.4F, 1.2F, 2.2F, 2.376F)
                        .texOffs(14, 99).mirror().addBox(-0.4F, -0.7F, 2.16F, 0.8F, 1.4F, 1.44F),
                PartPose.offsetAndRotation(-3F, 1.8F, -3.8F, -0.36F, -0.42F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(99, 83).mirror().addBox(-1.2F, -2.2F, -0.55F, 2.4F, 2.6F, 1.1F)
                        .texOffs(221, 108).mirror().addBox(-0.864F, -3.36F, -0.462F, 1.728F, 1.44F, 0.924F)
                        .texOffs(145, 112).mirror().addBox(-0.432F, -4F, -0.352F, 0.864F, 0.96F, 0.704F)
                        .texOffs(21, 99).mirror().addBox(-0.672F, -2.64F, -0.67F, 1.344F, 2.48F, 0.3F)
                        .texOffs(150, 112).mirror().addBox(-1.296F, -1.68F, -0.33F, 0.576F, 0.7F, 0.77F),
                PartPose.offsetAndRotation(-2.2F, -3.4F, -1.8F, -0.35F, 0.3F, -0.32F));
        p_right_ear.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(228, 108).mirror(false).addBox(-0.36F, -1.024F, -0.25F, 0.72F, 1.024F, 0.5F)
                        .texOffs(155, 112).mirror(false).addBox(-0.209F, -1.6F, -0.16F, 0.418F, 0.736F, 0.32F),
                PartPose.offsetAndRotation(0.48F, 0.2F, -0.55F, -0.35F, 0F, 0.25F));
        p_right_ear.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(233, 108).mirror(false).addBox(-0.36F, -1.024F, -0.25F, 0.72F, 1.024F, 0.5F)
                        .texOffs(160, 112).mirror(false).addBox(-0.209F, -1.6F, -0.16F, 0.418F, 0.736F, 0.32F),
                PartPose.offsetAndRotation(-0.48F, 0.2F, -0.55F, -0.35F, 0F, -0.25F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(111, 48).mirror(false).addBox(-1.9F, 0F, -3.52F, 3.8F, 1.4F, 4.12F)
                        .texOffs(98, 70).mirror(false).addBox(-1.4F, 0.1F, -6.4F, 2.8F, 1.148F, 3.2F)
                        .texOffs(110, 83).mirror(false).addBox(-0.84F, 0.98F, -5.76F, 1.68F, 0.63F, 3.84F)
                        .texOffs(21, 39).mirror(false).addBox(-1.1F, -0.25F, -6.1F, 2.2F, 0.5F, 6.4F)
                        .texOffs(113, 70).mirror(false).addBox(-0.756F, -0.6F, -5.504F, 1.512F, 0.5F, 4.992F)
                        .texOffs(130, 48).mirror(false).addBox(1.1F, -0.3F, -6.2F, 0.45F, 0.7F, 5.76F)
                        .texOffs(165, 112).mirror(false).addBox(0.85F, -0.75F, -4.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(170, 112).mirror(false).addBox(0.85F, -0.421F, -3.52F, 0.5F, 0.521F, 0.6F)
                        .texOffs(175, 112).mirror(false).addBox(0.85F, -0.537F, -2.24F, 0.5F, 0.637F, 0.6F)
                        .texOffs(145, 48).mirror().addBox(-1.55F, -0.3F, -6.2F, 0.45F, 0.7F, 5.76F)
                        .texOffs(180, 112).mirror().addBox(-1.35F, -0.75F, -4.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(185, 112).mirror().addBox(-1.35F, -0.421F, -3.52F, 0.5F, 0.521F, 0.6F)
                        .texOffs(190, 112).mirror().addBox(-1.35F, -0.537F, -2.24F, 0.5F, 0.637F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.5F, -4.6F, 0.06F, 0F, 0F));
        p_jaw.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(195, 112).mirror(false).addBox(-0.35F, -0.84F, -0.35F, 0.7F, 0.84F, 0.7F)
                        .texOffs(200, 112).mirror(false).addBox(-0.21F, -1.4F, -0.21F, 0.42F, 0.7F, 0.42F),
                PartPose.offsetAndRotation(0.85F, 0.1F, -5.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(205, 112).mirror(false).addBox(-0.35F, -0.84F, -0.35F, 0.7F, 0.84F, 0.7F)
                        .texOffs(210, 112).mirror(false).addBox(-0.21F, -1.4F, -0.21F, 0.42F, 0.7F, 0.42F),
                PartPose.offsetAndRotation(-0.85F, 0.1F, -5.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(238, 108).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 1.398F, 0.8F)
                        .texOffs(245, 108).mirror(false).addBox(-0.319F, 1.179F, -0.256F, 0.638F, 1.005F, 0.512F),
                PartPose.offsetAndRotation(-0.9F, 1F, -3.1F, 0.5F, 0F, 0.08F));
        p_jaw.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(250, 108).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 1.664F, 0.8F)
                        .texOffs(0, 112).mirror(false).addBox(-0.319F, 1.404F, -0.256F, 0.638F, 1.196F, 0.512F),
                PartPose.offsetAndRotation(0F, 1F, -3.6F, 0.5F, 0F, 0F));
        p_jaw.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(5, 112).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 1.398F, 0.8F)
                        .texOffs(12, 112).mirror(false).addBox(-0.319F, 1.179F, -0.256F, 0.638F, 1.005F, 0.512F),
                PartPose.offsetAndRotation(0.9F, 1F, -3.1F, 0.5F, 0F, -0.08F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WargEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);
        boolean gallop = limbSwingAmount > 0.55F;

        if (gallop) {
            // Rotary gallop: front pair then back pair, the spine bending between the strides.
            float w = limbSwing * 0.75F;
            float flex = Mth.sin(w);
            chest.xRot += flex * 0.10F;
            chest.y -= Math.max(0F, flex) * 1.4F;
            loins.xRot -= flex * 0.18F;
            leftFront.xRot += Mth.cos(w) * 1.0F;
            rightFront.xRot += Mth.cos(w + 0.5F) * 1.0F;
            leftFrontShin.xRot += Math.max(0F, Mth.sin(w)) * 0.8F;
            rightFrontShin.xRot += Math.max(0F, Mth.sin(w + 0.5F)) * 0.8F;
            leftThigh.xRot -= Mth.cos(w + 0.3F) * 0.9F;
            rightThigh.xRot -= Mth.cos(w + 0.8F) * 0.9F;
            leftShank.xRot += Math.max(0F, -Mth.sin(w + 0.3F)) * 0.6F;
            rightShank.xRot += Math.max(0F, -Mth.sin(w + 0.8F)) * 0.6F;
        } else {
            // Trot: diagonal pairs.
            float w = limbSwing * 0.9F;
            float a = Mth.cos(w) * 0.7F * amt;
            leftFront.xRot += a;
            rightThigh.xRot += a;
            rightFront.xRot -= a;
            leftThigh.xRot -= a;
            leftFrontShin.xRot += Math.max(0F, Mth.sin(w)) * 0.5F * amt;
            rightFrontShin.xRot += Math.max(0F, -Mth.sin(w)) * 0.5F * amt;
            chest.y -= Math.abs(Mth.sin(w)) * 0.6F * amt;
        }

        // Breathing, panting and a low, stalking head when it hunts.
        float breath = CreatureLife.breath(entity, ageInTicks);
        chest.xRot += breath * 0.015F;
        jaw.xRot += entity.isAggressive() ? 0.12F + breath * 0.08F : 0F;
        if (entity.isAggressive()) {
            neck.xRot += 0.25F;
            head.xRot -= 0.2F;
            leftEar.xRot += 0.25F;
            rightEar.xRot += 0.25F;
        }
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;

        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.12F, 0.8F);
        neck.yRot -= st.swing * 0.25F;      // the head leads the turn, the tail trails it
        for (int i = 0; i < tail.length; i++) {
            float lag = 0.4F + i * 0.2F;
            tail[i].yRot += st.swing * lag + Mth.sin(ageInTicks * 0.12F - i * 0.6F) * 0.06F;
            tail[i].xRot += st.sag * 0.25F * lag - (gallop ? 0.35F : amt * 0.15F) * (i == 0 ? 1F : 0.3F);
        }
        for (int i = 0; i < mane.length; i++) {
            mane[i].xRot += st.sag * 0.3F + amt * 0.15F;
            mane[i].zRot += st.swing * 0.2F;
        }

        WargPoses.apply(this, entity, ageInTicks);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
