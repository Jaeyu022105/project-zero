package com.projectzero.sea.ship;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What a ship leaves on the water when she goes to pieces (DESIGN-DOCUMENT §36r). The big ones are cut out of her own
 * hull; {@link #PLANK} and {@link #BARREL} are the small stuff that bobs up between them.
 */
public enum ShipPiece {
    STERN, BOW, AFT_LEFT, AFT_RIGHT, FORE_LEFT, FORE_RIGHT, MAST, PLANK, BARREL;

    private static final List<ShipPiece> BIG = List.of(STERN, BOW, AFT_LEFT, AFT_RIGHT, FORE_LEFT, FORE_RIGHT, MAST), SMALL = List.of(STERN, BOW, AFT_LEFT, AFT_RIGHT, MAST);

    public static List<ShipPiece> of(ShipKind kind) { return kind == ShipKind.LONGSHIP ? BIG : SMALL; }

    /** Which piece a bit of the hull at x to the left and z ahead goes with. */
    public static ShipPiece at(ShipKind kind, double x, double z) {
        double end = kind.length * (kind == ShipKind.LONGSHIP ? 0.25 : 0.22);
        if (z < -end) return STERN;
        if (z > end) return BOW;
        boolean fore = kind == ShipKind.LONGSHIP && z >= 0;
        return x >= 0 ? fore ? FORE_LEFT : AFT_LEFT : fore ? FORE_RIGHT : AFT_RIGHT;
    }

    /** Where the middle of the piece was in the whole ship; the piece turns about it and floats at it. */
    public Vec3 middle(ShipKind kind) {
        double l = kind.length, b = kind.beam, s = kind.side;
        boolean big = kind == ShipKind.LONGSHIP;
        return switch (this) {
            case STERN -> new Vec3(0, s * 0.55, -l * 0.36);
            case BOW -> new Vec3(0, s * 0.55, l * 0.36);
            case AFT_LEFT -> new Vec3(b * 0.27, s * 0.42, big ? -l * 0.125 : 0);
            case AFT_RIGHT -> new Vec3(-b * 0.27, s * 0.42, big ? -l * 0.125 : 0);
            case FORE_LEFT -> new Vec3(b * 0.27, s * 0.42, l * 0.125);
            case FORE_RIGHT -> new Vec3(-b * 0.27, s * 0.42, l * 0.125);
            case MAST -> new Vec3(0, big ? 6.0 : 2.3, big ? 0.6 : 0.35);
            default -> Vec3.ZERO;
        };
    }

    /** Side of the box it is felt and stood on. */
    public float width(ShipKind kind) {
        if (this == PLANK) return 1.1F;
        if (this == BARREL) return 0.8F;
        return kind == ShipKind.LONGSHIP ? this == MAST ? 2.6F : 3.2F : 1.3F;
    }

    public float height(ShipKind kind) {
        if (this == PLANK) return 0.22F;
        if (this == BARREL) return 0.75F;
        return kind == ShipKind.LONGSHIP ? this == MAST ? 0.5F : 0.9F : 0.4F;
    }

    /** Ticks until it fills and goes down. The heavy ends of the hull go first, on end. */
    public int floats(ShipKind kind) {
        return switch (this) {
            case STERN -> 420;
            case BOW -> 620;
            case MAST -> 3600;
            case PLANK, BARREL -> 6000;
            default -> 4800;
        };
    }

    public boolean raft() { return this != STERN && this != BOW && this != PLANK; }

    public int planks(ShipKind kind) { return this == PLANK ? 1 : this == BARREL ? 2 : kind == ShipKind.LONGSHIP ? 6 : 2; }

    public static ShipPiece byOrdinal(int i) { return values()[Math.floorMod(i, values().length)]; }
}
