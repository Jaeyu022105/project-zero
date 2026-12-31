package com.projectzero.client.peoples;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.peoples.FolkEntity;
import com.projectzero.peoples.People;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * Everything on an elf or a dwarf that a player-shaped skin cannot show (DESIGN-DOCUMENT.md §51): long ears, hair that
 * swings, leaf mantles, cloaks and quivers; noses, brows, beards with beads, helmets, belts and bellies. Painted by
 * tools/textures/peoples_skins.py on its own sheet for each person.
 */
public final class FolkParts {
    public static final ModelLayerLocation ELF = new ModelLayerLocation(ProjectZero.id("folk_parts"), "elf");
    public static final ModelLayerLocation DWARF = new ModelLayerLocation(ProjectZero.id("folk_parts"), "dwarf");

    // what somebody wears, as bits in FolkSkins
    static final int HAIR_LONG = 1, HAIR_TAIL = 2, LOCKS = 4, CIRCLET = 8, LEAF_CROWN = 16, MANTLE = 32, CLOAK = 64, QUIVER = 128;
    static final int BEARD_FULL = 1, BEARD_FORK = 2, BEARD_SHORT = 4, SIDE_BRAIDS = 8, HELM = 16, BELLY = 256, LAMP = 512;

    private final ModelPart head, body;
    private final Map<String, ModelPart> parts = new HashMap<>();

