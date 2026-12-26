package com.projectzero.sea.ship;

import com.projectzero.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** The ships a player can sail (DESIGN-DOCUMENT §36l). All lengths in blocks, speeds in blocks per tick. */
public enum ShipKind {
    /** Three people and a small square sail. Quick to turn, thrown about in a storm. */
    FAERING(5.6, 1.9, 0.38, 0.95, 0.42, 0.030F, 2.4F, 1.0F, 24, new Vec3[]{
            new Vec3(0, 0.72, -1.75), new Vec3(0, 0.66, 1.35), new Vec3(0, 0.66, -0.65)}),
    /** A dragon-headed longship for nine. Slow to gather way and to turn, and hard to stop. */
    LONGSHIP(22.0, 4.8, 0.95, 2.35, 0.68, 0.010F, 1.15F, 0.55F, 120, new Vec3[]{
            new Vec3(0.0, 2.35, -7.4),
            new Vec3(1.05, 1.70, 4.6), new Vec3(-1.05, 1.70, 4.6), new Vec3(1.2, 1.70, 2.4), new Vec3(-1.2, 1.70, 2.4),
            new Vec3(1.2, 1.70, -2.4), new Vec3(-1.2, 1.70, -2.4), new Vec3(1.1, 1.70, -4.6), new Vec3(-1.1, 1.70, -4.6)});

    /** Stem to stern and side to side; keel to waterline at rest; keel to the top of the side amidships. */
    public final double length, beam, draft, side;
    public final double speed;
    /** How quickly it gathers way, degrees a tick it turns at full rudder, and how much a sea throws it about. */
    public final float gather, turn, lively;
    public final int health;
    /** Where people sit, from the keel amidships: x to the left, y up, z ahead. The first steers. */
    public final Vec3[] seats;

    ShipKind(double length, double beam, double draft, double side, double speed, float gather, float turn, float lively, int health, Vec3[] seats) {
        this.length = length;
        this.beam = beam;
        this.draft = draft;
        this.side = side;
        this.speed = speed;
        this.gather = gather;
        this.turn = turn;
        this.lively = lively;
        this.health = health;
        this.seats = seats;
    }

    public Item item() { return this == FAERING ? ModItems.FAERING.get() : ModItems.LONGSHIP.get(); }
}
