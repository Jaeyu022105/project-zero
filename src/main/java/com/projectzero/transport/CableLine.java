package com.projectzero.transport;

import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.building.BuildingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One cable car line, from the edge of a town up to a peak (DESIGN-DOCUMENT §36f). Two ropes with a car each: when one
 * goes up the other comes down, so there is always one at either end. The same station stands at both ends, its back,
 * where the ropes leave, toward the other. The client gets the lines whole and draws their ropes from this.
 */
public final class CableLine {
    /** The station's lot; the cars lie at x = 10 -/+ {@link #LANE}, z = {@link #BAY}, their floor {@link #DECK} over the lot's. */
    public static final int WIDTH = 21, DEPTH = 25, DECK = 4, BAY = 16, LANE = 5;
    /** The rope over a car's floor. */
    public static final double ROPE = 8.5;
    public static final String CAR = "cable_car";

    public final String id, town;
    /** Which way the station in the town lets its cars out. */
    public final Direction up;
    /** The middle of each station's lot, at its floor. */
    public final BlockPos valley;
    public @Nullable BlockPos summit;
    public final List<double[]> pylons = new ArrayList<>();
    /** How many of the summit station and the pylons stand; all of them when {@link #open()}. */
    int built;
    /** The land that way is taken or does not climb: the station stays without ropes. */
    boolean given;
    /** Whether the car on the right hand rope, looking up, is at the top. */
    boolean rightUp;
    final List<int[]> not = new ArrayList<>();

    private double[][][] path;

    public CableLine(String id, String town, Direction up, BlockPos valley) {
        this.id = id;
        this.town = town;
        this.up = up;
        this.valley = valley;
    }

    static CableLine of(String id, String town, SettlementPlan.BuildingLot lot) {
        return new CableLine(id, town, lot.facing().getOpposite(), new BlockPos(lot.centerX(), lot.floorY(), lot.centerZ()));
    }

    public boolean open() {
        return summit != null && built > pylons.size();
    }

    static SettlementPlan.BuildingLot lot(BlockPos at, Direction facing, String district) {
        return new SettlementPlan.BuildingLot(0, BuildingType.CABLE_STATION, district, at.getX(), at.getY(), at.getZ(), WIDTH, DEPTH, facing, at.asLong());
    }

    /** The block in the middle of a car's floor when it lies in its bay. {@code side}: 1 on the right looking up, else -1. */
    BlockPos bay(boolean top, int side) {
        Direction r = up.getClockWise();
        int out = (BAY - DEPTH / 2) * (top ? -1 : 1);
        return (top ? summit : valley).relative(up, out).relative(r, LANE * side).above(DECK);
    }

    /** Between the two cars, on the platform. */
    BlockPos platform(boolean top) {
        return (top ? summit : valley).above(DECK + 1);
    }

    private double[] mouth(boolean top) {
        BlockPos p = (top ? summit : valley).relative(up, (DEPTH / 2 + 2) * (top ? -1 : 1));
        return new double[]{p.getX() + 0.5, p.getY() + DECK + ROPE, p.getZ() + 0.5};
    }

    double[][] mouths() { return new double[][]{mouth(false), mouth(true)}; }

    /** The rope of one side as points {x, y, z, distance so far}, from bay to bay. */
    public double[][] rope(int side) {
        if (path == null) path = new double[][][]{trace(-1), trace(1)};
        return path[side > 0 ? 1 : 0];
    }

    private double[][] trace(int side) {
        double[] a = mouth(false), b = mouth(true);
        double len = Math.hypot(b[0] - a[0], b[2] - a[2]), px = -(b[2] - a[2]) / len * LANE * side, pz = (b[0] - a[0]) / len * LANE * side;
        Direction r = up.getClockWise();
        List<double[]> l = new ArrayList<>();
        BlockPos v = bay(false, side), s = bay(true, side);
        l.add(new double[]{v.getX() + 0.5, v.getY() + ROPE, v.getZ() + 0.5, 0});
        l.add(new double[]{a[0] + r.getStepX() * LANE * side, a[1], a[2] + r.getStepZ() * LANE * side, 0});
        for (double[] p : pylons) l.add(new double[]{p[0] + px, p[1], p[2] + pz, 0});
        l.add(new double[]{b[0] + r.getStepX() * LANE * side, b[1], b[2] + r.getStepZ() * LANE * side, 0});
        l.add(new double[]{s.getX() + 0.5, s.getY() + ROPE, s.getZ() + 0.5, 0});
        for (int i = 1; i < l.size(); i++) {
            double[] p = l.get(i - 1), q = l.get(i);
            q[3] = p[3] + Math.hypot(q[0] - p[0], q[2] - p[2]);
        }
        return l.toArray(new double[0][]);
    }

    public static double sag(double span) {
        return span < 24 ? 0 : Math.min(4, span * span * 0.0002);
    }

    double length(int side) {
        double[][] r = rope(side);
        return r[r.length - 1][3];
    }

    /** The point on the rope {@code along} blocks from the bay in the town. */
    Vec3 at(int side, double along) {
        double[][] r = rope(side);
        int i = 1;
        while (i < r.length - 1 && r[i][3] < along) i++;
        double[] a = r[i - 1], b = r[i];
        double span = Math.max(1.0E-6, b[3] - a[3]), t = Mth.clamp((along - a[3]) / span, 0, 1);
        return new Vec3(Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]) - sag(span) * 4 * t * (1 - t), Mth.lerp(t, a[2], b[2]));
    }

    /** The way a car points there: straight out of its station, and along the line in between. */
    float heading(int side, double along) {
        double[] a = mouth(false), b = mouth(true);
        float line = (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[2] - a[2]));
        double t = Mth.clamp((Math.min(along, length(side) - along) - 9) / 26, 0, 1);
        return up.toYRot() + Mth.wrapDegrees(line - up.toYRot()) * (float) (t * t * (3 - 2 * t));
    }

    // ------------------------------------------------------------------ saving and sending

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Id", id);
        t.putString("Town", town);
        t.putInt("Up", up.get2DDataValue());
        t.putLong("Valley", valley.asLong());
        if (summit != null) t.putLong("Summit", summit.asLong());
        ListTag l = new ListTag();
        for (double[] p : pylons) {
            CompoundTag c = new CompoundTag();
            c.putDouble("X", p[0]);
            c.putDouble("Y", p[1]);
            c.putDouble("Z", p[2]);
            l.add(c);
        }
        t.put("Pylons", l);
        t.putInt("Built", built);
        t.putBoolean("Given", given);
        t.putBoolean("RightUp", rightUp);
        return t;
    }

    public static CableLine load(CompoundTag t) {
        CableLine c = new CableLine(t.getString("Id"), t.getString("Town"), Direction.from2DDataValue(t.getInt("Up")), BlockPos.of(t.getLong("Valley")));
        if (t.contains("Summit")) c.summit = BlockPos.of(t.getLong("Summit"));
        ListTag l = t.getList("Pylons", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag p = l.getCompound(i);
            c.pylons.add(new double[]{p.getDouble("X"), p.getDouble("Y"), p.getDouble("Z")});
        }
        c.built = t.getInt("Built");
        c.given = t.getBoolean("Given");
        c.rightUp = t.getBoolean("RightUp");
        return c;
    }
}