    FolkParts(ModelPart root, People people) {
        head = root.getChild("head");
        body = root.getChild("body");
        String[] onHead = people == People.ELVES
                ? new String[]{"hair", "tail", "lock_r", "lock_l", "circlet", "crown"}
                : new String[]{"beard", "fork", "short", "moustache", "braid_r", "braid_l", "bun", "helm", "lamp"};
        String[] onBody = people == People.ELVES ? new String[]{"mantle", "cloak", "quiver"} : new String[]{"mantle", "cloak", "belly"};
        for (String n : onHead) parts.put(n, head.getChild(n));
        for (String n : onBody) parts.put(n, body.getChild(n));
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, int w, int h, int d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    private static PartPose at(float x, float y, float z) { return PartPose.offset(x, y, z); }

    private static PartPose at(float x, float y, float z, float rx, float ry, float rz) { return PartPose.offsetAndRotation(x, y, z, rx, ry, rz); }

    static LayerDefinition elf() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        for (int s = -1; s <= 1; s += 2) {
            // an ear in three steps, swept back and up
            PartDefinition ear = head.addOrReplaceChild(s < 0 ? "ear_r" : "ear_l", box(0, 0, -0.5F, -1.5F, 0, 1, 3, 2), at(s * 4.3F, -3.6F, -0.8F, 0.42F, s * 0.5F, 0));
            PartDefinition mid = ear.addOrReplaceChild("mid", box(6, 0, -0.5F, 0, 0, 1, 2, 2), at(0, -1.5F, 1.8F, 0.12F, s * -0.1F, 0));
            mid.addOrReplaceChild("tip", box(12, 0, -0.5F, 0, 0, 1, 1, 2), at(0, 0, 1.8F, 0.12F, 0, 0));
            head.addOrReplaceChild(s < 0 ? "lock_r" : "lock_l", box(36, 16, -0.5F, 0, -0.5F, 1, 8, 1), at(s * 4.1F, -5.5F, -3.9F, 0, 0, s * -0.03F));
        }
        PartDefinition hair = head.addOrReplaceChild("hair", box(0, 16, -4.5F, 0, -0.6F, 9, 11, 2), at(0, -5.5F, 3.9F, 0.06F, 0, 0));
        hair.addOrReplaceChild("end", box(0, 30, -3.5F, 0, 0, 7, 3, 1), at(0, 11, -0.2F, 0.05F, 0, 0));
        PartDefinition tail = head.addOrReplaceChild("tail", box(24, 16, -1.5F, -1.5F, -0.5F, 3, 3, 3), at(0, -7, 4));
        tail.addOrReplaceChild("end", box(24, 24, -1, 0, -1, 2, 10, 2), at(0, 0.5F, 1.4F, 0.22F, 0, 0));
        PartDefinition circlet = head.addOrReplaceChild("circlet", box(20, 0, -4.5F, -6.6F, -4.7F, 9, 1, 1), PartPose.ZERO);
        circlet.addOrReplaceChild("gem", box(20, 3, -0.5F, -7.1F, -5.1F, 1, 2, 1), PartPose.ZERO);
        PartDefinition crown = head.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.ZERO);
        for (int k = 0; k < 9; k++) {
            double a = Math.PI * 2 * k / 9;
            crown.addOrReplaceChild("leaf" + k, box(26, 3, -0.5F, -3, -0.5F, 1, 3, 1),
                    at((float) Math.sin(a) * 4.3F, -6.6F, (float) -Math.cos(a) * 4.4F, 0.3F * (float) Math.cos(a), 0, 0.3F * (float) Math.sin(a)));
        }
        PartDefinition mantle = body.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 36).addBox(-5, -0.4F, -3, 10, 3, 6, new CubeDeformation(0.15F)), PartPose.ZERO);
        mantle.addOrReplaceChild("pin", box(20, 6, -0.5F, 0.6F, -3.7F, 1, 1, 1), PartPose.ZERO);
        body.addOrReplaceChild("cloak", box(44, 16, -4.5F, 0, 0, 9, 16, 1), at(0, 0.3F, 2.5F, 0.08F, 0, 0));
        PartDefinition quiver = body.addOrReplaceChild("quiver", box(40, 36, -1.5F, 0, 0, 3, 9, 3), at(2.6F, -0.5F, 2.3F, 0, 0, 0.42F));
        quiver.addOrReplaceChild("arrows", box(52, 36, -1, -3, 0.5F, 2, 3, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition dwarf() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("nose", box(0, 0, -1, -4, -5.4F, 2, 2, 2), PartPose.ZERO);
        PartDefinition moustache = head.addOrReplaceChild("moustache", CubeListBuilder.create(), PartPose.ZERO);
        for (int s = -1; s <= 1; s += 2) {
            head.addOrReplaceChild(s < 0 ? "brow_r" : "brow_l", box(8, 0, -1.5F, -0.5F, 0, 3, 1, 1), at(s * 2.2F, -5, -4.7F, 0, 0, s * -0.14F));
            moustache.addOrReplaceChild(s < 0 ? "r" : "l", box(16, 0, s < 0 ? -3.6F : -0.4F, 0, 0, 4, 2, 1), at(0, -2.2F, -5, 0, 0, s * 0.22F));
            PartDefinition braid = head.addOrReplaceChild(s < 0 ? "braid_r" : "braid_l", box(34, 16, -1, 0, -1, 2, 9, 2), at(s * 4.2F, -3, -1.5F, -0.16F, 0, s * -0.12F));
            braid.addOrReplaceChild("bead", box(24, 27, -1.5F, 6.5F, -1.5F, 3, 2, 3), PartPose.ZERO);
        }
        PartDefinition beard = head.addOrReplaceChild("beard", box(0, 16, -4, 0, -1.4F, 8, 5, 3), at(0, -2, -3.6F));
        PartDefinition mid = beard.addOrReplaceChild("mid", box(0, 24, -3, 0, -1, 6, 4, 2), at(0, 5, 0));
        mid.addOrReplaceChild("tip", box(0, 30, -1.5F, 0, -1, 3, 2, 2), at(0, 4, 0.1F));
        PartDefinition fork = head.addOrReplaceChild("fork", box(0, 16, -4, 0, -1.4F, 8, 4, 3), at(0, -2, -3.6F));
        for (int s = -1; s <= 1; s += 2) {
            PartDefinition half = fork.addOrReplaceChild(s < 0 ? "r" : "l", box(24, 16, -1, 0, -1, 2, 8, 2), at(s * 2, 3.6F, 0, 0, 0, s * -0.06F));
            half.addOrReplaceChild("bead", box(24, 27, -1.5F, 5, -1.5F, 3, 2, 3), PartPose.ZERO);
        }
        head.addOrReplaceChild("short", box(26, 0, -4, 0, -1.2F, 8, 3, 2), at(0, -2, -3.6F));
        head.addOrReplaceChild("bun", box(46, 0, -2.5F, -2, 0, 5, 4, 3), at(0, -5, 3.8F));
        PartDefinition helm = head.addOrReplaceChild("helm", CubeListBuilder.create().texOffs(0, 36).addBox(-4.5F, -9, -4.5F, 9, 4, 9, new CubeDeformation(0.1F)), PartPose.ZERO);
        helm.addOrReplaceChild("rim", box(0, 50, -5, -5.6F, -5, 10, 1, 10), PartPose.ZERO);
        helm.addOrReplaceChild("ridge", box(40, 36, -0.5F, -10, -4.5F, 1, 1, 9), PartPose.ZERO);
        head.addOrReplaceChild("lamp", box(40, 50, -1.5F, -8.6F, -5.8F, 3, 3, 1), PartPose.ZERO);
        body.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(64, 0).addBox(-5, -0.6F, -3, 10, 3, 6, new CubeDeformation(0.2F)), PartPose.ZERO);
        body.addOrReplaceChild("cloak", box(84, 18, -4.5F, 0, 0, 9, 14, 1), at(0, 0.5F, 2.6F, 0.1F, 0, 0));
        body.addOrReplaceChild("belly", box(64, 18, -3.5F, 4, -3, 7, 6, 1), PartPose.ZERO);
        PartDefinition belt = body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(64, 10).addBox(-4.5F, 8.8F, -2.5F, 9, 2, 5, new CubeDeformation(0.12F)), PartPose.ZERO);
        belt.addOrReplaceChild("buckle", box(96, 10, -1.5F, 8.3F, -3.4F, 3, 3, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    private void show(String part, boolean on) { parts.get(part).visible = on; }

    /** Shows what this person wears and lets hair, beards and cloaks trail behind the way they move. */
    private void pose(FolkEntity folk, int wears, ModelPart headAt, float walk, float age) {
        float sway = Mth.sin(age * 0.05F + folk.getId()) * 0.03F, step = Math.min(1, walk), swing = Mth.sin(age * 0.45F) * 0.07F * step;
        if (folk.people() == People.ELVES) {
            show("hair", (wears & HAIR_LONG) != 0);
            show("tail", (wears & HAIR_TAIL) != 0);
            show("lock_r", (wears & LOCKS) != 0);
            show("lock_l", (wears & LOCKS) != 0);
            show("circlet", (wears & CIRCLET) != 0);
            show("crown", (wears & LEAF_CROWN) != 0);
            show("mantle", (wears & MANTLE) != 0);
            show("quiver", (wears & QUIVER) != 0);
            // hair falls straight down whichever way the head looks, and never into the back
            ModelPart hair = parts.get("hair"), tail = parts.get("tail");
            hair.xRot = Mth.clamp(-headAt.xRot, -0.1F, 0.9F) + 0.08F + step * 0.35F + sway;
            hair.zRot = swing;
            tail.xRot = Mth.clamp(-headAt.xRot, 0, 0.9F) + step * 0.5F + sway * 2;
            tail.zRot = swing * 2;
            for (String l : new String[]{"lock_r", "lock_l"}) parts.get(l).xRot = Mth.clamp(-headAt.xRot, -0.9F, 0.3F) + sway;
        } else {
            boolean bearded = (wears & (BEARD_FULL | BEARD_FORK | BEARD_SHORT)) != 0;
            show("beard", (wears & BEARD_FULL) != 0);
            show("fork", (wears & BEARD_FORK) != 0);
            show("short", (wears & BEARD_SHORT) != 0);
            show("moustache", bearded);
            show("braid_r", (wears & SIDE_BRAIDS) != 0);
            show("braid_l", (wears & SIDE_BRAIDS) != 0);
            show("bun", (wears & SIDE_BRAIDS) != 0 && (wears & HELM) == 0);
            show("helm", (wears & HELM) != 0);
            show("lamp", (wears & LAMP) != 0);
            show("mantle", (wears & MANTLE) != 0);
            show("belly", (wears & BELLY) != 0);
            float fall = Mth.clamp(-headAt.xRot, -1.0F, 0.2F) - step * 0.12F + sway;
            parts.get("beard").xRot = fall;
            parts.get("fork").xRot = fall;
            parts.get("beard").zRot = swing * 0.6F;
            parts.get("fork").zRot = swing;
            parts.get("braid_r").xRot = fall - 0.1F;
            parts.get("braid_l").xRot = fall - 0.1F;
        }
        show("cloak", (wears & CLOAK) != 0);
        ModelPart cloak = parts.get("cloak");
        cloak.xRot = 0.08F + step * 0.55F + sway;
        cloak.zRot = swing * 0.5F;
    }

    /** Draws the parts on a posed model. */
    static final class Layer extends net.minecraft.client.renderer.entity.layers.RenderLayer<FolkEntity, com.projectzero.client.anim.npc.NpcHumanoidModel<FolkEntity>> {
        private final FolkParts elf, dwarf;

        Layer(FolkRenderer parent, net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(parent);
            elf = new FolkParts(ctx.bakeLayer(ELF), People.ELVES);
            dwarf = new FolkParts(ctx.bakeLayer(DWARF), People.DWARVES);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, FolkEntity folk, float limbSwing, float amount,
                           float partial, float age, float yaw, float pitch) {
            if (folk.isInvisible()) return;
            FolkSkins.Skin skin = FolkSkins.of(folk);
            FolkParts p = folk.people() == People.ELVES ? elf : dwarf;
            var model = getParentModel();
            p.pose(folk, skin.wears(), model.head, folk.isSleeping() ? 0 : amount * 1.6F, age);
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(skin.parts()));
            int overlay = OverlayTexture.pack(0, OverlayTexture.v(folk.hurtTime > 0));
            pose.pushPose();
            model.head.translateAndRotate(pose);
            p.head.render(pose, out, light, overlay);
            pose.popPose();
            pose.pushPose();
            model.body.translateAndRotate(pose);
            p.body.render(pose, out, light, overlay);
            pose.popPose();
        }
    }
}
