package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.beast.CrystalGnawerEntity;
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
 * Crystal Gnawer: built in {@code tools/mobs/beasts.py}. A scurry gait (front pair, then back pair), whisker
 * twitch and sniffing at idle, a gnaw cycle while chewing crystal, ears pinned back while fleeing.
 * Attacks: {@code gnaw_bite} (rears and snaps), {@code crystal_lunge} (crouches, springs incisors-first).
 */
public class CrystalGnawerModel extends HierarchicalModel<CrystalGnawerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("crystal_gnawer"), "main");

    private final ModelPart root, body, head, jaw, leftEar, rightEar;
    private final ModelPart lf, rf, lh, rh, lfs, rfs, lhs, rhs;
    private final ModelPart[] tail = new ModelPart[3];

    public CrystalGnawerModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        lf = body.getChild("left_front_leg");
        rf = body.getChild("right_front_leg");
        lh = body.getChild("left_hind_leg");
        rh = body.getChild("right_hind_leg");
        lfs = lf.getChild("left_front_shin");
        rfs = rf.getChild("right_front_shin");
        lhs = lh.getChild("left_hind_shin");
        rhs = rh.getChild("right_hind_shin");
        ModelPart seg = body;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(29, 0).mirror(false).addBox(-3.2F, -3F, -5F, 6.4F, 5.6F, 5F)
                        .texOffs(0, 0).mirror(false).addBox(-3.7F, -3.7F, -1F, 7.4F, 6.6F, 5.4F)
                        .texOffs(102, 0).mirror(false).addBox(-3F, -2.8F, 3.6F, 6F, 5.2F, 2F)
                        .texOffs(0, 14).mirror(false).addBox(-2.4F, -4.3F, -2.6F, 4.8F, 1F, 6.4F)
                        .texOffs(54, 0).mirror(false).addBox(-2.5F, 2.4F, -4.4F, 5F, 1F, 8.6F),
                PartPose.offsetAndRotation(0F, 17F, 1F, 0.08F, 0F, 0F));
        p_body.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(24, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.596F, 1.9F)
                        .texOffs(31, 30).mirror(false).addBox(-0.203F, 1.347F, -0.608F, 0.406F, 1.147F, 1.216F),
                PartPose.offsetAndRotation(3.395F, -1.8F, -3.6F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(38, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.596F, 1.9F)
                        .texOffs(45, 30).mirror(false).addBox(-0.203F, 1.347F, -0.608F, 0.406F, 1.147F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, -1.8F, -3.6F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(26, 23).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 2.116F, 1.9F)
                        .texOffs(52, 30).mirror(false).addBox(-0.203F, 1.785F, -0.608F, 0.406F, 1.521F, 1.216F),
                PartPose.offsetAndRotation(3.395F, -1.8F, -1.956F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(33, 23).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 2.116F, 1.9F)
                        .texOffs(59, 30).mirror(false).addBox(-0.203F, 1.785F, -0.608F, 0.406F, 1.521F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, -1.8F, -1.956F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(66, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.943F, 1.9F)
                        .texOffs(73, 30).mirror(false).addBox(-0.203F, 1.639F, -0.608F, 0.406F, 1.396F, 1.216F),
                PartPose.offsetAndRotation(3.395F, -1.8F, -0.311F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(80, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.943F, 1.9F)
                        .texOffs(87, 30).mirror(false).addBox(-0.203F, 1.639F, -0.608F, 0.406F, 1.396F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, -1.8F, -0.311F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(94, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.769F, 1.9F)
                        .texOffs(101, 30).mirror(false).addBox(-0.203F, 1.493F, -0.608F, 0.406F, 1.272F, 1.216F),
                PartPose.offsetAndRotation(3.395F, -1.8F, 1.333F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(108, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.769F, 1.9F)
                        .texOffs(115, 30).mirror(false).addBox(-0.203F, 1.493F, -0.608F, 0.406F, 1.272F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, -1.8F, 1.333F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(122, 30).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.596F, 1.9F)
                        .texOffs(0, 36).mirror(false).addBox(-0.203F, 1.347F, -0.608F, 0.406F, 1.147F, 1.216F),
                PartPose.offsetAndRotation(3.395F, -1.8F, 2.978F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(7, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.596F, 1.9F)
                        .texOffs(14, 36).mirror(false).addBox(-0.203F, 1.347F, -0.608F, 0.406F, 1.147F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, -1.8F, 2.978F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(21, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.769F, 1.9F)
                        .texOffs(28, 36).mirror(false).addBox(-0.203F, 1.493F, -0.608F, 0.406F, 1.272F, 1.216F),
                PartPose.offsetAndRotation(3.395F, 0.2F, -2.778F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(35, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.769F, 1.9F)
                        .texOffs(42, 36).mirror(false).addBox(-0.203F, 1.493F, -0.608F, 0.406F, 1.272F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, 0.2F, -2.778F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(49, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.596F, 1.9F)
                        .texOffs(56, 36).mirror(false).addBox(-0.203F, 1.347F, -0.608F, 0.406F, 1.147F, 1.216F),
                PartPose.offsetAndRotation(3.395F, 0.2F, -1.133F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(63, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.596F, 1.9F)
                        .texOffs(70, 36).mirror(false).addBox(-0.203F, 1.347F, -0.608F, 0.406F, 1.147F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, 0.2F, -1.133F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(40, 23).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 2.116F, 1.9F)
                        .texOffs(77, 36).mirror(false).addBox(-0.203F, 1.785F, -0.608F, 0.406F, 1.521F, 1.216F),
                PartPose.offsetAndRotation(3.395F, 0.2F, 0.511F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(47, 23).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 2.116F, 1.9F)
                        .texOffs(84, 36).mirror(false).addBox(-0.203F, 1.785F, -0.608F, 0.406F, 1.521F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, 0.2F, 0.511F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(91, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.943F, 1.9F)
                        .texOffs(98, 36).mirror(false).addBox(-0.203F, 1.639F, -0.608F, 0.406F, 1.396F, 1.216F),
                PartPose.offsetAndRotation(3.395F, 0.2F, 2.156F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(105, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.943F, 1.9F)
                        .texOffs(112, 36).mirror(false).addBox(-0.203F, 1.639F, -0.608F, 0.406F, 1.396F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, 0.2F, 2.156F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(119, 36).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.769F, 1.9F)
                        .texOffs(0, 41).mirror(false).addBox(-0.203F, 1.493F, -0.608F, 0.406F, 1.272F, 1.216F),
                PartPose.offsetAndRotation(3.395F, 0.2F, 3.8F, 0.7F, 0F, -0.2F));
        p_body.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(7, 41).mirror(false).addBox(-0.35F, 0F, -0.95F, 0.7F, 1.769F, 1.9F)
                        .texOffs(14, 41).mirror(false).addBox(-0.203F, 1.493F, -0.608F, 0.406F, 1.272F, 1.216F),
                PartPose.offsetAndRotation(-3.395F, 0.2F, 3.8F, 0.7F, 0F, 0.2F));
        p_body.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(20, 51).mirror(false).addBox(-0.85F, 0F, -0.4F, 1.7F, 1.792F, 0.8F)
                        .texOffs(27, 51).mirror(false).addBox(-0.493F, 1.512F, -0.256F, 0.986F, 1.288F, 0.512F),
                PartPose.offsetAndRotation(-1.4F, 0.6F, -4.6F, 0.15F, 0F, 0.14F));
        p_body.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(32, 51).mirror(false).addBox(-0.85F, 0F, -0.4F, 1.7F, 1.792F, 0.8F)
                        .texOffs(39, 51).mirror(false).addBox(-0.493F, 1.512F, -0.256F, 0.986F, 1.288F, 0.512F),
                PartPose.offsetAndRotation(1.4F, 0.6F, -4.6F, 0.15F, 0F, -0.14F));
        p_body.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(44, 51).mirror(false).addBox(-0.85F, 0F, -0.4F, 1.7F, 1.792F, 0.8F)
                        .texOffs(51, 51).mirror(false).addBox(-0.493F, 1.512F, -0.256F, 0.986F, 1.288F, 0.512F),
                PartPose.offsetAndRotation(0F, 0.6F, -5F, 0.15F, 0F, 0F));
        PartDefinition p_shard_0 = p_body.addOrReplaceChild("shard_0", CubeListBuilder.create()
                        .texOffs(54, 23).mirror(false).addBox(-0.95F, -2.38F, -0.95F, 1.9F, 2.55F, 1.9F)
                        .texOffs(21, 41).mirror(false).addBox(-0.6F, -3.4F, -0.6F, 1.2F, 1.36F, 1.2F),
                PartPose.offsetAndRotation(0F, -3.6F, -3.5F, -0.35F, 0F, -0.1F));
        p_shard_0.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(56, 51).mirror(false).addBox(-0.5F, -1.307F, -0.5F, 1F, 1.391F, 1F)
                        .texOffs(96, 64).mirror(false).addBox(-0.36F, -1.813F, -0.36F, 0.72F, 0.632F, 0.72F)
                        .texOffs(101, 64).mirror(false).addBox(-0.18F, -2.108F, -0.18F, 0.36F, 0.422F, 0.36F),
                PartPose.offsetAndRotation(0.9F, 0.2F, 0.3F, -0.2F, 0F, 0.65F));
        p_shard_0.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(106, 64).mirror(false).addBox(-0.35F, -0.843F, -0.35F, 0.7F, 0.898F, 0.7F)
                        .texOffs(111, 64).mirror(false).addBox(-0.252F, -1.17F, -0.252F, 0.504F, 0.408F, 0.504F)
                        .texOffs(116, 64).mirror(false).addBox(-0.126F, -1.36F, -0.126F, 0.252F, 0.272F, 0.252F),
                PartPose.offsetAndRotation(1.5F, 0.7F, 1.2F, -0.5F, 0F, 1F));
        p_shard_0.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(61, 51).mirror(false).addBox(-0.5F, -1.307F, -0.5F, 1F, 1.391F, 1F)
                        .texOffs(121, 64).mirror(false).addBox(-0.36F, -1.813F, -0.36F, 0.72F, 0.632F, 0.72F)
                        .texOffs(0, 68).mirror(false).addBox(-0.18F, -2.108F, -0.18F, 0.36F, 0.422F, 0.36F),
                PartPose.offsetAndRotation(-0.9F, 0.2F, 0.3F, -0.2F, 0F, -0.65F));
        p_shard_0.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(5, 68).mirror(false).addBox(-0.35F, -0.843F, -0.35F, 0.7F, 0.898F, 0.7F)
                        .texOffs(10, 68).mirror(false).addBox(-0.252F, -1.17F, -0.252F, 0.504F, 0.408F, 0.504F)
                        .texOffs(15, 68).mirror(false).addBox(-0.126F, -1.36F, -0.126F, 0.252F, 0.272F, 0.252F),
                PartPose.offsetAndRotation(-1.5F, 0.7F, 1.2F, -0.5F, 0F, -1F));
        PartDefinition p_shard_1 = p_body.addOrReplaceChild("shard_1", CubeListBuilder.create()
                        .texOffs(55, 14).mirror(false).addBox(-0.95F, -3.08F, -0.95F, 1.9F, 3.3F, 1.9F)
                        .texOffs(30, 41).mirror(false).addBox(-0.6F, -4.4F, -0.6F, 1.2F, 1.76F, 1.2F),
                PartPose.offsetAndRotation(0F, -3.6F, -0.5F, -0.47F, 0F, 0F));
        p_shard_1.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(66, 51).mirror(false).addBox(-0.5F, -1.691F, -0.5F, 1F, 1.8F, 1F)
                        .texOffs(20, 68).mirror(false).addBox(-0.36F, -2.346F, -0.36F, 0.72F, 0.818F, 0.72F)
                        .texOffs(25, 68).mirror(false).addBox(-0.18F, -2.728F, -0.18F, 0.36F, 0.546F, 0.36F),
                PartPose.offsetAndRotation(0.9F, 0.2F, 0.3F, -0.2F, 0F, 0.65F));
        p_shard_1.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(71, 51).mirror(false).addBox(-0.35F, -1.091F, -0.35F, 0.7F, 1.162F, 0.7F)
                        .texOffs(30, 68).mirror(false).addBox(-0.252F, -1.514F, -0.252F, 0.504F, 0.528F, 0.504F)
                        .texOffs(35, 68).mirror(false).addBox(-0.126F, -1.76F, -0.126F, 0.252F, 0.352F, 0.252F),
                PartPose.offsetAndRotation(1.5F, 0.7F, 1.2F, -0.5F, 0F, 1F));
        p_shard_1.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(76, 51).mirror(false).addBox(-0.5F, -1.691F, -0.5F, 1F, 1.8F, 1F)
                        .texOffs(40, 68).mirror(false).addBox(-0.36F, -2.346F, -0.36F, 0.72F, 0.818F, 0.72F)
                        .texOffs(45, 68).mirror(false).addBox(-0.18F, -2.728F, -0.18F, 0.36F, 0.546F, 0.36F),
                PartPose.offsetAndRotation(-0.9F, 0.2F, 0.3F, -0.2F, 0F, -0.65F));
        p_shard_1.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(81, 51).mirror(false).addBox(-0.35F, -1.091F, -0.35F, 0.7F, 1.162F, 0.7F)
                        .texOffs(50, 68).mirror(false).addBox(-0.252F, -1.514F, -0.252F, 0.504F, 0.528F, 0.504F)
                        .texOffs(55, 68).mirror(false).addBox(-0.126F, -1.76F, -0.126F, 0.252F, 0.352F, 0.252F),
                PartPose.offsetAndRotation(-1.5F, 0.7F, 1.2F, -0.5F, 0F, -1F));
        PartDefinition p_shard_2 = p_body.addOrReplaceChild("shard_2", CubeListBuilder.create()
                        .texOffs(63, 23).mirror(false).addBox(-0.95F, -2.1F, -0.95F, 1.9F, 2.25F, 1.9F)
                        .texOffs(39, 41).mirror(false).addBox(-0.6F, -3F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0F, -3.6F, 2.5F, -0.59F, 0F, 0.1F));
        p_shard_2.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(86, 51).mirror(false).addBox(-0.5F, -1.153F, -0.5F, 1F, 1.228F, 1F)
                        .texOffs(60, 68).mirror(false).addBox(-0.36F, -1.6F, -0.36F, 0.72F, 0.558F, 0.72F)
                        .texOffs(65, 68).mirror(false).addBox(-0.18F, -1.86F, -0.18F, 0.36F, 0.372F, 0.36F),
                PartPose.offsetAndRotation(0.9F, 0.2F, 0.3F, -0.2F, 0F, 0.65F));
        p_shard_2.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(70, 68).mirror(false).addBox(-0.35F, -0.744F, -0.35F, 0.7F, 0.792F, 0.7F)
                        .texOffs(75, 68).mirror(false).addBox(-0.252F, -1.032F, -0.252F, 0.504F, 0.36F, 0.504F)
                        .texOffs(80, 68).mirror(false).addBox(-0.126F, -1.2F, -0.126F, 0.252F, 0.24F, 0.252F),
                PartPose.offsetAndRotation(1.5F, 0.7F, 1.2F, -0.5F, 0F, 1F));
        p_shard_2.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(91, 51).mirror(false).addBox(-0.5F, -1.153F, -0.5F, 1F, 1.228F, 1F)
                        .texOffs(85, 68).mirror(false).addBox(-0.36F, -1.6F, -0.36F, 0.72F, 0.558F, 0.72F)
                        .texOffs(90, 68).mirror(false).addBox(-0.18F, -1.86F, -0.18F, 0.36F, 0.372F, 0.36F),
                PartPose.offsetAndRotation(-0.9F, 0.2F, 0.3F, -0.2F, 0F, -0.65F));
        p_shard_2.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(95, 68).mirror(false).addBox(-0.35F, -0.744F, -0.35F, 0.7F, 0.792F, 0.7F)
                        .texOffs(100, 68).mirror(false).addBox(-0.252F, -1.032F, -0.252F, 0.504F, 0.36F, 0.504F)
                        .texOffs(105, 68).mirror(false).addBox(-0.126F, -1.2F, -0.126F, 0.252F, 0.24F, 0.252F),
                PartPose.offsetAndRotation(-1.5F, 0.7F, 1.2F, -0.5F, 0F, -1F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(83, 0).mirror(false).addBox(-2.5F, -2.7F, -3.4F, 5F, 4.4F, 3.9F)
                        .texOffs(48, 41).mirror(false).addBox(-1.9F, -3.2F, -2.6F, 3.8F, 0.8F, 2.8F)
                        .texOffs(64, 14).mirror(false).addBox(-1.8F, -1.9F, -5F, 3.6F, 3.2F, 2F)
                        .texOffs(63, 41).mirror(false).addBox(-1.5F, -0.6F, -5.9F, 3F, 2F, 1.4F)
                        .texOffs(74, 41).mirror(false).addBox(-0.7F, -2.3F, -5.3F, 1.4F, 0.7F, 3F)
                        .texOffs(96, 51).mirror(false).addBox(-0.8F, -1.5F, -6.3F, 1.6F, 1.1F, 0.9F)
                        .texOffs(110, 68).mirror(false).addBox(0.2F, -1.1F, -6.4F, 0.4F, 0.4F, 0.3F)
                        .texOffs(103, 51).mirror(false).addBox(0.08F, 1.1F, -6F, 0.95F, 1.9F, 0.8F)
                        .texOffs(115, 68).mirror(false).addBox(0.14F, 2.8F, -5.9F, 0.8F, 0.9F, 0.45F)
                        .texOffs(108, 51).mirror(false).addBox(0.1F, 0.9F, -6.05F, 1.3F, 0.35F, 1.2F)
                        .texOffs(120, 68).mirror().addBox(-0.6F, -1.1F, -6.4F, 0.4F, 0.4F, 0.3F)
                        .texOffs(117, 51).mirror().addBox(-1.03F, 1.1F, -6F, 0.95F, 1.9F, 0.8F)
                        .texOffs(0, 71).mirror().addBox(-0.94F, 2.8F, -5.9F, 0.8F, 0.9F, 0.45F)
                        .texOffs(0, 56).mirror().addBox(-1.4F, 0.9F, -6.05F, 1.3F, 0.35F, 1.2F),
                PartPose.offsetAndRotation(0F, -0.5F, -5F, 0F, 0F, 0F));
        PartDefinition p_d35 = p_head.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(9, 56).mirror(false).addBox(-0.975F, -0.925F, -0.3F, 1.95F, 1.95F, 1F)
                        .texOffs(16, 56).mirror(false).addBox(-0.575F, -0.575F, -0.65F, 1.15F, 1.15F, 0.6F),
                PartPose.offsetAndRotation(1.55F, -1.45F, -3.9F, 0F, -0.75F, -0.1F));
        p_d35.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(85, 41).mirror(false).addBox(-0.715F, 0F, -0.64F, 1.43F, 1.43F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.715F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(23, 56).mirror(false).addBox(-1.275F, -0.75F, -0.95F, 2.55F, 1F, 1.9F)
                        .texOffs(34, 56).mirror(false).addBox(-0.675F, -1.25F, -0.4F, 1.55F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(1.55F, -2.375F, -4F, 0.12F, -0.75F, -0.2F));
        p_head.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(72, 23).mirror(false).addBox(-0.7F, -0.8F, -0.3F, 1.4F, 1.7F, 2.6F)
                        .texOffs(43, 56).mirror(false).addBox(-0.4F, -0.5F, 2F, 0.8F, 1F, 1.2F),
                PartPose.offsetAndRotation(2.1F, -0.6F, -3F, -0.2F, 0.55F, 0F));
        p_head.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(83, 23).mirror(false).addBox(-0.7F, -0.8F, -0.3F, 1.4F, 1.7F, 2.6F)
                        .texOffs(50, 56).mirror(false).addBox(-0.4F, -0.5F, 2F, 0.8F, 1F, 1.2F),
                PartPose.offsetAndRotation(2.1F, 0.6F, -3F, 0.15F, 0.55F, 0F));
        p_head.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(5, 71).mirror(false).addBox(0F, -0.07F, -0.07F, 3.4F, 0.14F, 0.14F),
                PartPose.offsetAndRotation(1.4F, -0.3F, -5.4F, 0F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(16, 71).mirror(false).addBox(0F, -0.07F, -0.07F, 3.4F, 0.14F, 0.14F),
                PartPose.offsetAndRotation(1.4F, 0.15F, -5.4F, 0F, 0.47F, 0F));
        p_head.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(27, 71).mirror(false).addBox(0F, -0.07F, -0.07F, 3.4F, 0.14F, 0.14F),
                PartPose.offsetAndRotation(1.4F, 0.6F, -5.4F, 0F, 0.59F, 0.2F));
        PartDefinition p_d42 = p_head.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(57, 56).mirror().addBox(-0.975F, -0.925F, -0.3F, 1.95F, 1.95F, 1F)
                        .texOffs(64, 56).mirror().addBox(-0.575F, -0.575F, -0.65F, 1.15F, 1.15F, 0.6F),
                PartPose.offsetAndRotation(-1.55F, -1.45F, -3.9F, 0F, 0.75F, 0.1F));
        p_d42.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(94, 41).mirror(false).addBox(-0.715F, 0F, -0.64F, 1.43F, 1.43F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.715F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(71, 56).mirror().addBox(-1.275F, -0.75F, -0.95F, 2.55F, 1F, 1.9F)
                        .texOffs(82, 56).mirror().addBox(-0.675F, -1.25F, -0.4F, 1.55F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-1.55F, -2.375F, -4F, 0.12F, 0.75F, 0.2F));
        p_head.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(94, 23).mirror().addBox(-0.7F, -0.8F, -0.3F, 1.4F, 1.7F, 2.6F)
                        .texOffs(91, 56).mirror().addBox(-0.4F, -0.5F, 2F, 0.8F, 1F, 1.2F),
                PartPose.offsetAndRotation(-2.1F, -0.6F, -3F, -0.2F, -0.55F, 0F));
        p_head.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(105, 23).mirror().addBox(-0.7F, -0.8F, -0.3F, 1.4F, 1.7F, 2.6F)
                        .texOffs(98, 56).mirror().addBox(-0.4F, -0.5F, 2F, 0.8F, 1F, 1.2F),
                PartPose.offsetAndRotation(-2.1F, 0.6F, -3F, 0.15F, -0.55F, 0F));
        p_head.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(38, 71).mirror().addBox(-3.4F, -0.07F, -0.07F, 3.4F, 0.14F, 0.14F),
                PartPose.offsetAndRotation(-1.4F, -0.3F, -5.4F, 0F, -0.35F, 0.2F));
        p_head.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(49, 71).mirror().addBox(-3.4F, -0.07F, -0.07F, 3.4F, 0.14F, 0.14F),
                PartPose.offsetAndRotation(-1.4F, 0.15F, -5.4F, 0F, -0.47F, 0F));
        p_head.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(60, 71).mirror().addBox(-3.4F, -0.07F, -0.07F, 3.4F, 0.14F, 0.14F),
                PartPose.offsetAndRotation(-1.4F, 0.6F, -5.4F, 0F, -0.59F, -0.2F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(105, 56).mirror(false).addBox(-1.1F, -1.7F, -0.25F, 2.2F, 2F, 0.7F)
                        .texOffs(71, 71).mirror(false).addBox(-0.8F, -2.4F, -0.2F, 1.6F, 0.9F, 0.6F)
                        .texOffs(114, 56).mirror(false).addBox(-0.75F, -1.9F, -0.42F, 1.5F, 1.9F, 0.3F)
                        .texOffs(78, 71).mirror(false).addBox(0.2F, -2F, 0F, 0.7F, 0.4F, 0.6F),
                PartPose.offsetAndRotation(1.8F, -2.4F, -1.2F, -0.2F, -0.35F, 0.5F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(0, 60).mirror().addBox(-1.1F, -1.7F, -0.25F, 2.2F, 2F, 0.7F)
                        .texOffs(83, 71).mirror().addBox(-0.8F, -2.4F, -0.2F, 1.6F, 0.9F, 0.6F)
                        .texOffs(9, 60).mirror().addBox(-0.75F, -1.9F, -0.42F, 1.5F, 1.9F, 0.3F)
                        .texOffs(90, 71).mirror().addBox(-0.9F, -2F, 0F, 0.7F, 0.4F, 0.6F),
                PartPose.offsetAndRotation(-1.8F, -2.4F, -1.2F, -0.2F, 0.35F, -0.5F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(77, 14).mirror(false).addBox(-1.6F, -0.3F, -3.6F, 3.2F, 1.2F, 3.8F)
                        .texOffs(16, 60).mirror(false).addBox(-1.1F, -0.2F, -4.4F, 2.2F, 0.9F, 1.2F)
                        .texOffs(103, 41).mirror(false).addBox(-1F, -0.45F, -4F, 2F, 0.4F, 3F)
                        .texOffs(114, 41).mirror(false).addBox(-0.6F, -0.65F, -3.6F, 1.2F, 0.4F, 2.4F)
                        .texOffs(27, 60).mirror(false).addBox(0.08F, -1.3F, -4.3F, 0.6F, 1.3F, 0.5F)
                        .texOffs(32, 60).mirror().addBox(-0.68F, -1.3F, -4.3F, 0.6F, 1.3F, 0.5F),
                PartPose.offsetAndRotation(0F, 1.8F, -1F, 0F, 0F, 0F));
        PartDefinition p_left_front_leg = p_body.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(116, 23).mirror(false).addBox(-1.15F, 0F, -1.25F, 2.3F, 1.83F, 2.5F)
                        .texOffs(0, 46).mirror(false).addBox(-0.85F, 1.03F, -0.9F, 1.7F, 1.83F, 1.8F),
                PartPose.offsetAndRotation(2.6F, 1F, -3.4F, 0.34F, 0F, 0F));
        PartDefinition p_left_front_shin = p_left_front_leg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(9, 46).mirror(false).addBox(-0.8F, 0F, -0.85F, 1.6F, 1.83F, 1.7F)
                        .texOffs(18, 46).mirror(false).addBox(-0.55F, 1.03F, -0.55F, 1.1F, 1.83F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.661F, 0F, -0.8F, 0F, 0F));
        p_left_front_shin.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(37, 60).mirror(false).addBox(-0.798F, 0F, -0.855F, 1.596F, 0.8F, 1.425F)
                        .texOffs(95, 71).mirror(false).addBox(-0.89F, 0.224F, -1.259F, 0.355F, 0.576F, 0.95F)
                        .texOffs(100, 71).mirror(false).addBox(-0.817F, 0.464F, -1.899F, 0.209F, 0.336F, 0.8F)
                        .texOffs(105, 71).mirror(false).addBox(-0.415F, 0.224F, -1.344F, 0.355F, 0.576F, 0.95F)
                        .texOffs(110, 71).mirror(false).addBox(-0.342F, 0.464F, -1.984F, 0.209F, 0.336F, 0.8F)
                        .texOffs(115, 71).mirror(false).addBox(0.06F, 0.224F, -1.344F, 0.355F, 0.576F, 0.95F)
                        .texOffs(120, 71).mirror(false).addBox(0.133F, 0.464F, -1.984F, 0.209F, 0.336F, 0.8F)
                        .texOffs(0, 74).mirror(false).addBox(0.535F, 0.224F, -1.259F, 0.355F, 0.576F, 0.95F)
                        .texOffs(5, 74).mirror(false).addBox(0.608F, 0.464F, -1.899F, 0.209F, 0.336F, 0.8F),
                PartPose.offsetAndRotation(0F, 2.661F, 0F, 0.38F, 0F, 0F));
        p_left_front_leg.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(46, 60).mirror(false).addBox(-0.65F, 0F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(10, 74).mirror(false).addBox(-0.377F, 1.026F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(0F, 1.4F, 0.8F, 0.7F, 0F, 0F));
        PartDefinition p_left_hind_leg = p_body.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(25, 14).mirror(false).addBox(-1.5F, 0F, -1.9F, 3F, 2.126F, 3.8F)
                        .texOffs(94, 14).mirror(false).addBox(-1.1F, 1.326F, -1.3F, 2.2F, 2.126F, 2.6F),
                PartPose.offsetAndRotation(2.7F, 0.2F, 2.9F, -0.7F, 0F, 0F));
        PartDefinition p_left_hind_shin = p_left_hind_leg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .texOffs(27, 46).mirror(false).addBox(-0.95F, 0F, -1F, 1.9F, 1.816F, 2F)
                        .texOffs(36, 46).mirror(false).addBox(-0.65F, 1.016F, -0.65F, 1.3F, 1.816F, 1.3F),
                PartPose.offsetAndRotation(0F, 3.252F, 0F, 1.37F, 0F, 0F));
        PartDefinition p_d51 = p_left_hind_shin.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(45, 46).mirror(false).addBox(-0.6F, 0F, -0.65F, 1.2F, 1.274F, 1.3F)
                        .texOffs(54, 46).mirror(false).addBox(-0.6F, 0.474F, -0.6F, 1.2F, 1.274F, 1.2F),
                PartPose.offsetAndRotation(0F, 2.633F, 0F, -1.15F, 0F, 0F));
        p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(63, 46).mirror(false).addBox(-0.798F, 0F, -1.305F, 1.596F, 0.8F, 2.175F)
                        .texOffs(53, 60).mirror(false).addBox(-0.89F, 0.224F, -1.921F, 0.355F, 0.576F, 1.45F)
                        .texOffs(15, 74).mirror(false).addBox(-0.817F, 0.464F, -2.561F, 0.209F, 0.336F, 0.8F)
                        .texOffs(60, 60).mirror(false).addBox(-0.415F, 0.224F, -2.052F, 0.355F, 0.576F, 1.45F)
                        .texOffs(20, 74).mirror(false).addBox(-0.342F, 0.464F, -2.692F, 0.209F, 0.336F, 0.8F)
                        .texOffs(67, 60).mirror(false).addBox(0.06F, 0.224F, -2.052F, 0.355F, 0.576F, 1.45F)
                        .texOffs(25, 74).mirror(false).addBox(0.133F, 0.464F, -2.692F, 0.209F, 0.336F, 0.8F)
                        .texOffs(74, 60).mirror(false).addBox(0.535F, 0.224F, -1.921F, 0.355F, 0.576F, 1.45F)
                        .texOffs(30, 74).mirror(false).addBox(0.608F, 0.464F, -2.561F, 0.209F, 0.336F, 0.8F),
                PartPose.offsetAndRotation(0F, 1.549F, 0F, 0.4F, 0F, 0F));
        p_left_hind_leg.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(81, 60).mirror(false).addBox(-0.9F, 0F, -0.4F, 1.8F, 1.664F, 0.8F)
                        .texOffs(88, 60).mirror(false).addBox(-0.522F, 1.404F, -0.256F, 1.044F, 1.196F, 0.512F),
                PartPose.offsetAndRotation(0F, 0.8F, 1.6F, 0.7F, 0F, 0F));
        PartDefinition p_right_front_leg = p_body.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 30).mirror().addBox(-1.15F, 0F, -1.25F, 2.3F, 1.83F, 2.5F)
                        .texOffs(74, 46).mirror().addBox(-0.85F, 1.03F, -0.9F, 1.7F, 1.83F, 1.8F),
                PartPose.offsetAndRotation(-2.6F, 1F, -3.4F, 0.34F, 0F, 0F));
        PartDefinition p_right_front_shin = p_right_front_leg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(83, 46).mirror().addBox(-0.8F, 0F, -0.85F, 1.6F, 1.83F, 1.7F)
                        .texOffs(92, 46).mirror().addBox(-0.55F, 1.03F, -0.55F, 1.1F, 1.83F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.661F, 0F, -0.8F, 0F, 0F));
        p_right_front_shin.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(95, 60).mirror().addBox(-0.798F, 0F, -0.855F, 1.596F, 0.8F, 1.425F)
                        .texOffs(35, 74).mirror().addBox(-0.89F, 0.224F, -1.259F, 0.355F, 0.576F, 0.95F)
                        .texOffs(40, 74).mirror().addBox(-0.817F, 0.464F, -1.899F, 0.209F, 0.336F, 0.8F)
                        .texOffs(45, 74).mirror().addBox(-0.415F, 0.224F, -1.344F, 0.355F, 0.576F, 0.95F)
                        .texOffs(50, 74).mirror().addBox(-0.342F, 0.464F, -1.984F, 0.209F, 0.336F, 0.8F)
                        .texOffs(55, 74).mirror().addBox(0.06F, 0.224F, -1.344F, 0.355F, 0.576F, 0.95F)
                        .texOffs(60, 74).mirror().addBox(0.133F, 0.464F, -1.984F, 0.209F, 0.336F, 0.8F)
                        .texOffs(65, 74).mirror().addBox(0.535F, 0.224F, -1.259F, 0.355F, 0.576F, 0.95F)
                        .texOffs(70, 74).mirror().addBox(0.608F, 0.464F, -1.899F, 0.209F, 0.336F, 0.8F),
                PartPose.offsetAndRotation(0F, 2.661F, 0F, 0.38F, 0F, 0F));
        p_right_front_leg.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(104, 60).mirror(false).addBox(-0.65F, 0F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(75, 74).mirror(false).addBox(-0.377F, 1.026F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(0F, 1.4F, 0.8F, 0.7F, 0F, 0F));
        PartDefinition p_right_hind_leg = p_body.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(40, 14).mirror().addBox(-1.5F, 0F, -1.9F, 3F, 2.126F, 3.8F)
                        .texOffs(107, 14).mirror().addBox(-1.1F, 1.326F, -1.3F, 2.2F, 2.126F, 2.6F),
                PartPose.offsetAndRotation(-2.7F, 0.2F, 2.9F, -0.7F, 0F, 0F));
        PartDefinition p_right_hind_shin = p_right_hind_leg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(101, 46).mirror().addBox(-0.95F, 0F, -1F, 1.9F, 1.816F, 2F)
                        .texOffs(110, 46).mirror().addBox(-0.65F, 1.016F, -0.65F, 1.3F, 1.816F, 1.3F),
                PartPose.offsetAndRotation(0F, 3.252F, 0F, 1.37F, 0F, 0F));
        PartDefinition p_d56 = p_right_hind_shin.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(119, 46).mirror().addBox(-0.6F, 0F, -0.65F, 1.2F, 1.274F, 1.3F)
                        .texOffs(0, 51).mirror().addBox(-0.6F, 0.474F, -0.6F, 1.2F, 1.274F, 1.2F),
                PartPose.offsetAndRotation(0F, 2.633F, 0F, -1.15F, 0F, 0F));
        p_d56.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(9, 51).mirror().addBox(-0.798F, 0F, -1.305F, 1.596F, 0.8F, 2.175F)
                        .texOffs(111, 60).mirror().addBox(-0.89F, 0.224F, -1.921F, 0.355F, 0.576F, 1.45F)
                        .texOffs(80, 74).mirror().addBox(-0.817F, 0.464F, -2.561F, 0.209F, 0.336F, 0.8F)
                        .texOffs(118, 60).mirror().addBox(-0.415F, 0.224F, -2.052F, 0.355F, 0.576F, 1.45F)
                        .texOffs(85, 74).mirror().addBox(-0.342F, 0.464F, -2.692F, 0.209F, 0.336F, 0.8F)
                        .texOffs(0, 64).mirror().addBox(0.06F, 0.224F, -2.052F, 0.355F, 0.576F, 1.45F)
                        .texOffs(90, 74).mirror().addBox(0.133F, 0.464F, -2.692F, 0.209F, 0.336F, 0.8F)
                        .texOffs(7, 64).mirror().addBox(0.535F, 0.224F, -1.921F, 0.355F, 0.576F, 1.45F)
                        .texOffs(95, 74).mirror().addBox(0.608F, 0.464F, -2.561F, 0.209F, 0.336F, 0.8F),
                PartPose.offsetAndRotation(0F, 1.549F, 0F, 0.4F, 0F, 0F));
        p_right_hind_leg.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(14, 64).mirror(false).addBox(-0.9F, 0F, -0.4F, 1.8F, 1.664F, 0.8F)
                        .texOffs(21, 64).mirror(false).addBox(-0.522F, 1.404F, -0.256F, 1.044F, 1.196F, 0.512F),
                PartPose.offsetAndRotation(0F, 0.8F, 1.6F, 0.7F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(0, 23).mirror(false).addBox(-0.75F, -0.75F, 0F, 1.5F, 1.5F, 3.3F)
                        .texOffs(28, 64).mirror(false).addBox(-0.87F, -0.87F, 0.3F, 1.74F, 1.74F, 0.45F)
                        .texOffs(35, 64).mirror(false).addBox(-0.87F, -0.87F, 1.35F, 1.74F, 1.74F, 0.45F)
                        .texOffs(42, 64).mirror(false).addBox(-0.87F, -0.87F, 2.4F, 1.74F, 1.74F, 0.45F),
                PartPose.offsetAndRotation(0F, -1F, 5F, -0.3F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(13, 23).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 3.3F)
                        .texOffs(49, 64).mirror(false).addBox(-0.72F, -0.72F, 0.3F, 1.44F, 1.44F, 0.45F)
                        .texOffs(56, 64).mirror(false).addBox(-0.72F, -0.72F, 1.35F, 1.44F, 1.44F, 0.45F)
                        .texOffs(63, 64).mirror(false).addBox(-0.72F, -0.72F, 2.4F, 1.44F, 1.44F, 0.45F),
                PartPose.offsetAndRotation(0F, 0F, 3F, 0.15F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(13, 30).mirror(false).addBox(-0.45F, -0.45F, 0F, 0.9F, 0.9F, 3.3F)
                        .texOffs(70, 64).mirror(false).addBox(-0.57F, -0.57F, 0.3F, 1.14F, 1.14F, 0.45F)
                        .texOffs(77, 64).mirror(false).addBox(-0.57F, -0.57F, 1.35F, 1.14F, 1.14F, 0.45F)
                        .texOffs(84, 64).mirror(false).addBox(-0.57F, -0.57F, 2.4F, 1.14F, 1.14F, 0.45F),
                PartPose.offsetAndRotation(0F, 0F, 3F, 0.15F, 0F, 0F));
        p_tail3.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(91, 64).mirror(false).addBox(-0.4F, -1.116F, -0.4F, 0.8F, 1.188F, 0.8F)
                        .texOffs(100, 74).mirror(false).addBox(-0.288F, -1.548F, -0.288F, 0.576F, 0.54F, 0.576F)
                        .texOffs(105, 74).mirror(false).addBox(-0.144F, -1.8F, -0.144F, 0.288F, 0.36F, 0.288F),
                PartPose.offsetAndRotation(0F, 0F, 2.8F, -1.5F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CrystalGnawerEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 1.4F;
        // scurry: front pair together, back pair together, half a cycle apart; body bobs twice per cycle
        float a = Mth.cos(w) * 0.9F * amt;
        lf.xRot += a; rf.xRot += a * 0.8F;
        lh.xRot -= a; rh.xRot -= a * 0.8F;
        lfs.xRot += Math.max(0F, Mth.sin(w)) * 0.6F * amt;
        rfs.xRot += Math.max(0F, Mth.sin(w)) * 0.6F * amt;
        lhs.xRot -= Math.max(0F, -Mth.sin(w)) * 0.5F * amt;
        rhs.xRot -= Math.max(0F, -Mth.sin(w)) * 0.5F * amt;
        body.y -= Math.abs(Mth.sin(w)) * 0.8F * amt;
        body.xRot += Mth.sin(w) * 0.06F * amt;

        // idle: breathing, sniff, whisker/ear twitch
        float breath = CreatureLife.breath(e, age);
        body.xRot += breath * 0.015F;
        head.xRot += Mth.sin(age * 0.9F) * 0.03F * (1F - amt);
        leftEar.zRot += Mth.sin(age * 0.3F) * 0.08F;
        rightEar.zRot -= Mth.sin(age * 0.3F + 1F) * 0.08F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.7F;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.6F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.25F - i * 0.7F) * 0.18F + Mth.sin(w) * 0.2F * amt;
        }

        switch (e.beastState()) {
            case CrystalGnawerEntity.STATE_CHEWING -> {
                body.xRot += 0.25F;
                head.xRot += 0.35F;
                jaw.xRot += 0.15F + Math.max(0F, Mth.sin(age * 1.6F)) * 0.35F;
                lf.xRot -= 0.5F; rf.xRot -= 0.5F;                 // forepaws hold the cluster
            }
            case CrystalGnawerEntity.STATE_FLEEING -> {
                leftEar.xRot -= 0.8F; rightEar.xRot -= 0.8F;
                body.xRot -= 0.08F;
                tail[0].xRot -= 0.3F;
            }
            default -> { }
        }

        float t = BeastAnim.phaseT(e, age, 4F);
        String atk = e.syncedAttackId();
        if ("crystal_lunge".equals(atk)) {
            if (BeastAnim.coiling(e)) {
                body.y += 1.6F * t; body.xRot -= 0.15F * t;
                lh.xRot -= 0.6F * t; rh.xRot -= 0.6F * t;
                lhs.xRot += 0.7F * t; rhs.xRot += 0.7F * t;
                head.xRot -= 0.2F * t; jaw.xRot += 0.3F * t;
            } else if (BeastAnim.releasing(e)) {
                body.xRot -= 0.25F; lf.xRot -= 1.3F; rf.xRot -= 1.2F;
                lh.xRot += 0.9F; rh.xRot += 0.9F; jaw.xRot += 0.6F * (1F - t);
            }
        } else if (!atk.isEmpty()) {
            if (BeastAnim.coiling(e)) {
                body.xRot -= 0.3F * t; head.xRot -= 0.35F * t;
                jaw.xRot += 0.55F * t;
                lf.xRot -= 0.6F * t; rf.xRot -= 0.6F * t;
            } else if (BeastAnim.releasing(e)) {
                body.xRot += 0.2F; head.xRot += 0.35F;
                jaw.xRot += 0.55F * (1F - t);
            }
        }
        if (e.syncedAttackPhase() == com.projectzero.combat.enemy.EnemyAttackPhase.STAGGER) {
            body.zRot += 0.25F; head.xRot -= 0.3F;
        }

        float f = BeastAnim.flinch(e, age);
        body.xRot -= f * 0.25F; head.xRot -= f * 0.3F;
        float d = BeastAnim.death(e, age);
        BeastAnim.curl(d, lf, rf, lh, rh);
        head.xRot += d * 0.5F;
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
