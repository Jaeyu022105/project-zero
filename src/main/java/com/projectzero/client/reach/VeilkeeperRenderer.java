package com.projectzero.client.reach;

import com.projectzero.client.wave.WaveClient;
import com.projectzero.client.wave.WaveModel;
import com.projectzero.client.wave.WaveRenderer;
import com.projectzero.reach.mob.VeilkeeperEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** The Bound Veilkeeper: the shared animator moves the judge; the clock behind him turns by itself and loses the swords he throws. */
final class VeilkeeperRenderer extends WaveRenderer<VeilkeeperEntity> {
    static final float SCALE = 3.25F;

    VeilkeeperRenderer(EntityRendererProvider.Context ctx) { super(ctx, new Model(ctx.bakeLayer(WaveClient.layer("veilkeeper"))), "veilkeeper", 2F, SCALE, false); }

    private static final class Model extends WaveModel<VeilkeeperEntity> {
        private final ModelPart dial;
        private final ModelPart[] hours = new ModelPart[12];

        Model(ModelPart root) {
            super(root, "veilkeeper", ReachClient.KEEPER);
            dial = root.getChild("dial");
            for (int h = 0; h < 12; h++) hours[h] = dial.getChild("hour_" + (h == 0 ? 12 : h));
        }

        @Override
        protected void ownParts(VeilkeeperEntity e, float partial) {
            dial.zRot = Mth.lerp(partial, e.dialOld, e.dial) * Mth.DEG_TO_RAD;
            for (int h = 0; h < 12; h++) hours[h].visible = e.onClock(h);
            if (e.deathTime > 0) dial.y += (float) Math.pow((e.deathTime + partial) / 20F, 2) * 14F;
        }
    }
}
