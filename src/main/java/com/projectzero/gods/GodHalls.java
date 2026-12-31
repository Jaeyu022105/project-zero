package com.projectzero.gods;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Where the gods' halls stand. The game's own search loads a chunk for every place it tries, on the server thread; this one
 * asks the world generator whether a hall would fit, on a worker thread, and touches no chunk.
 */
public final class GodHalls {
    private GodHalls() {}

    /** Squares of the placement grid searched round a point, outward: halls of one god stand 4,000 blocks apart and more (§47). */
    private static final int RINGS = 16;
    private static final Map<Long, BlockPos> FOUND = new ConcurrentHashMap<>();

    public static ResourceKey<Structure> structure(God god) {
        return ResourceKey.create(Registries.STRUCTURE, ProjectZero.id("hall_of_" + god.key()));
    }

    /** Finds the hall nearest to {@code from} and hands it over on the server thread; null when none is in reach. */
    public static void find(ServerLevel level, God god, BlockPos from, Consumer<@Nullable BlockPos> then) { find(level, structure(god), from, then); }

    /** The same for any lone build of the islands (the Cyclops' island and the titan's pit, §36t and §36u). */
    public static void find(ServerLevel level, ResourceKey<Structure> what, BlockPos from, Consumer<@Nullable BlockPos> then) {
        Holder<Structure> hall = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(what).orElse(null);
        if (hall == null) {
            then.accept(null);
            return;
        }
        RandomSpreadStructurePlacement grid = level.getChunkSource().getGeneratorState().getPlacementsForStructure(hall).stream()
                .filter(RandomSpreadStructurePlacement.class::isInstance).map(RandomSpreadStructurePlacement.class::cast).findFirst().orElse(null);
        if (grid == null) {
            then.accept(null);
            return;
        }
        long seed = level.getSeed();
        int cx = Math.floorDiv(from.getX() >> 4, grid.spacing()), cz = Math.floorDiv(from.getZ() >> 4, grid.spacing());
        CompletableFuture.supplyAsync(() -> {
            BlockPos best = null;
            for (int ring = 0; ring <= RINGS; ring++) {
                for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    ChunkPos at = grid.getPotentialStructureChunk(seed, (cx + dx) * grid.spacing(), (cz + dz) * grid.spacing());
                    BlockPos p = stands(level, hall.value(), what, at, seed);
                    if (p != null && (best == null || flat(p, from) < flat(best, from))) best = p;
                }
                // one more ring could still hold a nearer one only while the ring is closer than what was found
                if (best != null && flat(best, from) <= Math.pow((ring + 0.0) * grid.spacing() * 16, 2)) break;
            }
            return best;
        }, Util.backgroundExecutor()).whenCompleteAsync((p, error) -> {
            if (error != null) ProjectZero.LOGGER.warn("Search for {} failed", what.location(), error);
            then.accept(p);
        }, level.getServer());
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Math.pow(a.getX() - b.getX(), 2) + Math.pow(a.getZ() - b.getZ(), 2);
    }

    private static @Nullable BlockPos stands(ServerLevel level, Structure hall, ResourceKey<Structure> what, ChunkPos at, long seed) {
        long key = at.toLong() * 31 + what.location().hashCode() + seed;
        BlockPos known = FOUND.get(key);
        if (known != null) return known.equals(BlockPos.ZERO) ? null : known;
        var source = level.getChunkSource();
        StructureStart start = hall.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(),
                level.getStructureManager(), seed, at, 0, level, hall.biomes()::contains);
        BlockPos p = start.isValid() ? start.getBoundingBox().getCenter() : BlockPos.ZERO;
        if (FOUND.size() > 4000) FOUND.clear();
        FOUND.put(key, p);
        return p.equals(BlockPos.ZERO) ? null : p;
    }

    /** Tells the player which way a god's hall lies. */
    public static void point(ServerPlayer player, God god, boolean sayNothingFound) {
        ServerLevel islands = player.server.getLevel(Continent.FOURTH.dimension());
        if (islands == null || player.serverLevel() != islands) {
            player.sendSystemMessage(Component.translatable("message.projectzero.gods.hall.islands", god.title()));
            return;
        }
        find(islands, god, player.blockPosition(), p -> {
            if (player.hasDisconnected()) return;
            if (p == null) {
                if (sayNothingFound) player.sendSystemMessage(Component.translatable("message.projectzero.gods.hall.far", god.title()));
                return;
            }
            double dx = p.getX() - player.getX(), dz = p.getZ() - player.getZ();
            int far = (int) Math.round(Math.hypot(dx, dz) / 50) * 50;
            int way = Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4)), 8);
            player.sendSystemMessage(Component.translatable("message.projectzero.gods.hall", god.title(), far, Component.translatable("gods.projectzero.way." + way), p.getX(), p.getZ()));
        });
    }
}
