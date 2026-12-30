package com.projectzero.gates.red;

import com.projectzero.gates.red.world.UndersideWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The lamps of the city overhead in the Underside (§28b). Where each beam points is worked out from the gate's own
 * clock alone, so the server (who is caught) and the client (what is drawn) agree without a word between them.
 */
public final class Searchlights {
    private Searchlights() {}

    public static final int COUNT = 18;
    /** Half the width of the pool of light on the ground. */
    public static final double POOL = 5.0;
    /** Ticks in the light before it settles on you. */
    public static final int NOTICE_TICKS = 34;
    public static final int QUIET_TICKS = 300;
    public static final int COMING_DOWN = 3;

    /** Where lamp {@code i} hangs, from the origin. */
    public static Vec3 lamp(int i) {
        double a = i * 2.399963, r = 40 + 235 * Math.sqrt((i + 0.5) / COUNT);                                   // sunflower seeds: evenly spread, never in rows
        return new Vec3(Math.cos(a) * r, UndersideWorld.CEILING - 6, Math.sin(a) * r);
    }

    /** The middle of its pool on the ground, from the origin. */
    public static Vec3 pool(int i, double ticks) {
        Vec3 l = lamp(i);
        double t = ticks * (0.0075 + (i % 5) * 0.0011) + i * 1.7;
        double wide = 34 + (i % 4) * 7;
        return new Vec3(l.x + Mth.sin((float) t) * wide, 1, l.z + Mth.sin((float) (t * 0.73 + i)) * wide);
    }

    /** Whether any beam lies on this player with nothing in between. */
    public static boolean lights(Level level, BlockPos origin, double ticks, Player p) {
        Vec3 o = Vec3.atLowerCornerOf(origin), at = p.getEyePosition().subtract(o);
        for (int i = 0; i < COUNT; i++) {
            Vec3 l = lamp(i), g = pool(i, ticks);
            double share = (l.y - at.y) / (l.y - g.y);
            if (share <= 0.05 || share > 1.2) continue;
            Vec3 axis = l.add(g.subtract(l).scale(share));
            if (Math.hypot(at.x - axis.x, at.z - axis.z) > POOL * share) continue;
            HitResult hit = level.clip(new ClipContext(p.getEyePosition(), l.add(o), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(l.add(o)) < 24) return true;
        }
        return false;
    }
}
