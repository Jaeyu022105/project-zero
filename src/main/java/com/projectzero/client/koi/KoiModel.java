package com.projectzero.client.koi;

import com.projectzero.ProjectZero;
import com.projectzero.koi.KoiEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Bends the koi's chain of joints into a swimming wave that runs from the head back and grows toward the tail. It beats
 * while the fish speeds up and dies away in the glide; the body curls into turns; the breast fins row when it hangs
 * still and fold when it shoots off; the mouth and gill covers never quite rest.
 */
public class KoiModel extends HierarchicalModel<KoiEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("koi"), "main");
    /** Height of the middle line, in model pixels, so the fish sits in the middle of its box. */
    private static final float MIDDLE = 18.4F;

    private final ModelPart root, body, head, jaw, gillL, gillR, barbelL, barbelR, whiskerL, whiskerR, dorsal, dorsal2, pecL, pecR, pelL, pelR, anal;
    private final ModelPart[] spine;

    public KoiModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        gillL = head.getChild("gill_l");
        gillR = head.getChild("gill_r");
        barbelL = head.getChild("barbel_l");
        barbelR = head.getChild("barbel_r");
        whiskerL = head.getChild("whisker_l");
        whiskerR = head.getChild("whisker_r");
        dorsal = body.getChild("dorsal");
        pecL = body.getChild("pec_l");
        pecR = body.getChild("pec_r");
        pelL = body.getChild("pel_l");
        pelR = body.getChild("pel_r");
        ModelPart s1 = body.getChild("s1"), s2 = s1.getChild("s2"), s3 = s2.getChild("s3"), t1 = s3.getChild("tail1");
        dorsal2 = s1.getChild("dorsal2");
        anal = s2.getChild("anal");
        spine = new ModelPart[]{s1, s2, s3, t1, t1.getChild("tail2")};
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(KoiEntity e, float limb, float limbAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float pt = Mth.clamp(age - e.tickCount, 0F, 1F);
        float w = Mth.lerp(pt, e.waveO, e.wave), go = Mth.lerp(pt, e.effortO, e.effort), bend = Mth.lerp(pt, e.bendO, e.bend);
        float tilt = Mth.lerp(pt, e.tiltO, e.tilt), gulp = Mth.lerp(pt, e.gulpO, e.gulp), own = e.getId() * 1.7F;

        body.y = MIDDLE + Mth.sin(age * 0.05F + own) * 0.35F;
        body.xRot = -tilt;
        float beat = 0.10F + 0.24F * go;
        body.yRot = Mth.sin(w + 0.6F) * beat * 0.30F;
        body.zRot = bend * 0.35F;                                               // leans into a turn
        head.yRot = -Mth.sin(w + 0.2F) * beat * 0.45F + bend * 0.35F;
        for (int i = 0; i < spine.length; i++) {
            float f = (i + 1F) / spine.length;
            spine[i].yRot = Mth.sin(w - 0.85F * (i + 1)) * beat * (0.5F + 1.0F * f) - bend * (0.30F + 0.12F * i);
            if (i < 3) spine[i].xRot = tilt * 0.10F;
        }

        // Breathing: the mouth opens as the gill covers close.
        float breath = Mth.sin(age * (0.13F + 0.08F * go) + own);
        float open = 0.10F + 0.10F * breath + gulp * (0.32F + 0.30F * Mth.sin(age * 0.55F + own));
        jaw.xRot = Math.max(0F, open);
        jaw.z += -0.5F * gulp;                                                  // the lips push out to suck food in
        gillL.yRot = 0.10F - 0.09F * breath;
        gillR.yRot = -gillL.yRot;
        float drift = 0.12F * Mth.sin(age * 0.09F + own);
        barbelL.xRot += 0.5F * go + drift;
        barbelR.xRot += 0.5F * go - drift;
        whiskerL.xRot += 0.4F * go + drift;
        whiskerR.xRot += 0.4F * go - drift;

        float fold = Mth.clamp(go * 1.1F, 0F, 1F), row = 1F - 0.8F * fold;
        float beatL = Mth.sin(age * 0.17F + own), beatR = Mth.sin(age * 0.17F + own + 1.1F);
        pecL.zRot += 0.30F * beatL * row + 0.35F * fold;
        pecR.zRot -= 0.30F * beatR * row + 0.35F * fold;
        pecL.yRot += -0.75F * fold + 0.22F * Mth.cos(age * 0.17F + own) * row - bend * 0.6F;
        pecR.yRot += 0.75F * fold - 0.22F * Mth.cos(age * 0.17F + own + 1.1F) * row - bend * 0.6F;
        pecL.xRot += 0.18F * Mth.cos(age * 0.17F + own) * row;
        pecR.xRot += 0.18F * Mth.cos(age * 0.17F + own + 1.1F) * row;
        pelL.zRot += 0.12F * beatR * row + 0.2F * fold;
        pelR.zRot -= 0.12F * beatL * row + 0.2F * fold;
        // The back fin lies down in a burst, and its loose edge follows the wave.
        dorsal.xRot = -0.30F * fold;
        dorsal2.xRot = -0.18F * fold;
        dorsal.zRot = Mth.sin(w - 0.4F) * 0.10F;
        dorsal2.zRot = Mth.sin(w - 1.3F) * 0.14F;
        anal.zRot = Mth.sin(w - 2.0F) * 0.16F;
    }
}
