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

/**
 * {@code projectzero:sky_land}: the land of the third continent (DESIGN-DOCUMENT §36e). Great ranges rise out of wide
 * valley floors through a sea of clouds; between them lie flat highlands, fields of stone columns, stepped farm hills,
 * and rivers that cut gorges right through the ranges.
 *
 * <p>One place in the world has one {@link Column}. The terrain and the biome layout both read it, each through a
 * {@code part}, so a biome always sits on the land it was made for.
 */
public record SkyLandFunction(NoiseHolder noise, NoiseHolder ranges, Part part) implements DensityFunction.SimpleFunction,
        RangeShape.Hollowed {
    /** Blocks per unit of depth in {@code continent_three}'s noise settings. */
    public static final double BLOCKS_PER_DEPTH = 173.0;
    /** The top of the cloud sea. Kept in step with the sky's (client/sky/SkyState). */
    public static final int CLOUD_SEA = 214;
    public static final int SEA_LEVEL = 63;

    public enum Part implements StringRepresentable {
        /** Ground height, in depth units. */
        HEIGHT("height"),
        /** How firmly the ground keeps to that height; lower lets the 3D noise carve overhangs. */
        FACTOR("factor"),
        /** Sea below -0.5, land above, in the climate's continentalness. */
        CONTINENTS("continents"),
        /** Where ranges stand, 0..1, in the climate's erosion. */
        RANGES("ranges"),
        /** Highland towards 1, stone columns towards -1, in the climate's weirdness. */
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

    public static final KeyDispatchDataCodec<SkyLandFunction> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.<SkyLandFunction>mapCodec(i -> i.group(
                    NoiseHolder.CODEC.fieldOf("noise").forGetter(SkyLandFunction::noise),
                    NoiseHolder.CODEC.fieldOf("ranges").forGetter(SkyLandFunction::ranges),
                    Part.CODEC.fieldOf("part").forGetter(SkyLandFunction::part)
            ).apply(i, SkyLandFunction::new)));

    /** Everything known about one column. */
    private static final class Column {
        @Nullable NormalNoise of;
        int x, z;
        final double[] hollow = new double[1];
        double height, land, continents, ranges, highland, columns, warmth, wet;
    }

    private static final int REMEMBERED = 2048;
    /** Seven parts ask about the same column one after the other, so each thread keeps the last ones it worked out. */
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
            case FACTOR -> 9.0 - 3.0 * Math.max(c.columns, smooth(0.2, 0.7, c.ranges)) * c.land;
            case CONTINENTS -> c.continents;
            case RANGES -> c.ranges;
            case FORM -> c.highland - c.columns;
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
        return at(x, z, 7000, 1) + 0.35 * at(x, z, 2600, 2) + 0.12 * at(x, z, 700, 3) + 0.12;
    }

    private double highland(int x, int z, double continents) {
        return smooth(0.36, 0.43, at(x, z, 5200, 6) + 0.18 * at(x, z, 800, 7)) * smooth(-0.45, -0.2, continents);
    }

    private double columns(int x, int z, double land, double highland) {
        return smooth(0.42, 0.50, at(x, z, 3600, 8) + 0.15 * at(x, z, 600, 9)) * land * (1.0 - highland);
    }

    /** Distance to the middle of the nearest river, roughly in blocks. */
    private double river(int x, int z) {
        double wx = x + 300 * at(x, z, 900, 11), wz = z + 300 * at(x, z, 900, 12);
        return Math.abs(at(wx, wz, 3400, 10)) * 1700;
    }

    private double mass(int x, int z, double continents, double columns) {
        double m = smooth(-0.72, -0.05, at(x, z, 4200, 4) + 0.4 * at(x, z, 1700, 5)) * smooth(-0.5, -0.2, continents);
        return m * (1.0 - 0.9 * columns);
    }

    private double rangeMass(int x, int z) {
        double c = continents(x, z);
        double m = mass(x, z, c, columns(x, z, smooth(-0.62, -0.42, c), highland(x, z, c)));
        return m <= 0.0 ? 0.0 : m * (0.25 + 0.75 * smooth(25, 330, river(x, z)));
    }

    private static final RangeShape.Settings GREAT = new RangeShape.Settings(2000, 590, 0.115, 78, 300);

    private void work(Column c, int x, int z) {
        c.hollow[0] = 0.0;
        double continents = continents(x, z), land = smooth(-0.62, -0.42, continents);
        double highland = highland(x, z, continents), columns = columns(x, z, land, highland), river = river(x, z);
        c.continents = continents;
        c.land = land;
        c.highland = highland;
        c.columns = columns;
        c.ranges = mass(x, z, continents, columns);
        c.warmth = at(x, z, 4300, 14) + 0.2 * at(x, z, 500, 15);
        c.wet = at(x, z, 3900, 16) + 0.2 * at(x, z, 450, 17);

        double hills = smooth(-0.1, 0.5, at(x, z, 1900, 23)), farms = farmHills(c.warmth, c.wet) * (1 - highland) * (1 - columns);
        hills = Math.max(hills, farms);
        double y = 80 + (7 + 20 * hills) * at(x, z, 520, 20) + (3 + 7 * hills) * at(x, z, 190, 21) + 14 * hills + 112 * highland
                + farms * 26 * Math.max(0.0, at(x, z, 640, 24) + 0.35);
        // wooded hills in between, in some regions: long rounded backs up to 75 blocks over the plain
        double wild = smooth(-0.15, 0.30, at(x, z, 3100, 25)) * (1 - highland) * (1 - columns) * (1 - farms);
        if (wild > 0.0) y += wild * 75 * RangeShape.sq(Math.max(0.0, 1.0 - 1.7 * Math.abs(at(x, z, 900, 26) + 0.2 * at(x, z, 260, 27))));
        double range = land <= 0.0 ? -100 : RangeShape.height(ranges, GREAT, this::rangeMass, x, z, c.hollow);
        y += range >= 14 ? range : range <= -14 ? 0 : RangeShape.sq(range + 14) / 56;
        if (farms > 0.0 && y < 190) y += (stepped(y) - y) * farms;

        double bank = 14 + 10 * at(x, z, 800, 13);
        y = 54 + (y - 54) * smooth(bank, bank + 75, river);
        if (columns > 0.0) y += columns * stoneColumn(x, z);
        y = y * land + (1.0 - land) * (28 + 14 * at(x, z, 300, 22));
        if (y > 400) y = 400 + 130 * (1.0 - Math.exp((400 - y) / 130));     // the tallest crests stay under the sky's lid
        c.height = y;
    }

    /** 1 where the land is laid out in farm terraces. The biome layout uses the same test. */
    public static double farmHills(double warmth, double wet) {
        return smooth(-0.02, 0.06, warmth) * smooth(-0.13, -0.21, wet);
    }

    /** Treads four blocks high: flat fields with a short bank between them. */
    private static double stepped(double y) {
        final double tread = 4.0;
        double k = Math.floor(y / tread), f = y / tread - k;
        return (k + smooth(0.72, 1.0, f)) * tread + 0.4;
    }

    /** Height of a stone column above the gorge floor, or 0 between them. */
    private double stoneColumn(int x, int z) {
        final double cell = 125;
        double u = x + 18 * at(x, z, 60, 40), v = z + 18 * at(x, z, 60, 41);
        int ix = (int) Math.floor(u / cell), iz = (int) Math.floor(v / cell);
        double best = 0.0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int h = RangeShape.hash(ix + i + 9001, iz + j - 7001);
                if ((h >> 20 & 15) < 4) continue;
                double cx = (ix + i + 0.5 + ((h & 255) / 255.0 - 0.5) * 0.6) * cell;
                double cz = (iz + j + 0.5 + ((h >> 8 & 255) / 255.0 - 0.5) * 0.6) * cell;
                double r = 20 + 26 * (h >> 16 & 15) / 15.0, d = Math.sqrt(RangeShape.sq(u - cx) + RangeShape.sq(v - cz));
                if (d > r + 13) continue;
                best = Math.max(best, (130 + 110 * (h >> 24 & 15) / 15.0) * (1.0 - smooth(r - 3, r + 13, d)) + Math.max(0, 1 - d / r) * 14);
            }
        }
        return best;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new SkyLandFunction(visitor.visitNoise(noise), visitor.visitNoise(ranges), part));
    }

    @Override
    public double minValue() {
        return switch (part) {
            case HEIGHT -> 0.0;
            case FACTOR -> 6.0;
            case RANGES -> 0.0;
            default -> -3.0;
        };
    }

    @Override
    public double maxValue() {
        return switch (part) {
            case HEIGHT -> 540.0 / BLOCKS_PER_DEPTH;
            case FACTOR -> 9.0;
            case RANGES, FORM -> 1.0;
            default -> 3.0;
        };
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
