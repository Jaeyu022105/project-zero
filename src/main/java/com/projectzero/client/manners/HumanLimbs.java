package com.projectzero.client.manners;

import com.projectzero.client.anim.npc.NpcPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Lays an everyday pose over whatever a jointed person is doing already (§47). */
public final class HumanLimbs {
    private HumanLimbs() {}

    /**
     * Blends the given parts of {@code p} over the model with weight {@code w}. {@code j} holds the bends: right elbow,
     * left elbow, right knee, left knee. The head's pose is added to where it is looking; a negative drop lifts the
     * shoulders, a positive one sinks the whole upper body.
     */
    public static void lay(PlayerModel<?> m, float[] j, NpcPose p, float w, int parts) {
        if (w <= 0.001F) return;
        if ((parts & HumanClips.HEAD) != 0) {
            m.head.xRot += p.headX() * w;
            m.head.yRot += p.headY() * w;
            m.head.zRot += p.headZ() * w;
        }
        if ((parts & HumanClips.BODY) != 0) {
            m.body.xRot += p.bodyX() * w;
            m.body.yRot += p.bodyY() * w;
            m.body.zRot += p.bodyZ() * w;
        }
        if ((parts & HumanClips.RIGHT) != 0) {
            turn(m.rightArm, p.rArmX(), p.rArmY(), p.rArmZ(), w);
            j[0] = Mth.lerp(w, j[0], p.rElbow());
        }
        if ((parts & HumanClips.LEFT) != 0) {
            turn(m.leftArm, p.lArmX(), p.lArmY(), p.lArmZ(), w);
            j[1] = Mth.lerp(w, j[1], p.lElbow());
        }
        if ((parts & HumanClips.LEGS) != 0) {
            turn(m.rightLeg, p.rLegX(), p.rLegY(), p.rLegZ(), w);
            turn(m.leftLeg, p.lLegX(), p.lLegY(), p.lLegZ(), w);
            j[2] = Mth.lerp(w, j[2], p.rKnee());
            j[3] = Mth.lerp(w, j[3], p.lKnee());
        }
        float drop = p.bodyDropPx() * w;
        m.rightArm.y += drop;
        m.leftArm.y += drop;
        if (drop > 0F) {
            m.head.y += drop;
            m.body.y += drop;
        }
    }

    private static void turn(ModelPart part, float x, float y, float z, float w) {
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }
}
