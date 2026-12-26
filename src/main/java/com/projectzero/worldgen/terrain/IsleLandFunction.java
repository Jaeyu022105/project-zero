package com.projectzero.worldgen.terrain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

import static com.projectzero.worldgen.terrain.RangeShape.n;
import static com.projectzero.worldgen.terrain.RangeShape.smooth;
import static com.projectzero.worldgen.terrain.RangeShape.sq;

/**
 * {@code projectzero:isle_land}: the land of the fourth continent (DESIGN-DOCUMENT §36k). Large steep islands in a wide
 * sea: ranges that stand with their feet in the water, fjords that cut right through them, tablelands that end in sea
 * cliffs, low green shores for the towns, an ice cap here and there, and volcanoes whose lava runs down to the sea.
 *
 * <p>Built like {@link SkyLandFunction}: one place has one {@link Column}, and terrain and biomes both read it.
 */
public record IsleLandFunction(NoiseHolder noise, NoiseHolder ranges, Part part) implements DensityFunction.SimpleFunction,
        RangeShape.Hollowed {
    /** Blocks per unit of depth in {@code continent_four}'s noise settings. */
    public static final double BLOCKS_PER_DEPTH = 173.0;
    public static final int SEA_LEVEL = 63;
    /** {@link Part#FORM}: over this the ground is running lava, over the next bare ash, over the third old lava under moss. */
    public static final double MOLTEN = 1.5, ASH = 0.62, OLD_LAVA = 0.2;
    /** {@link Part#FORM}: over this (and under {@link #MOLTEN}) stands the water of a crater lake. */
    public static final double LAKE = 1.1;
    /** {@link Part#FORM}: under this lies the ice cap. */
    public static final double ICE = -0.5;

    public enum Part implements StringRepresentable {
        /** Ground height, in depth units. */
        HEIGHT("height"),
        /** How firmly the ground keeps to that height; lower lets the 3D noise carve overhangs. */
        FACTOR("factor"),
        /** Sea below 0, land above, in the climate's continentalness. */
        CONTINENTS("continents"),
        /** Where ranges stand, 0..1, in the climate's erosion. */
        RANGES("ranges"),
        /** Volcanoes above 0, ice below, in the climate's weirdness. */
        FORM("form"),
        WARMTH("warmth"),
        WET("wet");

        static final Codec<Part> CODEC = StringRepresentable.fromEnum(Part::values);
        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final KeyDispatchDataCodec<IsleLandFunction> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.<IsleLandFunction>mapCodec(i -> i.group(
                    NoiseHolder.CODEC.fieldOf("noise").forGetter(IsleLandFunction::noise),
                    NoiseHolder.CODEC.fieldOf("ranges").forGetter(IsleLandFunction::ranges),
                    Part.CODEC.fieldOf("part").forGetter(IsleLandFunction::part)
            ).apply(i, IsleLandFunction::new)));

    /** Everything known about one column. */
    private static final class Column {
        @Nullable NormalNoise of;
        int x, z;
        final double[] hollow = new double[1];
        double height, continents, ranges, form, warmth, wet, firm;
    }

    /** A volcano: its middle, how far its foot reaches, its height, its crater, and the flows that leave it. */
    private static final class Volcano {
        double x, z, reach, high, crater, deep, turn;
        int flows;                      // 0 for one that sleeps
    }

    private static final int REMEMBERED = 2048;
    private static final ThreadLocal<Column[]> COLUMNS = ThreadLocal.withInitial(() -> {
        Column[] all = new Column[REMEMBERED];
        for (int i = 0; i < REMEMBERED; i++) all[i] = new Column();
        return all;
    });

    @Override
    public double compute(FunctionContext at) {
        if (noise.noise() == null) return 0.0;          // not bound to a world yet
        Column c = column(at.blockX(), at.blockZ());
        return switch (part) {
            case HEIGHT -> c.height / BLOCKS_PER_DEPTH;
            case FACTOR -> c.firm;
            case CONTINENTS -> c.continents;
            case RANGES -> c.ranges;
            case FORM -> c.form;
            case WARMTH -> c.warmth;
            case WET -> c.wet;
        };
    }

    @Override
    public double hollow(int x, int z) {
        return noise.noise() == null ? 0.0 : column(x, z).hollow[0];
    }

    private Column column(int x, int z) {
        Column c = COLUMNS.get()[RangeShape.hash(x, z) & REMEMBERED - 1];
        if (c.of != noise.noise() || c.x != x || c.z != z) {
            work(c, x, z);
            c.x = x;
            c.z = z;
            c.of = noise.noise();
        }
        return c;
    }

    private double at(double x, double z, double wave, int channel) {
        return n(noise, x / wave, z / wave, channel);
    }

    // ---- where things stand; the ranges need these at neighbouring columns too

    private double continents(int x, int z) {
        return -0.11 + 0.66 * at(x, z, 4400, 1) + 0.60 * at(x, z, 2000, 2) + 0.24 * at(x, z, 640, 3) + 0.06 * at(x, z, 190, 4);
    }

    /** Distance to the middle of the nearest fjord, roughly in blocks; far away where the land has none. */
    private double fjord(int x, int z) {
        double wx = x + 260 * at(x, z, 800, 11), wz = z + 260 * at(x, z, 800, 12);
        double some = smooth(-0.15, -0.40, at(x, z, 5400, 13));
        return Math.abs(at(wx, wz, 2500, 10)) * 1250 + 900 * some;
    }

    private double mass(int x, int z, double continents) {
        return smooth(-0.16, 0.32, at(x, z, 3700, 5) + 0.35 * at(x, z, 1500, 6)) * smooth(0.0, 0.10, continents);
    }

    private double rangeMass(int x, int z) {
        double m = mass(x, z, continents(x, z));
        if (m <= 0.0) return 0.0;
        Volcano v = volcano(x, z);
        if (v != null) m *= smooth(0.55, 1.0, Math.hypot(x - v.x, z - v.z) / v.reach);
        return m;
    }

    private static final RangeShape.Settings GREAT = new RangeShape.Settings(1750, 560, 0.10, 82, 280);
    private static final double VOLCANO_CELL = 3800;

    /** The volcano whose foot reaches this column. Their cells keep them clear of each other. */
    private @Nullable Volcano volcano(int x, int z) {
        int ix = (int) Math.floor(x / VOLCANO_CELL), iz = (int) Math.floor(z / VOLCANO_CELL);
        // each world has its own: the noise says where this one's cells begin their numbers
        int seed = (int) (Math.round(noise.getValue(0.37, 0.0, 0.71) * 1.0E6) ^ Math.round(noise.getValue(91.13, 0.0, 17.9) * 1.0E6) << 7);
        int h = RangeShape.hash(ix * 31 + seed, iz * 17 - seed), g = RangeShape.hash(h, ix - iz);
        if ((h >>> 28) < 7) return null;
        Volcano v = new Volcano();
        v.reach = 850 + 800 * (g & 255) / 255.0;
        double room = VOLCANO_CELL - 2 * v.reach;
        v.x = ix * VOLCANO_CELL + v.reach + room * (h & 255) / 255.0;
        v.z = iz * VOLCANO_CELL + v.reach + room * (h >> 8 & 255) / 255.0;
        if (sq(x - v.x) + sq(z - v.z) >= sq(v.reach)) return null;
        // out at sea most of them never broke the surface
        if ((h >> 24 & 15) > 5 && continents((int) v.x, (int) v.z) < -0.05) return null;
        v.high = 0.27 * v.reach + 90 * (g >> 8 & 255) / 255.0;
        v.crater = 70 + 60 * (g >> 16 & 15) / 15.0;
        v.deep = 42 + 30 * (g >> 20 & 15) / 15.0;
        v.turn = (h >> 16 & 255) / 255.0 * 2 * Math.PI;
        v.flows = (g >>> 28) < 5 ? 0 : 1 + (g >> 24 & 3) % 3;
        if (v.flows == 0) {             // long asleep: its top fell in, and a lake with an islet lies there now
            v.crater = 0.17 * v.reach + 40 * (g >> 16 & 15) / 15.0;
            v.high = 100 + 0.18 * v.high;
        }
        return v;
    }

    /** The cone's height at a distance from its middle, before anything is cut out of it. */
    private static double cone(Volcano v, double d) {
        return (v.high + 60) * Math.pow(Math.max(0.0, 1 - Math.max(d, v.crater) / v.reach), 1.75) * 1.14;
    }

    private void work(Column c, int x, int z) {
        c.hollow[0] = 0.0;
        double continents = continents(x, z);
        double table = smooth(0.02, 0.22, at(x, z, 2700, 7) + 0.15 * at(x, z, 500, 8));
        double ice = smooth(0.40, 0.52, at(x, z, 4600, 9) + 0.12 * at(x, z, 600, 14)) * smooth(0.06, 0.16, continents);
        double fjord = fjord(x, z);
        Volcano v = volcano(x, z);
        double from = v == null ? 1 : Math.hypot(x - v.x, z - v.z) / v.reach;
        c.continents = continents;
        c.ranges = mass(x, z, continents);
        c.warmth = at(x, z, 4300, 15) + 0.2 * at(x, z, 500, 16);
        c.wet = at(x, z, 3900, 17) + 0.2 * at(x, z, 450, 18);

        // low green country near the shore, rolling hills further in, tablelands with a cliff for a coast
        double inland = smooth(0.03, 0.30, continents), hills = smooth(-0.2, 0.5, at(x, z, 1700, 20)) * inland;
        double y = 70 + 10 * inland + (4 + 20 * hills) * at(x, z, 480, 21) + (2.5 + 6 * hills) * at(x, z, 170, 22) + 26 * hills;
        y += table * (52 + 26 * at(x, z, 900, 23) + 7 * at(x, z, 140, 24));
        y += ice * (96 + 14 * at(x, z, 700, 25));
        double range = continents <= -0.02 ? -100 : RangeShape.height(ranges, GREAT, this::rangeMass, x, z, c.hollow);
        y += range >= 14 ? range : range <= -14 ? 0 : sq(range + 14) / 56;

        // the coast: a slow strand on low land, a wall where a tableland or a range comes to the sea
        double wall = Math.max(table, smooth(0.25, 0.7, c.ranges));
        double shore = smooth(-0.03 + 0.02 * wall, 0.10 - 0.078 * wall, continents);
        double bed = 44 - 34 * smooth(0.0, -0.35, continents) + 6 * at(x, z, 260, 26);
        double strand = Math.min(y, 58 + 90 * Math.max(0, continents + 0.03) / 0.13 * 0.16);
        y = bed + (y - bed) * shore;
        if (shore > 0 && shore < 1 && wall < 0.5) y = y + (Math.max(y, strand) - y) * (1 - 2 * wall) * smooth(0.0, 0.3, shore);

        // fjords: deep water between steep walls, all the way to the sea; never through a volcano
        double cut = 62 + 34 * at(x, z, 1100, 27), slope = 26 + 60 * smooth(0.1, 0.6, c.ranges);
        double open = 1 - (1 - smooth(cut, cut + slope, fjord)) * smooth(0.72, 0.95, from);
        double floor = Math.min(bed, 34 + 6 * at(x, z, 300, 28));
        y = floor + (y - floor) * open;

        double form = -ice, firm = 9.0 - 3.0 * smooth(0.2, 0.7, c.ranges);
        if (v != null) {
            // no cone is a circle: its foot runs out further where the lava went more often
            double angle = Math.atan2(z - v.z, x - v.x), bend = smooth(0.08, 0.5, from);
            double d = Math.min(1, from * (1 + bend * (0.17 * at(x, z, 1300, 36) + 0.07 * at(x, z, 420, 37)))) * v.reach;
            from = d / v.reach;
            double rough = 9 * at(x, z, 210, 30) + 4 * at(x, z, 80, 31), side = from * (1 - from) * 4;
            // water has cut ribs into the flanks
            double ribs = v.high * 0.09 * side * (0.5 + 0.5 * Math.sin(angle * (9 + (int) (v.reach) % 5) + 3.6 * at(x, z, 640, 32))) * (0.6 + 0.6 * at(x, z, 900, 38));
            double rim = cone(v, v.crater), lake = rim - v.deep;
            double yv = cone(v, d) - ribs + rough * Math.min(1, side * 2);
            boolean tarn = false;
            if (v.flows == 0) {
                // the wall comes down to the water in uneven steps, and nothing about the shore is round
                double in = d + 0.13 * v.crater * at(x, z, 150, 39) + 0.05 * v.crater * at(x, z, 55, 40);
                if (in < v.crater) {
                    double down = Math.min(1, (in / v.crater - 0.60) / 0.40), steps = 6;
                    double t = down * steps + 0.35 * at(x, z, 90, 41), whole = Math.floor(t);
                    double step = Math.max(0, Math.min(1, (whole + smooth(0.55, 1.0, t - whole)) / steps));
                    yv = lake + (yv - lake) * Math.min(1, step);
                    double ix = v.x + 0.2 * v.crater * Math.cos(v.turn), iz = v.z + 0.2 * v.crater * Math.sin(v.turn);
                    double islet = Math.hypot(x - ix, z - iz) / (0.21 * v.crater) + 0.25 * at(x, z, 45, 42);
                    if (islet < 1) yv = lake + 3 + 20 * smooth(1.0, 0.1, islet) + 3 * at(x, z, 30, 43);
                    else if (down <= 0) {
                        yv = lake;
                        tarn = true;
                    } else yv = Math.max(yv, lake + 2);
                }
            } else if (d < v.crater) yv = lake + (yv - lake) * smooth(v.crater * 0.55, v.crater * 0.98, d);
            double lava = v.flows > 0 && d < v.crater * 0.55 ? 1 : 0;
            for (int i = 0; i < v.flows; i++) {
                double way = v.turn + i * 2 * Math.PI / v.flows + 0.5 * i + 0.30 * at(d, i * 500 + v.x, 620, 33) + 0.05 * at(d, i * 500 + v.z, 130, 34);
                double off = Math.abs(Math.IEEEremainder(angle - way, 2 * Math.PI)) * Math.max(d, 1), wide = 7 + 9 * from;
                if (off > 60) continue;
                // out of the crater through a breach in its rim, then in a bed of its own
                double run = d <= v.crater ? lake : Math.min(lake - 0.02 * (d - v.crater), cone(v, d) - ribs - 6);
                double bank = 5 + 26 * smooth(0, 40, yv - run);
                double keep = smooth(wide, wide + bank, off);
                if (d > v.crater * 0.4) yv = run + (yv - run) * keep;
                if (off < wide - 1.5 && yv > SEA_LEVEL + 2.5) lava = 1;
            }
            double k = 26, over = Math.max(0, k - Math.abs(y - yv)) / k;
            boolean own = yv > y - 8;
            y = Math.max(y, yv) + (lava > 0 || tarn ? 0 : over * over * k * 0.25);
            tarn &= y <= yv;
            if (own) {
                double ash = v.flows > 0 ? smooth(0.98, 0.42, from) : 0.55 * smooth(0.8, 0.4, from);
                form = lava > 0 ? 2.0 : tarn ? 1.3 : Math.max(0.0, Math.min(1.0, ash + 0.10 * at(x, z, 240, 35)));
                firm = lava > 0 || tarn ? 24 : 12;
            }
        }
        if (y > 430) y = 430 + 90 * (1.0 - Math.exp((430 - y) / 90));     // the tallest crests stay under the sky's lid
        c.height = y;
        c.form = form;
        c.firm = firm;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new IsleLandFunction(visitor.visitNoise(noise), visitor.visitNoise(ranges), part));
    }

    @Override
    public double minValue() {
        return switch (part) {
            case HEIGHT, RANGES -> 0.0;
            case FACTOR -> 6.0;
            default -> -3.0;
        };
    }

    @Override
    public double maxValue() {
        return switch (part) {
            case HEIGHT -> 540.0 / BLOCKS_PER_DEPTH;
            case FACTOR -> 24.0;
            case RANGES -> 1.0;
            default -> 3.0;
        };
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
