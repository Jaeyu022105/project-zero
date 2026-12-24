package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.RiftVineEntity;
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
 * Rift-vine (DESIGN-DOCUMENT §22f, §9), built in {@code tools/mobs/plants.py}: three corrupted vines from a bulb
 * on rift-cracked ground, their magenta veins glowing ({@code rift_vine_glow.png}). The vines writhe all the
 * time, each segment a little behind the one below it; before the lash the tall vine coils back on itself, then
 * it straightens and whips its hooked bud forward.
 */
public class RiftVineModel extends HierarchicalModel<RiftVineEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("rift_vine"), "main");

    final ModelPart root, bulb, bud;
    final ModelPart[] main = new ModelPart[5];
    final ModelPart[][] side = new ModelPart[2][4];

    public RiftVineModel(ModelPart root) {
        this.root = root;
        bulb = root.getChild("base").getChild("bulb");
        ModelPart seg = bulb;
        for (int k = 0; k < main.length; k++) {
            seg = seg.getChild("vine_main_" + k);
            main[k] = seg;
        }
        bud = seg.getChild("bud");
        for (int v = 0; v < 2; v++) {
            seg = bulb;
            for (int k = 0; k < 4; k++) {
                seg = seg.getChild("vine_" + (v + 1) + "_" + k);
                side[v][k] = seg;
            }
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-4.6F, -0.4F, -4.6F, 9.2F, 0.3F, 9.2F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_d0 = p_base.addOrReplaceChild("d0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, 0F, 0F, 0F));
        p_d0.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(23, 88).mirror(false).addBox(-1.547F, -0.952F, -1.416F, 3.094F, 1.587F, 2.832F)
                        .texOffs(55, 197).mirror(false).addBox(-0.928F, -1.429F, -0.85F, 1.702F, 0.794F, 1.699F),
                PartPose.offsetAndRotation(0F, -0.635F, 0F, -0.22F, 0.121F, 0.071F));
        PartDefinition p_d2 = p_base.addOrReplaceChild("d2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.473F, 0F, 0.803F, 0F, 1.257F, 0F));
        p_d2.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(38, 88).mirror(false).addBox(-1.547F, -1.168F, -1.38F, 3.094F, 1.947F, 2.759F)
                        .texOffs(0, 202).mirror(false).addBox(-0.928F, -1.752F, -0.828F, 1.702F, 0.973F, 1.656F),
                PartPose.offsetAndRotation(0F, -0.779F, 0F, -0.22F, -0.235F, -0.008F));
        PartDefinition p_d4 = p_base.addOrReplaceChild("d4", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.528F, 0F, -2.103F, 0F, 2.513F, 0F));
        p_d4.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(0, 95).mirror(false).addBox(-1.291F, -1.153F, -1.338F, 2.581F, 1.921F, 2.675F)
                        .texOffs(9, 202).mirror(false).addBox(-0.774F, -1.729F, -0.803F, 1.42F, 0.961F, 1.605F),
                PartPose.offsetAndRotation(0F, -0.768F, 0F, -0.22F, -0.193F, -0.007F));
        PartDefinition p_d6 = p_base.addOrReplaceChild("d6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.528F, 0F, -2.103F, 0F, 3.77F, 0F));
        p_d6.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(13, 95).mirror(false).addBox(-1.303F, -0.917F, -1.487F, 2.606F, 1.529F, 2.973F)
                        .texOffs(18, 202).mirror(false).addBox(-0.782F, -1.376F, -0.892F, 1.433F, 0.764F, 1.784F),
                PartPose.offsetAndRotation(0F, -0.611F, 0F, -0.22F, -0.243F, -0.068F));
        PartDefinition p_d8 = p_base.addOrReplaceChild("d8", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.473F, 0F, 0.803F, 0F, 5.027F, 0F));
        p_d8.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(26, 95).mirror(false).addBox(-1.251F, -1.055F, -1.367F, 2.502F, 1.759F, 2.734F)
                        .texOffs(27, 202).mirror(false).addBox(-0.751F, -1.583F, -0.82F, 1.376F, 0.879F, 1.64F),
                PartPose.offsetAndRotation(0F, -0.704F, 0F, -0.22F, -0.17F, 0.071F));
        PartDefinition p_d10 = p_base.addOrReplaceChild("d10", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.714F, 0F, 4.697F, 0F, 0.35F, 0F));
        p_d10.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(22, 131).mirror(false).addBox(-1.197F, -0.471F, -1.131F, 2.395F, 0.785F, 2.262F)
                        .texOffs(36, 202).mirror(false).addBox(-0.718F, -0.707F, -0.678F, 1.317F, 0.393F, 1.357F),
                PartPose.offsetAndRotation(0F, -0.314F, 0F, -0.32F, -0.249F, 0.089F));
        PartDefinition p_d12 = p_base.addOrReplaceChild("d12", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.332F, 0F, 2.496F, 0F, 1.048F, 0F));
        p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(39, 95).mirror(false).addBox(-1.457F, -0.959F, -1.252F, 2.913F, 1.598F, 2.504F)
                        .texOffs(45, 202).mirror(false).addBox(-0.874F, -1.438F, -0.751F, 1.602F, 0.799F, 1.503F),
                PartPose.offsetAndRotation(0F, -0.639F, 0F, -0.32F, 0.186F, -0.051F));
        PartDefinition p_d14 = p_base.addOrReplaceChild("d14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.923F, 0F, -0.873F, 0F, 1.746F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(52, 95).mirror(false).addBox(-1.363F, -0.785F, -1.412F, 2.727F, 1.309F, 2.825F)
                        .texOffs(54, 202).mirror(false).addBox(-0.818F, -1.178F, -0.847F, 1.5F, 0.654F, 1.695F),
                PartPose.offsetAndRotation(0F, -0.524F, 0F, -0.32F, -0.148F, 0.106F));
        PartDefinition p_d16 = p_base.addOrReplaceChild("d16", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.21F, 0F, -3.833F, 0F, 2.444F, 0F));
        p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(0, 101).mirror(false).addBox(-1.182F, -0.908F, -1.105F, 2.365F, 1.514F, 2.209F)
                        .texOffs(0, 206).mirror(false).addBox(-0.709F, -1.363F, -0.663F, 1.3F, 0.757F, 1.326F),
                PartPose.offsetAndRotation(0F, -0.606F, 0F, -0.32F, -0.101F, -0.033F));
        PartDefinition p_d18 = p_base.addOrReplaceChild("d18", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.005F, 0F, -5F, 0F, 3.143F, 0F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(35, 131).mirror(false).addBox(-1.126F, -0.436F, -1.304F, 2.252F, 0.727F, 2.608F)
                        .texOffs(9, 206).mirror(false).addBox(-0.676F, -0.654F, -0.783F, 1.239F, 0.363F, 1.565F),
                PartPose.offsetAndRotation(0F, -0.291F, 0F, -0.32F, -0.099F, 0.025F));
        PartDefinition p_d20 = p_base.addOrReplaceChild("d20", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.218F, 0F, -3.827F, 0F, 3.841F, 0F));
        p_d20.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(48, 131).mirror(false).addBox(-1.291F, -0.592F, -1.168F, 2.582F, 0.986F, 2.337F)
                        .texOffs(18, 206).mirror(false).addBox(-0.775F, -0.887F, -0.701F, 1.42F, 0.493F, 1.402F),
                PartPose.offsetAndRotation(0F, -0.394F, 0F, -0.32F, -0.095F, 0.076F));
        PartDefinition p_d22 = p_base.addOrReplaceChild("d22", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.925F, 0F, -0.864F, 0F, 4.539F, 0F));
        p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(13, 101).mirror(false).addBox(-1.461F, -0.673F, -1.059F, 2.923F, 1.122F, 2.117F)
                        .texOffs(27, 206).mirror(false).addBox(-0.877F, -1.01F, -0.635F, 1.608F, 0.561F, 1.27F),
                PartPose.offsetAndRotation(0F, -0.449F, 0F, -0.32F, 0.102F, -0.106F));
        PartDefinition p_d24 = p_base.addOrReplaceChild("d24", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.328F, 0F, 2.504F, 0F, 5.237F, 0F));
        p_d24.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(26, 101).mirror(false).addBox(-1.397F, -0.826F, -1.187F, 2.794F, 1.377F, 2.375F)
                        .texOffs(36, 206).mirror(false).addBox(-0.838F, -1.24F, -0.712F, 1.536F, 0.689F, 1.425F),
                PartPose.offsetAndRotation(0F, -0.551F, 0F, -0.32F, 0.172F, -0.116F));
        PartDefinition p_d26 = p_base.addOrReplaceChild("d26", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.706F, 0F, 4.7F, 0F, 5.935F, 0F));
        p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(39, 101).mirror(false).addBox(-1.187F, -0.729F, -1.408F, 2.375F, 1.215F, 2.816F)
                        .texOffs(45, 206).mirror(false).addBox(-0.712F, -1.093F, -0.845F, 1.306F, 0.607F, 1.69F),
                PartPose.offsetAndRotation(0F, -0.486F, 0F, -0.32F, -0.245F, -0.109F));
        PartDefinition p_d28 = p_base.addOrReplaceChild("d28", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.445F, 0F, 5.277F, 0F, 0.7F, 0F));
        p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(54, 206).mirror(false).addBox(-1.063F, -0.377F, -0.865F, 2.127F, 0.628F, 1.729F)
                        .texOffs(0, 210).mirror(false).addBox(-0.638F, -0.565F, -0.519F, 1.17F, 0.314F, 1.038F),
                PartPose.offsetAndRotation(0F, -0.251F, 0F, -0.42F, 0.128F, 0.103F));
        PartDefinition p_d30 = p_base.addOrReplaceChild("d30", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.593F, 0F, 2.036F, 0F, 1.271F, 0F));
        p_d30.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(9, 210).mirror(false).addBox(-0.852F, -0.443F, -0.976F, 1.705F, 0.738F, 1.952F)
                        .texOffs(18, 210).mirror(false).addBox(-0.511F, -0.665F, -0.585F, 0.938F, 0.369F, 1.171F),
                PartPose.offsetAndRotation(0F, -0.295F, 0F, -0.42F, 0.012F, 0.066F));
        PartDefinition p_d32 = p_base.addOrReplaceChild("d32", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.647F, 0F, -1.851F, 0F, 1.842F, 0F));
        p_d32.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(0, 137).mirror(false).addBox(-1.064F, -0.629F, -0.795F, 2.129F, 1.048F, 1.59F)
                        .texOffs(10, 254).mirror(false).addBox(-0.639F, -0.943F, -0.477F, 1.171F, 0.524F, 0.954F),
                PartPose.offsetAndRotation(0F, -0.419F, 0F, -0.42F, 0.18F, -0.111F));
        PartDefinition p_d34 = p_base.addOrReplaceChild("d34", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.591F, 0F, -5.151F, 0F, 2.414F, 0F));
        p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(11, 137).mirror(false).addBox(-0.911F, -0.437F, -1.024F, 1.822F, 0.729F, 2.048F)
                        .texOffs(25, 210).mirror(false).addBox(-0.547F, -0.656F, -0.614F, 1.002F, 0.364F, 1.229F),
                PartPose.offsetAndRotation(0F, -0.291F, 0F, -0.42F, 0.055F, 0.1F));
        PartDefinition p_d36 = p_base.addOrReplaceChild("d36", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.077F, 0F, -6.815F, 0F, 2.985F, 0F));
        p_d36.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(34, 210).mirror(false).addBox(-0.87F, -0.523F, -0.792F, 1.74F, 0.872F, 1.583F)
                        .texOffs(17, 254).mirror(false).addBox(-0.522F, -0.784F, -0.475F, 0.957F, 0.436F, 0.95F),
                PartPose.offsetAndRotation(0F, -0.349F, 0F, -0.42F, -0.094F, -0.044F));
        PartDefinition p_d38 = p_base.addOrReplaceChild("d38", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.778F, 0F, -6.316F, 0F, 3.556F, 0F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(43, 210).mirror(false).addBox(-0.866F, -0.357F, -0.783F, 1.732F, 0.594F, 1.567F)
                        .texOffs(22, 254).mirror(false).addBox(-0.52F, -0.535F, -0.47F, 0.952F, 0.297F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.238F, 0F, -0.42F, 0.095F, 0.119F));
        PartDefinition p_d40 = p_base.addOrReplaceChild("d40", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.752F, 0F, -3.811F, 0F, 4.127F, 0F));
        p_d40.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(22, 137).mirror(false).addBox(-0.885F, -0.708F, -0.933F, 1.77F, 1.181F, 1.867F)
                        .texOffs(52, 210).mirror(false).addBox(-0.531F, -1.063F, -0.56F, 0.974F, 0.59F, 1.12F),
                PartPose.offsetAndRotation(0F, -0.472F, 0F, -0.42F, 0.017F, -0.023F));
        PartDefinition p_d42 = p_base.addOrReplaceChild("d42", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.899F, 0F, -0.097F, 0F, 4.698F, 0F));
        p_d42.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(52, 101).mirror(false).addBox(-0.839F, -0.641F, -1.022F, 1.678F, 1.068F, 2.044F)
                        .texOffs(0, 214).mirror(false).addBox(-0.503F, -0.962F, -0.613F, 0.923F, 0.534F, 1.226F),
                PartPose.offsetAndRotation(0F, -0.427F, 0F, -0.42F, -0.022F, -0.019F));
        PartDefinition p_d44 = p_base.addOrReplaceChild("d44", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.856F, 0F, 3.649F, 0F, 5.27F, 0F));
        p_d44.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(7, 214).mirror(false).addBox(-0.858F, -0.308F, -0.971F, 1.716F, 0.513F, 1.942F)
                        .texOffs(16, 214).mirror(false).addBox(-0.515F, -0.462F, -0.583F, 0.944F, 0.256F, 1.165F),
                PartPose.offsetAndRotation(0F, -0.205F, 0F, -0.42F, -0.003F, 0.081F));
        PartDefinition p_d46 = p_base.addOrReplaceChild("d46", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.954F, 0F, 6.236F, 0F, 5.841F, 0F));
        p_d46.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(31, 137).mirror(false).addBox(-0.852F, -0.693F, -0.89F, 1.704F, 1.155F, 1.779F)
                        .texOffs(23, 214).mirror(false).addBox(-0.511F, -1.039F, -0.534F, 0.937F, 0.577F, 1.067F),
                PartPose.offsetAndRotation(0F, -0.462F, 0F, -0.42F, 0.065F, 0.069F));
        PartDefinition p_d48 = p_base.addOrReplaceChild("d48", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.886F, 0F, 6.843F, 0F, 6.412F, 0F));
        p_d48.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(40, 137).mirror(false).addBox(-0.94F, -0.357F, -1.045F, 1.879F, 0.594F, 2.09F)
                        .texOffs(30, 214).mirror(false).addBox(-0.564F, -0.535F, -0.627F, 1.034F, 0.297F, 1.254F),
                PartPose.offsetAndRotation(0F, -0.238F, 0F, -0.42F, 0.172F, -0.049F));
        PartDefinition p_bulb = p_base.addOrReplaceChild("bulb", CubeListBuilder.create()
                        .texOffs(0, 107).mirror(false).addBox(-3F, -1.2F, -1.35F, 6F, 1.6F, 2.7F)
                        .texOffs(46, 24).mirror(false).addBox(-1.35F, -1.2F, -3F, 2.7F, 1.6F, 6F)
                        .texOffs(33, 34).mirror(false).addBox(-2.28F, -1.2F, -2.28F, 4.56F, 1.6F, 4.56F)
                        .texOffs(0, 43).mirror(false).addBox(-3.6F, -3.2F, -1.62F, 7.2F, 2.2F, 3.24F)
                        .texOffs(0, 12).mirror(false).addBox(-1.62F, -3.2F, -3.6F, 3.24F, 2.2F, 7.2F)
                        .texOffs(25, 12).mirror(false).addBox(-2.736F, -3.2F, -2.736F, 5.472F, 2.2F, 5.472F)
                        .texOffs(19, 107).mirror(false).addBox(-3.1F, -4.6F, -1.395F, 6.2F, 1.6F, 2.79F)
                        .texOffs(0, 24).mirror(false).addBox(-1.395F, -4.6F, -3.1F, 2.79F, 1.6F, 6.2F)
                        .texOffs(25, 43).mirror(false).addBox(-2.356F, -4.6F, -2.356F, 4.712F, 1.6F, 4.712F)
                        .texOffs(0, 142).mirror(false).addBox(-2.2F, -5.6F, -0.99F, 4.4F, 1.2F, 1.98F)
                        .texOffs(46, 43).mirror(false).addBox(-0.99F, -5.6F, -2.2F, 1.98F, 1.2F, 4.4F)
                        .texOffs(29, 59).mirror(false).addBox(-1.672F, -5.6F, -1.672F, 3.344F, 1.2F, 3.344F)
                        .texOffs(21, 24).mirror(false).addBox(-2.7F, -4.2F, -2.7F, 5.4F, 2.6F, 5.4F),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        PartDefinition p_d50 = p_bulb.addOrReplaceChild("d50", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.2F, 3.4F, 0F, 0F, 0F));
        PartDefinition p_d51 = p_d50.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(15, 142).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d52 = p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(24, 142).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(39, 214).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d54 = p_bulb.addOrReplaceChild("d54", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.185F, -0.2F, 2.605F, 0F, 0.698F, 0F));
        PartDefinition p_d55 = p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(31, 142).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d56 = p_d55.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(40, 142).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d56.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(44, 214).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d58 = p_bulb.addOrReplaceChild("d58", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.348F, -0.2F, 0.59F, 0F, 1.396F, 0F));
        PartDefinition p_d59 = p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(47, 142).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d60 = p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(56, 142).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d60.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(49, 214).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d62 = p_bulb.addOrReplaceChild("d62", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.944F, -0.2F, -1.7F, 0F, 2.094F, 0F));
        PartDefinition p_d63 = p_d62.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(0, 147).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d64 = p_d63.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(9, 147).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(54, 214).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d66 = p_bulb.addOrReplaceChild("d66", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.163F, -0.2F, -3.195F, 0F, 2.793F, 0F));
        PartDefinition p_d67 = p_d66.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(16, 147).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d68 = p_d67.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(25, 147).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d68.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(59, 214).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d70 = p_bulb.addOrReplaceChild("d70", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.163F, -0.2F, -3.195F, 0F, 3.491F, 0F));
        PartDefinition p_d71 = p_d70.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(32, 147).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d72 = p_d71.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(41, 147).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d72.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(0, 218).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d74 = p_bulb.addOrReplaceChild("d74", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.944F, -0.2F, -1.7F, 0F, 4.189F, 0F));
        PartDefinition p_d75 = p_d74.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(48, 147).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d76 = p_d75.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(57, 147).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d76.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(5, 218).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d78 = p_bulb.addOrReplaceChild("d78", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.348F, -0.2F, 0.59F, 0F, 4.887F, 0F));
        PartDefinition p_d79 = p_d78.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(0, 152).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d80 = p_d79.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(9, 152).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d80.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(10, 218).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d82 = p_bulb.addOrReplaceChild("d82", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.185F, -0.2F, 2.605F, 0F, 5.585F, 0F));
        PartDefinition p_d83 = p_d82.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(16, 152).mirror(false).addBox(-1.1F, -2.6F, -0.3F, 2.2F, 2.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_d84 = p_d83.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(25, 152).mirror(false).addBox(-0.9F, -2F, -0.25F, 1.8F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, 0.42F, 0F, 0F));
        p_d84.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(15, 218).mirror(false).addBox(-0.35F, -1.5F, -0.2F, 0.7F, 1.6F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_d86 = p_bulb.addOrReplaceChild("d86", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.168F, 0.4F, 2.763F, 0F, 0.4F, 0F));
        PartDefinition p_d87 = p_d86.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(46, 59).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(32, 152).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d88 = p_d87.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(41, 152).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(50, 152).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(0, 157).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(20, 218).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(27, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_d90 = p_bulb.addOrReplaceChild("d90", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.889F, 0.4F, 0.809F, 0F, 1.298F, 0F));
        PartDefinition p_d91 = p_d90.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(0, 67).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(9, 157).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d92 = p_d91.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(18, 157).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(27, 157).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d92.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(36, 157).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(27, 218).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(32, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_d94 = p_bulb.addOrReplaceChild("d94", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.434F, 0.4F, -1.754F, 0F, 2.195F, 0F));
        PartDefinition p_d95 = p_d94.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(13, 67).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(45, 157).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d96 = p_d95.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(54, 157).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(0, 162).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d96.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(9, 162).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(34, 218).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(37, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_d98 = p_bulb.addOrReplaceChild("d98", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.146F, 0.4F, -2.996F, 0F, 3.093F, 0F));
        PartDefinition p_d99 = p_d98.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(26, 67).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(18, 162).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d100 = p_d99.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(27, 162).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(36, 162).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d100.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(45, 162).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(41, 218).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(42, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_d102 = p_bulb.addOrReplaceChild("d102", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.251F, 0.4F, -1.983F, 0F, 3.99F, 0F));
        PartDefinition p_d103 = p_d102.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(39, 67).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(54, 162).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d104 = p_d103.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(0, 167).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(9, 167).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d104.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(18, 167).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(48, 218).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(47, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_d106 = p_bulb.addOrReplaceChild("d106", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.954F, 0.4F, 0.524F, 0F, 4.888F, 0F));
        PartDefinition p_d107 = p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(52, 67).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(27, 167).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d108 = p_d107.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(36, 167).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(45, 167).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(54, 167).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(55, 218).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(52, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_d110 = p_bulb.addOrReplaceChild("d110", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.432F, 0.4F, 2.636F, 0F, 5.786F, 0F));
        PartDefinition p_d111 = p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(0, 74).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.1F)
                        .texOffs(0, 172).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.38F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_d112 = p_d111.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(9, 172).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(18, 172).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.8F, -0.25F, 0.25F, 0F));
        p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(27, 172).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 2.1F)
                        .texOffs(0, 222).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.53F)
                        .texOffs(57, 254).mirror(false).addBox(-0.2F, -0.2F, 1.6F, 0.4F, 0.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.2F, -0.25F, 0F));
        PartDefinition p_vine_main_0 = p_bulb.addOrReplaceChild("vine_main_0", CubeListBuilder.create()
                        .texOffs(0, 51).mirror(false).addBox(-1.196F, -3.9F, -0.538F, 2.392F, 4.2F, 1.076F)
                        .texOffs(0, 34).mirror(false).addBox(-0.538F, -3.9F, -1.196F, 1.076F, 4.2F, 2.392F)
                        .texOffs(11, 51).mirror(false).addBox(-0.909F, -3.9F, -0.909F, 1.818F, 4.2F, 1.818F)
                        .texOffs(7, 222).mirror(false).addBox(-1.456F, -2.128F, -0.655F, 2.912F, 0.7F, 1.31F)
                        .texOffs(36, 172).mirror(false).addBox(-0.655F, -2.128F, -1.456F, 1.31F, 0.7F, 2.912F)
                        .texOffs(47, 172).mirror(false).addBox(-1.107F, -2.128F, -1.107F, 2.213F, 0.7F, 2.213F),
                PartPose.offsetAndRotation(0F, -5F, -0.5F, -0.08F, 0F, 0.05F));
        p_vine_main_0.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(40, 107).mirror(false).addBox(-0.468F, -3.8F, -0.468F, 0.936F, 3.8F, 0.936F),
                PartPose.offsetAndRotation(1.092F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_main_0.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(45, 107).mirror(false).addBox(-0.468F, -3.8F, -0.468F, 0.936F, 3.8F, 0.936F),
                PartPose.offsetAndRotation(-1.092F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_main_0.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(60, 172).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.466F, -3.23F, 1.102F, 0F, 0.4F, 0.06F));
        p_vine_main_0.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(0, 177).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.716F, -3.23F, -0.958F, 0F, 2.5F, 0.06F));
        p_vine_main_0.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(5, 177).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(-1.188F, -3.23F, -0.134F, 0F, 4.6F, 0.06F));
        PartDefinition p_d119 = p_vine_main_0.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(0, 258).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(5, 258).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(1.043F, -1.9F, 0.531F, -1F, 1.1F, 0F));
        p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(10, 258).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d121 = p_vine_main_0.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(15, 258).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(18, 222).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(25, 222).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.851F, -1.9F, -0.598F, -0.85F, 4.1F, 0F));
        p_d121.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(22, 258).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(29, 258).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_vine_main_1 = p_vine_main_0.addOrReplaceChild("vine_main_1", CubeListBuilder.create()
                        .texOffs(13, 74).mirror(false).addBox(-1.081F, -3.9F, -0.486F, 2.162F, 4.2F, 0.973F)
                        .texOffs(11, 34).mirror(false).addBox(-0.486F, -3.9F, -1.081F, 0.973F, 4.2F, 2.162F)
                        .texOffs(20, 51).mirror(false).addBox(-0.822F, -3.9F, -0.822F, 1.643F, 4.2F, 1.643F)
                        .texOffs(30, 222).mirror(false).addBox(-1.316F, -2.128F, -0.592F, 2.632F, 0.7F, 1.184F)
                        .texOffs(10, 177).mirror(false).addBox(-0.592F, -2.128F, -1.316F, 1.184F, 0.7F, 2.632F)
                        .texOffs(21, 177).mirror(false).addBox(-1F, -2.128F, -1F, 2F, 0.7F, 2F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_vine_main_1.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(50, 107).mirror(false).addBox(-0.423F, -3.8F, -0.423F, 0.846F, 3.8F, 0.846F),
                PartPose.offsetAndRotation(0.987F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_main_1.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(55, 107).mirror(false).addBox(-0.423F, -3.8F, -0.423F, 0.846F, 3.8F, 0.846F),
                PartPose.offsetAndRotation(-0.987F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_main_1.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(34, 177).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.421F, -3.23F, 0.996F, 0F, 0.4F, 0.06F));
        p_vine_main_1.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(39, 177).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.647F, -3.23F, -0.866F, 0F, 2.5F, 0.06F));
        p_vine_main_1.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(44, 177).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(-1.074F, -3.23F, -0.121F, 0F, 4.6F, 0.06F));
        PartDefinition p_d128 = p_vine_main_1.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(34, 258).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(39, 258).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(-0.27F, -1.9F, -1.022F, -1F, 3.4F, 0F));
        p_d128.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(44, 258).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d130 = p_vine_main_1.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(49, 258).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(41, 222).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(48, 222).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0.11F, -1.9F, 0.934F, -0.85F, 6.4F, 0F));
        p_d130.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(56, 258).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(0, 261).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d132 = p_vine_main_1.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(53, 222).mirror(false).addBox(-0.22F, -1F, -0.22F, 0.44F, 1.1F, 0.44F),
                PartPose.offsetAndRotation(-0.924F, -2.66F, 0.175F, -1F, 4.9F, 0F));
        PartDefinition p_d133 = p_d132.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(5, 261).mirror(false).addBox(-0.22F, -0.9F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.95F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d134 = p_d133.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(10, 261).mirror(false).addBox(-0.22F, -0.8F, -0.22F, 0.44F, 0.9F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.85F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d135 = p_d134.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(15, 261).mirror(false).addBox(-0.22F, -0.7F, -0.22F, 0.44F, 0.8F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.75F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d136 = p_d135.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(20, 261).mirror(false).addBox(-0.22F, -0.6F, -0.22F, 0.44F, 0.7F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.65F, 0F, 0.85F, 0F, 0.1F));
        p_d136.addOrReplaceChild("d137", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_vine_main_2 = p_vine_main_1.addOrReplaceChild("vine_main_2", CubeListBuilder.create()
                        .texOffs(22, 74).mirror(false).addBox(-0.966F, -3.9F, -0.435F, 1.932F, 4.2F, 0.869F)
                        .texOffs(29, 51).mirror(false).addBox(-0.435F, -3.9F, -0.966F, 0.869F, 4.2F, 1.932F)
                        .texOffs(36, 51).mirror(false).addBox(-0.734F, -3.9F, -0.734F, 1.468F, 4.2F, 1.468F)
                        .texOffs(0, 226).mirror(false).addBox(-1.176F, -2.128F, -0.529F, 2.352F, 0.7F, 1.058F)
                        .texOffs(49, 177).mirror(false).addBox(-0.529F, -2.128F, -1.176F, 1.058F, 0.7F, 2.352F)
                        .texOffs(11, 226).mirror(false).addBox(-0.894F, -2.128F, -0.894F, 1.788F, 0.7F, 1.788F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_vine_main_2.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(60, 107).mirror(false).addBox(-0.378F, -3.8F, -0.378F, 0.756F, 3.8F, 0.756F),
                PartPose.offsetAndRotation(0.882F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_main_2.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(0, 113).mirror(false).addBox(-0.378F, -3.8F, -0.378F, 0.756F, 3.8F, 0.756F),
                PartPose.offsetAndRotation(-0.882F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_main_2.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(60, 177).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.376F, -3.23F, 0.89F, 0F, 0.4F, 0.06F));
        p_vine_main_2.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(0, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.578F, -3.23F, -0.774F, 0F, 2.5F, 0.06F));
        p_vine_main_2.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(5, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(-0.96F, -3.23F, -0.108F, 0F, 4.6F, 0.06F));
        PartDefinition p_d143 = p_vine_main_2.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(25, 261).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(30, 261).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(-0.52F, -1.9F, 0.789F, -1F, 5.7F, 0F));
        p_d143.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(35, 261).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d145 = p_vine_main_2.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(40, 261).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(20, 226).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(27, 226).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0.557F, -1.9F, -0.629F, -0.85F, 8.7F, 0F));
        p_d145.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(47, 261).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(54, 261).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_vine_main_3 = p_vine_main_2.addOrReplaceChild("vine_main_3", CubeListBuilder.create()
                        .texOffs(29, 74).mirror(false).addBox(-0.851F, -3.9F, -0.383F, 1.702F, 4.2F, 0.766F)
                        .texOffs(45, 51).mirror(false).addBox(-0.383F, -3.9F, -0.851F, 0.766F, 4.2F, 1.702F)
                        .texOffs(52, 51).mirror(false).addBox(-0.647F, -3.9F, -0.647F, 1.294F, 4.2F, 1.294F)
                        .texOffs(0, 264).mirror(false).addBox(-1.036F, -2.128F, -0.466F, 2.072F, 0.7F, 0.932F)
                        .texOffs(10, 182).mirror(false).addBox(-0.466F, -2.128F, -1.036F, 0.932F, 0.7F, 2.072F)
                        .texOffs(32, 226).mirror(false).addBox(-0.787F, -2.128F, -0.787F, 1.575F, 0.7F, 1.575F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_vine_main_3.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(5, 113).mirror(false).addBox(-0.333F, -3.8F, -0.333F, 0.666F, 3.8F, 0.666F),
                PartPose.offsetAndRotation(0.777F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_main_3.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(10, 113).mirror(false).addBox(-0.333F, -3.8F, -0.333F, 0.666F, 3.8F, 0.666F),
                PartPose.offsetAndRotation(-0.777F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_main_3.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(19, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.331F, -3.23F, 0.784F, 0F, 0.4F, 0.06F));
        p_vine_main_3.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(24, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.509F, -3.23F, -0.682F, 0F, 2.5F, 0.06F));
        p_vine_main_3.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(29, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(-0.846F, -3.23F, -0.095F, 0F, 4.6F, 0.06F));
        PartDefinition p_d152 = p_vine_main_3.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(9, 264).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(14, 264).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(0.824F, -1.9F, -0.121F, -1F, 8F, 0F));
        p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(19, 264).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d154 = p_vine_main_3.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(24, 264).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(41, 226).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(48, 226).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.74F, -1.9F, 0.003F, -0.85F, 11F, 0F));
        p_d154.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(31, 264).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(38, 264).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d156 = p_vine_main_3.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(53, 226).mirror(false).addBox(-0.22F, -1F, -0.22F, 0.44F, 1.1F, 0.44F),
                PartPose.offsetAndRotation(-0.056F, -2.66F, -0.738F, -1F, 9.5F, 0F));
        PartDefinition p_d157 = p_d156.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(43, 264).mirror(false).addBox(-0.22F, -0.9F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.95F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d158 = p_d157.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(48, 264).mirror(false).addBox(-0.22F, -0.8F, -0.22F, 0.44F, 0.9F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.85F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d159 = p_d158.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(53, 264).mirror(false).addBox(-0.22F, -0.7F, -0.22F, 0.44F, 0.8F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.75F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d160 = p_d159.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(58, 264).mirror(false).addBox(-0.22F, -0.6F, -0.22F, 0.44F, 0.7F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.65F, 0F, 0.85F, 0F, 0.1F));
        p_d160.addOrReplaceChild("d161", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_vine_main_4 = p_vine_main_3.addOrReplaceChild("vine_main_4", CubeListBuilder.create()
                        .texOffs(36, 74).mirror(false).addBox(-0.736F, -3.9F, -0.331F, 1.472F, 4.2F, 0.662F)
                        .texOffs(0, 59).mirror(false).addBox(-0.331F, -3.9F, -0.736F, 0.662F, 4.2F, 1.472F)
                        .texOffs(7, 59).mirror(false).addBox(-0.559F, -3.9F, -0.559F, 1.119F, 4.2F, 1.119F)
                        .texOffs(0, 267).mirror(false).addBox(-0.896F, -2.128F, -0.403F, 1.792F, 0.7F, 0.806F)
                        .texOffs(58, 226).mirror(false).addBox(-0.403F, -2.128F, -0.896F, 0.806F, 0.7F, 1.792F)
                        .texOffs(0, 230).mirror(false).addBox(-0.681F, -2.128F, -0.681F, 1.362F, 0.7F, 1.362F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_vine_main_4.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(15, 113).mirror(false).addBox(-0.288F, -3.8F, -0.288F, 0.576F, 3.8F, 0.576F),
                PartPose.offsetAndRotation(0.672F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_main_4.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(20, 113).mirror(false).addBox(-0.288F, -3.8F, -0.288F, 0.576F, 3.8F, 0.576F),
                PartPose.offsetAndRotation(-0.672F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_main_4.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(34, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.287F, -3.23F, 0.678F, 0F, 0.4F, 0.06F));
        p_vine_main_4.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(39, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(0.44F, -3.23F, -0.59F, 0F, 2.5F, 0.06F));
        p_vine_main_4.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(44, 182).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.47F, 0.25F),
                PartPose.offsetAndRotation(-0.731F, -3.23F, -0.083F, 0F, 4.6F, 0.06F));
        PartDefinition p_d167 = p_vine_main_4.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(7, 267).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(12, 267).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(-0.553F, -1.9F, -0.461F, -1F, 10.3F, 0F));
        p_d167.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(17, 267).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d169 = p_vine_main_4.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(22, 267).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(9, 230).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(16, 230).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0.429F, -1.9F, 0.475F, -0.85F, 13.3F, 0F));
        p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(29, 267).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(36, 267).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_bud = p_vine_main_4.addOrReplaceChild("bud", CubeListBuilder.create()
                        .texOffs(43, 74).mirror(false).addBox(-1.6F, -3.4F, -0.72F, 3.2F, 3.4F, 1.44F)
                        .texOffs(20, 34).mirror(false).addBox(-0.72F, -3.4F, -1.6F, 1.44F, 3.4F, 3.2F)
                        .texOffs(16, 59).mirror(false).addBox(-1.216F, -3.4F, -1.216F, 2.432F, 3.4F, 2.432F)
                        .texOffs(21, 230).mirror(false).addBox(-1.9F, -1F, -0.855F, 3.8F, 0.9F, 1.71F)
                        .texOffs(25, 113).mirror(false).addBox(-0.855F, -1F, -1.9F, 1.71F, 0.9F, 3.8F)
                        .texOffs(49, 182).mirror(false).addBox(-1.444F, -1F, -1.444F, 2.888F, 0.9F, 2.888F)
                        .texOffs(0, 187).mirror(false).addBox(-1.05F, -3F, -1.75F, 2.1F, 2.1F, 0.5F)
                        .texOffs(34, 230).mirror(false).addBox(-0.3F, -2.8F, -1.9F, 0.6F, 1.7F, 0.3F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_bud.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(39, 230).mirror(false).addBox(-0.6F, -0.6F, -0.5F, 1.2F, 1.2F, 1F),
                PartPose.offsetAndRotation(1.2F, -3F, -1.7F, 0F, -0.4F, 0.5F));
        p_bud.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(46, 230).mirror(false).addBox(-0.6F, -0.6F, -0.5F, 1.2F, 1.2F, 1F),
                PartPose.offsetAndRotation(1.2F, -1F, -1.7F, 0F, -0.4F, -0.4F));
        PartDefinition p_d173 = p_bud.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(53, 230).mirror(false).addBox(-0.4F, -0.99F, -0.4F, 0.8F, 1.1F, 0.8F)
                        .texOffs(41, 267).mirror(false).addBox(-0.264F, -1.65F, -0.264F, 0.528F, 0.77F, 0.528F),
                PartPose.offsetAndRotation(1.5F, -2F, 0.2F, -0.2F, 0F, 1F));
        p_d173.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(46, 267).mirror(false).addBox(-0.136F, -0.748F, -0.136F, 0.272F, 0.748F, 0.272F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        p_bud.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(58, 230).mirror(false).addBox(-0.6F, -0.6F, -0.5F, 1.2F, 1.2F, 1F),
                PartPose.offsetAndRotation(-1.2F, -3F, -1.7F, 0F, 0.4F, -0.5F));
        p_bud.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(0, 234).mirror(false).addBox(-0.6F, -0.6F, -0.5F, 1.2F, 1.2F, 1F),
                PartPose.offsetAndRotation(-1.2F, -1F, -1.7F, 0F, 0.4F, 0.4F));
        PartDefinition p_d177 = p_bud.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(7, 234).mirror(false).addBox(-0.4F, -0.99F, -0.4F, 0.8F, 1.1F, 0.8F)
                        .texOffs(51, 267).mirror(false).addBox(-0.264F, -1.65F, -0.264F, 0.528F, 0.77F, 0.528F),
                PartPose.offsetAndRotation(-1.5F, -2F, 0.2F, -0.2F, 0F, -1F));
        p_d177.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(56, 267).mirror(false).addBox(-0.136F, -0.748F, -0.136F, 0.272F, 0.748F, 0.272F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d179 = p_bud.addOrReplaceChild("d179", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.4F, 1.4F, 0.7F, 0F, 0F));
        PartDefinition p_d180 = p_d179.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(0, 270).mirror(false).addBox(-0.54F, 0F, -0.2F, 1.08F, 0.66F, 0.4F)
                        .texOffs(7, 270).mirror(false).addBox(-0.75F, 0.396F, -0.22F, 1.5F, 0.968F, 0.44F)
                        .texOffs(12, 234).mirror(false).addBox(-0.105F, 0F, 0.12F, 0.21F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d180.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(14, 270).mirror(false).addBox(-0.54F, 0F, -0.18F, 1.08F, 0.572F, 0.38F)
                        .texOffs(21, 270).mirror(false).addBox(-0.24F, 0.44F, -0.15F, 0.48F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.276F, 0F, -0.4F, 0F, 0F));
        PartDefinition p_d182 = p_bud.addOrReplaceChild("d182", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.212F, -0.4F, 0.7F, 0.7F, 1.047F, 0F));
        PartDefinition p_d183 = p_d182.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(26, 270).mirror(false).addBox(-0.54F, 0F, -0.2F, 1.08F, 0.66F, 0.4F)
                        .texOffs(33, 270).mirror(false).addBox(-0.75F, 0.396F, -0.22F, 1.5F, 0.968F, 0.44F)
                        .texOffs(17, 234).mirror(false).addBox(-0.105F, 0F, 0.12F, 0.21F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d183.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(40, 270).mirror(false).addBox(-0.54F, 0F, -0.18F, 1.08F, 0.572F, 0.38F)
                        .texOffs(47, 270).mirror(false).addBox(-0.24F, 0.44F, -0.15F, 0.48F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.276F, 0F, -0.4F, 0F, 0F));
        PartDefinition p_d185 = p_bud.addOrReplaceChild("d185", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.212F, -0.4F, -0.7F, 0.7F, 2.094F, 0F));
        PartDefinition p_d186 = p_d185.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(52, 270).mirror(false).addBox(-0.54F, 0F, -0.2F, 1.08F, 0.66F, 0.4F)
                        .texOffs(0, 273).mirror(false).addBox(-0.75F, 0.396F, -0.22F, 1.5F, 0.968F, 0.44F)
                        .texOffs(22, 234).mirror(false).addBox(-0.105F, 0F, 0.12F, 0.21F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d186.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(7, 273).mirror(false).addBox(-0.54F, 0F, -0.18F, 1.08F, 0.572F, 0.38F)
                        .texOffs(14, 273).mirror(false).addBox(-0.24F, 0.44F, -0.15F, 0.48F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.276F, 0F, -0.4F, 0F, 0F));
        PartDefinition p_d188 = p_bud.addOrReplaceChild("d188", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.4F, -1.4F, 0.7F, 3.142F, 0F));
        PartDefinition p_d189 = p_d188.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(19, 273).mirror(false).addBox(-0.54F, 0F, -0.2F, 1.08F, 0.66F, 0.4F)
                        .texOffs(26, 273).mirror(false).addBox(-0.75F, 0.396F, -0.22F, 1.5F, 0.968F, 0.44F)
                        .texOffs(27, 234).mirror(false).addBox(-0.105F, 0F, 0.12F, 0.21F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d189.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(33, 273).mirror(false).addBox(-0.54F, 0F, -0.18F, 1.08F, 0.572F, 0.38F)
                        .texOffs(40, 273).mirror(false).addBox(-0.24F, 0.44F, -0.15F, 0.48F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.276F, 0F, -0.4F, 0F, 0F));
        PartDefinition p_d191 = p_bud.addOrReplaceChild("d191", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.212F, -0.4F, -0.7F, 0.7F, 4.189F, 0F));
        PartDefinition p_d192 = p_d191.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(45, 273).mirror(false).addBox(-0.54F, 0F, -0.2F, 1.08F, 0.66F, 0.4F)
                        .texOffs(52, 273).mirror(false).addBox(-0.75F, 0.396F, -0.22F, 1.5F, 0.968F, 0.44F)
                        .texOffs(32, 234).mirror(false).addBox(-0.105F, 0F, 0.12F, 0.21F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d192.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(0, 276).mirror(false).addBox(-0.54F, 0F, -0.18F, 1.08F, 0.572F, 0.38F)
                        .texOffs(7, 276).mirror(false).addBox(-0.24F, 0.44F, -0.15F, 0.48F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.276F, 0F, -0.4F, 0F, 0F));
        PartDefinition p_d194 = p_bud.addOrReplaceChild("d194", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.212F, -0.4F, 0.7F, 0.7F, 5.236F, 0F));
        PartDefinition p_d195 = p_d194.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(12, 276).mirror(false).addBox(-0.54F, 0F, -0.2F, 1.08F, 0.66F, 0.4F)
                        .texOffs(19, 276).mirror(false).addBox(-0.75F, 0.396F, -0.22F, 1.5F, 0.968F, 0.44F)
                        .texOffs(37, 234).mirror(false).addBox(-0.105F, 0F, 0.12F, 0.21F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d195.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(26, 276).mirror(false).addBox(-0.54F, 0F, -0.18F, 1.08F, 0.572F, 0.38F)
                        .texOffs(33, 276).mirror(false).addBox(-0.24F, 0.44F, -0.15F, 0.48F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.276F, 0F, -0.4F, 0F, 0F));
        PartDefinition p_d197 = p_bud.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(38, 113).mirror(false).addBox(-1.5F, -0.9F, -2.8F, 3F, 0.9F, 3.2F)
                        .texOffs(9, 187).mirror(false).addBox(-1F, -1.5F, -2.2F, 2F, 0.9F, 2.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0.6F, 0.35F, 0F, 0F));
        PartDefinition p_d198 = p_d197.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(38, 276).mirror(false).addBox(-0.2F, -0.405F, -0.2F, 0.4F, 0.45F, 0.4F)
                        .texOffs(43, 276).mirror(false).addBox(-0.132F, -0.675F, -0.132F, 0.264F, 0.315F, 0.264F),
                PartPose.offsetAndRotation(-1.2F, 0.1F, -2.7F, 2.842F, 0F, 0F));
        p_d198.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(48, 276).mirror(false).addBox(-0.068F, -0.306F, -0.068F, 0.136F, 0.306F, 0.136F),
                PartPose.offsetAndRotation(0F, -0.648F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d200 = p_d197.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(53, 276).mirror(false).addBox(-0.2F, -0.54F, -0.2F, 0.4F, 0.6F, 0.4F)
                        .texOffs(58, 276).mirror(false).addBox(-0.132F, -0.9F, -0.132F, 0.264F, 0.42F, 0.264F),
                PartPose.offsetAndRotation(-0.6F, 0.1F, -2.7F, 2.842F, 0F, 0F));
        p_d200.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(0, 279).mirror(false).addBox(-0.068F, -0.408F, -0.068F, 0.136F, 0.408F, 0.136F),
                PartPose.offsetAndRotation(0F, -0.864F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d202 = p_d197.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(5, 279).mirror(false).addBox(-0.2F, -0.405F, -0.2F, 0.4F, 0.45F, 0.4F)
                        .texOffs(10, 279).mirror(false).addBox(-0.132F, -0.675F, -0.132F, 0.264F, 0.315F, 0.264F),
                PartPose.offsetAndRotation(0F, 0.1F, -2.7F, 2.842F, 0F, 0F));
        p_d202.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(15, 279).mirror(false).addBox(-0.068F, -0.306F, -0.068F, 0.136F, 0.306F, 0.136F),
                PartPose.offsetAndRotation(0F, -0.648F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d204 = p_d197.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(20, 279).mirror(false).addBox(-0.2F, -0.54F, -0.2F, 0.4F, 0.6F, 0.4F)
                        .texOffs(25, 279).mirror(false).addBox(-0.132F, -0.9F, -0.132F, 0.264F, 0.42F, 0.264F),
                PartPose.offsetAndRotation(0.6F, 0.1F, -2.7F, 2.842F, 0F, 0F));
        p_d204.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(30, 279).mirror(false).addBox(-0.068F, -0.408F, -0.068F, 0.136F, 0.408F, 0.136F),
                PartPose.offsetAndRotation(0F, -0.864F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d206 = p_d197.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(35, 279).mirror(false).addBox(-0.2F, -0.405F, -0.2F, 0.4F, 0.45F, 0.4F)
                        .texOffs(40, 279).mirror(false).addBox(-0.132F, -0.675F, -0.132F, 0.264F, 0.315F, 0.264F),
                PartPose.offsetAndRotation(1.2F, 0.1F, -2.7F, 2.842F, 0F, 0F));
        p_d206.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(45, 279).mirror(false).addBox(-0.068F, -0.306F, -0.068F, 0.136F, 0.306F, 0.136F),
                PartPose.offsetAndRotation(0F, -0.648F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_hook = p_bud.addOrReplaceChild("hook", CubeListBuilder.create()
                        .texOffs(20, 187).mirror(false).addBox(-0.7F, -1.6F, -0.7F, 1.4F, 1.8F, 1.4F)
                        .texOffs(29, 187).mirror(false).addBox(-0.55F, -3F, -0.55F, 1.1F, 1.6F, 1.1F),
                PartPose.offsetAndRotation(0F, -4F, 0F, -0.9F, 0F, 0F));
        p_hook.addOrReplaceChild("hook_tip", CubeListBuilder.create()
                        .texOffs(42, 234).mirror(false).addBox(-0.4F, -1.4F, -0.4F, 0.8F, 1.6F, 0.8F)
                        .texOffs(50, 279).mirror(false).addBox(-0.22F, -2.3F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_vine_1_0 = p_bulb.addOrReplaceChild("vine_1_0", CubeListBuilder.create()
                        .texOffs(53, 113).mirror(false).addBox(-0.92F, -3.5F, -0.414F, 1.84F, 3.8F, 0.828F)
                        .texOffs(56, 74).mirror(false).addBox(-0.414F, -3.5F, -0.92F, 0.828F, 3.8F, 1.84F)
                        .texOffs(0, 81).mirror(false).addBox(-0.699F, -3.5F, -0.699F, 1.398F, 3.8F, 1.398F)
                        .texOffs(47, 234).mirror(false).addBox(-1.12F, -1.904F, -0.504F, 2.24F, 0.7F, 1.008F)
                        .texOffs(38, 187).mirror(false).addBox(-0.504F, -1.904F, -1.12F, 1.008F, 0.7F, 2.24F)
                        .texOffs(0, 238).mirror(false).addBox(-0.851F, -1.904F, -0.851F, 1.702F, 0.7F, 1.702F),
                PartPose.offsetAndRotation(-2.2F, -5F, 1.5F, 0.15F, 0F, 0.35F));
        p_vine_1_0.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(60, 113).mirror(false).addBox(-0.36F, -3.4F, -0.36F, 0.72F, 3.4F, 0.72F),
                PartPose.offsetAndRotation(0.84F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_1_0.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(0, 119).mirror(false).addBox(-0.36F, -3.4F, -0.36F, 0.72F, 3.4F, 0.72F),
                PartPose.offsetAndRotation(-0.84F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_1_0.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(49, 187).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.358F, -2.89F, 0.847F, 0F, 0.4F, 0.06F));
        p_vine_1_0.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(54, 187).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.551F, -2.89F, -0.737F, 0F, 2.5F, 0.06F));
        p_vine_1_0.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(59, 187).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.914F, -2.89F, -0.103F, 0F, 4.6F, 0.06F));
        PartDefinition p_d213 = p_vine_1_0.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(55, 279).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(60, 279).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(0.777F, -1.7F, -0.454F, -1F, 2.1F, 0F));
        p_d213.addOrReplaceChild("d214", CubeListBuilder.create()
                        .texOffs(0, 282).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d215 = p_vine_1_0.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(5, 282).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(9, 238).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(16, 238).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.741F, -1.7F, 0.302F, -0.85F, 5.1F, 0F));
        p_d215.addOrReplaceChild("d216", CubeListBuilder.create()
                        .texOffs(12, 282).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(19, 282).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_vine_1_1 = p_vine_1_0.addOrReplaceChild("vine_1_1", CubeListBuilder.create()
                        .texOffs(5, 119).mirror(false).addBox(-0.782F, -3.5F, -0.352F, 1.564F, 3.8F, 0.704F)
                        .texOffs(9, 81).mirror(false).addBox(-0.352F, -3.5F, -0.782F, 0.704F, 3.8F, 1.564F)
                        .texOffs(16, 81).mirror(false).addBox(-0.594F, -3.5F, -0.594F, 1.189F, 3.8F, 1.189F)
                        .texOffs(24, 282).mirror(false).addBox(-0.952F, -1.904F, -0.428F, 1.904F, 0.7F, 0.857F)
                        .texOffs(21, 238).mirror(false).addBox(-0.428F, -1.904F, -0.952F, 0.857F, 0.7F, 1.904F)
                        .texOffs(28, 238).mirror(false).addBox(-0.724F, -1.904F, -0.724F, 1.447F, 0.7F, 1.447F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_1_1.addOrReplaceChild("d217", CubeListBuilder.create()
                        .texOffs(12, 119).mirror(false).addBox(-0.306F, -3.4F, -0.306F, 0.612F, 3.4F, 0.612F),
                PartPose.offsetAndRotation(0.714F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_1_1.addOrReplaceChild("d218", CubeListBuilder.create()
                        .texOffs(17, 119).mirror(false).addBox(-0.306F, -3.4F, -0.306F, 0.612F, 3.4F, 0.612F),
                PartPose.offsetAndRotation(-0.714F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_1_1.addOrReplaceChild("d219", CubeListBuilder.create()
                        .texOffs(0, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.305F, -2.89F, 0.72F, 0F, 0.4F, 0.06F));
        p_vine_1_1.addOrReplaceChild("d220", CubeListBuilder.create()
                        .texOffs(5, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.468F, -2.89F, -0.626F, 0F, 2.5F, 0.06F));
        p_vine_1_1.addOrReplaceChild("d221", CubeListBuilder.create()
                        .texOffs(10, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.777F, -2.89F, -0.088F, 0F, 4.6F, 0.06F));
        PartDefinition p_d222 = p_vine_1_1.addOrReplaceChild("d222", CubeListBuilder.create()
                        .texOffs(31, 282).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(36, 282).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(-0.728F, -1.7F, -0.235F, -1F, 4.4F, 0F));
        p_d222.addOrReplaceChild("d223", CubeListBuilder.create()
                        .texOffs(41, 282).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d224 = p_vine_1_1.addOrReplaceChild("d224", CubeListBuilder.create()
                        .texOffs(46, 282).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(37, 238).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(44, 238).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0.611F, -1.7F, 0.298F, -0.85F, 7.4F, 0F));
        p_d224.addOrReplaceChild("d225", CubeListBuilder.create()
                        .texOffs(53, 282).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(60, 282).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d226 = p_vine_1_1.addOrReplaceChild("d226", CubeListBuilder.create()
                        .texOffs(49, 238).mirror(false).addBox(-0.22F, -1F, -0.22F, 0.44F, 1.1F, 0.44F),
                PartPose.offsetAndRotation(-0.254F, -2.38F, 0.631F, -1F, 5.9F, 0F));
        PartDefinition p_d227 = p_d226.addOrReplaceChild("d227", CubeListBuilder.create()
                        .texOffs(0, 285).mirror(false).addBox(-0.22F, -0.9F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.95F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d228 = p_d227.addOrReplaceChild("d228", CubeListBuilder.create()
                        .texOffs(5, 285).mirror(false).addBox(-0.22F, -0.8F, -0.22F, 0.44F, 0.9F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.85F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d229 = p_d228.addOrReplaceChild("d229", CubeListBuilder.create()
                        .texOffs(10, 285).mirror(false).addBox(-0.22F, -0.7F, -0.22F, 0.44F, 0.8F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.75F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d230 = p_d229.addOrReplaceChild("d230", CubeListBuilder.create()
                        .texOffs(15, 285).mirror(false).addBox(-0.22F, -0.6F, -0.22F, 0.44F, 0.7F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.65F, 0F, 0.85F, 0F, 0.1F));
        p_d230.addOrReplaceChild("d231", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_vine_1_2 = p_vine_1_1.addOrReplaceChild("vine_1_2", CubeListBuilder.create()
                        .texOffs(22, 119).mirror(false).addBox(-0.644F, -3.5F, -0.29F, 1.288F, 3.8F, 0.58F)
                        .texOffs(25, 81).mirror(false).addBox(-0.29F, -3.5F, -0.644F, 0.58F, 3.8F, 1.288F)
                        .texOffs(29, 119).mirror(false).addBox(-0.489F, -3.5F, -0.489F, 0.979F, 3.8F, 0.979F)
                        .texOffs(20, 285).mirror(false).addBox(-0.784F, -1.904F, -0.353F, 1.568F, 0.7F, 0.706F)
                        .texOffs(54, 238).mirror(false).addBox(-0.353F, -1.904F, -0.784F, 0.706F, 0.7F, 1.568F)
                        .texOffs(0, 242).mirror(false).addBox(-0.596F, -1.904F, -0.596F, 1.192F, 0.7F, 1.192F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_1_2.addOrReplaceChild("d232", CubeListBuilder.create()
                        .texOffs(34, 119).mirror(false).addBox(-0.252F, -3.4F, -0.252F, 0.504F, 3.4F, 0.504F),
                PartPose.offsetAndRotation(0.588F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_1_2.addOrReplaceChild("d233", CubeListBuilder.create()
                        .texOffs(39, 119).mirror(false).addBox(-0.252F, -3.4F, -0.252F, 0.504F, 3.4F, 0.504F),
                PartPose.offsetAndRotation(-0.588F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_1_2.addOrReplaceChild("d234", CubeListBuilder.create()
                        .texOffs(15, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.251F, -2.89F, 0.593F, 0F, 0.4F, 0.06F));
        p_vine_1_2.addOrReplaceChild("d235", CubeListBuilder.create()
                        .texOffs(20, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.385F, -2.89F, -0.516F, 0F, 2.5F, 0.06F));
        p_vine_1_2.addOrReplaceChild("d236", CubeListBuilder.create()
                        .texOffs(25, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.64F, -2.89F, -0.072F, 0F, 4.6F, 0.06F));
        PartDefinition p_d237 = p_vine_1_2.addOrReplaceChild("d237", CubeListBuilder.create()
                        .texOffs(27, 285).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(32, 285).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(0.255F, -1.7F, 0.576F, -1F, 6.7F, 0F));
        p_d237.addOrReplaceChild("d238", CubeListBuilder.create()
                        .texOffs(37, 285).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d239 = p_vine_1_2.addOrReplaceChild("d239", CubeListBuilder.create()
                        .texOffs(42, 285).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(9, 242).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(16, 242).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.152F, -1.7F, -0.539F, -0.85F, 9.7F, 0F));
        p_d239.addOrReplaceChild("d240", CubeListBuilder.create()
                        .texOffs(49, 285).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(56, 285).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_vine_1_3 = p_vine_1_2.addOrReplaceChild("vine_1_3", CubeListBuilder.create()
                        .texOffs(44, 119).mirror(false).addBox(-0.506F, -3.5F, -0.228F, 1.012F, 3.8F, 0.455F)
                        .texOffs(32, 81).mirror(false).addBox(-0.228F, -3.5F, -0.506F, 0.455F, 3.8F, 1.012F)
                        .texOffs(51, 119).mirror(false).addBox(-0.385F, -3.5F, -0.385F, 0.769F, 3.8F, 0.769F)
                        .texOffs(0, 288).mirror(false).addBox(-0.616F, -1.904F, -0.277F, 1.232F, 0.7F, 0.554F)
                        .texOffs(21, 242).mirror(false).addBox(-0.277F, -1.904F, -0.616F, 0.554F, 0.7F, 1.232F)
                        .texOffs(7, 288).mirror(false).addBox(-0.468F, -1.904F, -0.468F, 0.936F, 0.7F, 0.936F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_1_3.addOrReplaceChild("d241", CubeListBuilder.create()
                        .texOffs(56, 119).mirror(false).addBox(-0.198F, -3.4F, -0.198F, 0.396F, 3.4F, 0.396F),
                PartPose.offsetAndRotation(0.462F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_1_3.addOrReplaceChild("d242", CubeListBuilder.create()
                        .texOffs(0, 125).mirror(false).addBox(-0.198F, -3.4F, -0.198F, 0.396F, 3.4F, 0.396F),
                PartPose.offsetAndRotation(-0.462F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_1_3.addOrReplaceChild("d243", CubeListBuilder.create()
                        .texOffs(30, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.197F, -2.89F, 0.466F, 0F, 0.4F, 0.06F));
        p_vine_1_3.addOrReplaceChild("d244", CubeListBuilder.create()
                        .texOffs(35, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.303F, -2.89F, -0.405F, 0F, 2.5F, 0.06F));
        p_vine_1_3.addOrReplaceChild("d245", CubeListBuilder.create()
                        .texOffs(40, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.503F, -2.89F, -0.057F, 0F, 4.6F, 0.06F));
        PartDefinition p_d246 = p_vine_1_3.addOrReplaceChild("d246", CubeListBuilder.create()
                        .texOffs(12, 288).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(17, 288).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(0.204F, -1.7F, -0.451F, -1F, 9F, 0F));
        p_d246.addOrReplaceChild("d247", CubeListBuilder.create()
                        .texOffs(22, 288).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d248 = p_vine_1_3.addOrReplaceChild("d248", CubeListBuilder.create()
                        .texOffs(27, 288).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(28, 242).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(35, 242).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.236F, -1.7F, 0.371F, -0.85F, 12F, 0F));
        p_d248.addOrReplaceChild("d249", CubeListBuilder.create()
                        .texOffs(34, 288).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(41, 288).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d250 = p_vine_1_3.addOrReplaceChild("d250", CubeListBuilder.create()
                        .texOffs(40, 242).mirror(false).addBox(-0.22F, -1F, -0.22F, 0.44F, 1.1F, 0.44F),
                PartPose.offsetAndRotation(-0.387F, -2.38F, -0.209F, -1F, 10.5F, 0F));
        PartDefinition p_d251 = p_d250.addOrReplaceChild("d251", CubeListBuilder.create()
                        .texOffs(46, 288).mirror(false).addBox(-0.22F, -0.9F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.95F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d252 = p_d251.addOrReplaceChild("d252", CubeListBuilder.create()
                        .texOffs(51, 288).mirror(false).addBox(-0.22F, -0.8F, -0.22F, 0.44F, 0.9F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.85F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d253 = p_d252.addOrReplaceChild("d253", CubeListBuilder.create()
                        .texOffs(56, 288).mirror(false).addBox(-0.22F, -0.7F, -0.22F, 0.44F, 0.8F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.75F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d254 = p_d253.addOrReplaceChild("d254", CubeListBuilder.create()
                        .texOffs(0, 291).mirror(false).addBox(-0.22F, -0.6F, -0.22F, 0.44F, 0.7F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.65F, 0F, 0.85F, 0F, 0.1F));
        p_d254.addOrReplaceChild("d255", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_vine_1_tip = p_vine_1_3.addOrReplaceChild("vine_1_tip", CubeListBuilder.create()
                        .texOffs(45, 242).mirror(false).addBox(-0.35F, -1.5F, -0.35F, 0.7F, 1.4F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_1_tip.addOrReplaceChild("d256", CubeListBuilder.create()
                        .texOffs(50, 242).mirror(false).addBox(-0.5F, -1.6F, -0.2F, 1F, 1.7F, 0.5F)
                        .texOffs(5, 291).mirror(false).addBox(-0.25F, -2.4F, -0.15F, 0.5F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(0F, 0F, 0.4F, -0.25F, 0F, 0F));
        p_vine_1_tip.addOrReplaceChild("d257", CubeListBuilder.create()
                        .texOffs(55, 242).mirror(false).addBox(-0.5F, -1.6F, -0.2F, 1F, 1.7F, 0.5F)
                        .texOffs(10, 291).mirror(false).addBox(-0.25F, -2.4F, -0.15F, 0.5F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(0.346F, 0F, -0.2F, -0.25F, 2.094F, 0F));
        p_vine_1_tip.addOrReplaceChild("d258", CubeListBuilder.create()
                        .texOffs(60, 242).mirror(false).addBox(-0.5F, -1.6F, -0.2F, 1F, 1.7F, 0.5F)
                        .texOffs(15, 291).mirror(false).addBox(-0.25F, -2.4F, -0.15F, 0.5F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(-0.346F, 0F, -0.2F, -0.25F, 4.189F, 0F));
        PartDefinition p_vine_2_0 = p_bulb.addOrReplaceChild("vine_2_0", CubeListBuilder.create()
                        .texOffs(5, 125).mirror(false).addBox(-0.92F, -3.5F, -0.414F, 1.84F, 3.8F, 0.828F)
                        .texOffs(39, 81).mirror(false).addBox(-0.414F, -3.5F, -0.92F, 0.828F, 3.8F, 1.84F)
                        .texOffs(46, 81).mirror(false).addBox(-0.699F, -3.5F, -0.699F, 1.398F, 3.8F, 1.398F)
                        .texOffs(0, 246).mirror(false).addBox(-1.12F, -1.904F, -0.504F, 2.24F, 0.7F, 1.008F)
                        .texOffs(45, 192).mirror(false).addBox(-0.504F, -1.904F, -1.12F, 1.008F, 0.7F, 2.24F)
                        .texOffs(11, 246).mirror(false).addBox(-0.851F, -1.904F, -0.851F, 1.702F, 0.7F, 1.702F),
                PartPose.offsetAndRotation(2.4F, -5F, 1.2F, 0.2F, 0F, -0.4F));
        p_vine_2_0.addOrReplaceChild("d259", CubeListBuilder.create()
                        .texOffs(12, 125).mirror(false).addBox(-0.36F, -3.4F, -0.36F, 0.72F, 3.4F, 0.72F),
                PartPose.offsetAndRotation(0.84F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_2_0.addOrReplaceChild("d260", CubeListBuilder.create()
                        .texOffs(17, 125).mirror(false).addBox(-0.36F, -3.4F, -0.36F, 0.72F, 3.4F, 0.72F),
                PartPose.offsetAndRotation(-0.84F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_2_0.addOrReplaceChild("d261", CubeListBuilder.create()
                        .texOffs(56, 192).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.358F, -2.89F, 0.847F, 0F, 0.4F, 0.06F));
        p_vine_2_0.addOrReplaceChild("d262", CubeListBuilder.create()
                        .texOffs(0, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.551F, -2.89F, -0.737F, 0F, 2.5F, 0.06F));
        p_vine_2_0.addOrReplaceChild("d263", CubeListBuilder.create()
                        .texOffs(5, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.914F, -2.89F, -0.103F, 0F, 4.6F, 0.06F));
        PartDefinition p_d264 = p_vine_2_0.addOrReplaceChild("d264", CubeListBuilder.create()
                        .texOffs(20, 291).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(25, 291).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(0.037F, -1.7F, -0.899F, -1F, 3.1F, 0F));
        p_d264.addOrReplaceChild("d265", CubeListBuilder.create()
                        .texOffs(30, 291).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d266 = p_vine_2_0.addOrReplaceChild("d266", CubeListBuilder.create()
                        .texOffs(35, 291).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(20, 246).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(27, 246).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.146F, -1.7F, 0.787F, -0.85F, 6.1F, 0F));
        p_d266.addOrReplaceChild("d267", CubeListBuilder.create()
                        .texOffs(42, 291).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(49, 291).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_vine_2_1 = p_vine_2_0.addOrReplaceChild("vine_2_1", CubeListBuilder.create()
                        .texOffs(22, 125).mirror(false).addBox(-0.782F, -3.5F, -0.352F, 1.564F, 3.8F, 0.704F)
                        .texOffs(55, 81).mirror(false).addBox(-0.352F, -3.5F, -0.782F, 0.704F, 3.8F, 1.564F)
                        .texOffs(0, 88).mirror(false).addBox(-0.594F, -3.5F, -0.594F, 1.189F, 3.8F, 1.189F)
                        .texOffs(54, 291).mirror(false).addBox(-0.952F, -1.904F, -0.428F, 1.904F, 0.7F, 0.857F)
                        .texOffs(32, 246).mirror(false).addBox(-0.428F, -1.904F, -0.952F, 0.857F, 0.7F, 1.904F)
                        .texOffs(39, 246).mirror(false).addBox(-0.724F, -1.904F, -0.724F, 1.447F, 0.7F, 1.447F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_2_1.addOrReplaceChild("d268", CubeListBuilder.create()
                        .texOffs(29, 125).mirror(false).addBox(-0.306F, -3.4F, -0.306F, 0.612F, 3.4F, 0.612F),
                PartPose.offsetAndRotation(0.714F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_2_1.addOrReplaceChild("d269", CubeListBuilder.create()
                        .texOffs(34, 125).mirror(false).addBox(-0.306F, -3.4F, -0.306F, 0.612F, 3.4F, 0.612F),
                PartPose.offsetAndRotation(-0.714F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_2_1.addOrReplaceChild("d270", CubeListBuilder.create()
                        .texOffs(10, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.305F, -2.89F, 0.72F, 0F, 0.4F, 0.06F));
        p_vine_2_1.addOrReplaceChild("d271", CubeListBuilder.create()
                        .texOffs(15, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.468F, -2.89F, -0.626F, 0F, 2.5F, 0.06F));
        p_vine_2_1.addOrReplaceChild("d272", CubeListBuilder.create()
                        .texOffs(20, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.777F, -2.89F, -0.088F, 0F, 4.6F, 0.06F));
        PartDefinition p_d273 = p_vine_2_1.addOrReplaceChild("d273", CubeListBuilder.create()
                        .texOffs(0, 294).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(5, 294).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(-0.591F, -1.7F, 0.486F, -1F, 5.4F, 0F));
        p_d273.addOrReplaceChild("d274", CubeListBuilder.create()
                        .texOffs(10, 294).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d275 = p_vine_2_1.addOrReplaceChild("d275", CubeListBuilder.create()
                        .texOffs(15, 294).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(48, 246).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(55, 246).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0.581F, -1.7F, -0.353F, -0.85F, 8.4F, 0F));
        p_d275.addOrReplaceChild("d276", CubeListBuilder.create()
                        .texOffs(22, 294).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(29, 294).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d277 = p_vine_2_1.addOrReplaceChild("d277", CubeListBuilder.create()
                        .texOffs(60, 246).mirror(false).addBox(-0.22F, -1F, -0.22F, 0.44F, 1.1F, 0.44F),
                PartPose.offsetAndRotation(0.393F, -2.38F, 0.555F, -1F, 6.9F, 0F));
        PartDefinition p_d278 = p_d277.addOrReplaceChild("d278", CubeListBuilder.create()
                        .texOffs(34, 294).mirror(false).addBox(-0.22F, -0.9F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.95F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d279 = p_d278.addOrReplaceChild("d279", CubeListBuilder.create()
                        .texOffs(39, 294).mirror(false).addBox(-0.22F, -0.8F, -0.22F, 0.44F, 0.9F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.85F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d280 = p_d279.addOrReplaceChild("d280", CubeListBuilder.create()
                        .texOffs(44, 294).mirror(false).addBox(-0.22F, -0.7F, -0.22F, 0.44F, 0.8F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.75F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d281 = p_d280.addOrReplaceChild("d281", CubeListBuilder.create()
                        .texOffs(49, 294).mirror(false).addBox(-0.22F, -0.6F, -0.22F, 0.44F, 0.7F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.65F, 0F, 0.85F, 0F, 0.1F));
        p_d281.addOrReplaceChild("d282", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_vine_2_2 = p_vine_2_1.addOrReplaceChild("vine_2_2", CubeListBuilder.create()
                        .texOffs(39, 125).mirror(false).addBox(-0.644F, -3.5F, -0.29F, 1.288F, 3.8F, 0.58F)
                        .texOffs(9, 88).mirror(false).addBox(-0.29F, -3.5F, -0.644F, 0.58F, 3.8F, 1.288F)
                        .texOffs(46, 125).mirror(false).addBox(-0.489F, -3.5F, -0.489F, 0.979F, 3.8F, 0.979F)
                        .texOffs(54, 294).mirror(false).addBox(-0.784F, -1.904F, -0.353F, 1.568F, 0.7F, 0.706F)
                        .texOffs(0, 250).mirror(false).addBox(-0.353F, -1.904F, -0.784F, 0.706F, 0.7F, 1.568F)
                        .texOffs(7, 250).mirror(false).addBox(-0.596F, -1.904F, -0.596F, 1.192F, 0.7F, 1.192F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_2_2.addOrReplaceChild("d283", CubeListBuilder.create()
                        .texOffs(51, 125).mirror(false).addBox(-0.252F, -3.4F, -0.252F, 0.504F, 3.4F, 0.504F),
                PartPose.offsetAndRotation(0.588F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_2_2.addOrReplaceChild("d284", CubeListBuilder.create()
                        .texOffs(56, 125).mirror(false).addBox(-0.252F, -3.4F, -0.252F, 0.504F, 3.4F, 0.504F),
                PartPose.offsetAndRotation(-0.588F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_2_2.addOrReplaceChild("d285", CubeListBuilder.create()
                        .texOffs(25, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.251F, -2.89F, 0.593F, 0F, 0.4F, 0.06F));
        p_vine_2_2.addOrReplaceChild("d286", CubeListBuilder.create()
                        .texOffs(30, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.385F, -2.89F, -0.516F, 0F, 2.5F, 0.06F));
        p_vine_2_2.addOrReplaceChild("d287", CubeListBuilder.create()
                        .texOffs(35, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.64F, -2.89F, -0.072F, 0F, 4.6F, 0.06F));
        PartDefinition p_d288 = p_vine_2_2.addOrReplaceChild("d288", CubeListBuilder.create()
                        .texOffs(0, 297).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(5, 297).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(0.623F, -1.7F, 0.097F, -1F, 7.7F, 0F));
        p_d288.addOrReplaceChild("d289", CubeListBuilder.create()
                        .texOffs(10, 297).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d290 = p_vine_2_2.addOrReplaceChild("d290", CubeListBuilder.create()
                        .texOffs(15, 297).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(16, 250).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(23, 250).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(-0.536F, -1.7F, -0.163F, -0.85F, 10.7F, 0F));
        p_d290.addOrReplaceChild("d291", CubeListBuilder.create()
                        .texOffs(22, 297).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(29, 297).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_vine_2_3 = p_vine_2_2.addOrReplaceChild("vine_2_3", CubeListBuilder.create()
                        .texOffs(0, 131).mirror(false).addBox(-0.506F, -3.5F, -0.228F, 1.012F, 3.8F, 0.455F)
                        .texOffs(16, 88).mirror(false).addBox(-0.228F, -3.5F, -0.506F, 0.455F, 3.8F, 1.012F)
                        .texOffs(7, 131).mirror(false).addBox(-0.385F, -3.5F, -0.385F, 0.769F, 3.8F, 0.769F)
                        .texOffs(34, 297).mirror(false).addBox(-0.616F, -1.904F, -0.277F, 1.232F, 0.7F, 0.554F)
                        .texOffs(28, 250).mirror(false).addBox(-0.277F, -1.904F, -0.616F, 0.554F, 0.7F, 1.232F)
                        .texOffs(41, 297).mirror(false).addBox(-0.468F, -1.904F, -0.468F, 0.936F, 0.7F, 0.936F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_2_3.addOrReplaceChild("d292", CubeListBuilder.create()
                        .texOffs(12, 131).mirror(false).addBox(-0.198F, -3.4F, -0.198F, 0.396F, 3.4F, 0.396F),
                PartPose.offsetAndRotation(0.462F, 0F, 0F, 0.18F, 0F, -0.1F));
        p_vine_2_3.addOrReplaceChild("d293", CubeListBuilder.create()
                        .texOffs(17, 131).mirror(false).addBox(-0.198F, -3.4F, -0.198F, 0.396F, 3.4F, 0.396F),
                PartPose.offsetAndRotation(-0.462F, 0F, 0F, -0.18F, 0F, 0.1F));
        p_vine_2_3.addOrReplaceChild("d294", CubeListBuilder.create()
                        .texOffs(40, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.197F, -2.89F, 0.466F, 0F, 0.4F, 0.06F));
        p_vine_2_3.addOrReplaceChild("d295", CubeListBuilder.create()
                        .texOffs(45, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(0.303F, -2.89F, -0.405F, 0F, 2.5F, 0.06F));
        p_vine_2_3.addOrReplaceChild("d296", CubeListBuilder.create()
                        .texOffs(50, 197).mirror(false).addBox(-0.17F, 0F, -0.1F, 0.34F, 2.21F, 0.25F),
                PartPose.offsetAndRotation(-0.503F, -2.89F, -0.057F, 0F, 4.6F, 0.06F));
        PartDefinition p_d297 = p_vine_2_3.addOrReplaceChild("d297", CubeListBuilder.create()
                        .texOffs(46, 297).mirror(false).addBox(-0.375F, -0.855F, -0.375F, 0.75F, 0.95F, 0.75F)
                        .texOffs(51, 297).mirror(false).addBox(-0.247F, -1.425F, -0.247F, 0.495F, 0.665F, 0.495F),
                PartPose.offsetAndRotation(-0.269F, -1.7F, -0.415F, -1F, 10F, 0F));
        p_d297.addOrReplaceChild("d298", CubeListBuilder.create()
                        .texOffs(56, 297).mirror(false).addBox(-0.128F, -0.646F, -0.128F, 0.255F, 0.646F, 0.255F),
                PartPose.offsetAndRotation(0F, -1.368F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d299 = p_vine_2_3.addOrReplaceChild("d299", CubeListBuilder.create()
                        .texOffs(0, 300).mirror(false).addBox(-0.576F, -0.84F, -0.2F, 1.152F, 0.84F, 0.4F)
                        .texOffs(35, 250).mirror(false).addBox(-0.8F, -1.736F, -0.22F, 1.6F, 1.232F, 0.44F)
                        .texOffs(42, 250).mirror(false).addBox(-0.112F, -1.68F, 0.12F, 0.224F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0.185F, -1.7F, 0.399F, -0.85F, 13F, 0F));
        p_d299.addOrReplaceChild("d300", CubeListBuilder.create()
                        .texOffs(7, 300).mirror(false).addBox(-0.576F, -0.728F, -0.18F, 1.152F, 0.728F, 0.38F)
                        .texOffs(14, 300).mirror(false).addBox(-0.256F, -1.232F, -0.15F, 0.512F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.624F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d301 = p_vine_2_3.addOrReplaceChild("d301", CubeListBuilder.create()
                        .texOffs(47, 250).mirror(false).addBox(-0.22F, -1F, -0.22F, 0.44F, 1.1F, 0.44F),
                PartPose.offsetAndRotation(-0.385F, -2.38F, 0.213F, -1F, 11.5F, 0F));
        PartDefinition p_d302 = p_d301.addOrReplaceChild("d302", CubeListBuilder.create()
                        .texOffs(19, 300).mirror(false).addBox(-0.22F, -0.9F, -0.22F, 0.44F, 1F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.95F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d303 = p_d302.addOrReplaceChild("d303", CubeListBuilder.create()
                        .texOffs(24, 300).mirror(false).addBox(-0.22F, -0.8F, -0.22F, 0.44F, 0.9F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.85F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d304 = p_d303.addOrReplaceChild("d304", CubeListBuilder.create()
                        .texOffs(29, 300).mirror(false).addBox(-0.22F, -0.7F, -0.22F, 0.44F, 0.8F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.75F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_d305 = p_d304.addOrReplaceChild("d305", CubeListBuilder.create()
                        .texOffs(34, 300).mirror(false).addBox(-0.22F, -0.6F, -0.22F, 0.44F, 0.7F, 0.44F),
                PartPose.offsetAndRotation(0F, -0.65F, 0F, 0.85F, 0F, 0.1F));
        p_d305.addOrReplaceChild("d306", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.85F, 0F, 0.1F));
        PartDefinition p_vine_2_tip = p_vine_2_3.addOrReplaceChild("vine_2_tip", CubeListBuilder.create()
                        .texOffs(52, 250).mirror(false).addBox(-0.35F, -1.5F, -0.35F, 0.7F, 1.4F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_2_tip.addOrReplaceChild("d307", CubeListBuilder.create()
                        .texOffs(57, 250).mirror(false).addBox(-0.5F, -1.6F, -0.2F, 1F, 1.7F, 0.5F)
                        .texOffs(39, 300).mirror(false).addBox(-0.25F, -2.4F, -0.15F, 0.5F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(0F, 0F, 0.4F, -0.25F, 0F, 0F));
        p_vine_2_tip.addOrReplaceChild("d308", CubeListBuilder.create()
                        .texOffs(0, 254).mirror(false).addBox(-0.5F, -1.6F, -0.2F, 1F, 1.7F, 0.5F)
                        .texOffs(44, 300).mirror(false).addBox(-0.25F, -2.4F, -0.15F, 0.5F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(0.346F, 0F, -0.2F, -0.25F, 2.094F, 0F));
        p_vine_2_tip.addOrReplaceChild("d309", CubeListBuilder.create()
                        .texOffs(5, 254).mirror(false).addBox(-0.5F, -1.6F, -0.2F, 1F, 1.7F, 0.5F)
                        .texOffs(49, 300).mirror(false).addBox(-0.25F, -2.4F, -0.15F, 0.5F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(-0.346F, 0F, -0.2F, -0.25F, 4.189F, 0F));
        return LayerDefinition.create(mesh, 64, 512);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RiftVineEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        bulb.xScale = bulb.zScale = 1F + Mth.sin(ageInTicks * 0.12F) * 0.04F;   // the bulb throbs
        for (int k = 0; k < main.length; k++) {
            main[k].zRot += Mth.sin(ageInTicks * 0.09F - k * 0.7F) * 0.10F;
            main[k].xRot += Mth.cos(ageInTicks * 0.07F - k * 0.6F) * 0.07F;
        }
        for (int v = 0; v < 2; v++) {
            for (int k = 0; k < 4; k++) {
                side[v][k].zRot += Mth.sin(ageInTicks * 0.11F - k * 0.8F + v * 2F) * 0.14F;
                side[v][k].xRot += Mth.cos(ageInTicks * 0.08F - k * 0.7F + v) * 0.1F;
            }
        }
        main[0].yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        bud.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        for (int k = 0; k < main.length; k++) {
            main[k].xRot += -0.42F * d.wind() + 0.30F * d.hit() - 0.2F * d.stagger();
        }
        bud.xRot += -0.5F * d.wind() + 0.6F * d.hit();
        for (int v = 0; v < 2; v++) {
            side[v][0].zRot += (v == 0 ? 0.25F : -0.25F) * d.wind();   // the small vines shy aside
        }
    }
}
