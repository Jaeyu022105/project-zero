package com.projectzero.sea.swell;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;

/** What the waves do to bodies and boats: the part of the water that is drawn over the blocks has to carry things too. */
public final class SeaSwimming {
    private SeaSwimming() {}

    /** How deep a swimmer hangs in the water, feet below the surface: the eyes just clear it. */
    private static final double HANG = 1.35;
    /** Below this a diver is out of the waves' reach and swims as in any water. */
    private static final double DIVE = 2.2;

    /** How far under the swell the feet are where there is no water block; 0 outside it. */
    public static double under(SeaService.Sea sea, LivingEntity e) {
        double still = sea.cover.still();
        if (e.getY() < still - DIVE - sea.swell.whirl.depth || e.getY() > still + 16) return 0;
        // the room kept clear for a whirlpool is water to whoever is in it, wherever its sheet stands just now
        if (e.level().getBlockState(e.blockPosition()).is(com.projectzero.registry.ModBlocks.HOLLOW_SEA.get())) return Math.max(0, sea.surface(e.getX(), e.getZ()) - e.getY());
        double floor = sea.floor(e.getX(), e.getZ());
        if (e.getY() < floor - DIVE) return 0;
        double top = sea.surface(e.getX(), e.getZ());
        return top - floor < 0.05 && floor >= still ? 0 : Math.max(0, top - e.getY());
    }

    /** One tick in the swell, on the side that moves this body. */
    public static void carry(SeaService.Sea sea, LivingEntity e, boolean up, boolean down) {
        double under = under(sea, e);
        if (under <= 0) return;
        Vec3 v = e.getDeltaMovement();
        double y = v.y, held = Math.min(1, under / HANG);
        if (down) y = Math.max(y - 0.02, -0.16);
        else {
            // gravity is taken back by as much of the body as is in the water; then it is drawn to its floating depth
            double want = (under - (up ? HANG - 0.45 : HANG)) * 0.22;
            y += (want - y) * 0.35 * held + 0.03 * held;
        }
        Vec3 run = sea.swell.whirl.current(e.getX(), e.getZ());
        e.setDeltaMovement(v.x * 0.94 + run.x * 0.16, Math.min(y, 0.6), v.z * 0.94 + run.z * 0.16);
        e.resetFallDistance();
    }

    /** A plain boat on the swell: carried up by a wave, dropped when it runs out from under it. */
    public static void carry(SeaService.Sea sea, Boat boat) {
        double still = sea.cover.still();
        if (boat.getY() < still - 1.2 || boat.getY() > still + 16) return;
        double top = sea.surface(boat.getX(), boat.getZ());
        if (top - still < 0.05) return;
        double gap = top - 0.32 - boat.getY();
        Vec3 v = boat.getDeltaMovement();
        if (gap > 0) boat.setDeltaMovement(v.x, Math.min(0.7, Math.max(v.y + 0.04, gap * 0.4)), v.z);
        boat.resetFallDistance();
    }

    static boolean swims(Player p) {
        return !p.isPassenger() && !p.isSpectator() && !p.getAbilities().flying && !p.isFallFlying();
    }

    /** The player's own game, once a tick. */
    public static void carryPlayer(Player p, boolean jumping) {
        SeaService.Sea sea = SeaService.of(p.level());
        if (sea != null && swims(p)) carry(sea, p, jumping, p.isShiftKeyDown());
    }
}
