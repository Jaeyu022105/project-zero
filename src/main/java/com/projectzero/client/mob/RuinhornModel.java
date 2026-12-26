package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ruinhorn.RuinhornEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Ruinhorn, the Gatebreaker (built in {@code tools/mobs/ruinhorn.py}). A heavy knuckle-walk (diagonal pairs,
 * forearms folding on the lift, the barrel rolling over each step), idle breathing with a slow tail sway and
 * head look, and keyed poses for every attack phase in {@code enemy_attacks/ruinhorn/}, the rear-up roar
 * between phases, the stagger (chest and head down on the ground: the punish window), a flinch and a
 * collapse. Every pose is a target the drawn pose eases toward per entity, so nothing snaps between phases or
 * chained attacks (game-feel skill §8).
 */
public class RuinhornModel extends HierarchicalModel<RuinhornEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("ruinhorn"), "main");

    private final ModelPart root, body, head, jaw, leftHorn, rightHorn, crownHorn;
    private final ModelPart lArm, lFore, rArm, rFore, lLeg, lShin, rLeg, rShin;
    private final ModelPart tail1, tail2, tail3, club;
    private final ModelPart[] spines;

    public RuinhornModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        leftHorn = head.getChild("left_horn");
        rightHorn = head.getChild("right_horn");
        crownHorn = head.getChild("crown_horn");
        lArm = body.getChild("left_arm");
        lFore = lArm.getChild("left_forearm");
        rArm = body.getChild("right_arm");
        rFore = rArm.getChild("right_forearm");
        lLeg = body.getChild("left_leg");
        lShin = lLeg.getChild("left_shin");
        rLeg = body.getChild("right_leg");
        rShin = rLeg.getChild("right_shin");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        club = tail3.getChild("tail_club");
        spines = new ModelPart[]{body.getChild("spine0"), body.getChild("spine1"), body.getChild("spine2")};
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/ruinhorn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-9F, -6.15F, -13.02F, 18F, 9.3F, 5.04F)
                        .texOffs(0, 0).mirror(false).addBox(-5.58F, -9F, -13.02F, 11.16F, 15F, 5.04F)
                        .texOffs(164, 0).mirror(false).addBox(-7.56F, -7.8F, -13.5F, 15.12F, 12.6F, 6F)
                        .texOffs(117, 22).mirror(false).addBox(-9.25F, -5.695F, -8.44F, 18.5F, 8.99F, 5.88F)
                        .texOffs(37, 0).mirror(false).addBox(-5.735F, -8.45F, -8.44F, 11.47F, 14.5F, 5.88F)
                        .texOffs(74, 0).mirror(false).addBox(-7.77F, -7.29F, -9F, 15.54F, 12.18F, 7F)
                        .texOffs(415, 22).mirror(false).addBox(-8.25F, -4.368F, -2.94F, 16.5F, 7.936F, 5.88F)
                        .texOffs(209, 0).mirror(false).addBox(-5.115F, -6.8F, -2.94F, 10.23F, 12.8F, 5.88F)
                        .texOffs(277, 0).mirror(false).addBox(-6.93F, -5.776F, -3.5F, 13.86F, 10.752F, 7F)
                        .texOffs(462, 22).mirror(false).addBox(-7.5F, -4.165F, 2.48F, 15F, 7.13F, 5.04F)
                        .texOffs(320, 0).mirror(false).addBox(-4.65F, -6.35F, 2.48F, 9.3F, 11.5F, 5.04F)
                        .texOffs(49, 22).mirror(false).addBox(-6.3F, -5.43F, 2F, 12.6F, 9.66F, 6F)
                        .texOffs(379, 39).mirror(false).addBox(-7.25F, -4.455F, 6.9F, 14.5F, 6.51F, 4.2F)
                        .texOffs(88, 22).mirror(false).addBox(-4.495F, -6.45F, 6.9F, 8.99F, 10.5F, 4.2F)
                        .texOffs(0, 39).mirror(false).addBox(-6.09F, -5.61F, 6.5F, 12.18F, 8.82F, 5F)
                        .texOffs(123, 92).mirror(false).addBox(-6.75F, -4.3F, 10.408F, 13.5F, 6.2F, 2.184F)
                        .texOffs(95, 39).mirror(false).addBox(-4.185F, -6.2F, 10.408F, 8.37F, 10F, 2.184F)
                        .texOffs(420, 39).mirror(false).addBox(-5.67F, -5.4F, 10.2F, 11.34F, 8.4F, 2.6F)
                        .texOffs(168, 22).mirror(false).addBox(-8.5F, -10.77F, -13.12F, 17F, 4.34F, 9.24F)
                        .texOffs(353, 0).mirror(false).addBox(-5.27F, -12.1F, -13.12F, 10.54F, 7F, 9.24F)
                        .texOffs(396, 0).mirror(false).addBox(-7.14F, -11.54F, -14F, 14.28F, 5.88F, 11F),
                PartPose.offsetAndRotation(0F, 3F, 0F, -0.05F, 0F, 0F));
        p_body.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(88, 115).mirror(false).addBox(-0.6F, -1.6F, -0.6F, 1.5F, 6.8F, 1.2F),
                PartPose.offsetAndRotation(7.6F, -2.8F, -5F, 0.18F, 0F, 0.12F));
        p_body.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(97, 115).mirror(false).addBox(-0.6F, -1.6F, -0.6F, 1.5F, 6.4F, 1.2F),
                PartPose.offsetAndRotation(7.6F, -2.8F, -2.5F, 0.18F, 0F, 0.12F));
        p_body.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(479, 126).mirror(false).addBox(-0.6F, -1.6F, -0.6F, 1.5F, 6F, 1.2F),
                PartPose.offsetAndRotation(7.6F, -2.8F, 0F, 0.18F, 0F, 0.12F));
        p_body.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(488, 126).mirror(false).addBox(-0.6F, -1.6F, -0.6F, 1.5F, 5.6F, 1.2F),
                PartPose.offsetAndRotation(7.6F, -2.8F, 2.5F, 0.18F, 0F, 0.12F));
        p_body.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(497, 126).mirror(false).addBox(-0.6F, -1.6F, -0.6F, 1.5F, 5.2F, 1.2F),
                PartPose.offsetAndRotation(7.6F, -2.8F, 5F, 0.18F, 0F, 0.12F));
        p_body.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(374, 181).mirror(false).addBox(-2.4F, -0.5F, -1.4F, 4.8F, 1F, 2.4F),
                PartPose.offsetAndRotation(4.2F, 5F, -8F, 0F, 0.2F, -0.3F));
        p_body.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(391, 181).mirror(false).addBox(-2.4F, -0.5F, -1.4F, 4.8F, 1F, 2.4F),
                PartPose.offsetAndRotation(4.2F, 5F, -4F, 0F, 0.2F, -0.3F));
        p_body.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(408, 181).mirror(false).addBox(-2.4F, -0.5F, -1.4F, 4.8F, 1F, 2.4F),
                PartPose.offsetAndRotation(4.2F, 5F, 0F, 0F, 0.2F, -0.3F));
        p_body.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(106, 115).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.5F, 6.8F, 1.2F),
                PartPose.offsetAndRotation(-7.6F, -2.8F, -5F, 0.18F, 0F, -0.12F));
        p_body.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(115, 115).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.5F, 6.4F, 1.2F),
                PartPose.offsetAndRotation(-7.6F, -2.8F, -2.5F, 0.18F, 0F, -0.12F));
        p_body.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(0, 136).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.5F, 6F, 1.2F),
                PartPose.offsetAndRotation(-7.6F, -2.8F, 0F, 0.18F, 0F, -0.12F));
        p_body.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(9, 136).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.5F, 5.6F, 1.2F),
                PartPose.offsetAndRotation(-7.6F, -2.8F, 2.5F, 0.18F, 0F, -0.12F));
        p_body.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(18, 136).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.5F, 5.2F, 1.2F),
                PartPose.offsetAndRotation(-7.6F, -2.8F, 5F, 0.18F, 0F, -0.12F));
        p_body.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(425, 181).mirror(false).addBox(-2.4F, -0.5F, -1.4F, 4.8F, 1F, 2.4F),
                PartPose.offsetAndRotation(-4.2F, 5F, -8F, 0F, -0.2F, 0.3F));
        p_body.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(442, 181).mirror(false).addBox(-2.4F, -0.5F, -1.4F, 4.8F, 1F, 2.4F),
                PartPose.offsetAndRotation(-4.2F, 5F, -4F, 0F, -0.2F, 0.3F));
        p_body.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(459, 181).mirror(false).addBox(-2.4F, -0.5F, -1.4F, 4.8F, 1F, 2.4F),
                PartPose.offsetAndRotation(-4.2F, 5F, 0F, 0F, -0.2F, 0.3F));
        p_body.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(476, 181).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(483, 181).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -5F, -13F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(490, 181).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(497, 181).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -5F, -13F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(408, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(504, 181).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -5F, -10.529F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(415, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(0, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -5F, -10.529F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(422, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(7, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -5F, -8.059F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(429, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(14, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -5F, -8.059F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(436, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(21, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -5F, -5.588F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(443, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(28, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -5F, -5.588F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(35, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(42, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(8.492F, -5F, -3.118F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(49, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(56, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-8.492F, -5F, -3.118F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(450, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(63, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(8.245F, -5F, -0.647F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(457, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(70, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-8.245F, -5F, -0.647F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(464, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(77, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(7.998F, -5F, 1.824F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(471, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(84, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-7.998F, -5F, 1.824F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(478, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(91, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(7.751F, -5F, 4.294F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(485, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(98, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-7.751F, -5F, 4.294F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(105, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(112, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(7.504F, -5F, 6.765F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(119, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(126, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-7.504F, -5F, 6.765F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(492, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(133, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -2.2F, -11.765F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(499, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(140, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -2.2F, -11.765F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(147, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(154, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -2.2F, -9.294F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(161, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(168, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -2.2F, -9.294F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(506, 162).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(175, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -2.2F, -6.824F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(0, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(182, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -2.2F, -6.824F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(7, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(189, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(8.58F, -2.2F, -4.353F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(14, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(196, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-8.58F, -2.2F, -4.353F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(21, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(203, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(8.368F, -2.2F, -1.882F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(28, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(210, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-8.368F, -2.2F, -1.882F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(217, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(224, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(8.121F, -2.2F, 0.588F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(231, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(238, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-8.121F, -2.2F, 0.588F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(35, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(245, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(7.874F, -2.2F, 3.059F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(42, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(252, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-7.874F, -2.2F, 3.059F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(49, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(259, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(7.627F, -2.2F, 5.529F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(56, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(266, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-7.627F, -2.2F, 5.529F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(63, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(273, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(7.38F, -2.2F, 8F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(70, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(280, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-7.38F, -2.2F, 8F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(77, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(287, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(8.43F, 0.6F, -13F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(84, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(294, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-8.43F, 0.6F, -13F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(91, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(301, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(8.43F, 0.6F, -10.529F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(98, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(308, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-8.43F, 0.6F, -10.529F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(315, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(322, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(8.43F, 0.6F, -8.059F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(329, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(336, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-8.43F, 0.6F, -8.059F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(105, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(343, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(8.43F, 0.6F, -5.588F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(112, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(350, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-8.43F, 0.6F, -5.588F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(119, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(357, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(8.342F, 0.6F, -3.118F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(126, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(364, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-8.342F, 0.6F, -3.118F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(133, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(371, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(8.095F, 0.6F, -0.647F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(140, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.196F, 1.8F)
                        .texOffs(378, 187).mirror(false).addBox(-0.232F, 1.853F, -0.576F, 0.464F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-8.095F, 0.6F, -0.647F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(385, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(392, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(7.848F, 0.6F, 1.824F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(399, 187).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 1.981F, 1.8F)
                        .texOffs(406, 187).mirror(false).addBox(-0.232F, 1.672F, -0.576F, 0.464F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-7.848F, 0.6F, 1.824F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(147, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(413, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(7.601F, 0.6F, 4.294F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(154, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.627F, 1.8F)
                        .texOffs(420, 187).mirror(false).addBox(-0.232F, 2.216F, -0.576F, 0.464F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-7.601F, 0.6F, 4.294F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(161, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(427, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(7.354F, 0.6F, 6.765F, 0.7F, 0F, -0.18F));
        p_body.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(168, 169).mirror(false).addBox(-0.4F, 0F, -0.9F, 0.8F, 2.412F, 1.8F)
                        .texOffs(434, 187).mirror(false).addBox(-0.232F, 2.035F, -0.576F, 0.464F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-7.354F, 0.6F, 6.765F, 0.7F, 0F, 0.18F));
        p_body.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(441, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(36, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(-2.4F, 5F, -11F, 0.4F, 0F, 0.1F));
        p_body.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(448, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(43, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(0F, 5F, -9F, 0.4F, 0F, 0F));
        p_body.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(455, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(50, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(2.4F, 5F, -7F, 0.4F, 0F, -0.1F));
        p_body.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(462, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(57, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(-2.4F, 5F, -5F, 0.4F, 0F, 0.1F));
        p_body.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(469, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(64, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(0F, 5F, -3F, 0.4F, 0F, 0F));
        p_body.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(476, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(71, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(2.4F, 5F, -1F, 0.4F, 0F, -0.1F));
        p_body.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(483, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(78, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(-2.4F, 5F, 1F, 0.4F, 0F, 0.1F));
        p_body.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(490, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(85, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(0F, 5F, 3F, 0.4F, 0F, 0F));
        p_body.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(497, 187).mirror(false).addBox(-0.9F, 0F, -0.45F, 1.8F, 2.176F, 0.9F)
                        .texOffs(92, 207).mirror(false).addBox(-0.522F, 1.836F, -0.288F, 1.044F, 1.564F, 0.576F),
                PartPose.offsetAndRotation(2.4F, 5F, 5F, 0.4F, 0F, -0.1F));
        PartDefinition p_d79 = p_body.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(173, 67).mirror(false).addBox(-4.5F, -1.656F, -4.41F, 9F, 1.512F, 8.82F)
                        .texOffs(210, 67).mirror(false).addBox(-3.78F, -1.8F, -4.41F, 7.56F, 1.8F, 8.82F)
                        .texOffs(120, 39).mirror(false).addBox(-3.78F, -1.656F, -5.25F, 7.56F, 1.512F, 10.5F)
                        .texOffs(245, 67).mirror(false).addBox(3.43F, -2.2F, -4.62F, 0.7F, 0.6F, 9.24F)
                        .texOffs(239, 212).mirror(false).addBox(-3.78F, -2.2F, 4.06F, 7.56F, 0.6F, 0.7F)
                        .texOffs(268, 67).mirror(false).addBox(-4.13F, -2.2F, -4.62F, 0.7F, 0.6F, 9.24F)
                        .texOffs(258, 212).mirror(false).addBox(-3.78F, -2.2F, -4.76F, 7.56F, 0.6F, 0.7F)
                        .texOffs(340, 145).mirror(false).addBox(-0.35F, -2.05F, -2.94F, 0.7F, 0.5F, 5.88F),
                PartPose.offsetAndRotation(0F, -11.2F, -8.6F, 0.06F, 0F, 0F));
        p_d79.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(277, 212).mirror(false).addBox(-2.16F, -0.15F, -0.3F, 4.32F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(0F, -1.9F, -1.68F, 0F, 0.6F, 0F));
        p_d79.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(290, 212).mirror(false).addBox(-2.16F, -0.15F, -0.3F, 4.32F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(0F, -1.9F, 0.42F, 0F, -0.6F, 0F));
        p_d79.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(303, 212).mirror(false).addBox(-2.16F, -0.15F, -0.3F, 4.32F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(0F, -1.9F, 2.52F, 0F, 0.6F, 0F));
        PartDefinition p_d83 = p_body.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(291, 67).mirror(false).addBox(-3.7F, -1.656F, -4.2F, 7.4F, 1.512F, 8.4F)
                        .texOffs(326, 67).mirror(false).addBox(-3.108F, -1.8F, -4.2F, 6.216F, 1.8F, 8.4F)
                        .texOffs(451, 39).mirror(false).addBox(-3.108F, -1.656F, -5F, 6.216F, 1.512F, 10F)
                        .texOffs(158, 92).mirror(false).addBox(2.758F, -2.2F, -4.4F, 0.7F, 0.6F, 8.8F)
                        .texOffs(316, 212).mirror(false).addBox(-3.108F, -2.2F, 3.85F, 6.216F, 0.6F, 0.7F)
                        .texOffs(179, 92).mirror(false).addBox(-3.458F, -2.2F, -4.4F, 0.7F, 0.6F, 8.8F)
                        .texOffs(333, 212).mirror(false).addBox(-3.108F, -2.2F, -4.55F, 6.216F, 0.6F, 0.7F)
                        .texOffs(99, 207).mirror(false).addBox(-3.848F, -2.4F, -0.9F, 7.696F, 0.7F, 1.8F)
                        .texOffs(350, 212).mirror(false).addBox(-3.108F, -2.8F, -0.5F, 1F, 0.6F, 1F)
                        .texOffs(355, 212).mirror(false).addBox(-1.184F, -2.8F, -0.5F, 1F, 0.6F, 1F)
                        .texOffs(360, 212).mirror(false).addBox(0.74F, -2.8F, -0.5F, 1F, 0.6F, 1F)
                        .texOffs(365, 212).mirror(false).addBox(2.664F, -2.8F, -0.5F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(7F, -9.8F, -9.4F, 0.05F, 0.06F, 0.42F));
        PartDefinition p_d84 = p_d83.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(416, 154).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 4.2F),
                PartPose.offsetAndRotation(-0.888F, -1.85F, -4F, 0F, 0.35F, 0F));
        PartDefinition p_d85 = p_d84.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(175, 169).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0F, -0.8F, 0F));
        p_d85.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(504, 187).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, 1.2F, 0F, 1.3F, 0F));
        PartDefinition p_d87 = p_body.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(200, 92).mirror(false).addBox(-3.1F, -1.472F, -3.78F, 6.2F, 1.344F, 7.56F)
                        .texOffs(231, 92).mirror(false).addBox(-2.604F, -1.6F, -3.78F, 5.208F, 1.6F, 7.56F)
                        .texOffs(359, 67).mirror(false).addBox(-2.604F, -1.472F, -4.5F, 5.208F, 1.344F, 9F)
                        .texOffs(124, 115).mirror(false).addBox(2.254F, -2F, -3.96F, 0.7F, 0.6F, 7.92F)
                        .texOffs(370, 212).mirror(false).addBox(-2.604F, -2F, 3.43F, 5.208F, 0.6F, 0.7F)
                        .texOffs(143, 115).mirror(false).addBox(-2.954F, -2F, -3.96F, 0.7F, 0.6F, 7.92F)
                        .texOffs(385, 212).mirror(false).addBox(-2.604F, -2F, -4.13F, 5.208F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(9.8F, -6F, -8.8F, 0.02F, 0F, 1.05F));
        PartDefinition p_d88 = p_d87.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(186, 169).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 3.78F),
                PartPose.offsetAndRotation(-0.744F, -1.65F, -3.6F, 0F, 0.35F, 0F));
        PartDefinition p_d89 = p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(197, 169).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 3.24F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, -0.8F, 0F));
        p_d89.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(120, 207).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 1.98F),
                PartPose.offsetAndRotation(0F, 0F, 1.08F, 0F, 1.3F, 0F));
        p_body.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(27, 136).mirror(false).addBox(-3.2F, -1.38F, -2.604F, 6.4F, 1.26F, 5.208F)
                        .texOffs(54, 136).mirror(false).addBox(-2.688F, -1.5F, -2.604F, 5.376F, 1.5F, 5.208F)
                        .texOffs(162, 115).mirror(false).addBox(-2.688F, -1.38F, -3.1F, 5.376F, 1.26F, 6.2F)
                        .texOffs(355, 145).mirror(false).addBox(2.338F, -1.9F, -2.728F, 0.7F, 0.6F, 5.456F)
                        .texOffs(400, 212).mirror(false).addBox(-2.688F, -1.9F, 2.254F, 5.376F, 0.6F, 0.7F)
                        .texOffs(370, 145).mirror(false).addBox(-3.038F, -1.9F, -2.728F, 0.7F, 0.6F, 5.456F)
                        .texOffs(415, 212).mirror(false).addBox(-2.688F, -1.9F, -2.954F, 5.376F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(5.2F, -7F, 1.2F, -0.1F, -0.12F, 0.36F));
        PartDefinition p_d92 = p_body.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(385, 145).mirror(false).addBox(-3.5F, -1.472F, -2.352F, 7F, 1.344F, 4.704F)
                        .texOffs(410, 145).mirror(false).addBox(-2.94F, -1.6F, -2.352F, 5.88F, 1.6F, 4.704F)
                        .texOffs(79, 136).mirror(false).addBox(-2.94F, -1.472F, -2.8F, 5.88F, 1.344F, 5.6F)
                        .texOffs(429, 154).mirror(false).addBox(2.59F, -2F, -2.464F, 0.7F, 0.6F, 4.928F)
                        .texOffs(430, 212).mirror(false).addBox(-2.94F, -2F, 2.002F, 5.88F, 0.6F, 0.7F)
                        .texOffs(442, 154).mirror(false).addBox(-3.29F, -2F, -2.464F, 0.7F, 0.6F, 4.928F)
                        .texOffs(445, 212).mirror(false).addBox(-2.94F, -2F, -2.702F, 5.88F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(5F, -6.4F, 7.6F, -0.14F, 0.1F, 0.42F));
        PartDefinition p_d93 = p_d92.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(0, 192).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 2.352F),
                PartPose.offsetAndRotation(-0.84F, -1.65F, -2.24F, 0F, 0.35F, 0F));
        PartDefinition p_d94 = p_d93.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(9, 192).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 2.016F),
                PartPose.offsetAndRotation(0F, 0F, 2.24F, 0F, -0.8F, 0F));
        p_d94.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(127, 207).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 1.232F),
                PartPose.offsetAndRotation(0F, 0F, 0.672F, 0F, 1.3F, 0F));
        PartDefinition p_d96 = p_body.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(433, 145).mirror(false).addBox(-2.3F, -1.104F, -2.268F, 4.6F, 1.008F, 4.536F)
                        .texOffs(454, 145).mirror(false).addBox(-1.932F, -1.2F, -2.268F, 3.864F, 1.2F, 4.536F)
                        .texOffs(104, 136).mirror(false).addBox(-1.932F, -1.104F, -2.7F, 3.864F, 1.008F, 5.4F)
                        .texOffs(455, 154).mirror(false).addBox(1.582F, -1.6F, -2.376F, 0.7F, 0.6F, 4.752F)
                        .texOffs(460, 212).mirror(false).addBox(-1.932F, -1.6F, 1.918F, 3.864F, 0.6F, 0.7F)
                        .texOffs(468, 154).mirror(false).addBox(-2.282F, -1.6F, -2.376F, 0.7F, 0.6F, 4.752F)
                        .texOffs(471, 212).mirror(false).addBox(-1.932F, -1.6F, -2.618F, 3.864F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(7.9F, -3.6F, 7.4F, 0F, 0F, 1.15F));
        PartDefinition p_d97 = p_d96.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(18, 192).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 2.268F),
                PartPose.offsetAndRotation(-0.552F, -1.25F, -2.16F, 0F, 0.35F, 0F));
        PartDefinition p_d98 = p_d97.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(134, 207).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 1.944F),
                PartPose.offsetAndRotation(0F, 0F, 2.16F, 0F, -0.8F, 0F));
        p_d98.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(141, 207).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 1.188F),
                PartPose.offsetAndRotation(0F, 0F, 0.648F, 0F, 1.3F, 0F));
        PartDefinition p_d100 = p_body.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(390, 67).mirror(false).addBox(-3.7F, -1.656F, -4.2F, 7.4F, 1.512F, 8.4F)
                        .texOffs(425, 67).mirror(false).addBox(-3.108F, -1.8F, -4.2F, 6.216F, 1.8F, 8.4F)
                        .texOffs(0, 54).mirror(false).addBox(-3.108F, -1.656F, -5F, 6.216F, 1.512F, 10F)
                        .texOffs(260, 92).mirror(false).addBox(2.758F, -2.2F, -4.4F, 0.7F, 0.6F, 8.8F)
                        .texOffs(482, 212).mirror(false).addBox(-3.108F, -2.2F, 3.85F, 6.216F, 0.6F, 0.7F)
                        .texOffs(281, 92).mirror(false).addBox(-3.458F, -2.2F, -4.4F, 0.7F, 0.6F, 8.8F)
                        .texOffs(0, 216).mirror(false).addBox(-3.108F, -2.2F, -4.55F, 6.216F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(-7F, -9.8F, -9.4F, 0.05F, -0.06F, -0.42F));
        PartDefinition p_d101 = p_d100.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(481, 154).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 4.2F),
                PartPose.offsetAndRotation(-0.888F, -1.85F, -4F, 0F, 0.35F, 0F));
        PartDefinition p_d102 = p_d101.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(208, 169).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0F, -0.8F, 0F));
        p_d102.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(27, 192).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, 1.2F, 0F, 1.3F, 0F));
        PartDefinition p_d104 = p_body.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(302, 92).mirror(false).addBox(-3.1F, -1.472F, -3.78F, 6.2F, 1.344F, 7.56F)
                        .texOffs(333, 92).mirror(false).addBox(-2.604F, -1.6F, -3.78F, 5.208F, 1.6F, 7.56F)
                        .texOffs(458, 67).mirror(false).addBox(-2.604F, -1.472F, -4.5F, 5.208F, 1.344F, 9F)
                        .texOffs(189, 115).mirror(false).addBox(2.254F, -2F, -3.96F, 0.7F, 0.6F, 7.92F)
                        .texOffs(17, 216).mirror(false).addBox(-2.604F, -2F, 3.43F, 5.208F, 0.6F, 0.7F)
                        .texOffs(208, 115).mirror(false).addBox(-2.954F, -2F, -3.96F, 0.7F, 0.6F, 7.92F)
                        .texOffs(32, 216).mirror(false).addBox(-2.604F, -2F, -4.13F, 5.208F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(-9.8F, -6F, -8.8F, 0.02F, 0F, -1.05F));
        PartDefinition p_d105 = p_d104.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(219, 169).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 3.78F),
                PartPose.offsetAndRotation(-0.744F, -1.65F, -3.6F, 0F, 0.35F, 0F));
        PartDefinition p_d106 = p_d105.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(230, 169).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 3.24F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, -0.8F, 0F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(148, 207).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 1.98F),
                PartPose.offsetAndRotation(0F, 0F, 1.08F, 0F, 1.3F, 0F));
        PartDefinition p_d108 = p_body.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(125, 136).mirror(false).addBox(-3.2F, -1.38F, -2.604F, 6.4F, 1.26F, 5.208F)
                        .texOffs(152, 136).mirror(false).addBox(-2.688F, -1.5F, -2.604F, 5.376F, 1.5F, 5.208F)
                        .texOffs(227, 115).mirror(false).addBox(-2.688F, -1.38F, -3.1F, 5.376F, 1.26F, 6.2F)
                        .texOffs(473, 145).mirror(false).addBox(2.338F, -1.9F, -2.728F, 0.7F, 0.6F, 5.456F)
                        .texOffs(47, 216).mirror(false).addBox(-2.688F, -1.9F, 2.254F, 5.376F, 0.6F, 0.7F)
                        .texOffs(488, 145).mirror(false).addBox(-3.038F, -1.9F, -2.728F, 0.7F, 0.6F, 5.456F)
                        .texOffs(62, 216).mirror(false).addBox(-2.688F, -1.9F, -2.954F, 5.376F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(-5.2F, -7F, 1.2F, -0.1F, 0.12F, -0.36F));
        PartDefinition p_d109 = p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(36, 192).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 2.604F),
                PartPose.offsetAndRotation(-0.768F, -1.55F, -2.48F, 0F, 0.35F, 0F));
        PartDefinition p_d110 = p_d109.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(45, 192).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 2.232F),
                PartPose.offsetAndRotation(0F, 0F, 2.48F, 0F, -0.8F, 0F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(155, 207).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 1.364F),
                PartPose.offsetAndRotation(0F, 0F, 0.744F, 0F, 1.3F, 0F));
        PartDefinition p_d112 = p_body.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(0, 154).mirror(false).addBox(-3.5F, -1.472F, -2.352F, 7F, 1.344F, 4.704F)
                        .texOffs(25, 154).mirror(false).addBox(-2.94F, -1.6F, -2.352F, 5.88F, 1.6F, 4.704F)
                        .texOffs(177, 136).mirror(false).addBox(-2.94F, -1.472F, -2.8F, 5.88F, 1.344F, 5.6F)
                        .texOffs(494, 154).mirror(false).addBox(2.59F, -2F, -2.464F, 0.7F, 0.6F, 4.928F)
                        .texOffs(77, 216).mirror(false).addBox(-2.94F, -2F, 2.002F, 5.88F, 0.6F, 0.7F)
                        .texOffs(0, 162).mirror(false).addBox(-3.29F, -2F, -2.464F, 0.7F, 0.6F, 4.928F)
                        .texOffs(92, 216).mirror(false).addBox(-2.94F, -2F, -2.702F, 5.88F, 0.6F, 0.7F)
                        .texOffs(162, 207).mirror(false).addBox(-3.64F, -2.2F, -0.9F, 7.28F, 0.7F, 1.8F)
                        .texOffs(107, 216).mirror(false).addBox(-2.94F, -2.6F, -0.5F, 1F, 0.6F, 1F)
                        .texOffs(112, 216).mirror(false).addBox(-1.12F, -2.6F, -0.5F, 1F, 0.6F, 1F)
                        .texOffs(117, 216).mirror(false).addBox(0.7F, -2.6F, -0.5F, 1F, 0.6F, 1F)
                        .texOffs(122, 216).mirror(false).addBox(2.52F, -2.6F, -0.5F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(-5F, -6.4F, 7.6F, -0.14F, -0.1F, -0.42F));
        PartDefinition p_d113 = p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(54, 192).mirror(false).addBox(-0.3F, -0.2F, 0F, 0.6F, 0.5F, 2.352F),
                PartPose.offsetAndRotation(-0.84F, -1.65F, -2.24F, 0F, 0.35F, 0F));
        PartDefinition p_d114 = p_d113.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(63, 192).mirror(false).addBox(-0.27F, -0.2F, 0F, 0.54F, 0.5F, 2.016F),
                PartPose.offsetAndRotation(0F, 0F, 2.24F, 0F, -0.8F, 0F));
        p_d114.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(183, 207).mirror(false).addBox(-0.22F, -0.2F, 0F, 0.44F, 0.5F, 1.232F),
                PartPose.offsetAndRotation(0F, 0F, 0.672F, 0F, 1.3F, 0F));
        p_body.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(48, 154).mirror(false).addBox(-2.3F, -1.104F, -2.268F, 4.6F, 1.008F, 4.536F)
                        .texOffs(69, 154).mirror(false).addBox(-1.932F, -1.2F, -2.268F, 3.864F, 1.2F, 4.536F)
                        .texOffs(202, 136).mirror(false).addBox(-1.932F, -1.104F, -2.7F, 3.864F, 1.008F, 5.4F)
                        .texOffs(13, 162).mirror(false).addBox(1.582F, -1.6F, -2.376F, 0.7F, 0.6F, 4.752F)
                        .texOffs(127, 216).mirror(false).addBox(-1.932F, -1.6F, 1.918F, 3.864F, 0.6F, 0.7F)
                        .texOffs(26, 162).mirror(false).addBox(-2.282F, -1.6F, -2.376F, 0.7F, 0.6F, 4.752F)
                        .texOffs(138, 216).mirror(false).addBox(-1.932F, -1.6F, -2.618F, 3.864F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(-7.9F, -3.6F, 7.4F, 0F, 0F, -1.15F));
        p_body.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(72, 192).mirror(false).addBox(-2.4F, -1.888F, -0.736F, 4.8F, 1.976F, 1.672F)
                        .texOffs(241, 169).mirror(false).addBox(-1.824F, -2.2F, -0.736F, 3.648F, 2.6F, 1.672F)
                        .texOffs(254, 169).mirror(false).addBox(-1.824F, -1.888F, -1F, 3.648F, 1.976F, 2.2F)
                        .texOffs(149, 216).mirror(false).addBox(-1.8F, -1.5F, 1.1F, 3.6F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -7.4F, -3.2F, -0.16F, 0F, 0.05F));
        p_body.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(87, 192).mirror(false).addBox(-2.3F, -1.888F, -0.736F, 4.6F, 1.976F, 1.672F)
                        .texOffs(269, 169).mirror(false).addBox(-1.748F, -2.2F, -0.736F, 3.496F, 2.6F, 1.672F)
                        .texOffs(282, 169).mirror(false).addBox(-1.748F, -1.888F, -1F, 3.496F, 1.976F, 2.2F)
                        .texOffs(160, 216).mirror(false).addBox(-1.8F, -1.5F, 1.1F, 3.6F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -7.28F, -0.6F, -0.16F, 0F, -0.05F));
        p_body.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(102, 192).mirror(false).addBox(-2.2F, -1.888F, -0.736F, 4.4F, 1.976F, 1.672F)
                        .texOffs(297, 169).mirror(false).addBox(-1.672F, -2.2F, -0.736F, 3.344F, 2.6F, 1.672F)
                        .texOffs(310, 169).mirror(false).addBox(-1.672F, -1.888F, -1F, 3.344F, 1.976F, 2.2F)
                        .texOffs(171, 216).mirror(false).addBox(-1.8F, -1.5F, 1.1F, 3.6F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -7.16F, 2F, -0.16F, 0F, 0.05F));
        p_body.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(117, 192).mirror(false).addBox(-2.1F, -1.888F, -0.736F, 4.2F, 1.976F, 1.672F)
                        .texOffs(325, 169).mirror(false).addBox(-1.596F, -2.2F, -0.736F, 3.192F, 2.6F, 1.672F)
                        .texOffs(338, 169).mirror(false).addBox(-1.596F, -1.888F, -1F, 3.192F, 1.976F, 2.2F)
                        .texOffs(182, 216).mirror(false).addBox(-1.8F, -1.5F, 1.1F, 3.6F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -7.04F, 4.6F, -0.16F, 0F, -0.05F));
        p_body.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(132, 192).mirror(false).addBox(-2F, -1.888F, -0.736F, 4F, 1.976F, 1.672F)
                        .texOffs(353, 169).mirror(false).addBox(-1.52F, -2.2F, -0.736F, 3.04F, 2.6F, 1.672F)
                        .texOffs(366, 169).mirror(false).addBox(-1.52F, -1.888F, -1F, 3.04F, 1.976F, 2.2F)
                        .texOffs(193, 216).mirror(false).addBox(-1.8F, -1.5F, 1.1F, 3.6F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -6.92F, 7.4F, -0.16F, 0F, 0.05F));
        p_body.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(145, 192).mirror(false).addBox(-1.9F, -1.888F, -0.736F, 3.8F, 1.976F, 1.672F)
                        .texOffs(381, 169).mirror(false).addBox(-1.444F, -2.2F, -0.736F, 2.888F, 2.6F, 1.672F)
                        .texOffs(392, 169).mirror(false).addBox(-1.444F, -1.888F, -1F, 2.888F, 1.976F, 2.2F)
                        .texOffs(204, 216).mirror(false).addBox(-1.8F, -1.5F, 1.1F, 3.6F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -6.8F, 9.8F, -0.16F, 0F, -0.05F));
        p_body.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(405, 169).mirror(false).addBox(-1.036F, -1.119F, -0.773F, 2.072F, 2.239F, 1.104F),
                PartPose.offsetAndRotation(-3.242F, -10.293F, -14F, 0.088F, 0F, 0.177F));
        p_body.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(190, 207).mirror(false).addBox(-0.71F, -0.86F, -0.249F, 1.42F, 1.721F, 0.828F),
                PartPose.offsetAndRotation(-3.239F, -7.575F, -3F, -0.127F, 0F, -0.255F));
        p_body.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(158, 192).mirror(false).addBox(-0.487F, -0.727F, -0.886F, 0.696F, 1.455F, 1.771F),
                PartPose.offsetAndRotation(-8.5F, -8.03F, -11.52F, 0.19F, 0F, 0.095F));
        p_body.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(165, 192).mirror(false).addBox(-0.218F, -0.601F, -0.689F, 0.726F, 1.202F, 1.377F),
                PartPose.offsetAndRotation(8.5F, -7.01F, -4.467F, -0.182F, 0F, -0.091F));
        p_body.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(172, 192).mirror(false).addBox(-0.803F, -0.496F, -1.273F, 1.605F, 0.709F, 2.546F),
                PartPose.offsetAndRotation(-3.916F, -11F, -4.407F, 0.15F, 0.3F, 0F));
        p_body.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(197, 207).mirror(false).addBox(-0.868F, -0.615F, -0.49F, 1.737F, 1.23F, 0.7F),
                PartPose.offsetAndRotation(-5.618F, -9.295F, -14F, -0.113F, 0F, -0.227F));
        p_body.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(204, 207).mirror(false).addBox(-1.022F, -0.602F, -0.192F, 2.044F, 1.205F, 0.64F),
                PartPose.offsetAndRotation(-2.506F, -7.714F, -3F, -0.046F, 0F, -0.093F));
        p_body.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(183, 192).mirror(false).addBox(-0.444F, -0.931F, -0.729F, 0.634F, 1.862F, 1.459F),
                PartPose.offsetAndRotation(-8.5F, -7.501F, -12.489F, 0.304F, 0F, 0.152F));
        p_body.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(416, 169).mirror(false).addBox(-0.246F, -0.613F, -1.191F, 0.82F, 1.225F, 2.383F),
                PartPose.offsetAndRotation(8.5F, -10.313F, -12.604F, 0.05F, 0F, 0.025F));
        p_body.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(190, 192).mirror(false).addBox(-0.727F, -0.47F, -1.269F, 1.453F, 0.671F, 2.537F),
                PartPose.offsetAndRotation(4.128F, -11F, -8.833F, -0.081F, -0.163F, 0F));
        p_body.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(425, 169).mirror(false).addBox(-0.959F, -1.225F, -0.746F, 1.917F, 2.45F, 1.065F),
                PartPose.offsetAndRotation(3.209F, -7.311F, -14F, -0.125F, 0F, -0.251F));
        p_body.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(213, 207).mirror(false).addBox(-1.202F, -0.626F, -0.218F, 2.404F, 1.251F, 0.725F),
                PartPose.offsetAndRotation(-1.775F, -9.907F, -3F, 0.004F, 0F, 0.008F));
        p_body.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(434, 169).mirror(false).addBox(-0.551F, -1.092F, -0.793F, 0.787F, 2.184F, 1.586F),
                PartPose.offsetAndRotation(-8.5F, -10.187F, -11.196F, -0.117F, 0F, -0.059F));
        p_body.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(441, 169).mirror(false).addBox(-0.209F, -1.082F, -0.704F, 0.697F, 2.165F, 1.408F),
                PartPose.offsetAndRotation(8.5F, -8.366F, -4.431F, -0.289F, 0F, -0.144F));
        p_body.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(201, 192).mirror(false).addBox(-0.884F, -0.767F, -0.766F, 1.768F, 1.096F, 1.532F),
                PartPose.offsetAndRotation(-1.011F, -11F, -12.41F, -0.014F, -0.028F, 0F));
        p_body.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(222, 207).mirror(false).addBox(-1.241F, -0.623F, -0.56F, 2.482F, 1.246F, 0.801F),
                PartPose.offsetAndRotation(6.218F, -8.244F, -14F, -0.094F, 0F, -0.187F));
        p_body.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(210, 192).mirror(false).addBox(-0.693F, -1.228F, -0.199F, 1.386F, 2.455F, 0.664F),
                PartPose.offsetAndRotation(-4.532F, -7.121F, -3F, -0.021F, 0F, -0.042F));
        p_body.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(217, 192).mirror(false).addBox(-0.83F, -0.917F, -0.806F, 1.186F, 1.834F, 1.613F),
                PartPose.offsetAndRotation(-8.5F, -7.582F, -8.599F, -0.03F, 0F, -0.015F));
        p_body.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(448, 169).mirror(false).addBox(-1.1F, -1.86F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(39, 162).mirror(false).addBox(-0.88F, -2.2F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(459, 169).mirror(false).addBox(-0.88F, -1.86F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(-7.5F, -8.15F, -14.4F, 0.3F, 0F, -0.225F));
        p_body.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(468, 169).mirror(false).addBox(-1.1F, -3.06F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(48, 162).mirror(false).addBox(-0.88F, -3.4F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(479, 169).mirror(false).addBox(-0.88F, -3.06F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(-5F, -8.7F, -14.4F, 0.3F, 0F, -0.15F));
        p_body.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(488, 169).mirror(false).addBox(-1.1F, -2.66F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(57, 162).mirror(false).addBox(-0.88F, -3F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(499, 169).mirror(false).addBox(-0.88F, -2.66F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(-2.5F, -9.25F, -14.4F, 0.3F, 0F, -0.075F));
        p_body.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(0, 175).mirror(false).addBox(-1.1F, -2.26F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(66, 162).mirror(false).addBox(-0.88F, -2.6F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(11, 175).mirror(false).addBox(-0.88F, -2.26F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(0F, -9.8F, -14.4F, 0.3F, 0F, 0F));
        p_body.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(20, 175).mirror(false).addBox(-1.1F, -1.86F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(75, 162).mirror(false).addBox(-0.88F, -2.2F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(31, 175).mirror(false).addBox(-0.88F, -1.86F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(2.5F, -9.25F, -14.4F, 0.3F, 0F, 0.075F));
        p_body.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(40, 175).mirror(false).addBox(-1.1F, -3.06F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(84, 162).mirror(false).addBox(-0.88F, -3.4F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(51, 175).mirror(false).addBox(-0.88F, -3.06F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(5F, -8.7F, -14.4F, 0.3F, 0F, 0.15F));
        p_body.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(60, 175).mirror(false).addBox(-1.1F, -2.66F, -0.7F, 2.2F, 2.72F, 1.6F)
                        .texOffs(93, 162).mirror(false).addBox(-0.88F, -3F, -0.7F, 1.76F, 3.4F, 1.6F)
                        .texOffs(71, 175).mirror(false).addBox(-0.88F, -2.66F, -0.9F, 1.76F, 2.72F, 2F),
                PartPose.offsetAndRotation(7.5F, -8.15F, -14.4F, 0.3F, 0F, 0.225F));
        PartDefinition p_spine0 = p_body.addOrReplaceChild("spine0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -12.4F, -12.5F, -0.45F, 0F, 0F));
        p_spine0.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(254, 115).mirror(false).addBox(-1.4F, -4.898F, -1.4F, 2.8F, 5.214F, 2.8F)
                        .texOffs(102, 162).mirror(false).addBox(-1.008F, -6.794F, -1.008F, 2.016F, 2.37F, 2.016F)
                        .texOffs(226, 192).mirror(false).addBox(-0.504F, -7.9F, -0.504F, 1.008F, 1.58F, 1.008F),
                PartPose.offsetAndRotation(0F, 0.6F, 0F, 0F, 0F, 0F));
        p_spine0.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(115, 162).mirror(false).addBox(-0.9F, -3.28F, -0.9F, 1.8F, 3.491F, 1.8F)
                        .texOffs(235, 192).mirror(false).addBox(-0.648F, -4.549F, -0.648F, 1.296F, 1.587F, 1.296F)
                        .texOffs(231, 207).mirror(false).addBox(-0.324F, -5.29F, -0.324F, 0.648F, 1.058F, 0.648F),
                PartPose.offsetAndRotation(1.5F, 0.8F, 0.8F, 0.35F, 0F, 0.5F));
        p_spine0.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(124, 162).mirror(false).addBox(-0.8F, -2.957F, -0.8F, 1.6F, 3.148F, 1.6F)
                        .texOffs(244, 192).mirror(false).addBox(-0.576F, -4.102F, -0.576F, 1.152F, 1.431F, 1.152F)
                        .texOffs(215, 216).mirror(false).addBox(-0.288F, -4.77F, -0.288F, 0.576F, 0.954F, 0.576F),
                PartPose.offsetAndRotation(-1.5F, 0.8F, -0.8F, -0.35F, 0.5F, -0.55F));
        p_spine0.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(80, 175).mirror(false).addBox(-0.7F, -2.313F, -0.7F, 1.4F, 2.462F, 1.4F)
                        .texOffs(253, 192).mirror(false).addBox(-0.504F, -3.208F, -0.504F, 1.008F, 1.119F, 1.008F)
                        .texOffs(220, 216).mirror(false).addBox(-0.252F, -3.73F, -0.252F, 0.504F, 0.746F, 0.504F),
                PartPose.offsetAndRotation(0.9F, 0.8F, 0.8F, 0.35F, 1F, 0.2F));
        p_spine0.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(89, 175).mirror(false).addBox(-0.6F, -2.474F, -0.6F, 1.2F, 2.633F, 1.2F)
                        .texOffs(236, 207).mirror(false).addBox(-0.432F, -3.431F, -0.432F, 0.864F, 1.197F, 0.864F)
                        .texOffs(225, 216).mirror(false).addBox(-0.216F, -3.99F, -0.216F, 0.432F, 0.798F, 0.432F),
                PartPose.offsetAndRotation(-0.8F, 0.8F, -0.8F, -0.35F, 1.5F, -0.2F));
        PartDefinition p_spine1 = p_body.addOrReplaceChild("spine1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -12.4F, -8.5F, -0.5F, 0F, 0F));
        p_spine1.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(362, 92).mirror(false).addBox(-1.4F, -5.828F, -1.4F, 2.8F, 6.204F, 2.8F)
                        .texOffs(133, 162).mirror(false).addBox(-1.008F, -8.084F, -1.008F, 2.016F, 2.82F, 2.016F)
                        .texOffs(262, 192).mirror(false).addBox(-0.504F, -9.4F, -0.504F, 1.008F, 1.88F, 1.008F),
                PartPose.offsetAndRotation(0F, 0.6F, 0F, 0F, 0.4F, 0F));
        p_spine1.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(88, 154).mirror(false).addBox(-0.9F, -3.894F, -0.9F, 1.8F, 4.145F, 1.8F)
                        .texOffs(271, 192).mirror(false).addBox(-0.648F, -5.401F, -0.648F, 1.296F, 1.884F, 1.296F)
                        .texOffs(241, 207).mirror(false).addBox(-0.324F, -6.28F, -0.324F, 0.648F, 1.256F, 0.648F),
                PartPose.offsetAndRotation(1.5F, 0.8F, 0.8F, 0.35F, 0F, 0.5F));
        p_spine1.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(146, 162).mirror(false).addBox(-0.8F, -3.497F, -0.8F, 1.6F, 3.722F, 1.6F)
                        .texOffs(280, 192).mirror(false).addBox(-0.576F, -4.85F, -0.576F, 1.152F, 1.692F, 1.152F)
                        .texOffs(246, 207).mirror(false).addBox(-0.288F, -5.64F, -0.288F, 0.576F, 1.128F, 0.576F),
                PartPose.offsetAndRotation(-1.5F, 0.8F, -0.8F, -0.35F, 0.5F, -0.55F));
        p_spine1.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(98, 175).mirror(false).addBox(-0.7F, -2.703F, -0.7F, 1.4F, 2.878F, 1.4F)
                        .texOffs(289, 192).mirror(false).addBox(-0.504F, -3.75F, -0.504F, 1.008F, 1.308F, 1.008F)
                        .texOffs(230, 216).mirror(false).addBox(-0.252F, -4.36F, -0.252F, 0.504F, 0.872F, 0.504F),
                PartPose.offsetAndRotation(0.9F, 0.8F, 0.8F, 0.35F, 1F, 0.2F));
        p_spine1.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(155, 162).mirror(false).addBox(-0.6F, -2.902F, -0.6F, 1.2F, 3.089F, 1.2F)
                        .texOffs(251, 207).mirror(false).addBox(-0.432F, -4.025F, -0.432F, 0.864F, 1.404F, 0.864F)
                        .texOffs(235, 216).mirror(false).addBox(-0.216F, -4.68F, -0.216F, 0.432F, 0.936F, 0.432F),
                PartPose.offsetAndRotation(-0.8F, 0.8F, -0.8F, -0.35F, 1.5F, -0.2F));
        PartDefinition p_spine2 = p_body.addOrReplaceChild("spine2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -9.4F, -4.5F, -0.55F, 0F, 0F));
        p_spine2.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(223, 136).mirror(false).addBox(-1.4F, -4.278F, -1.4F, 2.8F, 4.554F, 2.8F)
                        .texOffs(164, 162).mirror(false).addBox(-1.008F, -5.934F, -1.008F, 2.016F, 2.07F, 2.016F)
                        .texOffs(298, 192).mirror(false).addBox(-0.504F, -6.9F, -0.504F, 1.008F, 1.38F, 1.008F),
                PartPose.offsetAndRotation(0F, 0.6F, 0F, 0F, 0.8F, 0F));
        p_spine2.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(177, 162).mirror(false).addBox(-0.9F, -2.871F, -0.9F, 1.8F, 3.056F, 1.8F)
                        .texOffs(307, 192).mirror(false).addBox(-0.648F, -3.982F, -0.648F, 1.296F, 1.389F, 1.296F)
                        .texOffs(240, 216).mirror(false).addBox(-0.324F, -4.63F, -0.324F, 0.648F, 0.926F, 0.648F),
                PartPose.offsetAndRotation(1.5F, 0.8F, 0.8F, 0.35F, 0F, 0.5F));
        p_spine2.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(107, 175).mirror(false).addBox(-0.8F, -2.598F, -0.8F, 1.6F, 2.765F, 1.6F)
                        .texOffs(316, 192).mirror(false).addBox(-0.576F, -3.603F, -0.576F, 1.152F, 1.257F, 1.152F)
                        .texOffs(245, 216).mirror(false).addBox(-0.288F, -4.19F, -0.288F, 0.576F, 0.838F, 0.576F),
                PartPose.offsetAndRotation(-1.5F, 0.8F, -0.8F, -0.35F, 0.5F, -0.55F));
        p_spine2.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(116, 175).mirror(false).addBox(-0.7F, -2.052F, -0.7F, 1.4F, 2.185F, 1.4F)
                        .texOffs(256, 207).mirror(false).addBox(-0.504F, -2.847F, -0.504F, 1.008F, 0.993F, 1.008F)
                        .texOffs(250, 216).mirror(false).addBox(-0.252F, -3.31F, -0.252F, 0.504F, 0.662F, 0.504F),
                PartPose.offsetAndRotation(0.9F, 0.8F, 0.8F, 0.35F, 1F, 0.2F));
        p_spine2.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(125, 175).mirror(false).addBox(-0.6F, -2.189F, -0.6F, 1.2F, 2.33F, 1.2F)
                        .texOffs(265, 207).mirror(false).addBox(-0.432F, -3.036F, -0.432F, 0.864F, 1.059F, 0.864F)
                        .texOffs(255, 216).mirror(false).addBox(-0.216F, -3.53F, -0.216F, 0.432F, 0.706F, 0.432F),
                PartPose.offsetAndRotation(-0.8F, 0.8F, -0.8F, -0.35F, 1.5F, -0.2F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(223, 22).mirror(false).addBox(-6F, -3.41F, -7.74F, 12F, 6.82F, 7.98F)
                        .texOffs(244, 0).mirror(false).addBox(-3.72F, -5.5F, -7.74F, 7.44F, 11F, 7.98F)
                        .texOffs(121, 0).mirror(false).addBox(-5.04F, -4.62F, -8.5F, 10.08F, 9.24F, 9.5F)
                        .texOffs(35, 54).mirror(false).addBox(-6.5F, -3.875F, -0.68F, 13F, 7.75F, 3.36F)
                        .texOffs(449, 0).mirror(false).addBox(-4.03F, -6.25F, -0.68F, 8.06F, 12.5F, 3.36F)
                        .texOffs(264, 22).mirror(false).addBox(-5.46F, -5.25F, -1F, 10.92F, 10.5F, 4F)
                        .texOffs(0, 80).mirror(false).addBox(-4.8F, -1.4F, -10.267F, 9.6F, 6.4F, 3.067F)
                        .texOffs(375, 92).mirror(false).addBox(-4.25F, -1.155F, -12.733F, 8.5F, 5.7F, 3.067F)
                        .texOffs(267, 115).mirror(false).addBox(-3.7F, -0.91F, -15.2F, 7.4F, 5F, 3.067F)
                        .texOffs(325, 192).mirror(false).addBox(-1.425F, -1.435F, -16.325F, 2.85F, 1.8F, 1.8F)
                        .texOffs(260, 216).mirror(false).addBox(0.33F, -0.76F, -16.475F, 0.75F, 0.63F, 0.3F)
                        .texOffs(265, 216).mirror().addBox(-1.08F, -0.76F, -16.475F, 0.75F, 0.63F, 0.3F)
                        .texOffs(134, 175).mirror(false).addBox(-0.22F, 0.29F, -15.4F, 0.44F, 3.8F, 0.4F)
                        .texOffs(236, 136).mirror(false).addBox(3.35F, 3.34F, -15.1F, 0.5F, 0.95F, 6.808F)
                        .texOffs(270, 216).mirror(false).addBox(0.15F, 3.99F, -15.15F, 0.45F, 0.7F, 0.45F)
                        .texOffs(275, 216).mirror(false).addBox(0.75F, 3.99F, -15.15F, 0.4F, 0.6F, 0.45F)
                        .texOffs(280, 216).mirror(false).addBox(3.15F, 3.99F, -13.5F, 0.5F, 0.95F, 0.6F)
                        .texOffs(285, 216).mirror(false).addBox(3.343F, 3.99F, -12.275F, 0.5F, 0.623F, 0.6F)
                        .texOffs(290, 216).mirror(false).addBox(3.535F, 3.99F, -11.05F, 0.5F, 0.831F, 0.6F)
                        .texOffs(295, 216).mirror(false).addBox(3.728F, 3.99F, -9.825F, 0.5F, 0.54F, 0.6F)
                        .texOffs(300, 216).mirror(false).addBox(3.92F, 3.99F, -8.6F, 0.5F, 0.712F, 0.6F)
                        .texOffs(253, 136).mirror().addBox(-3.85F, 3.34F, -15.1F, 0.5F, 0.95F, 6.808F)
                        .texOffs(305, 216).mirror().addBox(-0.6F, 3.99F, -15.15F, 0.45F, 0.7F, 0.45F)
                        .texOffs(310, 216).mirror().addBox(-1.15F, 3.99F, -15.15F, 0.4F, 0.6F, 0.45F)
                        .texOffs(315, 216).mirror().addBox(-3.65F, 3.99F, -13.5F, 0.5F, 0.95F, 0.6F)
                        .texOffs(320, 216).mirror().addBox(-3.843F, 3.99F, -12.275F, 0.5F, 0.623F, 0.6F)
                        .texOffs(325, 216).mirror().addBox(-4.035F, 3.99F, -11.05F, 0.5F, 0.831F, 0.6F)
                        .texOffs(330, 216).mirror().addBox(-4.228F, 3.99F, -9.825F, 0.5F, 0.54F, 0.6F)
                        .texOffs(335, 216).mirror().addBox(-4.42F, 3.99F, -8.6F, 0.5F, 0.712F, 0.6F)
                        .texOffs(292, 115).mirror(false).addBox(2.8F, 0.14F, -5.2F, 3.6F, 3.72F, 4.2F)
                        .texOffs(29, 80).mirror(false).addBox(3.484F, -1F, -5.2F, 2.232F, 6F, 4.2F)
                        .texOffs(46, 80).mirror(false).addBox(3.088F, -0.52F, -5.6F, 3.024F, 5.04F, 5F)
                        .texOffs(311, 115).mirror(false).addBox(-6.4F, 0.14F, -5.2F, 3.6F, 3.72F, 4.2F)
                        .texOffs(65, 80).mirror(false).addBox(-5.716F, -1F, -5.2F, 2.232F, 6F, 4.2F)
                        .texOffs(82, 80).mirror(false).addBox(-6.112F, -0.52F, -5.6F, 3.024F, 5.04F, 5F),
                PartPose.offsetAndRotation(0F, -2F, -14F, 0.15F, 0F, 0F));
        p_head.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(330, 115).mirror(false).addBox(-2.368F, -0.35F, -7.5F, 4.736F, 0.9F, 7.8F),
                PartPose.offsetAndRotation(0F, -1.65F, -7.4F, 0.066F, 0F, 0F));
        p_head.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(340, 216).mirror(false).addBox(-4.33F, -0.5F, -0.35F, 8.66F, 0.9F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.35F, -8.6F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(361, 216).mirror(false).addBox(-4.055F, -0.5F, -0.35F, 8.11F, 0.9F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.15F, -9.9F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(270, 207).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 1.32F, 0.75F)
                        .texOffs(275, 207).mirror(false).addBox(-0.225F, 1.1F, -0.225F, 0.45F, 1.1F, 0.45F),
                PartPose.offsetAndRotation(3.2F, 3.89F, -14.5F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(280, 207).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 1.32F, 0.75F)
                        .texOffs(285, 207).mirror(false).addBox(-0.225F, 1.1F, -0.225F, 0.45F, 1.1F, 0.45F),
                PartPose.offsetAndRotation(-3.2F, 3.89F, -14.5F, 0F, 0F, 0F));
        PartDefinition p_d168 = p_head.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(402, 92).mirror(false).addBox(-2.4F, -4.032F, -2.768F, 4.8F, 5.248F, 3.936F)
                        .texOffs(101, 80).mirror(false).addBox(-1.968F, -4.608F, -2.768F, 3.936F, 6.4F, 3.936F)
                        .texOffs(118, 80).mirror(false).addBox(-1.968F, -4.032F, -3.2F, 3.936F, 5.248F, 4.8F)
                        .texOffs(139, 175).mirror(false).addBox(-1.728F, -3.52F, -3.6F, 3.456F, 3.968F, 0.8F),
                PartPose.offsetAndRotation(-4.7F, -4F, -8.4F, -0.32F, -0.165F, -0.165F));
        PartDefinition p_d169 = p_d168.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(336, 192).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0.4F, -3.2F, -3.6F, 0F, 0F, 0.35F));
        p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(341, 192).mirror(false).addBox(-0.27F, 0F, -0.3F, 0.54F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 2.4F, 0F, 0F, 0F, -0.8F));
        PartDefinition p_d171 = p_head.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(137, 80).mirror(false).addBox(-2.6F, -4.788F, -2.768F, 5.2F, 6.232F, 3.936F)
                        .texOffs(70, 54).mirror(false).addBox(-2.132F, -5.472F, -2.768F, 4.264F, 7.6F, 3.936F)
                        .texOffs(89, 54).mirror(false).addBox(-2.132F, -4.788F, -3.2F, 4.264F, 6.232F, 4.8F)
                        .texOffs(186, 162).mirror(false).addBox(-1.872F, -4.18F, -3.6F, 3.744F, 4.712F, 0.8F)
                        .texOffs(197, 162).mirror(false).addBox(-0.35F, -4.18F, -3.8F, 0.7F, 4.56F, 0.5F),
                PartPose.offsetAndRotation(0F, -4F, -8.4F, -0.32F, 0F, 0F));
        p_d171.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(382, 216).mirror(false).addBox(-1.3F, -0.3F, -0.3F, 2.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.04F, -3.6F, 0F, 0F, 0.7F));
        p_d171.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(391, 216).mirror(false).addBox(-1.3F, -0.3F, -0.3F, 2.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -1.34F, -3.6F, 0F, 0F, -0.7F));
        p_d171.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(400, 216).mirror(false).addBox(-1.3F, -0.3F, -0.3F, 2.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.36F, -3.6F, 0F, 0F, 0.7F));
        PartDefinition p_d175 = p_head.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(421, 92).mirror(false).addBox(-2.4F, -4.032F, -2.768F, 4.8F, 5.248F, 3.936F)
                        .texOffs(158, 80).mirror(false).addBox(-1.968F, -4.608F, -2.768F, 3.936F, 6.4F, 3.936F)
                        .texOffs(175, 80).mirror(false).addBox(-1.968F, -4.032F, -3.2F, 3.936F, 5.248F, 4.8F)
                        .texOffs(150, 175).mirror(false).addBox(-1.728F, -3.52F, -3.6F, 3.456F, 3.968F, 0.8F),
                PartPose.offsetAndRotation(4.7F, -4F, -8.4F, -0.32F, 0.165F, 0.165F));
        PartDefinition p_d176 = p_d175.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(346, 192).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0.4F, -3.2F, -3.6F, 0F, 0F, 0.35F));
        p_d176.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(351, 192).mirror(false).addBox(-0.27F, 0F, -0.3F, 0.54F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 2.4F, 0F, 0F, 0F, -0.8F));
        p_head.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(409, 216).mirror(false).addBox(-1.3F, -0.5F, -0.6F, 2.6F, 1F, 0.8F),
                PartPose.offsetAndRotation(-2.45F, -6.6F, -11.4F, -0.32F, 0F, 0F));
        p_head.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(418, 216).mirror(false).addBox(-1.3F, -0.5F, -0.6F, 2.6F, 1F, 0.8F),
                PartPose.offsetAndRotation(2.45F, -6.6F, -11.4F, -0.32F, 0F, 0F));
        PartDefinition p_d180 = p_head.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(356, 192).mirror(false).addBox(-1.9F, -1.25F, -0.6F, 3.8F, 2.6F, 1F)
                        .texOffs(290, 207).mirror(false).addBox(-1.5F, -0.9F, -0.95F, 3F, 1.8F, 0.6F)
                        .texOffs(299, 207).mirror(false).addBox(-0.36F, -0.9F, -1.05F, 0.72F, 1.8F, 0.3F),
                PartPose.offsetAndRotation(5F, -2.1F, -10F, 0F, -0.32F, -0.3F));
        p_d180.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(161, 175).mirror(false).addBox(-1.64F, 0F, -0.64F, 3.28F, 2.08F, 1.08F),
                PartPose.offsetAndRotation(0F, -1.04F, -0.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(304, 207).mirror(false).addBox(-2.2F, -0.75F, -0.95F, 4.4F, 1F, 1.9F)
                        .texOffs(319, 207).mirror(false).addBox(-1.6F, -1.25F, -0.4F, 3.4F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(5F, -3.35F, -10.1F, 0.12F, -0.32F, -0.4F));
        p_head.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(97, 154).mirror(false).addBox(-1F, -1.24F, -1.872F, 2F, 2.88F, 3.744F)
                        .texOffs(270, 136).mirror(false).addBox(-0.72F, -1.8F, -1.872F, 1.44F, 4F, 3.744F)
                        .texOffs(357, 115).mirror(false).addBox(-0.72F, -1.24F, -2.6F, 1.44F, 2.88F, 5.2F),
                PartPose.offsetAndRotation(5.6F, 1.4F, -5.6F, 0.05F, -0.25F, -0.06F));
        p_head.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(367, 192).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(374, 192).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(5.8F, -3F, -0.6F, 0.55F, 0F, -0.75F));
        p_head.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(381, 192).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(388, 192).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(5.6F, -1.1F, -0.6F, 0.55F, 0F, -0.63F));
        p_head.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(395, 192).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(402, 192).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(5.4F, 0.8F, -0.6F, 0.55F, 0F, -0.51F));
        p_head.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(409, 192).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(416, 192).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(5.2F, 2.7F, -0.6F, 0.55F, 0F, -0.39F));
        p_head.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(423, 192).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(430, 192).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(5F, 4.6F, -0.6F, 0.55F, 0F, -0.27F));
        p_head.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(437, 192).mirror(false).addBox(-1.1F, -2.31F, -0.45F, 2.2F, 2.71F, 0.9F)
                        .texOffs(332, 207).mirror(false).addBox(-0.792F, -3.528F, -0.378F, 1.584F, 1.512F, 0.756F)
                        .texOffs(339, 207).mirror(false).addBox(-0.396F, -4.2F, -0.288F, 0.792F, 1.008F, 0.576F)
                        .texOffs(446, 192).mirror(false).addBox(-0.616F, -2.772F, -0.57F, 1.232F, 2.604F, 0.3F),
                PartPose.offsetAndRotation(6.2F, -3.6F, -3.4F, 0.35F, 0.2F, 1.15F));
        PartDefinition p_left_horn = p_head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(110, 154).mirror(false).addBox(-2.3F, -4.2F, -1.61F, 4.6F, 3F, 3.22F)
                        .texOffs(283, 136).mirror(false).addBox(-1.61F, -4.2F, -2.3F, 3.22F, 3F, 4.6F)
                        .texOffs(202, 162).mirror(false).addBox(-2.07F, -1.7F, -2.07F, 4.14F, 0.7F, 4.14F)
                        .texOffs(129, 154).mirror(false).addBox(-2.1F, -7F, -1.47F, 4.2F, 3.2F, 2.94F)
                        .texOffs(374, 115).mirror(false).addBox(-1.47F, -7F, -2.1F, 2.94F, 3.2F, 4.2F)
                        .texOffs(174, 175).mirror(false).addBox(-1.89F, -4.3F, -1.89F, 3.78F, 0.7F, 3.78F)
                        .texOffs(146, 154).mirror(false).addBox(-1.9F, -10F, -1.33F, 3.8F, 3.4F, 2.66F)
                        .texOffs(302, 136).mirror(false).addBox(-1.33F, -10F, -1.9F, 2.66F, 3.4F, 3.8F)
                        .texOffs(191, 175).mirror(false).addBox(-1.71F, -7.1F, -1.71F, 3.42F, 0.7F, 3.42F),
                PartPose.offsetAndRotation(5.2F, -6.5F, -7.6F, 0.95F, -0.35F, 0.3F));
        p_left_horn.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(317, 136).mirror(false).addBox(-3F, -1.78F, -2.16F, 6F, 2.16F, 4.32F)
                        .texOffs(340, 136).mirror(false).addBox(-2.16F, -2.2F, -2.16F, 4.32F, 3F, 4.32F)
                        .texOffs(391, 115).mirror(false).addBox(-2.16F, -1.78F, -3F, 4.32F, 2.16F, 6F),
                PartPose.offsetAndRotation(0F, 0.6F, 0F, 0F, 0F, 0F));
        p_left_horn.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(453, 192).mirror(false).addBox(-0.3F, -2.4F, -0.2F, 0.6F, 3F, 0.5F),
                PartPose.offsetAndRotation(1.2F, -4F, -2.2F, 0F, 0F, 0.3F));
        PartDefinition p_left_horn_tip = p_left_horn.addOrReplaceChild("left_horn_tip", CubeListBuilder.create()
                        .texOffs(161, 154).mirror(false).addBox(-1.6F, -3.2F, -1.12F, 3.2F, 3.6F, 2.24F)
                        .texOffs(361, 136).mirror(false).addBox(-1.12F, -3.2F, -1.6F, 2.24F, 3.6F, 3.2F)
                        .texOffs(458, 192).mirror(false).addBox(-1.44F, -0.2F, -1.44F, 2.88F, 0.6F, 2.88F)
                        .texOffs(208, 175).mirror(false).addBox(-1.3F, -5.8F, -0.91F, 2.6F, 3F, 1.82F)
                        .texOffs(223, 162).mirror(false).addBox(-0.91F, -5.8F, -1.3F, 1.82F, 3F, 2.6F)
                        .texOffs(471, 192).mirror(false).addBox(-1.17F, -3.4F, -1.17F, 2.34F, 0.6F, 2.34F),
                PartPose.offsetAndRotation(0F, -9.6F, 0F, 0.55F, 0F, 0.1F));
        p_left_horn_tip.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(484, 192).mirror(false).addBox(-0.95F, -1.8F, -0.95F, 1.9F, 2F, 1.9F)
                        .texOffs(344, 207).mirror(false).addBox(-0.5F, -3.2F, -0.5F, 1F, 1.6F, 1F),
                PartPose.offsetAndRotation(0F, -5.6F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d192 = p_head.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(219, 175).mirror(false).addBox(-1F, -2.6F, -1F, 2F, 2.9F, 2F),
                PartPose.offsetAndRotation(6.4F, 0.6F, -5F, 0.9F, -0.2F, 0.9F));
        PartDefinition p_d193 = p_d192.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(228, 175).mirror(false).addBox(-0.75F, -2.2F, -0.75F, 1.5F, 2.5F, 1.5F),
                PartPose.offsetAndRotation(0F, -2.45F, 0F, 0.4F, 0F, -0.2F));
        p_d193.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(493, 192).mirror(false).addBox(-0.45F, -1.8F, -0.45F, 0.9F, 2.1F, 0.9F),
                PartPose.offsetAndRotation(0F, -2.05F, 0F, 0.4F, 0F, -0.2F));
        PartDefinition p_d195 = p_head.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(498, 192).mirror().addBox(-1.9F, -1.25F, -0.6F, 3.8F, 2.6F, 1F)
                        .texOffs(349, 207).mirror().addBox(-1.5F, -0.9F, -0.95F, 3F, 1.8F, 0.6F)
                        .texOffs(358, 207).mirror().addBox(-0.36F, -0.9F, -1.05F, 0.72F, 1.8F, 0.3F),
                PartPose.offsetAndRotation(-5F, -2.1F, -10F, 0F, 0.32F, 0.3F));
        p_d195.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(237, 175).mirror(false).addBox(-1.64F, 0F, -0.64F, 3.28F, 2.08F, 1.08F),
                PartPose.offsetAndRotation(0F, -1.04F, -0.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(363, 207).mirror().addBox(-2.2F, -0.75F, -0.95F, 4.4F, 1F, 1.9F)
                        .texOffs(378, 207).mirror().addBox(-1.6F, -1.25F, -0.4F, 3.4F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-5F, -3.35F, -10.1F, 0.12F, 0.32F, 0.4F));
        p_head.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(176, 154).mirror(false).addBox(-1F, -1.24F, -1.872F, 2F, 2.88F, 3.744F)
                        .texOffs(376, 136).mirror(false).addBox(-0.72F, -1.8F, -1.872F, 1.44F, 4F, 3.744F)
                        .texOffs(414, 115).mirror(false).addBox(-0.72F, -1.24F, -2.6F, 1.44F, 2.88F, 5.2F),
                PartPose.offsetAndRotation(-5.6F, 1.4F, -5.6F, 0.05F, 0.25F, 0.06F));
        p_head.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(0, 197).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(7, 197).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-5.8F, -3F, -0.6F, 0.55F, 0F, 0.75F));
        p_head.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(14, 197).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(21, 197).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-5.6F, -1.1F, -0.6F, 0.55F, 0F, 0.63F));
        p_head.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(28, 197).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(35, 197).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-5.4F, 0.8F, -0.6F, 0.55F, 0F, 0.51F));
        p_head.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(42, 197).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(49, 197).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-5.2F, 2.7F, -0.6F, 0.55F, 0F, 0.39F));
        p_head.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(56, 197).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(63, 197).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-5F, 4.6F, -0.6F, 0.55F, 0F, 0.27F));
        p_head.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(70, 197).mirror().addBox(-1.1F, -2.31F, -0.45F, 2.2F, 2.71F, 0.9F)
                        .texOffs(391, 207).mirror().addBox(-0.792F, -3.528F, -0.378F, 1.584F, 1.512F, 0.756F)
                        .texOffs(398, 207).mirror().addBox(-0.396F, -4.2F, -0.288F, 0.792F, 1.008F, 0.576F)
                        .texOffs(79, 197).mirror().addBox(-0.616F, -2.772F, -0.57F, 1.232F, 2.604F, 0.3F),
                PartPose.offsetAndRotation(-6.2F, -3.6F, -3.4F, 0.35F, -0.2F, -1.15F));
        PartDefinition p_right_horn = p_head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(189, 154).mirror(false).addBox(-2.3F, -4.2F, -1.61F, 4.6F, 3F, 3.22F)
                        .texOffs(389, 136).mirror(false).addBox(-1.61F, -4.2F, -2.3F, 3.22F, 3F, 4.6F)
                        .texOffs(234, 162).mirror(false).addBox(-2.07F, -1.7F, -2.07F, 4.14F, 0.7F, 4.14F)
                        .texOffs(208, 154).mirror(false).addBox(-2.1F, -7F, -1.47F, 4.2F, 3.2F, 2.94F)
                        .texOffs(431, 115).mirror(false).addBox(-1.47F, -7F, -2.1F, 2.94F, 3.2F, 4.2F)
                        .texOffs(250, 175).mirror(false).addBox(-1.89F, -4.3F, -1.89F, 3.78F, 0.7F, 3.78F)
                        .texOffs(225, 154).mirror(false).addBox(-1.9F, -10F, -1.33F, 3.8F, 3.4F, 2.66F)
                        .texOffs(408, 136).mirror(false).addBox(-1.33F, -10F, -1.9F, 2.66F, 3.4F, 3.8F)
                        .texOffs(267, 175).mirror(false).addBox(-1.71F, -7.1F, -1.71F, 3.42F, 0.7F, 3.42F),
                PartPose.offsetAndRotation(-5.2F, -6.5F, -7.6F, 0.95F, 0.35F, -0.3F));
        p_right_horn.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(423, 136).mirror(false).addBox(-3F, -1.78F, -2.16F, 6F, 2.16F, 4.32F)
                        .texOffs(446, 136).mirror(false).addBox(-2.16F, -2.2F, -2.16F, 4.32F, 3F, 4.32F)
                        .texOffs(448, 115).mirror(false).addBox(-2.16F, -1.78F, -3F, 4.32F, 2.16F, 6F),
                PartPose.offsetAndRotation(0F, 0.6F, 0F, 0F, 0F, 0F));
        p_right_horn.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(86, 197).mirror(false).addBox(-0.3F, -2.4F, -0.2F, 0.6F, 3F, 0.5F),
                PartPose.offsetAndRotation(-1.2F, -4F, -2.2F, 0F, 0F, 0.3F));
        PartDefinition p_right_horn_tip = p_right_horn.addOrReplaceChild("right_horn_tip", CubeListBuilder.create()
                        .texOffs(240, 154).mirror(false).addBox(-1.6F, -3.2F, -1.12F, 3.2F, 3.6F, 2.24F)
                        .texOffs(467, 136).mirror(false).addBox(-1.12F, -3.2F, -1.6F, 2.24F, 3.6F, 3.2F)
                        .texOffs(91, 197).mirror(false).addBox(-1.44F, -0.2F, -1.44F, 2.88F, 0.6F, 2.88F)
                        .texOffs(284, 175).mirror(false).addBox(-1.3F, -5.8F, -0.91F, 2.6F, 3F, 1.82F)
                        .texOffs(255, 162).mirror(false).addBox(-0.91F, -5.8F, -1.3F, 1.82F, 3F, 2.6F)
                        .texOffs(104, 197).mirror(false).addBox(-1.17F, -3.4F, -1.17F, 2.34F, 0.6F, 2.34F),
                PartPose.offsetAndRotation(0F, -9.6F, 0F, 0.55F, 0F, -0.1F));
        p_right_horn_tip.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(117, 197).mirror(false).addBox(-0.95F, -1.8F, -0.95F, 1.9F, 2F, 1.9F)
                        .texOffs(403, 207).mirror(false).addBox(-0.5F, -3.2F, -0.5F, 1F, 1.6F, 1F),
                PartPose.offsetAndRotation(0F, -5.6F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d207 = p_head.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(295, 175).mirror().addBox(-1F, -2.6F, -1F, 2F, 2.9F, 2F),
                PartPose.offsetAndRotation(-6.4F, 0.6F, -5F, 0.9F, 0.2F, -0.9F));
        PartDefinition p_d208 = p_d207.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(304, 175).mirror().addBox(-0.75F, -2.2F, -0.75F, 1.5F, 2.5F, 1.5F),
                PartPose.offsetAndRotation(0F, -2.45F, 0F, 0.4F, 0F, 0.2F));
        p_d208.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(126, 197).mirror().addBox(-0.45F, -1.8F, -0.45F, 0.9F, 2.1F, 0.9F),
                PartPose.offsetAndRotation(0F, -2.05F, 0F, 0.4F, 0F, 0.2F));
        PartDefinition p_crown_horn = p_head.addOrReplaceChild("crown_horn", CubeListBuilder.create()
                        .texOffs(266, 162).mirror(false).addBox(-2F, -2.096F, -1.44F, 4F, 2.592F, 2.88F)
                        .texOffs(255, 154).mirror(false).addBox(-1.44F, -2.6F, -1.44F, 2.88F, 3.6F, 2.88F)
                        .texOffs(268, 154).mirror(false).addBox(-1.44F, -2.096F, -2F, 2.88F, 2.592F, 4F)
                        .texOffs(281, 162).mirror(false).addBox(-1.5F, -4.58F, -1.08F, 3F, 2.16F, 2.16F)
                        .texOffs(294, 162).mirror(false).addBox(-1.08F, -5F, -1.08F, 2.16F, 3F, 2.16F)
                        .texOffs(307, 162).mirror(false).addBox(-1.08F, -4.58F, -1.5F, 2.16F, 2.16F, 3F),
                PartPose.offsetAndRotation(0F, -7.2F, -7F, 0.45F, 0F, 0F));
        p_crown_horn.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(313, 175).mirror(false).addBox(-0.55F, -1.984F, -0.55F, 1.1F, 2.112F, 1.1F)
                        .texOffs(427, 216).mirror(false).addBox(-0.396F, -2.752F, -0.396F, 0.792F, 0.96F, 0.792F)
                        .texOffs(432, 216).mirror(false).addBox(-0.198F, -3.2F, -0.198F, 0.396F, 0.64F, 0.396F),
                PartPose.offsetAndRotation(1.125F, -1.6F, 1.137F, -0.355F, 0F, 0.352F));
        p_crown_horn.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(322, 175).mirror(false).addBox(-0.55F, -1.984F, -0.55F, 1.1F, 2.112F, 1.1F)
                        .texOffs(437, 216).mirror(false).addBox(-0.396F, -2.752F, -0.396F, 0.792F, 0.96F, 0.792F)
                        .texOffs(442, 216).mirror(false).addBox(-0.198F, -3.2F, -0.198F, 0.396F, 0.64F, 0.396F),
                PartPose.offsetAndRotation(1.137F, -1.6F, -1.125F, 0.352F, 0F, 0.355F));
        p_crown_horn.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(331, 175).mirror(false).addBox(-0.55F, -1.984F, -0.55F, 1.1F, 2.112F, 1.1F)
                        .texOffs(447, 216).mirror(false).addBox(-0.396F, -2.752F, -0.396F, 0.792F, 0.96F, 0.792F)
                        .texOffs(452, 216).mirror(false).addBox(-0.198F, -3.2F, -0.198F, 0.396F, 0.64F, 0.396F),
                PartPose.offsetAndRotation(-1.125F, -1.6F, -1.137F, 0.355F, 0F, -0.352F));
        p_crown_horn.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(340, 175).mirror(false).addBox(-0.55F, -1.984F, -0.55F, 1.1F, 2.112F, 1.1F)
                        .texOffs(457, 216).mirror(false).addBox(-0.396F, -2.752F, -0.396F, 0.792F, 0.96F, 0.792F)
                        .texOffs(462, 216).mirror(false).addBox(-0.198F, -3.2F, -0.198F, 0.396F, 0.64F, 0.396F),
                PartPose.offsetAndRotation(-1.137F, -1.6F, 1.125F, -0.352F, 0F, -0.355F));
        PartDefinition p_crown_tip = p_crown_horn.addOrReplaceChild("crown_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -4.8F, 0F, 0.25F, 0F, 0F));
        p_crown_tip.addOrReplaceChild("d214", CubeListBuilder.create()
                        .texOffs(283, 154).mirror(false).addBox(-1.2F, -3.72F, -1.2F, 2.4F, 3.96F, 2.4F)
                        .texOffs(131, 197).mirror(false).addBox(-0.864F, -5.16F, -0.864F, 1.728F, 1.8F, 1.728F)
                        .texOffs(408, 207).mirror(false).addBox(-0.432F, -6F, -0.432F, 0.864F, 1.2F, 0.864F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, 0F, 0.4F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(471, 115).mirror(false).addBox(-4.2F, 0F, -5.17F, 8.4F, 2.2F, 5.77F)
                        .texOffs(296, 154).mirror(false).addBox(-3F, 0.1F, -9.4F, 6F, 1.804F, 4.7F)
                        .texOffs(319, 154).mirror(false).addBox(-1.8F, 1.54F, -8.46F, 3.6F, 0.99F, 5.64F)
                        .texOffs(194, 80).mirror(false).addBox(-2.7F, -0.25F, -9.1F, 5.4F, 0.5F, 9.4F)
                        .texOffs(0, 126).mirror(false).addBox(-1.62F, -0.6F, -8.084F, 3.24F, 0.5F, 7.332F)
                        .texOffs(440, 92).mirror(false).addBox(2.7F, -0.3F, -9.2F, 0.45F, 0.7F, 8.46F)
                        .texOffs(467, 216).mirror(false).addBox(2.45F, -0.75F, -7.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(472, 216).mirror(false).addBox(2.45F, -0.458F, -6.673F, 0.5F, 0.558F, 0.6F)
                        .texOffs(477, 216).mirror(false).addBox(2.45F, -0.644F, -5.545F, 0.5F, 0.744F, 0.6F)
                        .texOffs(482, 216).mirror(false).addBox(2.45F, -0.383F, -4.418F, 0.5F, 0.483F, 0.6F)
                        .texOffs(487, 216).mirror(false).addBox(2.45F, -0.537F, -3.29F, 0.5F, 0.637F, 0.6F)
                        .texOffs(461, 92).mirror().addBox(-3.15F, -0.3F, -9.2F, 0.45F, 0.7F, 8.46F)
                        .texOffs(492, 216).mirror().addBox(-2.95F, -0.75F, -7.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(497, 216).mirror().addBox(-2.95F, -0.458F, -6.673F, 0.5F, 0.558F, 0.6F)
                        .texOffs(502, 216).mirror().addBox(-2.95F, -0.644F, -5.545F, 0.5F, 0.744F, 0.6F)
                        .texOffs(507, 216).mirror().addBox(-2.95F, -0.383F, -4.418F, 0.5F, 0.483F, 0.6F)
                        .texOffs(0, 219).mirror().addBox(-2.95F, -0.537F, -3.29F, 0.5F, 0.637F, 0.6F),
                PartPose.offsetAndRotation(0F, 4F, -4F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(413, 207).mirror(false).addBox(-0.35F, -1.08F, -0.35F, 0.7F, 1.08F, 0.7F)
                        .texOffs(5, 219).mirror(false).addBox(-0.21F, -1.8F, -0.21F, 0.42F, 0.9F, 0.42F),
                PartPose.offsetAndRotation(2.45F, 0.1F, -8.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d216", CubeListBuilder.create()
                        .texOffs(418, 207).mirror(false).addBox(-0.35F, -1.08F, -0.35F, 0.7F, 1.08F, 0.7F)
                        .texOffs(10, 219).mirror(false).addBox(-0.21F, -1.8F, -0.21F, 0.42F, 0.9F, 0.42F),
                PartPose.offsetAndRotation(-2.45F, 0.1F, -8.9F, 0F, 0F, 0F));
        PartDefinition p_d217 = p_jaw.addOrReplaceChild("d217", CubeListBuilder.create()
                        .texOffs(349, 175).mirror(false).addBox(-0.7F, -2F, -0.7F, 1.4F, 2.3F, 1.4F),
                PartPose.offsetAndRotation(3.6F, 0.8F, -8F, 0.25F, 0F, 0.3F));
        p_d217.addOrReplaceChild("d218", CubeListBuilder.create()
                        .texOffs(140, 197).mirror(false).addBox(-0.45F, -1.8F, -0.45F, 0.9F, 2.1F, 0.9F),
                PartPose.offsetAndRotation(0F, -1.85F, 0F, -0.3F, 0F, -0.2F));
        PartDefinition p_d219 = p_jaw.addOrReplaceChild("d219", CubeListBuilder.create()
                        .texOffs(358, 175).mirror().addBox(-0.7F, -2F, -0.7F, 1.4F, 2.3F, 1.4F),
                PartPose.offsetAndRotation(-3.6F, 0.8F, -8F, 0.25F, 0F, -0.3F));
        p_d219.addOrReplaceChild("d220", CubeListBuilder.create()
                        .texOffs(145, 197).mirror().addBox(-0.45F, -1.8F, -0.45F, 0.9F, 2.1F, 0.9F),
                PartPose.offsetAndRotation(0F, -1.85F, 0F, -0.3F, 0F, 0.2F));
        p_jaw.addOrReplaceChild("d221", CubeListBuilder.create()
                        .texOffs(423, 207).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 1.984F, 0.9F)
                        .texOffs(430, 207).mirror(false).addBox(-0.406F, 1.674F, -0.288F, 0.812F, 1.426F, 0.576F),
                PartPose.offsetAndRotation(-3.15F, 2.4F, -5.4F, 0.35F, 0F, -0.18F));
        p_jaw.addOrReplaceChild("d222", CubeListBuilder.create()
                        .texOffs(150, 197).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 2.304F, 0.9F)
                        .texOffs(435, 207).mirror(false).addBox(-0.406F, 1.944F, -0.288F, 0.812F, 1.656F, 0.576F),
                PartPose.offsetAndRotation(-2.1F, 2.4F, -5.8F, 0.35F, 0F, -0.12F));
        p_jaw.addOrReplaceChild("d223", CubeListBuilder.create()
                        .texOffs(157, 197).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 2.624F, 0.9F)
                        .texOffs(440, 207).mirror(false).addBox(-0.406F, 2.214F, -0.288F, 0.812F, 1.886F, 0.576F),
                PartPose.offsetAndRotation(-1.05F, 2.4F, -6.2F, 0.35F, 0F, -0.06F));
        p_jaw.addOrReplaceChild("d224", CubeListBuilder.create()
                        .texOffs(164, 197).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 2.944F, 0.9F)
                        .texOffs(171, 197).mirror(false).addBox(-0.406F, 2.484F, -0.288F, 0.812F, 2.116F, 0.576F),
                PartPose.offsetAndRotation(0F, 2.4F, -6.6F, 0.35F, 0F, 0F));
        p_jaw.addOrReplaceChild("d225", CubeListBuilder.create()
                        .texOffs(176, 197).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 2.624F, 0.9F)
                        .texOffs(445, 207).mirror(false).addBox(-0.406F, 2.214F, -0.288F, 0.812F, 1.886F, 0.576F),
                PartPose.offsetAndRotation(1.05F, 2.4F, -6.2F, 0.35F, 0F, 0.06F));
        p_jaw.addOrReplaceChild("d226", CubeListBuilder.create()
                        .texOffs(183, 197).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 2.304F, 0.9F)
                        .texOffs(450, 207).mirror(false).addBox(-0.406F, 1.944F, -0.288F, 0.812F, 1.656F, 0.576F),
                PartPose.offsetAndRotation(2.1F, 2.4F, -5.8F, 0.35F, 0F, 0.12F));
        p_jaw.addOrReplaceChild("d227", CubeListBuilder.create()
                        .texOffs(455, 207).mirror(false).addBox(-0.7F, 0F, -0.45F, 1.4F, 1.984F, 0.9F)
                        .texOffs(462, 207).mirror(false).addBox(-0.406F, 1.674F, -0.288F, 0.812F, 1.426F, 0.576F),
                PartPose.offsetAndRotation(3.15F, 2.4F, -5.4F, 0.35F, 0F, 0.18F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(110, 54).mirror(false).addBox(-4.1F, -3F, -2.706F, 8.2F, 6F, 5.412F)
                        .texOffs(295, 22).mirror(false).addBox(-2.706F, -3F, -4.1F, 5.412F, 6F, 8.2F)
                        .texOffs(159, 39).mirror(false).addBox(-3.485F, -3F, -3.485F, 6.97F, 6F, 6.97F)
                        .texOffs(227, 80).mirror(false).addBox(-3.9F, 1.4F, -2.574F, 7.8F, 5F, 5.148F)
                        .texOffs(188, 39).mirror(false).addBox(-2.574F, 1.4F, -3.9F, 5.148F, 5F, 7.8F)
                        .texOffs(141, 54).mirror(false).addBox(-3.315F, 1.4F, -3.315F, 6.63F, 5F, 6.63F)
                        .texOffs(256, 80).mirror(false).addBox(-3.2F, 5.4F, -2.112F, 6.4F, 5.6F, 4.224F)
                        .texOffs(217, 39).mirror(false).addBox(-2.112F, 5.4F, -3.2F, 4.224F, 5.6F, 6.4F)
                        .texOffs(170, 54).mirror(false).addBox(-2.72F, 5.4F, -2.72F, 5.44F, 5.6F, 5.44F),
                PartPose.offsetAndRotation(9F, 1F, -9F, 0.2F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d228", CubeListBuilder.create()
                        .texOffs(482, 92).mirror(false).addBox(-2.6F, -1.438F, -3.772F, 5.2F, 1.476F, 7.544F)
                        .texOffs(0, 104).mirror(false).addBox(-2.132F, -1.6F, -3.772F, 4.264F, 1.8F, 7.544F)
                        .texOffs(195, 54).mirror(false).addBox(-2.132F, -1.438F, -4.6F, 4.264F, 1.476F, 9.2F)
                        .texOffs(367, 175).mirror(false).addBox(-1.8F, -1.8F, -2.4F, 0.6F, 0.5F, 4F)
                        .texOffs(15, 219).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 2.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(2.6F, -3.2F, 0F, 0F, 0F, 0.75F));
        p_left_arm.addOrReplaceChild("d229", CubeListBuilder.create()
                        .texOffs(25, 126).mirror(false).addBox(-2.4F, -1.438F, -3.362F, 4.8F, 1.476F, 6.724F)
                        .texOffs(50, 126).mirror(false).addBox(-1.968F, -1.6F, -3.362F, 3.936F, 1.8F, 6.724F)
                        .texOffs(281, 80).mirror(false).addBox(-1.968F, -1.438F, -4.1F, 3.936F, 1.476F, 8.2F)
                        .texOffs(378, 175).mirror(false).addBox(-1.8F, -1.8F, -1.4F, 0.6F, 0.5F, 3.4F)
                        .texOffs(24, 219).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 2F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(3.1F, -0.7F, 0F, 0F, 0F, 1.25F));
        p_left_arm.addOrReplaceChild("d230", CubeListBuilder.create()
                        .texOffs(482, 136).mirror(false).addBox(-2.2F, -1.438F, -2.952F, 4.4F, 1.476F, 5.904F)
                        .texOffs(0, 145).mirror(false).addBox(-1.804F, -1.6F, -2.952F, 3.608F, 1.8F, 5.904F)
                        .texOffs(27, 104).mirror(false).addBox(-1.804F, -1.438F, -3.6F, 3.608F, 1.476F, 7.2F)
                        .texOffs(190, 197).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 0.6F, 0.5F, 2.8F)
                        .texOffs(31, 219).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 1.6F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(3.6F, 1.8F, 0F, 0F, 0F, 1.35F));
        p_left_arm.addOrReplaceChild("d231", CubeListBuilder.create()
                        .texOffs(199, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(206, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(-1.6F, 2.2F, 3.4F, 0.45F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d232", CubeListBuilder.create()
                        .texOffs(213, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(220, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0F, 2.2F, 3.4F, 0.45F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d233", CubeListBuilder.create()
                        .texOffs(227, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(234, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(1.6F, 2.2F, 3.4F, 0.45F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d234", CubeListBuilder.create()
                        .texOffs(241, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(248, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(-1.6F, 5.6F, 3.4F, 0.45F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d235", CubeListBuilder.create()
                        .texOffs(255, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(262, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0F, 5.6F, 3.4F, 0.45F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d236", CubeListBuilder.create()
                        .texOffs(269, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(276, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(1.6F, 5.6F, 3.4F, 0.45F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(52, 104).mirror(false).addBox(-3.4F, -2.244F, -1.444F, 6.8F, 4.488F, 4.488F)
                        .texOffs(226, 54).mirror(false).addBox(-2.244F, -3.4F, -1.444F, 4.488F, 6.8F, 4.488F)
                        .texOffs(247, 54).mirror(false).addBox(-2.244F, -2.244F, -2.6F, 4.488F, 4.488F, 6.8F)
                        .texOffs(77, 104).mirror(false).addBox(-3.6F, 0.4F, -2.376F, 7.2F, 4.6F, 4.752F)
                        .texOffs(242, 39).mirror(false).addBox(-2.376F, 0.4F, -3.6F, 4.752F, 4.6F, 7.2F)
                        .texOffs(272, 54).mirror(false).addBox(-3.06F, 0.4F, -3.06F, 6.12F, 4.6F, 6.12F)
                        .texOffs(73, 126).mirror(false).addBox(-3.2F, 4.4F, -2.112F, 6.4F, 3.8F, 4.224F)
                        .texOffs(308, 80).mirror(false).addBox(-2.112F, 4.4F, -3.2F, 4.224F, 3.8F, 6.4F)
                        .texOffs(104, 104).mirror(false).addBox(-2.72F, 4.4F, -2.72F, 5.44F, 3.8F, 5.44F),
                PartPose.offsetAndRotation(0F, 10F, 0F, -0.3F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d237", CubeListBuilder.create()
                        .texOffs(389, 175).mirror(false).addBox(-3.2F, -0.74F, -0.9F, 6.4F, 2.08F, 1.6F)
                        .texOffs(408, 175).mirror(false).addBox(-2.56F, -1F, -0.9F, 5.12F, 2.6F, 1.6F)
                        .texOffs(425, 175).mirror(false).addBox(-2.56F, -0.74F, -1.1F, 5.12F, 2.08F, 2F),
                PartPose.offsetAndRotation(0F, 1.2F, -3.6F, -0.12F, 0F, 0.04F));
        p_left_forearm.addOrReplaceChild("d238", CubeListBuilder.create()
                        .texOffs(442, 175).mirror(false).addBox(-3F, -0.74F, -0.9F, 6F, 2.08F, 1.6F)
                        .texOffs(459, 175).mirror(false).addBox(-2.4F, -1F, -0.9F, 4.8F, 2.6F, 1.6F)
                        .texOffs(474, 175).mirror(false).addBox(-2.4F, -0.74F, -1.1F, 4.8F, 2.08F, 2F)
                        .texOffs(38, 219).mirror(false).addBox(-1.8F, 0F, -1.35F, 3.6F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, 3.5F, -3.6F, -0.12F, 0F, -0.04F));
        p_left_forearm.addOrReplaceChild("d239", CubeListBuilder.create()
                        .texOffs(489, 175).mirror(false).addBox(-2.8F, -0.74F, -0.9F, 5.6F, 2.08F, 1.6F)
                        .texOffs(0, 181).mirror(false).addBox(-2.24F, -1F, -0.9F, 4.48F, 2.6F, 1.6F)
                        .texOffs(15, 181).mirror(false).addBox(-2.24F, -0.74F, -1.1F, 4.48F, 2.08F, 2F),
                PartPose.offsetAndRotation(0F, 5.8F, -3.6F, -0.12F, 0F, 0.04F));
        p_left_forearm.addOrReplaceChild("d240", CubeListBuilder.create()
                        .texOffs(283, 197).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(467, 207).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(-2F, 2.6F, 3F, 0.35F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d241", CubeListBuilder.create()
                        .texOffs(290, 197).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(472, 207).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(-1F, 4F, 3F, 0.35F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d242", CubeListBuilder.create()
                        .texOffs(297, 197).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(477, 207).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(0F, 2.6F, 3F, 0.35F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d243", CubeListBuilder.create()
                        .texOffs(304, 197).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(482, 207).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(1F, 4F, 3F, 0.35F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d244", CubeListBuilder.create()
                        .texOffs(311, 197).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(487, 207).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(2F, 2.6F, 3F, 0.35F, 0F, 0F));
        PartDefinition p_d245 = p_left_forearm.addOrReplaceChild("d245", CubeListBuilder.create()
                        .texOffs(98, 126).mirror(false).addBox(-4F, 0F, -2.736F, 8F, 2.3F, 5.184F)
                        .texOffs(333, 80).mirror(false).addBox(-3.04F, 0F, -3.8F, 6.08F, 2.3F, 7.2F),
                PartPose.offsetAndRotation(0F, 7.9F, 0F, 0.1F, 0F, 0F));
        p_d245.addOrReplaceChild("d246", CubeListBuilder.create()
                        .texOffs(320, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(492, 207).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(49, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(-2.95F, 0.2F, -3.4F, 0.05F, 0.12F, 0F));
        p_d245.addOrReplaceChild("d247", CubeListBuilder.create()
                        .texOffs(331, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(501, 207).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(54, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(-0.98F, 0.2F, -3.4F, 0.05F, 0.04F, 0F));
        p_d245.addOrReplaceChild("d248", CubeListBuilder.create()
                        .texOffs(342, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(0, 212).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(59, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(0.99F, 0.2F, -3.4F, 0.05F, -0.04F, 0F));
        p_d245.addOrReplaceChild("d249", CubeListBuilder.create()
                        .texOffs(353, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(9, 212).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(64, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(2.96F, 0.2F, -3.4F, 0.05F, -0.12F, 0F));
        p_d245.addOrReplaceChild("d250", CubeListBuilder.create()
                        .texOffs(30, 181).mirror(false).addBox(-0.9F, -0.6F, -2.2F, 1.8F, 2F, 3F),
                PartPose.offsetAndRotation(-3.6F, 0.6F, -1.2F, 0F, 0.5F, 0F));
        PartDefinition p_left_leg = p_body.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(301, 54).mirror(false).addBox(-3.2F, -3.4F, -2.372F, 6.4F, 5.4F, 5.544F)
                        .texOffs(326, 22).mirror(false).addBox(-2.112F, -3.4F, -3.8F, 4.224F, 5.4F, 8.4F)
                        .texOffs(37, 39).mirror(false).addBox(-2.72F, -3.4F, -3.17F, 5.44F, 5.4F, 7.14F)
                        .texOffs(127, 126).mirror(false).addBox(-3F, 1.4F, -1.976F, 6F, 4F, 4.752F)
                        .texOffs(328, 54).mirror(false).addBox(-1.98F, 1.4F, -3.2F, 3.96F, 4F, 7.2F)
                        .texOffs(364, 80).mirror(false).addBox(-2.55F, 1.4F, -2.66F, 5.1F, 4F, 6.12F)
                        .texOffs(21, 145).mirror(false).addBox(-2.5F, 4.8F, -1.448F, 5F, 3.8F, 3.696F)
                        .texOffs(129, 104).mirror(false).addBox(-1.65F, 4.8F, -2.4F, 3.3F, 3.8F, 5.6F)
                        .texOffs(150, 126).mirror(false).addBox(-2.125F, 4.8F, -1.98F, 4.25F, 3.8F, 4.76F),
                PartPose.offsetAndRotation(7F, 3F, 7F, -0.32F, 0F, 0F));
        p_left_leg.addOrReplaceChild("d251", CubeListBuilder.create()
                        .texOffs(40, 145).mirror(false).addBox(-2.6F, -1.24F, -2.72F, 5.2F, 1.28F, 5.44F)
                        .texOffs(65, 145).mirror(false).addBox(-2.08F, -1.4F, -2.72F, 4.16F, 1.6F, 5.44F)
                        .texOffs(171, 126).mirror(false).addBox(-2.08F, -1.24F, -3.4F, 4.16F, 1.28F, 6.8F)
                        .texOffs(41, 181).mirror(false).addBox(-1.6F, -1.6F, -1.6F, 0.6F, 0.5F, 3.4F),
                PartPose.offsetAndRotation(2.6F, -1F, 0.2F, 0F, 0F, 1.35F));
        p_left_leg.addOrReplaceChild("d252", CubeListBuilder.create()
                        .texOffs(318, 197).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(18, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(0.4F, 0.6F, 3.4F, 0.5F, 0F, -0.1F));
        p_left_leg.addOrReplaceChild("d253", CubeListBuilder.create()
                        .texOffs(325, 197).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(23, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(1.8F, 1.8F, 3.2F, 0.5F, 0F, -0.1F));
        p_left_leg.addOrReplaceChild("d254", CubeListBuilder.create()
                        .texOffs(332, 197).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(28, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(0.4F, 3F, 3F, 0.5F, 0F, -0.1F));
        p_left_leg.addOrReplaceChild("d255", CubeListBuilder.create()
                        .texOffs(339, 197).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(33, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(1.8F, 4.2F, 2.8F, 0.5F, 0F, -0.1F));
        p_left_leg.addOrReplaceChild("d256", CubeListBuilder.create()
                        .texOffs(346, 197).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(38, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(0.4F, 5.4F, 2.6F, 0.5F, 0F, -0.1F));
        PartDefinition p_left_shin = p_left_leg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(88, 145).mirror(false).addBox(-2.8F, -2.048F, -2.248F, 5.6F, 3.696F, 3.696F)
                        .texOffs(150, 104).mirror(false).addBox(-1.848F, -3F, -2.248F, 3.696F, 5.6F, 3.696F)
                        .texOffs(167, 104).mirror(false).addBox(-1.848F, -2.048F, -3.2F, 3.696F, 3.696F, 5.6F)
                        .texOffs(196, 126).mirror(false).addBox(-2.5F, 0.4F, -1.65F, 5F, 4.6F, 3.3F)
                        .texOffs(188, 104).mirror(false).addBox(-1.65F, 0.4F, -2.5F, 3.3F, 4.6F, 5F)
                        .texOffs(207, 104).mirror(false).addBox(-2.125F, 0.4F, -2.125F, 4.25F, 4.6F, 4.25F)
                        .texOffs(109, 145).mirror(false).addBox(-2.1F, 4.4F, -1.386F, 4.2F, 5F, 2.772F)
                        .texOffs(228, 104).mirror(false).addBox(-1.386F, 4.4F, -2.1F, 2.772F, 5F, 4.2F)
                        .texOffs(215, 126).mirror(false).addBox(-1.785F, 4.4F, -1.785F, 3.57F, 5F, 3.57F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d257", CubeListBuilder.create()
                        .texOffs(353, 197).mirror(false).addBox(-0.8F, 0F, -0.8F, 1.6F, 1.44F, 1.6F)
                        .texOffs(43, 212).mirror(false).addBox(-0.48F, 1.2F, -0.48F, 0.96F, 1.2F, 0.96F),
                PartPose.offsetAndRotation(0F, 2F, 2.4F, 1.9F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d258", CubeListBuilder.create()
                        .texOffs(362, 197).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(48, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(-1.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d259", CubeListBuilder.create()
                        .texOffs(369, 197).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(53, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(-0.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d260", CubeListBuilder.create()
                        .texOffs(376, 197).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(58, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(0.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d261", CubeListBuilder.create()
                        .texOffs(383, 197).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(63, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(1.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        PartDefinition p_d262 = p_left_shin.addOrReplaceChild("d262", CubeListBuilder.create()
                        .texOffs(340, 154).mirror(false).addBox(-3F, -0.6F, -2.4F, 6F, 2F, 4.64F)
                        .texOffs(126, 145).mirror(false).addBox(-2.34F, -0.6F, -3F, 4.68F, 2F, 5.8F),
                PartPose.offsetAndRotation(0F, 9.4F, 0F, -0.25F, 0F, 0F));
        p_d262.addOrReplaceChild("d263", CubeListBuilder.create()
                        .texOffs(52, 181).mirror(false).addBox(-0.9F, -0.1F, -1.8F, 1.8F, 2F, 2.4F)
                        .texOffs(390, 197).mirror(false).addBox(-0.6F, 0.5F, -3F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(-1.9F, -0.5F, -2.6F, 0.05F, 0.12F, 0F));
        p_d262.addOrReplaceChild("d264", CubeListBuilder.create()
                        .texOffs(63, 181).mirror(false).addBox(-0.9F, -0.1F, -1.8F, 1.8F, 2F, 2.4F)
                        .texOffs(399, 197).mirror(false).addBox(-0.6F, 0.5F, -3F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(0F, -0.5F, -2.6F, 0.05F, 0F, 0F));
        p_d262.addOrReplaceChild("d265", CubeListBuilder.create()
                        .texOffs(74, 181).mirror(false).addBox(-0.9F, -0.1F, -1.8F, 1.8F, 2F, 2.4F)
                        .texOffs(408, 197).mirror(false).addBox(-0.6F, 0.5F, -3F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(1.9F, -0.5F, -2.6F, 0.05F, -0.12F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(353, 54).mirror(false).addBox(-4.1F, -3F, -2.706F, 8.2F, 6F, 5.412F)
                        .texOffs(355, 22).mirror(false).addBox(-2.706F, -3F, -4.1F, 5.412F, 6F, 8.2F)
                        .texOffs(269, 39).mirror(false).addBox(-3.485F, -3F, -3.485F, 6.97F, 6F, 6.97F)
                        .texOffs(391, 80).mirror(false).addBox(-3.9F, 1.4F, -2.574F, 7.8F, 5F, 5.148F)
                        .texOffs(298, 39).mirror(false).addBox(-2.574F, 1.4F, -3.9F, 5.148F, 5F, 7.8F)
                        .texOffs(384, 54).mirror(false).addBox(-3.315F, 1.4F, -3.315F, 6.63F, 5F, 6.63F)
                        .texOffs(420, 80).mirror(false).addBox(-3.2F, 5.4F, -2.112F, 6.4F, 5.6F, 4.224F)
                        .texOffs(327, 39).mirror(false).addBox(-2.112F, 5.4F, -3.2F, 4.224F, 5.6F, 6.4F)
                        .texOffs(413, 54).mirror(false).addBox(-2.72F, 5.4F, -2.72F, 5.44F, 5.6F, 5.44F),
                PartPose.offsetAndRotation(-9F, 1F, -9F, 0.2F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d266", CubeListBuilder.create()
                        .texOffs(245, 104).mirror(false).addBox(-2.6F, -1.438F, -3.772F, 5.2F, 1.476F, 7.544F)
                        .texOffs(274, 104).mirror(false).addBox(-2.132F, -1.6F, -3.772F, 4.264F, 1.8F, 7.544F)
                        .texOffs(438, 54).mirror(false).addBox(-2.132F, -1.438F, -4.6F, 4.264F, 1.476F, 9.2F)
                        .texOffs(85, 181).mirror(false).addBox(-1.8F, -1.8F, -2.4F, 0.6F, 0.5F, 4F)
                        .texOffs(69, 219).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 2.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-2.6F, -3.2F, 0F, 0F, 0F, -0.75F));
        p_right_arm.addOrReplaceChild("d267", CubeListBuilder.create()
                        .texOffs(232, 126).mirror(false).addBox(-2.4F, -1.438F, -3.362F, 4.8F, 1.476F, 6.724F)
                        .texOffs(257, 126).mirror(false).addBox(-1.968F, -1.6F, -3.362F, 3.936F, 1.8F, 6.724F)
                        .texOffs(445, 80).mirror(false).addBox(-1.968F, -1.438F, -4.1F, 3.936F, 1.476F, 8.2F)
                        .texOffs(96, 181).mirror(false).addBox(-1.8F, -1.8F, -1.4F, 0.6F, 0.5F, 3.4F)
                        .texOffs(78, 219).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 2F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-3.1F, -0.7F, 0F, 0F, 0F, -1.25F));
        p_right_arm.addOrReplaceChild("d268", CubeListBuilder.create()
                        .texOffs(149, 145).mirror(false).addBox(-2.2F, -1.438F, -2.952F, 4.4F, 1.476F, 5.904F)
                        .texOffs(172, 145).mirror(false).addBox(-1.804F, -1.6F, -2.952F, 3.608F, 1.8F, 5.904F)
                        .texOffs(301, 104).mirror(false).addBox(-1.804F, -1.438F, -3.6F, 3.608F, 1.476F, 7.2F)
                        .texOffs(417, 197).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 0.6F, 0.5F, 2.8F)
                        .texOffs(85, 219).mirror(false).addBox(-1.8F, -1.8F, -0.4F, 1.6F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-3.6F, 1.8F, 0F, 0F, 0F, -1.35F));
        p_right_arm.addOrReplaceChild("d269", CubeListBuilder.create()
                        .texOffs(426, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(433, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(1.6F, 2.2F, 3.4F, 0.45F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d270", CubeListBuilder.create()
                        .texOffs(440, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(447, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0F, 2.2F, 3.4F, 0.45F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d271", CubeListBuilder.create()
                        .texOffs(454, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(461, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(-1.6F, 2.2F, 3.4F, 0.45F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d272", CubeListBuilder.create()
                        .texOffs(468, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(475, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(1.6F, 5.6F, 3.4F, 0.45F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d273", CubeListBuilder.create()
                        .texOffs(482, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(489, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0F, 5.6F, 3.4F, 0.45F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d274", CubeListBuilder.create()
                        .texOffs(496, 197).mirror(false).addBox(-0.95F, 0F, -0.5F, 1.9F, 2.816F, 1F)
                        .texOffs(503, 197).mirror(false).addBox(-0.551F, 2.376F, -0.32F, 1.102F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(-1.6F, 5.6F, 3.4F, 0.45F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(326, 104).mirror(false).addBox(-3.4F, -2.244F, -1.444F, 6.8F, 4.488F, 4.488F)
                        .texOffs(469, 54).mirror(false).addBox(-2.244F, -3.4F, -1.444F, 4.488F, 6.8F, 4.488F)
                        .texOffs(0, 67).mirror(false).addBox(-2.244F, -2.244F, -2.6F, 4.488F, 4.488F, 6.8F)
                        .texOffs(351, 104).mirror(false).addBox(-3.6F, 0.4F, -2.376F, 7.2F, 4.6F, 4.752F)
                        .texOffs(352, 39).mirror(false).addBox(-2.376F, 0.4F, -3.6F, 4.752F, 4.6F, 7.2F)
                        .texOffs(25, 67).mirror(false).addBox(-3.06F, 0.4F, -3.06F, 6.12F, 4.6F, 6.12F)
                        .texOffs(280, 126).mirror(false).addBox(-3.2F, 4.4F, -2.112F, 6.4F, 3.8F, 4.224F)
                        .texOffs(472, 80).mirror(false).addBox(-2.112F, 4.4F, -3.2F, 4.224F, 3.8F, 6.4F)
                        .texOffs(378, 104).mirror(false).addBox(-2.72F, 4.4F, -2.72F, 5.44F, 3.8F, 5.44F),
                PartPose.offsetAndRotation(0F, 10F, 0F, -0.3F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d275", CubeListBuilder.create()
                        .texOffs(107, 181).mirror(false).addBox(-3.2F, -0.74F, -0.9F, 6.4F, 2.08F, 1.6F)
                        .texOffs(126, 181).mirror(false).addBox(-2.56F, -1F, -0.9F, 5.12F, 2.6F, 1.6F)
                        .texOffs(143, 181).mirror(false).addBox(-2.56F, -0.74F, -1.1F, 5.12F, 2.08F, 2F),
                PartPose.offsetAndRotation(0F, 1.2F, -3.6F, -0.12F, 0F, 0.04F));
        p_right_forearm.addOrReplaceChild("d276", CubeListBuilder.create()
                        .texOffs(160, 181).mirror(false).addBox(-3F, -0.74F, -0.9F, 6F, 2.08F, 1.6F)
                        .texOffs(177, 181).mirror(false).addBox(-2.4F, -1F, -0.9F, 4.8F, 2.6F, 1.6F)
                        .texOffs(192, 181).mirror(false).addBox(-2.4F, -0.74F, -1.1F, 4.8F, 2.08F, 2F)
                        .texOffs(92, 219).mirror(false).addBox(-1.8F, 0F, -1.35F, 3.6F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, 3.5F, -3.6F, -0.12F, 0F, -0.04F));
        p_right_forearm.addOrReplaceChild("d277", CubeListBuilder.create()
                        .texOffs(207, 181).mirror(false).addBox(-2.8F, -0.74F, -0.9F, 5.6F, 2.08F, 1.6F)
                        .texOffs(224, 181).mirror(false).addBox(-2.24F, -1F, -0.9F, 4.48F, 2.6F, 1.6F)
                        .texOffs(239, 181).mirror(false).addBox(-2.24F, -0.74F, -1.1F, 4.48F, 2.08F, 2F),
                PartPose.offsetAndRotation(0F, 5.8F, -3.6F, -0.12F, 0F, 0.04F));
        p_right_forearm.addOrReplaceChild("d278", CubeListBuilder.create()
                        .texOffs(0, 202).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(68, 212).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(2F, 2.6F, 3F, 0.35F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d279", CubeListBuilder.create()
                        .texOffs(7, 202).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(73, 212).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(1F, 4F, 3F, 0.35F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d280", CubeListBuilder.create()
                        .texOffs(14, 202).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(78, 212).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(0F, 2.6F, 3F, 0.35F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d281", CubeListBuilder.create()
                        .texOffs(21, 202).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(83, 212).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(-1F, 4F, 3F, 0.35F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d282", CubeListBuilder.create()
                        .texOffs(28, 202).mirror(false).addBox(-0.8F, 0F, -0.45F, 1.6F, 2.688F, 0.9F)
                        .texOffs(88, 212).mirror(false).addBox(-0.464F, 2.268F, -0.288F, 0.928F, 1.932F, 0.576F),
                PartPose.offsetAndRotation(-2F, 2.6F, 3F, 0.35F, 0F, 0F));
        PartDefinition p_d283 = p_right_forearm.addOrReplaceChild("d283", CubeListBuilder.create()
                        .texOffs(305, 126).mirror(false).addBox(-4F, 0F, -2.736F, 8F, 2.3F, 5.184F)
                        .texOffs(0, 92).mirror(false).addBox(-3.04F, 0F, -3.8F, 6.08F, 2.3F, 7.2F),
                PartPose.offsetAndRotation(0F, 7.9F, 0F, 0.1F, 0F, 0F));
        p_d283.addOrReplaceChild("d284", CubeListBuilder.create()
                        .texOffs(364, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(93, 212).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(103, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(-2.95F, 0.2F, -3.4F, 0.05F, 0.12F, 0F));
        p_d283.addOrReplaceChild("d285", CubeListBuilder.create()
                        .texOffs(375, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(102, 212).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(108, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(-0.98F, 0.2F, -3.4F, 0.05F, 0.04F, 0F));
        p_d283.addOrReplaceChild("d286", CubeListBuilder.create()
                        .texOffs(386, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(111, 212).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(113, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(0.99F, 0.2F, -3.4F, 0.05F, -0.04F, 0F));
        p_d283.addOrReplaceChild("d287", CubeListBuilder.create()
                        .texOffs(397, 162).mirror(false).addBox(-0.9F, -0.5F, -1.7F, 1.8F, 2.6F, 2.2F)
                        .texOffs(120, 212).mirror(false).addBox(-0.75F, -0.95F, -1.2F, 1.5F, 0.9F, 1.5F)
                        .texOffs(118, 219).mirror(false).addBox(-0.45F, 1F, -2.4F, 0.9F, 1F, 1F),
                PartPose.offsetAndRotation(2.96F, 0.2F, -3.4F, 0.05F, -0.12F, 0F));
        p_d283.addOrReplaceChild("d288", CubeListBuilder.create()
                        .texOffs(254, 181).mirror(false).addBox(-0.9F, -0.6F, -2.2F, 1.8F, 2F, 3F),
                PartPose.offsetAndRotation(3.6F, 0.6F, -1.2F, 0F, -0.5F, 0F));
        PartDefinition p_right_leg = p_body.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(54, 67).mirror(false).addBox(-3.2F, -3.4F, -2.372F, 6.4F, 5.4F, 5.544F)
                        .texOffs(386, 22).mirror(false).addBox(-2.112F, -3.4F, -3.8F, 4.224F, 5.4F, 8.4F)
                        .texOffs(66, 39).mirror(false).addBox(-2.72F, -3.4F, -3.17F, 5.44F, 5.4F, 7.14F)
                        .texOffs(334, 126).mirror(false).addBox(-3F, 1.4F, -1.976F, 6F, 4F, 4.752F)
                        .texOffs(81, 67).mirror(false).addBox(-1.98F, 1.4F, -3.2F, 3.96F, 4F, 7.2F)
                        .texOffs(31, 92).mirror(false).addBox(-2.55F, 1.4F, -2.66F, 5.1F, 4F, 6.12F)
                        .texOffs(193, 145).mirror(false).addBox(-2.5F, 4.8F, -1.448F, 5F, 3.8F, 3.696F)
                        .texOffs(403, 104).mirror(false).addBox(-1.65F, 4.8F, -2.4F, 3.3F, 3.8F, 5.6F)
                        .texOffs(357, 126).mirror(false).addBox(-2.125F, 4.8F, -1.98F, 4.25F, 3.8F, 4.76F),
                PartPose.offsetAndRotation(-7F, 3F, 7F, -0.32F, 0F, 0F));
        p_right_leg.addOrReplaceChild("d289", CubeListBuilder.create()
                        .texOffs(212, 145).mirror(false).addBox(-2.6F, -1.24F, -2.72F, 5.2F, 1.28F, 5.44F)
                        .texOffs(237, 145).mirror(false).addBox(-2.08F, -1.4F, -2.72F, 4.16F, 1.6F, 5.44F)
                        .texOffs(378, 126).mirror(false).addBox(-2.08F, -1.24F, -3.4F, 4.16F, 1.28F, 6.8F)
                        .texOffs(265, 181).mirror(false).addBox(-1.6F, -1.6F, -1.6F, 0.6F, 0.5F, 3.4F),
                PartPose.offsetAndRotation(-2.6F, -1F, 0.2F, 0F, 0F, -1.35F));
        p_right_leg.addOrReplaceChild("d290", CubeListBuilder.create()
                        .texOffs(35, 202).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(129, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(-0.4F, 0.6F, 3.4F, 0.5F, 0F, 0.1F));
        p_right_leg.addOrReplaceChild("d291", CubeListBuilder.create()
                        .texOffs(42, 202).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(134, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(-1.8F, 1.8F, 3.2F, 0.5F, 0F, 0.1F));
        p_right_leg.addOrReplaceChild("d292", CubeListBuilder.create()
                        .texOffs(49, 202).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(139, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(-0.4F, 3F, 3F, 0.5F, 0F, 0.1F));
        p_right_leg.addOrReplaceChild("d293", CubeListBuilder.create()
                        .texOffs(56, 202).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(144, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(-1.8F, 4.2F, 2.8F, 0.5F, 0F, 0.1F));
        p_right_leg.addOrReplaceChild("d294", CubeListBuilder.create()
                        .texOffs(63, 202).mirror(false).addBox(-0.85F, 0F, -0.45F, 1.7F, 2.56F, 0.9F)
                        .texOffs(149, 212).mirror(false).addBox(-0.493F, 2.16F, -0.288F, 0.986F, 1.84F, 0.576F),
                PartPose.offsetAndRotation(-0.4F, 5.4F, 2.6F, 0.5F, 0F, 0.1F));
        PartDefinition p_right_shin = p_right_leg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(260, 145).mirror(false).addBox(-2.8F, -2.048F, -2.248F, 5.6F, 3.696F, 3.696F)
                        .texOffs(424, 104).mirror(false).addBox(-1.848F, -3F, -2.248F, 3.696F, 5.6F, 3.696F)
                        .texOffs(441, 104).mirror(false).addBox(-1.848F, -2.048F, -3.2F, 3.696F, 3.696F, 5.6F)
                        .texOffs(403, 126).mirror(false).addBox(-2.5F, 0.4F, -1.65F, 5F, 4.6F, 3.3F)
                        .texOffs(462, 104).mirror(false).addBox(-1.65F, 0.4F, -2.5F, 3.3F, 4.6F, 5F)
                        .texOffs(481, 104).mirror(false).addBox(-2.125F, 0.4F, -2.125F, 4.25F, 4.6F, 4.25F)
                        .texOffs(281, 145).mirror(false).addBox(-2.1F, 4.4F, -1.386F, 4.2F, 5F, 2.772F)
                        .texOffs(0, 115).mirror(false).addBox(-1.386F, 4.4F, -2.1F, 2.772F, 5F, 4.2F)
                        .texOffs(422, 126).mirror(false).addBox(-1.785F, 4.4F, -1.785F, 3.57F, 5F, 3.57F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d295", CubeListBuilder.create()
                        .texOffs(70, 202).mirror(false).addBox(-0.8F, 0F, -0.8F, 1.6F, 1.44F, 1.6F)
                        .texOffs(154, 212).mirror(false).addBox(-0.48F, 1.2F, -0.48F, 0.96F, 1.2F, 0.96F),
                PartPose.offsetAndRotation(0F, 2F, 2.4F, 1.9F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d296", CubeListBuilder.create()
                        .texOffs(79, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(159, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(1.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d297", CubeListBuilder.create()
                        .texOffs(86, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(164, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(0.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d298", CubeListBuilder.create()
                        .texOffs(93, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(169, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(-0.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d299", CubeListBuilder.create()
                        .texOffs(100, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.432F, 0.8F)
                        .texOffs(174, 212).mirror(false).addBox(-0.406F, 2.052F, -0.256F, 0.812F, 1.748F, 0.512F),
                PartPose.offsetAndRotation(-1.5F, 4.4F, 1.8F, 0.3F, 0F, 0F));
        PartDefinition p_d300 = p_right_shin.addOrReplaceChild("d300", CubeListBuilder.create()
                        .texOffs(363, 154).mirror(false).addBox(-3F, -0.6F, -2.4F, 6F, 2F, 4.64F)
                        .texOffs(298, 145).mirror(false).addBox(-2.34F, -0.6F, -3F, 4.68F, 2F, 5.8F),
                PartPose.offsetAndRotation(0F, 9.4F, 0F, -0.25F, 0F, 0F));
        p_d300.addOrReplaceChild("d301", CubeListBuilder.create()
                        .texOffs(276, 181).mirror(false).addBox(-0.9F, -0.1F, -1.8F, 1.8F, 2F, 2.4F)
                        .texOffs(107, 202).mirror(false).addBox(-0.6F, 0.5F, -3F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(-1.9F, -0.5F, -2.6F, 0.05F, 0.12F, 0F));
        p_d300.addOrReplaceChild("d302", CubeListBuilder.create()
                        .texOffs(287, 181).mirror(false).addBox(-0.9F, -0.1F, -1.8F, 1.8F, 2F, 2.4F)
                        .texOffs(116, 202).mirror(false).addBox(-0.6F, 0.5F, -3F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(0F, -0.5F, -2.6F, 0.05F, 0F, 0F));
        p_d300.addOrReplaceChild("d303", CubeListBuilder.create()
                        .texOffs(298, 181).mirror(false).addBox(-0.9F, -0.1F, -1.8F, 1.8F, 2F, 2.4F)
                        .texOffs(125, 202).mirror(false).addBox(-0.6F, 0.5F, -3F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(1.9F, -0.5F, -2.6F, 0.05F, -0.12F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(17, 115).mirror(false).addBox(-2.9F, -1.736F, 0.512F, 5.8F, 3.472F, 5.376F)
                        .texOffs(106, 67).mirror(false).addBox(-1.798F, -2.8F, 0.512F, 3.596F, 5.6F, 5.376F)
                        .texOffs(127, 67).mirror(false).addBox(-2.436F, -2.352F, 0F, 4.872F, 4.704F, 6.4F),
                PartPose.offsetAndRotation(0F, -3F, 10F, -0.45F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(439, 126).mirror(false).addBox(-2.3F, -1.364F, 0.496F, 4.6F, 2.728F, 5.208F)
                        .texOffs(58, 92).mirror(false).addBox(-1.426F, -2.2F, 0.496F, 2.852F, 4.4F, 5.208F)
                        .texOffs(77, 92).mirror(false).addBox(-1.932F, -1.848F, 0F, 3.864F, 3.696F, 6.2F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(321, 145).mirror(false).addBox(-1.8F, -1.116F, 0.432F, 3.6F, 2.232F, 4.536F)
                        .texOffs(462, 126).mirror(false).addBox(-1.116F, -1.8F, 0.432F, 2.232F, 3.6F, 4.536F)
                        .texOffs(42, 115).mirror(false).addBox(-1.512F, -1.512F, 0F, 3.024F, 3.024F, 5.4F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.15F, 0F, 0F));
        p_tail3.addOrReplaceChild("d304", CubeListBuilder.create()
                        .texOffs(134, 202).mirror(false).addBox(-1.26F, -1.032F, -0.16F, 2.52F, 1.064F, 1.52F)
                        .texOffs(145, 202).mirror(false).addBox(-0.958F, -1.2F, -0.16F, 1.915F, 1.4F, 1.52F)
                        .texOffs(154, 202).mirror(false).addBox(-0.958F, -1.032F, -0.4F, 1.915F, 1.064F, 2F)
                        .texOffs(123, 219).mirror(false).addBox(-0.78F, -0.5F, 1.5F, 1.56F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.5F, 0.8F, -0.3F, 0F, 0.05F));
        p_tail3.addOrReplaceChild("d305", CubeListBuilder.create()
                        .texOffs(163, 202).mirror(false).addBox(-1.26F, -1.032F, -0.16F, 2.52F, 1.064F, 1.52F)
                        .texOffs(174, 202).mirror(false).addBox(-0.958F, -1.2F, -0.16F, 1.915F, 1.4F, 1.52F)
                        .texOffs(183, 202).mirror(false).addBox(-0.958F, -1.032F, -0.4F, 1.915F, 1.064F, 2F)
                        .texOffs(130, 219).mirror(false).addBox(-0.78F, -0.5F, 1.5F, 1.56F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.5F, 2.7F, -0.3F, 0F, -0.05F));
        p_tail3.addOrReplaceChild("d306", CubeListBuilder.create()
                        .texOffs(192, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.304F, 0.8F)
                        .texOffs(179, 212).mirror(false).addBox(-0.406F, 1.944F, -0.256F, 0.812F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(1.44F, 0.2F, 2.2F, 1F, 0F, -0.3F));
        p_tail3.addOrReplaceChild("d307", CubeListBuilder.create()
                        .texOffs(199, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.304F, 0.8F)
                        .texOffs(184, 212).mirror(false).addBox(-0.406F, 1.944F, -0.256F, 0.812F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(-1.44F, 0.2F, 2.2F, 1F, 0F, 0.3F));
        PartDefinition p_tail_club = p_tail3.addOrReplaceChild("tail_club", CubeListBuilder.create()
                        .texOffs(63, 115).mirror(false).addBox(-3.2F, -2.176F, 0.96F, 6.4F, 4.352F, 4.08F)
                        .texOffs(152, 67).mirror(false).addBox(-2.176F, -3.2F, 0.96F, 4.352F, 6.4F, 4.08F)
                        .texOffs(100, 92).mirror(false).addBox(-2.176F, -2.176F, 0F, 4.352F, 4.352F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 4.6F, 0F, 0F, 0F));
        p_tail_club.addOrReplaceChild("d308", CubeListBuilder.create()
                        .texOffs(189, 212).mirror(false).addBox(-0.878F, -0.824F, -0.448F, 1.756F, 1.648F, 0.641F),
                PartPose.offsetAndRotation(-0.786F, -0.186F, 0F, 0.057F, 0F, 0.113F));
        p_tail_club.addOrReplaceChild("d309", CubeListBuilder.create()
                        .texOffs(196, 212).mirror(false).addBox(-0.963F, -0.8F, -0.28F, 1.926F, 1.601F, 0.933F),
                PartPose.offsetAndRotation(2.17F, 2.311F, 6F, -0.106F, 0F, -0.212F));
        p_tail_club.addOrReplaceChild("d310", CubeListBuilder.create()
                        .texOffs(206, 202).mirror(false).addBox(-0.42F, -0.701F, -0.854F, 0.6F, 1.402F, 1.707F),
                PartPose.offsetAndRotation(-3.2F, 0.463F, 4.933F, 0.004F, 0F, 0.002F));
        p_tail_club.addOrReplaceChild("d311", CubeListBuilder.create()
                        .texOffs(309, 181).mirror(false).addBox(-0.311F, -0.83F, -1.065F, 1.036F, 1.66F, 2.129F),
                PartPose.offsetAndRotation(3.2F, 1.5F, 1.743F, -0.189F, 0F, -0.094F));
        p_tail_club.addOrReplaceChild("d312", CubeListBuilder.create()
                        .texOffs(213, 202).mirror(false).addBox(-1.134F, -0.528F, -1.064F, 2.267F, 0.754F, 2.127F),
                PartPose.offsetAndRotation(-2.222F, -3.2F, 4.002F, -0.051F, -0.101F, 0F));
        p_tail_club.addOrReplaceChild("d313", CubeListBuilder.create()
                        .texOffs(203, 212).mirror(false).addBox(-0.603F, -0.847F, -0.698F, 1.206F, 1.693F, 0.997F),
                PartPose.offsetAndRotation(-1.281F, 1.21F, 0F, -0.115F, 0F, -0.231F));
        p_tail_club.addOrReplaceChild("d314", CubeListBuilder.create()
                        .texOffs(226, 202).mirror(false).addBox(-1.11F, -1.178F, -0.182F, 2.221F, 2.357F, 0.605F),
                PartPose.offsetAndRotation(1.923F, -1.52F, 6F, 0.025F, 0F, 0.05F));
        p_tail_club.addOrReplaceChild("d315", CubeListBuilder.create()
                        .texOffs(235, 202).mirror(false).addBox(-0.567F, -0.65F, -0.605F, 0.81F, 1.3F, 1.21F),
                PartPose.offsetAndRotation(-3.2F, -1.545F, 3.171F, 0.047F, 0F, 0.023F));
        p_tail_club.addOrReplaceChild("d316", CubeListBuilder.create()
                        .texOffs(242, 202).mirror(false).addBox(-0.276F, -0.715F, -0.641F, 0.918F, 1.431F, 1.283F),
                PartPose.offsetAndRotation(3.2F, 1.125F, 5.005F, -0.227F, 0F, -0.113F));
        p_tail_club.addOrReplaceChild("d317", CubeListBuilder.create()
                        .texOffs(210, 212).mirror(false).addBox(-0.625F, -0.66F, -0.762F, 1.249F, 0.942F, 1.524F),
                PartPose.offsetAndRotation(0.366F, -3.2F, 0.764F, 0.076F, 0.152F, 0F));
        p_tail_club.addOrReplaceChild("d318", CubeListBuilder.create()
                        .texOffs(386, 154).mirror(false).addBox(-3F, -3F, -0.4F, 6F, 6F, 0.8F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, 0F, 0F, 0F));
        p_tail_club.addOrReplaceChild("d319", CubeListBuilder.create()
                        .texOffs(401, 154).mirror(false).addBox(-3F, -3F, -0.4F, 6F, 6F, 0.8F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, 0F, 0F, 0.785F));
        PartDefinition p_d320 = p_tail_club.addOrReplaceChild("d320", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.8F, 3.2F, 0F, 0F, 0F));
        p_d320.addOrReplaceChild("d321", CubeListBuilder.create()
                        .texOffs(320, 181).mirror(false).addBox(-0.9F, -2.108F, -0.9F, 1.8F, 2.244F, 1.8F)
                        .texOffs(249, 202).mirror(false).addBox(-0.648F, -2.924F, -0.648F, 1.296F, 1.02F, 1.296F)
                        .texOffs(137, 219).mirror(false).addBox(-0.324F, -3.4F, -0.324F, 0.648F, 0.68F, 0.648F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, -0.35F, 0F, 0F));
        PartDefinition p_d322 = p_tail_club.addOrReplaceChild("d322", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.425F, -1.4F, 3.2F, 0F, 0F, 1.047F));
        p_d322.addOrReplaceChild("d323", CubeListBuilder.create()
                        .texOffs(329, 181).mirror(false).addBox(-0.9F, -2.108F, -0.9F, 1.8F, 2.244F, 1.8F)
                        .texOffs(258, 202).mirror(false).addBox(-0.648F, -2.924F, -0.648F, 1.296F, 1.02F, 1.296F)
                        .texOffs(142, 219).mirror(false).addBox(-0.324F, -3.4F, -0.324F, 0.648F, 0.68F, 0.648F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, -0.35F, 0F, 0F));
        PartDefinition p_d324 = p_tail_club.addOrReplaceChild("d324", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.425F, 1.4F, 3.2F, 0F, 0F, 2.094F));
        p_d324.addOrReplaceChild("d325", CubeListBuilder.create()
                        .texOffs(338, 181).mirror(false).addBox(-0.9F, -2.108F, -0.9F, 1.8F, 2.244F, 1.8F)
                        .texOffs(267, 202).mirror(false).addBox(-0.648F, -2.924F, -0.648F, 1.296F, 1.02F, 1.296F)
                        .texOffs(147, 219).mirror(false).addBox(-0.324F, -3.4F, -0.324F, 0.648F, 0.68F, 0.648F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, -0.35F, 0F, 0F));
        PartDefinition p_d326 = p_tail_club.addOrReplaceChild("d326", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 2.8F, 3.2F, 0F, 0F, 3.142F));
        p_d326.addOrReplaceChild("d327", CubeListBuilder.create()
                        .texOffs(347, 181).mirror(false).addBox(-0.9F, -2.108F, -0.9F, 1.8F, 2.244F, 1.8F)
                        .texOffs(276, 202).mirror(false).addBox(-0.648F, -2.924F, -0.648F, 1.296F, 1.02F, 1.296F)
                        .texOffs(152, 219).mirror(false).addBox(-0.324F, -3.4F, -0.324F, 0.648F, 0.68F, 0.648F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, -0.35F, 0F, 0F));
        PartDefinition p_d328 = p_tail_club.addOrReplaceChild("d328", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.425F, 1.4F, 3.2F, 0F, 0F, 4.189F));
        p_d328.addOrReplaceChild("d329", CubeListBuilder.create()
                        .texOffs(356, 181).mirror(false).addBox(-0.9F, -2.108F, -0.9F, 1.8F, 2.244F, 1.8F)
                        .texOffs(285, 202).mirror(false).addBox(-0.648F, -2.924F, -0.648F, 1.296F, 1.02F, 1.296F)
                        .texOffs(157, 219).mirror(false).addBox(-0.324F, -3.4F, -0.324F, 0.648F, 0.68F, 0.648F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, -0.35F, 0F, 0F));
        PartDefinition p_d330 = p_tail_club.addOrReplaceChild("d330", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.425F, -1.4F, 3.2F, 0F, 0F, 5.236F));
        p_d330.addOrReplaceChild("d331", CubeListBuilder.create()
                        .texOffs(365, 181).mirror(false).addBox(-0.9F, -2.108F, -0.9F, 1.8F, 2.244F, 1.8F)
                        .texOffs(294, 202).mirror(false).addBox(-0.648F, -2.924F, -0.648F, 1.296F, 1.02F, 1.296F)
                        .texOffs(162, 219).mirror(false).addBox(-0.324F, -3.4F, -0.324F, 0.648F, 0.68F, 0.648F),
                PartPose.offsetAndRotation(0F, 0.4F, 0F, -0.35F, 0F, 0F));
        p_tail2.addOrReplaceChild("d332", CubeListBuilder.create()
                        .texOffs(303, 202).mirror(false).addBox(-1.596F, -1.032F, -0.16F, 3.192F, 1.064F, 1.52F)
                        .texOffs(316, 202).mirror(false).addBox(-1.213F, -1.2F, -0.16F, 2.426F, 1.4F, 1.52F)
                        .texOffs(327, 202).mirror(false).addBox(-1.213F, -1.032F, -0.4F, 2.426F, 1.064F, 2F)
                        .texOffs(167, 219).mirror(false).addBox(-0.988F, -0.5F, 1.5F, 1.976F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.9F, 0.8F, -0.3F, 0F, 0.05F));
        p_tail2.addOrReplaceChild("d333", CubeListBuilder.create()
                        .texOffs(338, 202).mirror(false).addBox(-1.596F, -1.032F, -0.16F, 3.192F, 1.064F, 1.52F)
                        .texOffs(351, 202).mirror(false).addBox(-1.213F, -1.2F, -0.16F, 2.426F, 1.4F, 1.52F)
                        .texOffs(362, 202).mirror(false).addBox(-1.213F, -1.032F, -0.4F, 2.426F, 1.064F, 2F)
                        .texOffs(174, 219).mirror(false).addBox(-0.988F, -0.5F, 1.5F, 1.976F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.9F, 2.7F, -0.3F, 0F, -0.05F));
        p_tail2.addOrReplaceChild("d334", CubeListBuilder.create()
                        .texOffs(373, 202).mirror(false).addBox(-1.596F, -1.032F, -0.16F, 3.192F, 1.064F, 1.52F)
                        .texOffs(386, 202).mirror(false).addBox(-1.213F, -1.2F, -0.16F, 2.426F, 1.4F, 1.52F)
                        .texOffs(397, 202).mirror(false).addBox(-1.213F, -1.032F, -0.4F, 2.426F, 1.064F, 2F)
                        .texOffs(181, 219).mirror(false).addBox(-0.988F, -0.5F, 1.5F, 1.976F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.9F, 4.6F, -0.3F, 0F, 0.05F));
        p_tail2.addOrReplaceChild("d335", CubeListBuilder.create()
                        .texOffs(408, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.304F, 0.8F)
                        .texOffs(219, 212).mirror(false).addBox(-0.406F, 1.944F, -0.256F, 0.812F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(1.824F, 0.2F, 2.2F, 1F, 0F, -0.3F));
        p_tail2.addOrReplaceChild("d336", CubeListBuilder.create()
                        .texOffs(415, 202).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.304F, 0.8F)
                        .texOffs(224, 212).mirror(false).addBox(-0.406F, 1.944F, -0.256F, 0.812F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(-1.824F, 0.2F, 2.2F, 1F, 0F, 0.3F));
        p_tail1.addOrReplaceChild("d337", CubeListBuilder.create()
                        .texOffs(422, 202).mirror(false).addBox(-1.932F, -1.032F, -0.16F, 3.864F, 1.064F, 1.52F)
                        .texOffs(435, 202).mirror(false).addBox(-1.468F, -1.2F, -0.16F, 2.937F, 1.4F, 1.52F)
                        .texOffs(446, 202).mirror(false).addBox(-1.468F, -1.032F, -0.4F, 2.937F, 1.064F, 2F)
                        .texOffs(188, 219).mirror(false).addBox(-1.196F, -0.5F, 1.5F, 2.392F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -2.3F, 0.8F, -0.3F, 0F, 0.05F));
        p_tail1.addOrReplaceChild("d338", CubeListBuilder.create()
                        .texOffs(457, 202).mirror(false).addBox(-1.932F, -1.032F, -0.16F, 3.864F, 1.064F, 1.52F)
                        .texOffs(470, 202).mirror(false).addBox(-1.468F, -1.2F, -0.16F, 2.937F, 1.4F, 1.52F)
                        .texOffs(481, 202).mirror(false).addBox(-1.468F, -1.032F, -0.4F, 2.937F, 1.064F, 2F)
                        .texOffs(197, 219).mirror(false).addBox(-1.196F, -0.5F, 1.5F, 2.392F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -2.3F, 2.7F, -0.3F, 0F, -0.05F));
        p_tail1.addOrReplaceChild("d339", CubeListBuilder.create()
                        .texOffs(492, 202).mirror(false).addBox(-1.932F, -1.032F, -0.16F, 3.864F, 1.064F, 1.52F)
                        .texOffs(0, 207).mirror(false).addBox(-1.468F, -1.2F, -0.16F, 2.937F, 1.4F, 1.52F)
                        .texOffs(11, 207).mirror(false).addBox(-1.468F, -1.032F, -0.4F, 2.937F, 1.064F, 2F)
                        .texOffs(206, 219).mirror(false).addBox(-1.196F, -0.5F, 1.5F, 2.392F, 0.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -2.3F, 4.6F, -0.3F, 0F, 0.05F));
        p_tail1.addOrReplaceChild("d340", CubeListBuilder.create()
                        .texOffs(22, 207).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.304F, 0.8F)
                        .texOffs(229, 212).mirror(false).addBox(-0.406F, 1.944F, -0.256F, 0.812F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(2.208F, 0.2F, 2.2F, 1F, 0F, -0.3F));
        p_tail1.addOrReplaceChild("d341", CubeListBuilder.create()
                        .texOffs(29, 207).mirror(false).addBox(-0.7F, 0F, -0.4F, 1.4F, 2.304F, 0.8F)
                        .texOffs(234, 212).mirror(false).addBox(-0.406F, 1.944F, -0.256F, 0.812F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(-2.208F, 0.2F, 2.2F, 1F, 0F, 0.3F));
        return LayerDefinition.create(mesh, 512, 256);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    // ---------------------------------------------------------------- pose keys

    /** Offsets added on top of the rest pose. Angles in radians, offsets in model pixels. */
    static final class Key {
        float bodyX, bodyY, bodyZ, bodyYaw, bodyRoll;   // body pitch / drop / forward / twist / roll
        float headX, headY, jaw;
        float lArmX, lFore, rArmX, rFore, armSplay;     // armSplay spreads both arms sideways
        float lLegX, rLegX, legBend;                    // legBend folds both shins (crouch)
        float tailY, tailX;

        Key body(float x, float y, float z) { bodyX = x; bodyY = y; bodyZ = z; return this; }
        Key twist(float yaw, float roll) { bodyYaw = yaw; bodyRoll = roll; return this; }
        Key head(float x, float y, float j) { headX = x; headY = y; jaw = j; return this; }
        Key arms(float lx, float lf, float rx, float rf) { lArmX = lx; lFore = lf; rArmX = rx; rFore = rf; return this; }
        Key splay(float s) { armSplay = s; return this; }
        Key legs(float lx, float rx, float bend) { lLegX = lx; rLegX = rx; legBend = bend; return this; }
        Key tail(float y, float x) { tailY = y; tailX = x; return this; }

        void approach(Key t, float f) {
            bodyX += (t.bodyX - bodyX) * f; bodyY += (t.bodyY - bodyY) * f; bodyZ += (t.bodyZ - bodyZ) * f;
            bodyYaw += (t.bodyYaw - bodyYaw) * f; bodyRoll += (t.bodyRoll - bodyRoll) * f;
            headX += (t.headX - headX) * f; headY += (t.headY - headY) * f; jaw += (t.jaw - jaw) * f;
            lArmX += (t.lArmX - lArmX) * f; lFore += (t.lFore - lFore) * f;
            rArmX += (t.rArmX - rArmX) * f; rFore += (t.rFore - rFore) * f; armSplay += (t.armSplay - armSplay) * f;
            lLegX += (t.lLegX - lLegX) * f; rLegX += (t.rLegX - rLegX) * f; legBend += (t.legBend - legBend) * f;
            tailY += (t.tailY - tailY) * f; tailX += (t.tailX - tailX) * f;
        }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.bodyX = Mth.lerp(t, a.bodyX, b.bodyX); k.bodyY = Mth.lerp(t, a.bodyY, b.bodyY); k.bodyZ = Mth.lerp(t, a.bodyZ, b.bodyZ);
            k.bodyYaw = Mth.lerp(t, a.bodyYaw, b.bodyYaw); k.bodyRoll = Mth.lerp(t, a.bodyRoll, b.bodyRoll);
            k.headX = Mth.lerp(t, a.headX, b.headX); k.headY = Mth.lerp(t, a.headY, b.headY); k.jaw = Mth.lerp(t, a.jaw, b.jaw);
            k.lArmX = Mth.lerp(t, a.lArmX, b.lArmX); k.lFore = Mth.lerp(t, a.lFore, b.lFore);
            k.rArmX = Mth.lerp(t, a.rArmX, b.rArmX); k.rFore = Mth.lerp(t, a.rFore, b.rFore);
            k.armSplay = Mth.lerp(t, a.armSplay, b.armSplay);
            k.lLegX = Mth.lerp(t, a.lLegX, b.lLegX); k.rLegX = Mth.lerp(t, a.rLegX, b.rLegX); k.legBend = Mth.lerp(t, a.legBend, b.legBend);
            k.tailY = Mth.lerp(t, a.tailY, b.tailY); k.tailX = Mth.lerp(t, a.tailX, b.tailX);
            return k;
        }
    }

    private static final Key REST = new Key();

    /** Per-entity drawn pose, eased toward each frame's target. */
    private static final class Smooth {
        final Key key = new Key();
        float lastAge = Float.NaN;
    }

    private static final Map<RuinhornEntity, Smooth> SMOOTH = new WeakHashMap<>();

    /** The target pose for an attack in a phase (wind-up = the coil, signal = held coil, strike = release). */
    private static Key attackKey(String id, EnemyAttackPhase phase) {
        boolean coil = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean sig = phase == EnemyAttackPhase.SIGNAL;
        Key k = new Key();
        switch (id) {
            case "horn_gore", "gore_a" -> {
                // head dips low to its right, forelegs brace; then hooks up and across to the left
                if (coil) k.body(0.12F, 2.0F, 1.0F).twist(0.18F, 0.04F).head(0.55F, 0.45F + (sig ? 0.08F : 0F), 0.1F)
                        .arms(0.15F, 0.25F, 0.3F, 0.35F).legs(0.1F, 0.1F, 0.3F).tail(-0.3F, 0F);
                else k.body(-0.08F, -0.5F, -3.0F).twist(-0.2F, -0.05F).head(-0.6F, -0.5F, 0.3F)
                        .arms(-0.35F, 0.1F, -0.2F, 0.05F).legs(-0.2F, -0.2F, 0F).tail(0.35F, 0.1F);
            }
            case "gore_b" -> {
                // backhand: swings low to the left, then rips up to the right
                if (coil) k.body(0.1F, 1.5F, 0.5F).twist(-0.22F, -0.04F).head(0.5F, -0.55F, 0.15F)
                        .arms(0.3F, 0.35F, 0.1F, 0.2F).legs(0.1F, 0.1F, 0.25F).tail(0.35F, 0F);
                else k.body(-0.06F, -0.5F, -2.5F).twist(0.22F, 0.05F).head(-0.55F, 0.55F, 0.3F)
                        .arms(-0.2F, 0.05F, -0.35F, 0.1F).legs(-0.15F, -0.15F, 0F).tail(-0.4F, 0.1F);
            }
            case "gore_c" -> {
                // the overhead: rears the head and shoulders back, then drives the brow plate into the floor
                if (coil) k.body(-0.3F, -1.5F, 2.0F).head(-0.85F - (sig ? 0.1F : 0F), 0F, 0.35F)
                        .arms(-0.5F, 0.6F, -0.5F, 0.6F).legs(0.25F, 0.25F, 0.35F).tail(0F, -0.3F);
                else k.body(0.22F, 3.0F, -3.5F).head(0.95F, 0F, 0.05F)
                        .arms(-0.4F, 0.2F, -0.4F, 0.2F).legs(-0.25F, -0.25F, 0.1F).tail(0F, 0.35F);
            }
            case "forefoot_stomp" -> {
                // shifts its weight left and raises the right fist high, forearm folded; then slams it down
                if (coil) k.body(-0.16F, -0.5F, 1.0F).twist(0.05F, -0.12F).head(-0.2F, -0.2F, 0.25F)
                        .arms(0.1F, 0.1F, -1.55F - (sig ? 0.15F : 0F), 1.1F).legs(0.05F, 0.05F, 0.2F).tail(0.2F, 0F);
                else k.body(0.12F, 1.5F, -1.5F).twist(-0.04F, 0.06F).head(0.3F, 0.1F, 0.4F)
                        .arms(0.05F, 0.05F, 0.35F, 0F).legs(0F, 0F, 0.15F).tail(-0.2F, 0F);
            }
            case "tail_sweep" -> {
                // winds the hips and tail one way, then whips the club round behind it
                if (coil) k.body(0.05F, 1.0F, 0F).twist(0.35F, 0.05F).head(0.15F, 0.6F, 0.1F)
                        .arms(0.15F, 0.2F, -0.1F, 0.15F).legs(-0.15F, 0.2F, 0.25F).tail(-1.0F - (sig ? 0.15F : 0F), 0.3F);
                else k.body(0.05F, 0.5F, 0F).twist(-0.45F, -0.06F).head(0.1F, -0.55F, 0.1F)
                        .arms(-0.1F, 0.15F, 0.2F, 0.2F).legs(0.2F, -0.2F, 0.1F).tail(1.25F, 0.15F);
            }
            case "ram_charge" -> {
                // head down, haunches up, right fist paws the floor twice; the strike is a full-tilt gallop
                if (coil) k.body(0.22F, 2.5F, 1.5F).head(0.7F, 0F, 0.05F)
                        .arms(0.25F, 0.35F, -0.25F, 0.4F).legs(-0.3F, -0.3F, 0.45F).tail(0F, 0.4F);
                else k.body(0.18F, 1.5F, -4.0F).head(0.75F, 0F, 0.2F)
                        .arms(-0.8F, 0.1F, -0.5F, 0.3F).legs(0.7F, 0.5F, 0.1F).tail(0F, 0.6F);
            }
            case "rear_quake" -> {
                // rears up on the hind legs, fists high and spread; then drops the whole front onto the floor
                if (coil) k.body(-0.8F - (sig ? 0.08F : 0F), -3.5F, 4.0F).head(-0.35F, 0F, 0.5F)
                        .arms(-1.1F, 0.7F, -1.1F, 0.7F).splay(0.25F).legs(0.55F, 0.55F, 0.4F).tail(0F, -0.55F);
                else k.body(0.2F, 3.0F, -2.0F).head(0.55F, 0F, 0.45F)
                        .arms(0.1F, 0F, 0.1F, 0F).splay(0.1F).legs(-0.25F, -0.25F, 0.15F).tail(0F, 0.4F);
            }
            case "rift_breath" -> {
                // pulls the head up and back, chest swelling, jaw cracking open; then thrusts it forward, jaw wide
                if (coil) k.body(-0.2F, -1.0F, 2.0F).head(-0.55F, 0F, sig ? 0.45F : 0.15F)
                        .arms(-0.2F, 0.25F, -0.2F, 0.25F).legs(0.15F, 0.15F, 0.25F).tail(0F, -0.2F);
                else k.body(0.1F, 1.0F, -1.5F).head(0.3F, 0F, 0.95F)
                        .arms(0.1F, 0.1F, 0.1F, 0.1F).legs(-0.1F, -0.1F, 0.1F).tail(0F, 0.2F);
            }
            default -> {
                return REST;
            }
        }
        return k;
    }

    private static final Key ROAR = new Key().body(-0.55F, -2.0F, 2.5F).head(-0.75F, 0F, 1.0F)
            .arms(-0.8F, 0.6F, -0.8F, 0.6F).splay(0.3F).legs(0.35F, 0.35F, 0.3F).tail(0F, -0.4F);
    private static final Key STAGGER = new Key().body(0.32F, 7.0F, -1.0F).twist(0F, 0.08F).head(0.55F, 0.2F, 0.5F)
            .arms(-0.55F, 1.3F, -0.45F, 1.2F).splay(0.2F).legs(-0.1F, -0.1F, 0.55F).tail(0.3F, 0.5F);

    private static Key target(RuinhornEntity e) {
        EnemyAttackPhase phase = e.syncedAttackPhase();
        return switch (phase) {
            case IDLE -> REST;
            case STAGGER -> STAGGER;
            case TRANSITION -> ROAR;
            case RECOVER -> Key.lerp(attackKey(e.syncedAttackId(), EnemyAttackPhase.STRIKE), REST,
                    Mth.clamp(e.syncedPhaseTick() / 14F, 0F, 1F));
            case END_POSE -> attackKey(e.syncedAttackId(), EnemyAttackPhase.STRIKE);
            default -> attackKey(e.syncedAttackId(), phase);
        };
    }

    /** Ease rate per tick: fast into a strike, slow and weighty everywhere else. */
    private static float rate(RuinhornEntity e) {
        return switch (e.syncedAttackPhase()) {
            case STRIKE -> 0.75F;
            case STAGGER -> 0.45F;
            case SIGNAL -> 0.3F;
            case WINDUP, TRANSITION -> 0.18F;
            default -> 0.14F;
        };
    }

    // ---------------------------------------------------------------- animation

    @Override
    public void setupAnim(RuinhornEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        Smooth s = SMOOTH.computeIfAbsent(e, k -> new Smooth());
        float dt = Float.isNaN(s.lastAge) ? 20F : Mth.clamp(age - s.lastAge, 0F, 20F);
        s.lastAge = age;
        float f = 1F - (float) Math.pow(1F - rate(e), dt);
        s.key.approach(target(e), f);
        Key k = s.key;

        boolean attacking = e.syncedAttackPhase() != EnemyAttackPhase.IDLE;
        float amt = Math.min(1F, limbSwingAmount * 1.4F) * (attacking ? 0.25F : 1F);
        float w = limbSwing * 0.42F;

        // ---- knuckle-walk: diagonal pairs (left fist with right hind), forearms fold on the lift
        float sw = Mth.cos(w);
        float lift = Math.max(0F, Mth.sin(w)), liftB = Math.max(0F, -Mth.sin(w));
        lArm.xRot += sw * 0.42F * amt;
        rArm.xRot -= sw * 0.42F * amt;
        lFore.xRot += lift * 0.5F * amt;
        rFore.xRot += liftB * 0.5F * amt;
        rLeg.xRot += sw * 0.38F * amt;
        lLeg.xRot -= sw * 0.38F * amt;
        rShin.xRot += lift * 0.45F * amt;
        lShin.xRot += liftB * 0.45F * amt;
        body.y += Math.abs(Mth.sin(w)) * 1.1F * amt;             // bob twice per cycle
        body.zRot += Mth.sin(w) * 0.035F * amt;                  // the barrel rolls over each fist
        body.yRot += Mth.sin(w) * 0.03F * amt;
        head.zRot -= Mth.sin(w) * 0.04F * amt;                   // head counters the roll
        head.xRot += Math.abs(Mth.cos(w)) * 0.05F * amt;

        // ---- idle: breathing, a slow tail sway, the jaw working, the head looking about
        float breath = CreatureLife.breath(e, age);
        body.y += breath * 0.35F;
        body.xRot += breath * 0.01F;
        jaw.xRot += 0.04F + breath * 0.03F;
        tail1.yRot += Mth.sin(age * 0.045F) * 0.22F;
        tail2.yRot += Mth.sin(age * 0.045F - 0.8F) * 0.18F;
        tail3.yRot += Mth.sin(age * 0.045F - 1.6F) * 0.14F;
        tail1.xRot += Mth.sin(age * 0.06F) * 0.04F;
        float look = attacking ? 0.15F : 0.6F;
        head.yRot += Mth.clamp(yaw, -40F, 40F) * Mth.DEG_TO_RAD * look;
        head.xRot += Mth.clamp(pitch, -25F, 25F) * Mth.DEG_TO_RAD * look * 0.6F;

        // ---- the keyed pose
        body.xRot += k.bodyX;
        body.y += k.bodyY;
        body.z += k.bodyZ;
        body.yRot += k.bodyYaw;
        body.zRot += k.bodyRoll;
        head.xRot += k.headX - k.bodyX * 0.6F;                   // the head keeps its eyes on the player
        head.yRot += k.headY;
        jaw.xRot += k.jaw;
        // arms and legs hang from the body: take the body pitch back out so feet stay planted
        lArm.xRot += k.lArmX - k.bodyX;
        rArm.xRot += k.rArmX - k.bodyX;
        lFore.xRot += k.lFore;
        rFore.xRot += k.rFore;
        lArm.zRot += k.armSplay;
        rArm.zRot -= k.armSplay;
        lLeg.xRot += k.lLegX - k.bodyX;
        rLeg.xRot += k.rLegX - k.bodyX;
        lLeg.xRot -= k.legBend * 0.5F;
        rLeg.xRot -= k.legBend * 0.5F;
        lShin.xRot += k.legBend;
        rShin.xRot += k.legBend;
        tail1.yRot += k.tailY * 0.55F;
        tail2.yRot += k.tailY * 0.3F;
        tail3.yRot += k.tailY * 0.2F;
        tail1.xRot += k.tailX * 0.6F;
        tail2.xRot += k.tailX * 0.25F;

        // a charge or the rear-up roar: the crystal spines rattle
        if (e.syncedAttackPhase() == EnemyAttackPhase.TRANSITION || ("ram_charge".equals(e.syncedAttackId())
                && e.syncedAttackPhase() == EnemyAttackPhase.SIGNAL)) {
            float r = Mth.sin(age * 2.1F) * 0.06F;
            for (ModelPart sp : spines) sp.zRot += r;
            rArm.xRot += Mth.sin(age * 0.9F) * 0.25F;                // pawing the ground
        }
        if (e.bossPhase() >= 2) {
            // enraged: spines bristle up, the horn crown lifts, the jaw hangs open
            for (ModelPart sp : spines) sp.xRot += 0.2F;
            crownHorn.xRot -= 0.1F;
            jaw.xRot += 0.08F;
        }

        // ---- hurt flinch: small, a boss only rocks (game-feel §8)
        if (e.hurtTime > 0) {
            float fl = Mth.clamp((e.hurtTime - (age - (int) age)) / 10F, 0F, 1F) * 0.4F;
            body.xRot -= fl * 0.06F;
            head.xRot -= fl * 0.2F;
            leftHorn.zRot += fl * 0.05F;
            rightHorn.zRot -= fl * 0.05F;
        }
        // ---- death: the forelegs buckle and the head drops before vanilla tips it over
        if (e.deathTime > 0) {
            float d = Mth.clamp((e.deathTime + (age - (int) age)) / 14F, 0F, 1F);
            body.y += d * 6F;
            body.xRot += d * 0.25F;
            lArm.xRot -= d * 0.6F; rArm.xRot -= d * 0.6F;
            lFore.xRot += d * 1.3F; rFore.xRot += d * 1.3F;
            lShin.xRot += d * 0.6F; rShin.xRot += d * 0.6F;
            head.xRot += d * 0.5F;
            jaw.xRot += d * 0.4F;
        }
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
