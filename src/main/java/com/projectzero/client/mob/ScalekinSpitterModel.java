package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import com.projectzero.mobs.scalekin.ScalekinSpitterEntity;

/**
 * Scalekin Spitter (built in {@code tools/mobs/round2.py}): a lean stalk with the long neck bobbing and the brine sac
 * pulsing at the throat. Attacks: {@code brine_spit} (neck rears, sac swells, then the head snaps forward) and
 * {@code tail_lash} (a full turn with the whip tail).
 */
public class ScalekinSpitterModel extends Round2BipedModel<ScalekinSpitterEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("scalekin_spitter"), "main");

    private final ModelPart sac;

    public ScalekinSpitterModel(ModelPart root) {
        super(root);
        sac = head.getChild("sac");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.22F, -9F, -2.3F, 6.44F, 4.95F, 4.6F)
                        .texOffs(48, 0).mirror(false).addBox(-2.8F, -4.95F, -2.116F, 5.6F, 3.42F, 4.232F)
                        .texOffs(71, 0).mirror(false).addBox(-3.01F, -2.16F, -2.208F, 6.02F, 2.34F, 4.416F)
                        .texOffs(102, 11).mirror(false).addBox(-2.38F, -9.7F, -1.656F, 4.76F, 1.4F, 3.68F)
                        .texOffs(87, 69).mirror(false).addBox(1.472F, -8.544F, -2.85F, 1.664F, 1.656F, 0.5F)
                        .texOffs(94, 69).mirror(false).addBox(0.32F, -7.104F, -2.85F, 1.664F, 1.656F, 0.5F)
                        .texOffs(101, 69).mirror(false).addBox(-0.832F, -5.664F, -2.85F, 1.664F, 1.656F, 0.5F)
                        .texOffs(108, 69).mirror(false).addBox(-1.984F, -4.224F, -2.85F, 1.664F, 1.656F, 0.5F)
                        .texOffs(115, 69).mirror(false).addBox(-3.136F, -2.784F, -2.85F, 1.664F, 1.656F, 0.5F)
                        .texOffs(122, 69).mirror(false).addBox(-3.136F, -8.544F, 2.35F, 1.664F, 1.656F, 0.5F)
                        .texOffs(0, 74).mirror(false).addBox(-1.984F, -7.104F, 2.35F, 1.664F, 1.656F, 0.5F)
                        .texOffs(7, 74).mirror(false).addBox(-0.832F, -5.664F, 2.35F, 1.664F, 1.656F, 0.5F)
                        .texOffs(14, 74).mirror(false).addBox(0.32F, -4.224F, 2.35F, 1.664F, 1.656F, 0.5F)
                        .texOffs(21, 74).mirror(false).addBox(1.472F, -2.784F, 2.35F, 1.664F, 1.656F, 0.5F)
                        .texOffs(28, 74).mirror(false).addBox(-0.7F, -5.5F, -3.05F, 1.4F, 1.4F, 0.4F),
                PartPose.offsetAndRotation(0F, 15F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(96, 0).mirror(false).addBox(-1.43F, -1.2F, -1.56F, 2.86F, 2.6F, 3.12F),
                PartPose.offsetAndRotation(4.5F, -7.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d0 = p_left_arm.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(0, 19).mirror(false).addBox(-1.235F, 0F, -1.3F, 2.47F, 2.05F, 2.6F)
                        .texOffs(13, 19).mirror(false).addBox(-0.975F, 1.25F, -1.04F, 1.95F, 2.05F, 2.08F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0F));
        PartDefinition p_d1 = p_d0.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(24, 19).mirror(false).addBox(-1.066F, 0F, -1.105F, 2.132F, 2.05F, 2.21F)
                        .texOffs(13, 40).mirror(false).addBox(-0.806F, 1.25F, -0.806F, 1.612F, 2.05F, 1.612F)
                        .texOffs(35, 74).mirror(false).addBox(-0.895F, -0.9F, 0.221F, 1.791F, 1.8F, 0.995F),
                PartPose.offsetAndRotation(0F, 3.099F, 0F, -0.62F, 0F, 0F));
        PartDefinition p_d2 = p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(22, 40).mirror(false).addBox(-0.79F, 0F, -1.297F, 1.581F, 1.3F, 2.593F),
                PartPose.offsetAndRotation(0F, 3.099F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_d3 = p_d2.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(0, 94).mirror(false).addBox(-0.363F, 0F, -0.363F, 0.726F, 0.813F, 0.726F),
                PartPose.offsetAndRotation(0.148F, 1.2F, -0.864F, -0.2F, 0F, 0.193F));
        p_d3.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(5, 94).mirror(false).addBox(-0.311F, 0F, -0.311F, 0.622F, 0.739F, 0.622F)
                        .texOffs(10, 94).mirror(false).addBox(-0.19F, 0.68F, -0.19F, 0.38F, 1F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d5 = p_d2.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(15, 94).mirror(false).addBox(-0.363F, 0F, -0.363F, 0.726F, 0.935F, 0.726F),
                PartPose.offsetAndRotation(0.148F, 1.2F, 0F, 0F, 0F, 0.193F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(20, 94).mirror(false).addBox(-0.311F, 0F, -0.311F, 0.622F, 0.85F, 0.622F)
                        .texOffs(25, 94).mirror(false).addBox(-0.19F, 0.782F, -0.19F, 0.38F, 1F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.85F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d7 = p_d2.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(30, 94).mirror(false).addBox(-0.363F, 0F, -0.363F, 0.726F, 0.813F, 0.726F),
                PartPose.offsetAndRotation(0.148F, 1.2F, 0.864F, 0.2F, 0F, 0.193F));
        p_d7.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(35, 94).mirror(false).addBox(-0.311F, 0F, -0.311F, 0.622F, 0.739F, 0.622F)
                        .texOffs(40, 94).mirror(false).addBox(-0.19F, 0.68F, -0.19F, 0.38F, 1F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, 0.35F));
        p_d2.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(42, 74).mirror(false).addBox(-0.389F, 0F, -0.389F, 0.778F, 1.054F, 0.778F)
                        .texOffs(45, 94).mirror(false).addBox(-0.216F, 0.986F, -0.216F, 0.432F, 0.8F, 0.432F),
                PartPose.offsetAndRotation(-0.247F, 0.455F, -1.097F, -0.55F, 0F, 0.15F));
        p_d1.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(47, 74).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0.78F, 0.6F, 0.78F, 0.5F, 0F, -0.2F));
        p_d1.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(52, 74).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0.78F, 1.7F, 0.78F, 0.5F, 0F, -0.2F));
        p_d1.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(57, 74).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0.78F, 2.8F, 0.78F, 0.5F, 0F, -0.2F));
        PartDefinition p_d13 = p_left_arm.addOrReplaceChild("d13", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.6F, 3F, 1F, 0.4F, 0F, 0F));
        PartDefinition p_d14 = p_d13.addOrReplaceChild("d14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(62, 74).mirror(false).addBox(-0.15F, -1.901F, -0.45F, 0.3F, 1.901F, 0.9F)
                        .texOffs(105, 53).mirror(false).addBox(-0.24F, -2.21F, -0.24F, 0.48F, 2.21F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -1.9F, 0F, 0F));
        p_d14.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(110, 53).mirror(false).addBox(-0.15F, -2.124F, -0.45F, 0.3F, 2.124F, 0.9F)
                        .texOffs(115, 53).mirror(false).addBox(-0.24F, -2.47F, -0.24F, 0.48F, 2.47F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -1.5F, 0F, 0F));
        p_d14.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(120, 53).mirror(false).addBox(-0.15F, -2.124F, -0.45F, 0.3F, 2.124F, 0.9F)
                        .texOffs(0, 59).mirror(false).addBox(-0.24F, -2.47F, -0.24F, 0.48F, 2.47F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -1.1F, 0F, 0F));
        p_d14.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(67, 74).mirror(false).addBox(-0.15F, -1.901F, -0.45F, 0.3F, 1.901F, 0.9F)
                        .texOffs(5, 59).mirror(false).addBox(-0.24F, -2.21F, -0.24F, 0.48F, 2.21F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(111, 0).mirror().addBox(-1.43F, -1.2F, -1.56F, 2.86F, 2.6F, 3.12F),
                PartPose.offsetAndRotation(-4.5F, -7.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 7F, 0F, 0F, 0F, 0F));
        PartDefinition p_d19 = p_right_arm.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(37, 19).mirror().addBox(-1.235F, 0F, -1.3F, 2.47F, 2.05F, 2.6F)
                        .texOffs(50, 19).mirror().addBox(-0.975F, 1.25F, -1.04F, 1.95F, 2.05F, 2.08F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0F));
        PartDefinition p_d20 = p_d19.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(61, 19).mirror().addBox(-1.066F, 0F, -1.105F, 2.132F, 2.05F, 2.21F)
                        .texOffs(33, 40).mirror().addBox(-0.806F, 1.25F, -0.806F, 1.612F, 2.05F, 1.612F)
                        .texOffs(72, 74).mirror().addBox(-0.895F, -0.9F, 0.221F, 1.791F, 1.8F, 0.995F),
                PartPose.offsetAndRotation(0F, 3.099F, 0F, -0.62F, 0F, 0F));
        PartDefinition p_d21 = p_d20.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(42, 40).mirror().addBox(-0.79F, 0F, -1.297F, 1.581F, 1.3F, 2.593F),
                PartPose.offsetAndRotation(0F, 3.099F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_d22 = p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(50, 94).mirror().addBox(-0.363F, 0F, -0.363F, 0.726F, 0.813F, 0.726F),
                PartPose.offsetAndRotation(-0.148F, 1.2F, -0.864F, -0.2F, 0F, -0.193F));
        p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(55, 94).mirror().addBox(-0.311F, 0F, -0.311F, 0.622F, 0.739F, 0.622F)
                        .texOffs(60, 94).mirror().addBox(-0.19F, 0.68F, -0.19F, 0.38F, 1F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, -0.35F));
        PartDefinition p_d24 = p_d21.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(65, 94).mirror().addBox(-0.363F, 0F, -0.363F, 0.726F, 0.935F, 0.726F),
                PartPose.offsetAndRotation(-0.148F, 1.2F, 0F, 0F, 0F, -0.193F));
        p_d24.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(70, 94).mirror().addBox(-0.311F, 0F, -0.311F, 0.622F, 0.85F, 0.622F)
                        .texOffs(75, 94).mirror().addBox(-0.19F, 0.782F, -0.19F, 0.38F, 1F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.85F, 0F, 0F, 0F, -0.35F));
        PartDefinition p_d26 = p_d21.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(80, 94).mirror().addBox(-0.363F, 0F, -0.363F, 0.726F, 0.813F, 0.726F),
                PartPose.offsetAndRotation(-0.148F, 1.2F, 0.864F, 0.2F, 0F, -0.193F));
        p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(85, 94).mirror().addBox(-0.311F, 0F, -0.311F, 0.622F, 0.739F, 0.622F)
                        .texOffs(90, 94).mirror().addBox(-0.19F, 0.68F, -0.19F, 0.38F, 1F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, -0.35F));
        p_d21.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(79, 74).mirror().addBox(-0.389F, 0F, -0.389F, 0.778F, 1.054F, 0.778F)
                        .texOffs(95, 94).mirror().addBox(-0.216F, 0.986F, -0.216F, 0.432F, 0.8F, 0.432F),
                PartPose.offsetAndRotation(0.247F, 0.455F, -1.097F, -0.55F, 0F, -0.15F));
        p_d20.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(84, 74).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-0.78F, 0.6F, 0.78F, 0.5F, 0F, 0.2F));
        p_d20.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(89, 74).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-0.78F, 1.7F, 0.78F, 0.5F, 0F, 0.2F));
        p_d20.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(94, 74).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-0.78F, 2.8F, 0.78F, 0.5F, 0F, 0.2F));
        PartDefinition p_d32 = p_right_arm.addOrReplaceChild("d32", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.6F, 3F, 1F, 0.4F, 0F, 0F));
        PartDefinition p_d33 = p_d32.addOrReplaceChild("d33", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d33.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(99, 74).mirror(false).addBox(-0.15F, -1.901F, -0.45F, 0.3F, 1.901F, 0.9F)
                        .texOffs(10, 59).mirror(false).addBox(-0.24F, -2.21F, -0.24F, 0.48F, 2.21F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -1.9F, 0F, 0F));
        p_d33.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(15, 59).mirror(false).addBox(-0.15F, -2.124F, -0.45F, 0.3F, 2.124F, 0.9F)
                        .texOffs(20, 59).mirror(false).addBox(-0.24F, -2.47F, -0.24F, 0.48F, 2.47F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -1.5F, 0F, 0F));
        p_d33.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(25, 59).mirror(false).addBox(-0.15F, -2.124F, -0.45F, 0.3F, 2.124F, 0.9F)
                        .texOffs(30, 59).mirror(false).addBox(-0.24F, -2.47F, -0.24F, 0.48F, 2.47F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -1.1F, 0F, 0F));
        p_d33.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(104, 74).mirror(false).addBox(-0.15F, -1.901F, -0.45F, 0.3F, 1.901F, 0.9F)
                        .texOffs(35, 59).mirror(false).addBox(-0.24F, -2.21F, -0.24F, 0.48F, 2.21F, 0.48F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.7F, 0F, 0F));
        p_body.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(109, 74).mirror(false).addBox(-2.023F, 0F, -0.45F, 4.046F, 1.425F, 0.7F),
                PartPose.offsetAndRotation(0F, -8.28F, -2.3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(0, 78).mirror(false).addBox(-2.105F, 0F, -0.45F, 4.209F, 1.425F, 0.7F),
                PartPose.offsetAndRotation(0F, -6.93F, -2.3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(13, 78).mirror(false).addBox(-2.154F, 0F, -0.45F, 4.307F, 1.425F, 0.7F),
                PartPose.offsetAndRotation(0F, -5.58F, -2.3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(26, 78).mirror(false).addBox(-2.072F, 0F, -0.45F, 4.144F, 1.425F, 0.7F),
                PartPose.offsetAndRotation(0F, -4.23F, -2.3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(39, 78).mirror(false).addBox(-1.99F, 0F, -0.45F, 3.981F, 1.425F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.88F, -2.3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(50, 78).mirror(false).addBox(-1.909F, 0F, -0.45F, 3.817F, 1.425F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.53F, -2.3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(40, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -8.1F, -1.84F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(47, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -8.1F, -1.84F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(54, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -8.1F, -0.583F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(61, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -8.1F, -0.583F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(68, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -8.1F, 0.675F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(75, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -8.1F, 0.675F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(82, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -6.4F, -1.211F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(89, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -6.4F, -1.211F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(96, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -6.4F, 0.046F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(103, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -6.4F, 0.046F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(110, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -6.4F, 1.303F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(117, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -6.4F, 1.303F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -4.7F, -1.84F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(7, 64).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -4.7F, -1.84F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(14, 64).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -4.7F, -0.583F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(21, 64).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -4.7F, -0.583F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(28, 64).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -4.7F, 0.675F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(35, 64).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -4.7F, 0.675F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(42, 64).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -3F, -1.211F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(49, 64).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -3F, -1.211F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(56, 64).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -3F, 0.046F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(63, 64).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -3F, 0.046F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(70, 64).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.08F, -3F, 1.303F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(77, 64).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.08F, -3F, 1.303F, 0F, 0F, 0.18F));
        PartDefinition p_neck = p_body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(74, 19).mirror(false).addBox(-1.7F, -1.3F, -1.7F, 3.4F, 1.5F, 3.4F)
                        .texOffs(61, 78).mirror(false).addBox(-1.1F, -1.2F, -2F, 2.2F, 1.1F, 0.6F)
                        .texOffs(91, 19).mirror(false).addBox(-1.62F, -2.55F, -1.64F, 3.24F, 1.5F, 3.28F)
                        .texOffs(70, 78).mirror(false).addBox(-1.1F, -2.45F, -2F, 2.2F, 1.1F, 0.6F)
                        .texOffs(108, 19).mirror(false).addBox(-1.54F, -3.8F, -1.58F, 3.08F, 1.5F, 3.16F)
                        .texOffs(79, 78).mirror(false).addBox(-1.1F, -3.7F, -2F, 2.2F, 1.1F, 0.6F)
                        .texOffs(0, 26).mirror(false).addBox(-1.46F, -5.05F, -1.52F, 2.92F, 1.5F, 3.04F)
                        .texOffs(88, 78).mirror(false).addBox(-1.1F, -4.95F, -2F, 2.2F, 1.1F, 0.6F),
                PartPose.offsetAndRotation(0F, -9F, -0.5F, 0.1F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(25, 0).mirror(false).addBox(-2.5F, -4F, -3F, 5F, 3.8F, 5.2F)
                        .texOffs(15, 26).mirror(false).addBox(-1.8F, -4.7F, -2.2F, 3.6F, 0.9F, 4.2F)
                        .texOffs(0, 11).mirror(false).addBox(-2.1F, -1.2F, -2.4F, 4.2F, 1.4F, 4.4F)
                        .texOffs(53, 40).mirror(false).addBox(-2F, -3F, -4.2F, 4F, 2.5F, 2F)
                        .texOffs(66, 40).mirror(false).addBox(-1.625F, -2.86F, -5.6F, 3.25F, 2.1F, 2F)
                        .texOffs(84, 64).mirror(false).addBox(-1.25F, -2.72F, -7F, 2.5F, 1.7F, 2F)
                        .texOffs(100, 94).mirror(false).addBox(-0.76F, -3F, -7.6F, 1.52F, 0.96F, 0.96F)
                        .texOffs(107, 94).mirror(false).addBox(0.176F, -2.64F, -7.68F, 0.4F, 0.336F, 0.3F)
                        .texOffs(112, 94).mirror().addBox(-0.576F, -2.64F, -7.68F, 0.4F, 0.336F, 0.3F)
                        .texOffs(97, 78).mirror(false).addBox(-0.22F, -2.08F, -7.2F, 0.44F, 1.06F, 0.4F)
                        .texOffs(79, 40).mirror(false).addBox(0.9F, -1.77F, -6.9F, 0.5F, 0.95F, 3.864F)
                        .texOffs(117, 94).mirror(false).addBox(0.15F, -1.12F, -6.95F, 0.45F, 0.7F, 0.45F)
                        .texOffs(122, 94).mirror(false).addBox(0.75F, -1.12F, -6.95F, 0.4F, 0.6F, 0.45F)
                        .texOffs(0, 97).mirror(false).addBox(0.7F, -1.12F, -5.3F, 0.5F, 0.95F, 0.6F)
                        .texOffs(5, 97).mirror(false).addBox(0.875F, -1.12F, -4.733F, 0.5F, 0.61F, 0.6F)
                        .texOffs(10, 97).mirror(false).addBox(1.05F, -1.12F, -4.167F, 0.5F, 0.792F, 0.6F)
                        .texOffs(15, 97).mirror(false).addBox(1.225F, -1.12F, -3.6F, 0.5F, 0.499F, 0.6F)
                        .texOffs(90, 40).mirror().addBox(-1.4F, -1.77F, -6.9F, 0.5F, 0.95F, 3.864F)
                        .texOffs(20, 97).mirror().addBox(-0.6F, -1.12F, -6.95F, 0.45F, 0.7F, 0.45F)
                        .texOffs(25, 97).mirror().addBox(-1.15F, -1.12F, -6.95F, 0.4F, 0.6F, 0.45F)
                        .texOffs(30, 97).mirror().addBox(-1.2F, -1.12F, -5.3F, 0.5F, 0.95F, 0.6F)
                        .texOffs(35, 97).mirror().addBox(-1.375F, -1.12F, -4.733F, 0.5F, 0.61F, 0.6F)
                        .texOffs(40, 97).mirror().addBox(-1.55F, -1.12F, -4.167F, 0.5F, 0.792F, 0.6F)
                        .texOffs(45, 97).mirror().addBox(-1.725F, -1.12F, -3.6F, 0.5F, 0.499F, 0.6F),
                PartPose.offsetAndRotation(0F, -4.5F, 0F, -0.1F, 0F, 0F));
        p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(34, 26).mirror(false).addBox(-0.8F, -0.35F, -4.3F, 1.6F, 0.9F, 4.6F),
                PartPose.offsetAndRotation(0F, -3.25F, -2.4F, 0.067F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(50, 97).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 0.78F, 0.75F)
                        .texOffs(55, 97).mirror(false).addBox(-0.225F, 0.65F, -0.225F, 0.45F, 0.65F, 0.45F),
                PartPose.offsetAndRotation(0.75F, -1.22F, -6.3F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(60, 97).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 0.78F, 0.75F)
                        .texOffs(65, 97).mirror(false).addBox(-0.225F, 0.65F, -0.225F, 0.45F, 0.65F, 0.45F),
                PartPose.offsetAndRotation(-0.75F, -1.22F, -6.3F, 0F, 0F, 0F));
        PartDefinition p_d71 = p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(102, 78).mirror(false).addBox(-1.15F, -0.875F, -0.3F, 2.3F, 1.85F, 1F)
                        .texOffs(111, 78).mirror(false).addBox(-0.75F, -0.525F, -0.65F, 1.5F, 1.05F, 0.6F)
                        .texOffs(118, 78).mirror(false).addBox(-0.18F, -0.525F, -0.75F, 0.36F, 1.05F, 0.3F),
                PartPose.offsetAndRotation(1.7F, -3.35F, -3F, 0F, -0.62F, -0.18F));
        p_d71.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(95, 64).mirror(false).addBox(-0.89F, 0F, -0.64F, 1.78F, 1.33F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.665F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(0, 82).mirror(false).addBox(-1.45F, -0.75F, -0.95F, 2.9F, 1F, 1.9F)
                        .texOffs(11, 82).mirror(false).addBox(-0.85F, -1.25F, -0.4F, 1.9F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(1.7F, -4.225F, -3.1F, 0.12F, -0.62F, -0.28F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(104, 64).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(2.5F, -2.6F, -1.4F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(111, 64).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(2.5F, -1.9F, -0.5F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(118, 64).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(2.5F, -1.2F, 0.4F, 0F, 0.3F, 0F));
        PartDefinition p_d76 = p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(20, 82).mirror().addBox(-1.15F, -0.875F, -0.3F, 2.3F, 1.85F, 1F)
                        .texOffs(29, 82).mirror().addBox(-0.75F, -0.525F, -0.65F, 1.5F, 1.05F, 0.6F)
                        .texOffs(36, 82).mirror().addBox(-0.18F, -0.525F, -0.75F, 0.36F, 1.05F, 0.3F),
                PartPose.offsetAndRotation(-1.7F, -3.35F, -3F, 0F, 0.62F, 0.18F));
        p_d76.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(0, 69).mirror(false).addBox(-0.89F, 0F, -0.64F, 1.78F, 1.33F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.665F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(41, 82).mirror().addBox(-1.45F, -0.75F, -0.95F, 2.9F, 1F, 1.9F)
                        .texOffs(52, 82).mirror().addBox(-0.85F, -1.25F, -0.4F, 1.9F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-1.7F, -4.225F, -3.1F, 0.12F, 0.62F, 0.28F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(9, 69).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-2.5F, -2.6F, -1.4F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(16, 69).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-2.5F, -1.9F, -0.5F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(23, 69).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-2.5F, -1.2F, 0.4F, 0F, -0.3F, 0F));
        PartDefinition p_left_frill = p_head.addOrReplaceChild("left_frill", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.5F, -3F, 0.5F, 0F, 0F, 0.5F));
        p_left_frill.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(101, 40).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(61, 82).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.2F, 0.6F, -0.5F, 0F, 0.05F));
        p_left_frill.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(108, 40).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(66, 82).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 1.1F, -0.85F, 0F, 0.37F));
        p_left_frill.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(115, 40).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(71, 82).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 1F, 1.6F, -1.2F, 0F, 0.69F));
        p_left_frill.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(122, 40).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(76, 82).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.4F, 2.1F, -1.55F, 0F, 1.01F));
        PartDefinition p_right_frill = p_head.addOrReplaceChild("right_frill", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.5F, -3F, 0.5F, 0F, 0F, -0.5F));
        p_right_frill.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(0, 47).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(81, 82).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.2F, 0.6F, -0.5F, 0F, -0.05F));
        p_right_frill.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(7, 47).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(86, 82).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 1.1F, -0.85F, 0F, -0.37F));
        p_right_frill.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(14, 47).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(91, 82).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 1F, 1.6F, -1.2F, 0F, -0.69F));
        p_right_frill.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(21, 47).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(96, 82).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.4F, 2.1F, -1.55F, 0F, -1.01F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(49, 26).mirror(false).addBox(-1.8F, 0F, -2.75F, 3.6F, 1.1F, 3.35F)
                        .texOffs(30, 69).mirror(false).addBox(-1.15F, 0.1F, -5F, 2.3F, 0.902F, 2.5F)
                        .texOffs(43, 69).mirror(false).addBox(-0.69F, 0.77F, -4.5F, 1.38F, 0.495F, 3F)
                        .texOffs(66, 26).mirror(false).addBox(-0.85F, -0.25F, -4.7F, 1.7F, 0.5F, 5F)
                        .texOffs(28, 47).mirror(false).addBox(-0.621F, -0.6F, -4.3F, 1.242F, 0.5F, 3.9F)
                        .texOffs(81, 26).mirror(false).addBox(0.85F, -0.3F, -4.8F, 0.45F, 0.7F, 4.5F)
                        .texOffs(70, 97).mirror(false).addBox(0.6F, -0.75F, -3.4F, 0.5F, 0.85F, 0.6F)
                        .texOffs(75, 97).mirror(false).addBox(0.6F, -0.445F, -2.85F, 0.5F, 0.545F, 0.6F)
                        .texOffs(80, 97).mirror(false).addBox(0.6F, -0.608F, -2.3F, 0.5F, 0.708F, 0.6F)
                        .texOffs(85, 97).mirror(false).addBox(0.6F, -0.346F, -1.75F, 0.5F, 0.446F, 0.6F)
                        .texOffs(94, 26).mirror().addBox(-1.3F, -0.3F, -4.8F, 0.45F, 0.7F, 4.5F)
                        .texOffs(90, 97).mirror().addBox(-1.1F, -0.75F, -3.4F, 0.5F, 0.85F, 0.6F)
                        .texOffs(95, 97).mirror().addBox(-1.1F, -0.445F, -2.85F, 0.5F, 0.545F, 0.6F)
                        .texOffs(100, 97).mirror().addBox(-1.1F, -0.608F, -2.3F, 0.5F, 0.708F, 0.6F)
                        .texOffs(105, 97).mirror().addBox(-1.1F, -0.346F, -1.75F, 0.5F, 0.446F, 0.6F),
                PartPose.offsetAndRotation(0F, -0.8F, -2F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(110, 97).mirror(false).addBox(-0.35F, -0.6F, -0.35F, 0.7F, 0.6F, 0.7F)
                        .texOffs(115, 97).mirror(false).addBox(-0.21F, -1F, -0.21F, 0.42F, 0.5F, 0.42F),
                PartPose.offsetAndRotation(0.6F, 0.1F, -4.5F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(120, 97).mirror(false).addBox(-0.35F, -0.6F, -0.35F, 0.7F, 0.6F, 0.7F)
                        .texOffs(0, 100).mirror(false).addBox(-0.21F, -1F, -0.21F, 0.42F, 0.5F, 0.42F),
                PartPose.offsetAndRotation(-0.6F, 0.1F, -4.5F, 0F, 0F, 0F));
        PartDefinition p_sac = p_head.addOrReplaceChild("sac", CubeListBuilder.create()
                        .texOffs(21, 11).mirror(false).addBox(-1.9F, 0F, -1.7F, 3.8F, 2.4F, 3.2F)
                        .texOffs(41, 47).mirror(false).addBox(-1.4F, 1.8F, -1.3F, 2.8F, 1.4F, 2.4F)
                        .texOffs(54, 69).mirror(false).addBox(-2.4F, 0.5F, -1.1F, 4.8F, 1.4F, 2F)
                        .texOffs(101, 82).mirror(false).addBox(-1.32F, 0.3F, -1.95F, 0.24F, 1.9F, 0.4F)
                        .texOffs(106, 82).mirror(false).addBox(-0.12F, 0.3F, -1.95F, 0.24F, 1.9F, 0.4F)
                        .texOffs(111, 82).mirror(false).addBox(1.08F, 0.3F, -1.95F, 0.24F, 1.9F, 0.4F),
                PartPose.offsetAndRotation(0F, 0.4F, -1.5F, 0F, 0F, 0F));
        p_sac.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(116, 82).mirror(false).addBox(-0.8F, 0F, -0.2F, 1.6F, 1.152F, 0.4F)
                        .texOffs(5, 100).mirror(false).addBox(-0.464F, 0.972F, -0.128F, 0.928F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(2F, 0F, 0.2F, 0.2F, 0F, -0.2F));
        p_sac.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(0, 86).mirror(false).addBox(-0.8F, 0F, -0.2F, 1.6F, 1.152F, 0.4F)
                        .texOffs(10, 100).mirror(false).addBox(-0.464F, 0.972F, -0.128F, 0.928F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(-2F, 0F, 0.2F, 0.2F, 0F, 0.2F));
        PartDefinition p_spine0 = p_body.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(54, 47).mirror(false).addBox(-0.5F, -2F, 0F, 1F, 2.2F, 1.6F)
                        .texOffs(7, 86).mirror(false).addBox(-0.25F, -3.4F, 0.6F, 0.5F, 1.6F, 0.8F),
                PartPose.offsetAndRotation(0F, -8F, 2.3F, -0.4F, 0F, 0F));
        p_spine0.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(12, 86).mirror(false).addBox(-0.35F, -1.054F, -0.35F, 0.7F, 1.122F, 0.7F)
                        .texOffs(15, 100).mirror(false).addBox(-0.252F, -1.462F, -0.252F, 0.504F, 0.51F, 0.504F)
                        .texOffs(20, 100).mirror(false).addBox(-0.126F, -1.7F, -0.126F, 0.252F, 0.34F, 0.252F),
                PartPose.offsetAndRotation(1F, 0.4F, 0.2F, -0.6F, 0F, 0.6F));
        p_spine0.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(17, 86).mirror(false).addBox(-0.35F, -1.054F, -0.35F, 0.7F, 1.122F, 0.7F)
                        .texOffs(25, 100).mirror(false).addBox(-0.252F, -1.462F, -0.252F, 0.504F, 0.51F, 0.504F)
                        .texOffs(30, 100).mirror(false).addBox(-0.126F, -1.7F, -0.126F, 0.252F, 0.34F, 0.252F),
                PartPose.offsetAndRotation(-1F, 0.4F, 0.2F, -0.6F, 0F, -0.6F));
        PartDefinition p_spine1 = p_body.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(61, 47).mirror(false).addBox(-0.5F, -2F, 0F, 1F, 2.2F, 1.6F)
                        .texOffs(22, 86).mirror(false).addBox(-0.25F, -3.4F, 0.6F, 0.5F, 1.6F, 0.8F),
                PartPose.offsetAndRotation(0F, -5.4F, 2.3F, -0.4F, 0F, 0F));
        p_spine1.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(27, 86).mirror(false).addBox(-0.35F, -1.054F, -0.35F, 0.7F, 1.122F, 0.7F)
                        .texOffs(35, 100).mirror(false).addBox(-0.252F, -1.462F, -0.252F, 0.504F, 0.51F, 0.504F)
                        .texOffs(40, 100).mirror(false).addBox(-0.126F, -1.7F, -0.126F, 0.252F, 0.34F, 0.252F),
                PartPose.offsetAndRotation(1F, 0.4F, 0.2F, -0.6F, 0F, 0.6F));
        p_spine1.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(32, 86).mirror(false).addBox(-0.35F, -1.054F, -0.35F, 0.7F, 1.122F, 0.7F)
                        .texOffs(45, 100).mirror(false).addBox(-0.252F, -1.462F, -0.252F, 0.504F, 0.51F, 0.504F)
                        .texOffs(50, 100).mirror(false).addBox(-0.126F, -1.7F, -0.126F, 0.252F, 0.34F, 0.252F),
                PartPose.offsetAndRotation(-1F, 0.4F, 0.2F, -0.6F, 0F, -0.6F));
        PartDefinition p_spine2 = p_body.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(68, 47).mirror(false).addBox(-0.5F, -2F, 0F, 1F, 2.2F, 1.6F)
                        .texOffs(37, 86).mirror(false).addBox(-0.25F, -3.4F, 0.6F, 0.5F, 1.6F, 0.8F),
                PartPose.offsetAndRotation(0F, -2.8F, 2.3F, -0.4F, 0F, 0F));
        p_spine2.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(42, 86).mirror(false).addBox(-0.35F, -1.054F, -0.35F, 0.7F, 1.122F, 0.7F)
                        .texOffs(55, 100).mirror(false).addBox(-0.252F, -1.462F, -0.252F, 0.504F, 0.51F, 0.504F)
                        .texOffs(60, 100).mirror(false).addBox(-0.126F, -1.7F, -0.126F, 0.252F, 0.34F, 0.252F),
                PartPose.offsetAndRotation(1F, 0.4F, 0.2F, -0.6F, 0F, 0.6F));
        p_spine2.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(47, 86).mirror(false).addBox(-0.35F, -1.054F, -0.35F, 0.7F, 1.122F, 0.7F)
                        .texOffs(65, 100).mirror(false).addBox(-0.252F, -1.462F, -0.252F, 0.504F, 0.51F, 0.504F)
                        .texOffs(70, 100).mirror(false).addBox(-0.126F, -1.7F, -0.126F, 0.252F, 0.34F, 0.252F),
                PartPose.offsetAndRotation(-1F, 0.4F, 0.2F, -0.6F, 0F, -0.6F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(38, 11).mirror(false).addBox(-1.3F, -1.3F, 0F, 2.6F, 2.6F, 3.8F)
                        .texOffs(107, 26).mirror(false).addBox(-1.612F, -0.78F, 0.2F, 3.224F, 1.69F, 3.4F)
                        .texOffs(75, 47).mirror(false).addBox(-0.884F, 1.092F, 0.1F, 1.768F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.5F, 0F, 0F));
        p_tail1.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(52, 86).mirror(false).addBox(-0.715F, -0.5F, -0.405F, 1.43F, 0.6F, 1.35F)
                        .texOffs(75, 100).mirror(false).addBox(-0.543F, -0.675F, 0F, 1.087F, 0.25F, 0.972F)
                        .texOffs(82, 100).mirror(false).addBox(-0.2F, -1.51F, 0.067F, 0.4F, 0.91F, 0.54F),
                PartPose.offsetAndRotation(0F, -1.3F, 0.8F, -0.25F, 0F, 0F));
        p_tail1.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(61, 86).mirror(false).addBox(-0.715F, -0.5F, -0.405F, 1.43F, 0.6F, 1.35F)
                        .texOffs(87, 100).mirror(false).addBox(-0.543F, -0.675F, 0F, 1.087F, 0.25F, 0.972F)
                        .texOffs(94, 100).mirror(false).addBox(-0.2F, -1.51F, 0.067F, 0.4F, 0.91F, 0.54F),
                PartPose.offsetAndRotation(0F, -1.3F, 2.8F, -0.25F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(53, 11).mirror(false).addBox(-1.105F, -1.105F, 0F, 2.21F, 2.21F, 3.8F)
                        .texOffs(0, 33).mirror(false).addBox(-1.37F, -0.663F, 0.2F, 2.74F, 1.437F, 3.4F)
                        .texOffs(88, 47).mirror(false).addBox(-0.751F, 0.928F, 0.1F, 1.503F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        p_tail2.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(70, 86).mirror(false).addBox(-0.608F, -0.5F, -0.405F, 1.216F, 0.6F, 1.35F)
                        .texOffs(99, 100).mirror(false).addBox(-0.462F, -0.675F, 0F, 0.924F, 0.25F, 0.972F)
                        .texOffs(104, 100).mirror(false).addBox(-0.17F, -1.373F, 0.067F, 0.34F, 0.773F, 0.54F),
                PartPose.offsetAndRotation(0F, -1.105F, 0.8F, -0.25F, 0F, 0F));
        p_tail2.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(79, 86).mirror(false).addBox(-0.608F, -0.5F, -0.405F, 1.216F, 0.6F, 1.35F)
                        .texOffs(109, 100).mirror(false).addBox(-0.462F, -0.675F, 0F, 0.924F, 0.25F, 0.972F)
                        .texOffs(114, 100).mirror(false).addBox(-0.17F, -1.373F, 0.067F, 0.34F, 0.773F, 0.54F),
                PartPose.offsetAndRotation(0F, -1.105F, 2.8F, -0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(15, 33).mirror(false).addBox(-0.91F, -0.91F, 0F, 1.82F, 1.82F, 3.8F)
                        .texOffs(28, 33).mirror(false).addBox(-1.128F, -0.546F, 0.2F, 2.257F, 1.183F, 3.4F)
                        .texOffs(101, 47).mirror(false).addBox(-0.619F, 0.764F, 0.1F, 1.238F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        p_tail3.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(88, 86).mirror(false).addBox(-0.5F, -0.5F, -0.405F, 1.001F, 0.6F, 1.35F)
                        .texOffs(119, 100).mirror(false).addBox(-0.38F, -0.675F, 0F, 0.761F, 0.25F, 0.972F)
                        .texOffs(124, 100).mirror(false).addBox(-0.14F, -1.237F, 0.067F, 0.28F, 0.637F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.91F, 0.8F, -0.25F, 0F, 0F));
        p_tail3.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(97, 86).mirror(false).addBox(-0.5F, -0.5F, -0.405F, 1.001F, 0.6F, 1.35F)
                        .texOffs(0, 103).mirror(false).addBox(-0.38F, -0.675F, 0F, 0.761F, 0.25F, 0.972F)
                        .texOffs(5, 103).mirror(false).addBox(-0.14F, -1.237F, 0.067F, 0.28F, 0.637F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.91F, 2.8F, -0.25F, 0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(43, 33).mirror(false).addBox(-0.715F, -0.715F, 0F, 1.43F, 1.43F, 3.8F)
                        .texOffs(114, 47).mirror(false).addBox(-0.887F, -0.429F, 0.2F, 1.773F, 0.93F, 3.4F)
                        .texOffs(0, 53).mirror(false).addBox(-0.486F, 0.601F, 0.1F, 0.972F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        p_tail4.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(106, 86).mirror(false).addBox(-0.393F, -0.5F, -0.405F, 0.787F, 0.6F, 1.35F)
                        .texOffs(10, 103).mirror(false).addBox(-0.299F, -0.675F, 0F, 0.598F, 0.25F, 0.972F)
                        .texOffs(15, 103).mirror(false).addBox(-0.11F, -1.101F, 0.067F, 0.22F, 0.501F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.715F, 0.8F, -0.25F, 0F, 0F));
        p_tail4.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(113, 86).mirror(false).addBox(-0.393F, -0.5F, -0.405F, 0.787F, 0.6F, 1.35F)
                        .texOffs(20, 103).mirror(false).addBox(-0.299F, -0.675F, 0F, 0.598F, 0.25F, 0.972F)
                        .texOffs(25, 103).mirror(false).addBox(-0.11F, -1.101F, 0.067F, 0.22F, 0.501F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.715F, 2.8F, -0.25F, 0F, 0F));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(56, 33).mirror(false).addBox(-0.52F, -0.52F, 0F, 1.04F, 1.04F, 3.8F)
                        .texOffs(11, 53).mirror(false).addBox(-0.645F, -0.312F, 0.2F, 1.29F, 0.676F, 3.4F)
                        .texOffs(24, 53).mirror(false).addBox(-0.354F, 0.437F, 0.1F, 0.707F, 0.5F, 3.6F)
                        .texOffs(120, 86).mirror(false).addBox(-0.35F, -0.35F, 3.5F, 0.7F, 0.7F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        p_tail5.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(0, 90).mirror(false).addBox(-0.286F, -0.5F, -0.405F, 0.572F, 0.6F, 1.35F)
                        .texOffs(30, 103).mirror(false).addBox(-0.217F, -0.675F, 0F, 0.435F, 0.25F, 0.972F)
                        .texOffs(35, 103).mirror(false).addBox(-0.08F, -0.964F, 0.067F, 0.16F, 0.364F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.52F, 0.8F, -0.25F, 0F, 0F));
        p_tail5.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(7, 90).mirror(false).addBox(-0.286F, -0.5F, -0.405F, 0.572F, 0.6F, 1.35F)
                        .texOffs(40, 103).mirror(false).addBox(-0.217F, -0.675F, 0F, 0.435F, 0.25F, 0.972F)
                        .texOffs(45, 103).mirror(false).addBox(-0.08F, -0.964F, 0.067F, 0.16F, 0.364F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.52F, 2.8F, -0.25F, 0F, 0F));
        p_body.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(14, 90).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 1.5F, 1F)
                        .texOffs(50, 103).mirror(false).addBox(-0.3F, -0.5F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.9F, -2.6F, -2.9F, 0F, 0F, 0.6F));
        p_body.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(19, 90).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 1.5F, 1F)
                        .texOffs(55, 103).mirror(false).addBox(-0.3F, -0.5F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-0.2F, -4.2F, -2.9F, 0F, 0F, 0.6F));
        p_body.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(24, 90).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 1.5F, 1F)
                        .texOffs(60, 103).mirror(false).addBox(-0.3F, -0.5F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.5F, -5.8F, -2.9F, 0F, 0F, 0.6F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.95F, 15F, 0F, 0F, 0F, 0F));
        PartDefinition p_d112 = p_left_leg.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(68, 11).mirror(false).addBox(-1.522F, 0F, -1.812F, 3.045F, 2.314F, 3.625F)
                        .texOffs(69, 33).mirror(false).addBox(-1.232F, 1.514F, -1.45F, 2.465F, 2.314F, 2.9F)
                        .texOffs(82, 33).mirror(false).addBox(0.87F, 0.2F, -1.305F, 0.87F, 2.34F, 2.61F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.42F, 0F, 0F));
        PartDefinition p_d113 = p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(91, 33).mirror(false).addBox(-1.16F, 0F, -1.232F, 2.32F, 2.055F, 2.465F)
                        .texOffs(35, 53).mirror(false).addBox(-0.87F, 1.255F, -0.87F, 1.74F, 2.055F, 1.74F),
                PartPose.offsetAndRotation(0F, 3.629F, 0F, 1.04F, 0F, 0F));
        PartDefinition p_d114 = p_d113.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(69, 69).mirror(false).addBox(-0.87F, 0F, -0.899F, 1.74F, 1.537F, 1.798F)
                        .texOffs(44, 53).mirror(false).addBox(-0.957F, 0.737F, -1.015F, 1.914F, 1.537F, 2.03F),
                PartPose.offsetAndRotation(0F, 3.11F, 0F, -0.96F, 0F, 0F));
        p_d114.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(55, 53).mirror(false).addBox(-1.522F, 0F, -1.762F, 3.045F, 1.2F, 2.936F)
                        .texOffs(29, 90).mirror(false).addBox(-1.752F, 0.336F, -2.623F, 1.088F, 0.864F, 1.958F)
                        .texOffs(38, 90).mirror(false).addBox(-1.474F, 0.696F, -3.503F, 0.532F, 0.504F, 1.1F)
                        .texOffs(45, 90).mirror(false).addBox(-0.544F, 0.336F, -2.858F, 1.088F, 0.864F, 1.958F)
                        .texOffs(54, 90).mirror(false).addBox(-0.266F, 0.696F, -3.738F, 0.532F, 0.504F, 1.1F)
                        .texOffs(61, 90).mirror(false).addBox(0.664F, 0.336F, -2.623F, 1.088F, 0.864F, 1.958F)
                        .texOffs(70, 90).mirror(false).addBox(0.942F, 0.696F, -3.503F, 0.532F, 0.504F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.074F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.95F, 15F, 0F, 0F, 0F, 0F));
        PartDefinition p_d116 = p_right_leg.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(85, 11).mirror().addBox(-1.522F, 0F, -1.812F, 3.045F, 2.314F, 3.625F)
                        .texOffs(104, 33).mirror().addBox(-1.232F, 1.514F, -1.45F, 2.465F, 2.314F, 2.9F)
                        .texOffs(117, 33).mirror().addBox(-1.74F, 0.2F, -1.305F, 0.87F, 2.34F, 2.61F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.42F, 0F, 0F));
        PartDefinition p_d117 = p_d116.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-1.16F, 0F, -1.232F, 2.32F, 2.055F, 2.465F)
                        .texOffs(70, 53).mirror().addBox(-0.87F, 1.255F, -0.87F, 1.74F, 2.055F, 1.74F),
                PartPose.offsetAndRotation(0F, 3.629F, 0F, 1.04F, 0F, 0F));
        PartDefinition p_d118 = p_d117.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(78, 69).mirror().addBox(-0.87F, 0F, -0.899F, 1.74F, 1.537F, 1.798F)
                        .texOffs(79, 53).mirror().addBox(-0.957F, 0.737F, -1.015F, 1.914F, 1.537F, 2.03F),
                PartPose.offsetAndRotation(0F, 3.11F, 0F, -0.96F, 0F, 0F));
        p_d118.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(90, 53).mirror().addBox(-1.522F, 0F, -1.762F, 3.045F, 1.2F, 2.936F)
                        .texOffs(77, 90).mirror().addBox(-1.752F, 0.336F, -2.623F, 1.088F, 0.864F, 1.958F)
                        .texOffs(86, 90).mirror().addBox(-1.474F, 0.696F, -3.503F, 0.532F, 0.504F, 1.1F)
                        .texOffs(93, 90).mirror().addBox(-0.544F, 0.336F, -2.858F, 1.088F, 0.864F, 1.958F)
                        .texOffs(102, 90).mirror().addBox(-0.266F, 0.696F, -3.738F, 0.532F, 0.504F, 1.1F)
                        .texOffs(109, 90).mirror().addBox(0.664F, 0.336F, -2.623F, 1.088F, 0.864F, 1.958F)
                        .texOffs(118, 90).mirror().addBox(0.942F, 0.696F, -3.503F, 0.532F, 0.504F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.074F, 0F, 0.34F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "brine_spit" -> Style.BREATH;
            case "tail_lash" -> Style.TAIL;
            default -> null;
        };
    }

    @Override
    protected void poseState(ScalekinSpitterEntity e, float age, float walk) {
        if (neck != null) neck.xRot += Mth.sin(age * 0.6662F * 0.5F) * 0.08F * walk + Mth.sin(age * 0.07F) * 0.05F;
        float swell = 1F + Math.max(0F, Mth.sin(age * 0.11F)) * 0.08F;
        if ("brine_spit".equals(e.syncedAttackId()) && BeastAnim.coiling(e)) swell = 1F + 0.45F * BeastAnim.phaseT(e, age, 10F);
        sac.xScale = sac.yScale = sac.zScale = swell;
        leftArm.xRot -= 0.35F; rightArm.xRot -= 0.35F;                    // claws held up in front
    }
}
