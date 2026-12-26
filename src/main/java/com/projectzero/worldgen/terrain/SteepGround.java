package com.projectzero.worldgen.terrain;

import com.projectzero.ProjectZero;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/**
 * Surface rule {@code projectzero:if_steep}: runs {@code then} on steep ground, whichever way it faces. Vanilla's own
 * test only sees slopes that fall north or west, so a mountain had rock on two of its sides and a smooth coat of
 * grass or snow on the others. Extends {@link SurfaceRules} only to reach its protected context class.
 */
public final class SteepGround extends SurfaceRules {
    private SteepGround() {}

    /** The context keeps its chunk to itself, so it is read by handle; without one, vanilla's test has to do. */
    private static final @Nullable VarHandle CHUNK = chunkHandle();
    /** Squared height difference across two blocks that counts as steep: about 58 degrees. */
    private static final int STEEP = 10;

    private static @Nullable VarHandle chunkHandle() {
        try {
            return MethodHandles.privateLookupIn(Context.class, MethodHandles.lookup())
                    .findVarHandle(Context.class, "chunk", ChunkAccess.class);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Steep ground: using the game's own test", e);
            return null;
        }
    }

    public static RuleSource rule(RuleSource then) {
        return new IfSteep(then);
    }

    public record IfSteep(RuleSource then) implements RuleSource {
        public static final KeyDispatchDataCodec<IfSteep> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(
                i -> i.group(RuleSource.CODEC.fieldOf("then").forGetter(IfSteep::then)).apply(i, IfSteep::new)));

        @Override
        public KeyDispatchDataCodec<? extends RuleSource> codec() {
            return CODEC;
        }

        @Override
        public SurfaceRule apply(Context context) {
            if (CHUNK == null) return SurfaceRules.ifTrue(SurfaceRules.steep(), then).apply(context);
            ChunkAccess chunk = (ChunkAccess) CHUNK.get(context);
            SurfaceRule rule = then.apply(context);
            // the answer is the same all the way down a column
            int[] last = {Integer.MIN_VALUE, 0, 0};
            return (x, y, z) -> {
                if (last[0] != x || last[1] != z) {
                    last[0] = x;
                    last[1] = z;
                    last[2] = steep(chunk, x & 15, z & 15) ? 1 : 0;
                }
                return last[2] == 1 ? rule.tryApply(x, y, z) : null;
            };
        }
    }

    private static boolean steep(ChunkAccess chunk, int x, int z) {
        return rise(chunk, x, z) >= STEEP;
    }

    /** Squared height difference across two blocks. */
    static int rise(ChunkAccess chunk, int x, int z) {
        int x0 = Math.max(x - 1, 0), x1 = Math.min(x + 1, 15), z0 = Math.max(z - 1, 0), z1 = Math.min(z + 1, 15);
        int dx = height(chunk, x1, z) - height(chunk, x0, z), dz = height(chunk, x, z1) - height(chunk, x, z0);
        // at a chunk's edge only one neighbour is known, so the drop over it counts double
        if (x1 - x0 == 1) dx *= 2;
        if (z1 - z0 == 1) dz *= 2;
        return dx * dx + dz * dz;
    }

    private static int height(ChunkAccess chunk, int x, int z) {
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }
}
