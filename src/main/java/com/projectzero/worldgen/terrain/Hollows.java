package com.projectzero.worldgen.terrain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.ProjectZero;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What gathers in the gullies of the great ranges (DESIGN-DOCUMENT §45). Snow slides and blows off the ribs and piles up
 * in the beds between them, so a mountain's snow hangs down its gullies in streaks and its ribs stand bare; what frost
 * breaks off the crags rolls down the same beds and lies there as loose rock. The land itself knows where its gullies
 * run ({@link RangeShape.Hollowed}). Extends {@link SurfaceRules} only to reach its protected context class.
 */
public final class Hollows extends SurfaceRules {
    private Hollows() {}

    private static final RangeShape.Hollowed NOWHERE = (x, z) -> 0.0;
    private static final Map<RandomState, RangeShape.Hollowed> LANDS = Collections.synchronizedMap(new WeakHashMap<>());
    /** The context keeps both to itself, so they are read by handle; without them nothing follows the gullies. */
    private static final @Nullable VarHandle CHUNK = handle("chunk", ChunkAccess.class), WORLD = handle("randomState", RandomState.class);

    private static @Nullable VarHandle handle(String name, Class<?> type) {
        try {
            return MethodHandles.privateLookupIn(Context.class, MethodHandles.lookup()).findVarHandle(Context.class, name, type);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Snow won't follow the gullies: no {}", name, e);
            return null;
        }
    }

    /** The land of a world that knows its gullies; one that is 0 everywhere where the terrain has none of our ranges. */
    public static RangeShape.Hollowed of(RandomState world) {
        RangeShape.Hollowed known = LANDS.get(world);
        if (known != null) return known;
        RangeShape.Hollowed[] found = {NOWHERE};
        world.router().depth().mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction f) {
                if (f instanceof RangeShape.Hollowed h) found[0] = h;
                return f;
            }
        });
        LANDS.put(world, found[0]);
        return found[0];
    }

    /**
     * Runs {@code then} above a line that hangs {@code down} blocks lower in the bed of a gully and stands {@code up}
     * blocks higher on a rib, on ground no steeper than {@code steep} (blocks up per block along) and up to
     * {@code more} steeper in a bed, where it lies deeper.
     */
    public static RuleSource above(int line, int down, int up, double steep, double more, RuleSource then) {
        return new Gathers(line, down, up, steep, more, -2.0, then);
    }

    /** As {@link #above}, only in beds: where the land is hollower than {@code from}. */
    public static RuleSource inBeds(int line, double from, double steep, RuleSource then) {
        return new Gathers(line, 0, 0, steep, 0.0, from, then);
    }

    public record Gathers(int line, int down, int up, double steep, double more, double from, RuleSource then) implements RuleSource {
        public static final KeyDispatchDataCodec<Gathers> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.fieldOf("line").forGetter(Gathers::line),
                Codec.INT.fieldOf("down").forGetter(Gathers::down),
                Codec.INT.fieldOf("up").forGetter(Gathers::up),
                Codec.DOUBLE.fieldOf("steep").forGetter(Gathers::steep),
                Codec.DOUBLE.fieldOf("more").forGetter(Gathers::more),
                Codec.DOUBLE.fieldOf("from").forGetter(Gathers::from),
                RuleSource.CODEC.fieldOf("then").forGetter(Gathers::then)).apply(i, Gathers::new)));

        @Override
        public KeyDispatchDataCodec<? extends RuleSource> codec() {
            return CODEC;
        }

        @Override
        public SurfaceRule apply(Context context) {
            if (CHUNK == null || WORLD == null) return (x, y, z) -> null;
            ChunkAccess chunk = (ChunkAccess) CHUNK.get(context);
            RangeShape.Hollowed land = of((RandomState) WORLD.get(context));
            SurfaceRule rule = then.apply(context);
            // the same all the way down a column: the height from which this one holds
            int[] last = {Integer.MIN_VALUE, 0, 0};
            return (x, y, z) -> {
                if (y < line - down) return null;
                if (last[0] != x || last[1] != z) {
                    last[0] = x;
                    last[1] = z;
                    last[2] = from(chunk, land, x, z);
                }
                return y >= last[2] ? rule.tryApply(x, y, z) : null;
            };
        }

        private int from(ChunkAccess chunk, RangeShape.Hollowed land, int x, int z) {
            double slope = SteepGround.rise(chunk, x & 15, z & 15) / 4.0;
            if (slope > (steep + more) * (steep + more)) return Integer.MAX_VALUE;
            double hollow = land.hollow(x, z);
            if (hollow < from) return Integer.MAX_VALUE;
            double most = steep + more * RangeShape.smooth(0.05, 0.35, hollow);
            if (slope > most * most) return Integer.MAX_VALUE;
            // a few blocks up and down from column to column, so the line frays instead of being drawn
            double fray = (RangeShape.hash(x, z) & 255) / 255.0 * 6.0 - 3.0;
            return (int) Math.round(line - down * Math.max(0.0, hollow) + up * Math.max(0.0, -hollow) + fray);
        }
    }
}
