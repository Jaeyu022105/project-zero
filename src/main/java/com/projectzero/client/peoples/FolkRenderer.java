package com.projectzero.client.peoples;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.client.anim.Joints;
import com.projectzero.client.anim.npc.NpcHumanoidModel;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.peoples.FolkEntity;
import com.projectzero.peoples.People;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Elves and dwarves: one jointed body, built narrow for the one and short and broad for the other, with {@link FolkParts} on it. */
public class FolkRenderer extends NpcHumanoidRenderer<FolkEntity> {
    private final NpcHumanoidModel<FolkEntity> slim, wide;

    public FolkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
        slim = new Build(ctx.bakeLayer(Joints.PLAYER_SLIM), true);
        wide = new Build(ctx.bakeLayer(Joints.PLAYER), false);
        model = wide;
        addLayer(new FolkParts.Layer(this, ctx));
    }

    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FolkParts.ELF, FolkParts::elf);
        event.registerLayerDefinition(FolkParts.DWARF, FolkParts::dwarf);
    }

    @Override
    protected NpcHumanoidModel<FolkEntity> modelFor(FolkEntity folk) { return FolkSkins.of(folk).slim() ? slim : wide; }

    @Override
    public void render(FolkEntity folk, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = folk.people() == People.ELVES ? 0.45F : 0.55F;
        super.render(folk, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FolkEntity folk) { return FolkSkins.of(folk).skin(); }

    /** The shared NPC poses on another build: the joints keep their places on the changed body. */
    private static final class Build extends NpcHumanoidModel<FolkEntity> {
        private static final float LEG = 0.6F, TRUNK = 0.86F, WIDE = 1.24F, ARM = 1.16F;
        private float armX = 1, armY = 1;

        Build(ModelPart root, boolean slim) { super(root, slim); }

        @Override
        public void setupAnim(FolkEntity folk, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(folk, swing, amount, age, yaw, pitch);
            if (folk.people() == People.ELVES) {
                size(head, 0.96F, 0.98F, 0.96F);
                size(body, 0.94F, 1, 0.94F);
                arms(0.94F, 1.02F);
                legs(0.94F, 1);
                rightArm.x *= 0.95F;
                leftArm.x *= 0.95F;
            } else {
                // on a seat the hips stay as high as anybody's, and the short legs dangle
                float hips = 12 * (1 - LEG) * (1 - Mth.clamp(stateOf(folk).lastBodyDropPx / 5, 0, 1)), top = hips + 12 * (1 - TRUNK);
                size(head, 1.12F, 1.08F, 1.12F);
                size(body, WIDE, TRUNK, 1.3F);
                arms(ARM, TRUNK);
                legs(ARM, LEG);
                head.y += top;
                body.y += top;
                rightArm.y += top;
                leftArm.y += top;
                rightArm.x *= WIDE;
                leftArm.x *= WIDE;
                rightLeg.y += hips;
                leftLeg.y += hips;
                rightLeg.x = -2.35F;
                leftLeg.x = 2.35F;
            }
            hat.copyFrom(head);
            jacket.copyFrom(body);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }

        private static void size(ModelPart p, float x, float y, float z) {
            p.xScale = x;
            p.yScale = y;
            p.zScale = z;
        }

        private void arms(float across, float along) {
            armX = across;
            armY = along;
            size(rightArm, across, along, across);
            size(leftArm, across, along, across);
        }

        private void legs(float across, float along) {
            size(rightLeg, across, along, across);
            size(leftLeg, across, along, across);
        }

        @Override
        public void translateToHand(HumanoidArm side, PoseStack pose) {
            super.translateToHand(side, pose);
            pose.scale(1 / armX, 1 / armY, 1 / armX);      // tools keep their shape in a short arm
        }
    }
}
