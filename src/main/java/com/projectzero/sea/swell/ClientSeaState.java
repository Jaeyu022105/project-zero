package com.projectzero.sea.swell;

import com.projectzero.network.WhirlPacket;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** What the server last said about the sea; no client imports, so the packet can write it. Read by {@code client/sea/swell/ClientSwell}. */
public final class ClientSeaState {
    private ClientSeaState() {}

    public static volatile float rough;
    private static @Nullable WhirlPacket whirl;
    private static int silence;

    public static void told(WhirlPacket packet) {
        whirl = packet;
        silence = 0;
    }

    public static void forgetWhirl() { whirl = null; }

    /** Once a tick: brings the whirlpool on this side to where the server has it, without jumps. */
    public static void steer(Whirl w) {
        WhirlPacket p = whirl;
        if (p == null || ++silence > 80) {
            w.want = 0;
            w.hole = 0;
            w.pace = 0.02F;
        } else {
            boolean fresh = w.shut() || Math.abs(w.x - p.x()) + Math.abs(w.z - p.z()) > 1;
            w.x = p.x();
            w.z = p.z();
            w.radius = p.radius();
            w.depth = p.depth();
            w.want = p.want();
            w.pace = p.pace();
            w.pull = p.pull();
            w.hole = p.hole();
            if (silence == 1) {
                if (p.ringAge() >= 0 && w.ringAge < 0) {
                    w.ringAge = p.ringAge();
                    w.ringHigh = p.ringHigh();
                }
                if (fresh) {
                    w.open = w.openBefore = p.open();
                    w.turned = p.turned();
                } else {
                    w.open += (p.open() - w.open) * 0.3F;
                    w.turned += Mth.wrapDegrees(Math.toDegrees(p.turned() - w.turned)) * Mth.DEG_TO_RAD * 0.2;
                }
            }
        }
        w.tick();
    }
}
