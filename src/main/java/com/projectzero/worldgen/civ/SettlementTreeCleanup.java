package com.projectzero.worldgen.civ;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.town.FrontierTownStructure;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;

/**
 * Removes the trees that vanilla worldgen grows into worldgen towns (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Town pieces are placed in {@code surface_structures}; trees come later in
 * {@code vegetal_decoration}, and a tree from a neighbouring chunk can still drop leaves into a chunk
 * whose own features are done. Once a chunk is promoted to a full chunk all of its neighbours have
 * finished their features, so nothing will grow into it any more. New chunks that carry a Frontier
 * Town reference are queued on load and cleaned on the server thread a few per tick.
 */
public final class SettlementTreeCleanup {
    private SettlementTreeCleanup() {}

    private record Pending(ResourceKey<Level> dim, long chunk, int attempts, long notBefore) {}

    private static final ConcurrentLinkedQueue<Pending> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int PER_TICK = 4;
    private static final int MAX_ATTEMPTS = 40;
    /** A chunk with a tree reaching into a not-yet-loaded neighbour is tried again this many ticks later. */
    private static final int RETRY_TICKS = 60;

    /** Called from {@code ChunkEvent.Load} for newly generated chunks (any thread). */
    public static void onNewChunk(ServerLevel level, ChunkAccess chunk) {
        if (!hasTownReference(chunk) && !CivilizationSiteIndex.hasCandidateBeyondReach(level, chunk.getPos())) return;
        QUEUE.add(new Pending(level.dimension(), chunk.getPos().toLong(), 0, 0L));
    }

    /** Called every server tick for each level. */
    public static void tick(ServerLevel level) {
        if (QUEUE.isEmpty()) return;
        ArrayDeque<Pending> retry = new ArrayDeque<>();
        long now = level.getGameTime();
        int done = 0;
        int scanned = QUEUE.size();
        while (done < PER_TICK && scanned-- > 0) {
            Pending p = QUEUE.poll();
            if (p == null) break;
            if (!p.dim().equals(level.dimension()) || p.notBefore() > now) { retry.add(p); continue; }
            ChunkPos cp = new ChunkPos(p.chunk());
            LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x, cp.z);
            if (chunk == null) {
                if (p.attempts() < MAX_ATTEMPTS) retry.add(new Pending(p.dim(), p.chunk(), p.attempts() + 1, now + 1));
                continue;
            }
            try {
                int deferred = cleanChunk(level, chunk);
                // A tree that reaches into an unloaded chunk is left whole; look again once more of the town is loaded.
                if (deferred > 0 && p.attempts() < MAX_ATTEMPTS) {
                    retry.add(new Pending(p.dim(), p.chunk(), p.attempts() + 1, now + RETRY_TICKS));
                }
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Town tree cleanup failed in chunk {}: {}", cp, e.toString());
            }
            done++;
        }
        QUEUE.addAll(retry);
    }

    private static boolean hasTownReference(ChunkAccess chunk) {
        for (Structure s : chunk.getAllReferences().keySet()) {
            if (s instanceof FrontierTownStructure || s instanceof CivilizationStructure) return true;
        }
        return false;
    }

    /** Cleans one chunk; returns how many trees were left for later because they reach an unloaded chunk. */
    private static int cleanChunk(ServerLevel level, LevelChunk chunk) {
        int deferred = 0;
        ChunkPos cp = chunk.getPos();
        BoundingBox box = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(),
                cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
        // Only touch fully loaded chunks: never force a neighbour to load or generate from here.
        Predicate<BlockPos> loaded = pos -> level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;

        for (Map.Entry<Structure, LongSet> e : chunk.getAllReferences().entrySet()) {
            if (!(e.getKey() instanceof FrontierTownStructure || e.getKey() instanceof CivilizationStructure)) continue;
            for (long startChunk : e.getValue()) {
                ChunkPos sp = new ChunkPos(startChunk);
                ChunkAccess startAccess = level.getChunkSource().getChunk(sp.x, sp.z, ChunkStatus.STRUCTURE_STARTS, false);
                if (startAccess == null) continue;
                StructureStart start = startAccess.getStartForStructure(e.getKey());
                if (start == null || !start.isValid()) continue;
                for (StructurePiece piece : start.getPieces()) {
                    if (!(piece instanceof SettlementStructurePieces.TerrainPiece terrain)) continue;
                    BlockPos a = terrain.anchor();
                    // Cached-only lookup: never run SettlementPlanner.plan on the server thread when cold.
                    SettlementPlan plan = SettlementPlanner.getCachedPlan(
                            terrain.tierNumber(), a.getX(), a.getZ(), terrain.townSeed());
                    if (plan == null) {
                        deferred++;
                        continue;
                    }
                    deferred += SettlementVegetationGuard.clear(level, plan, box, loaded,
                            SettlementVegetationGuard.POST_GEN_FLAGS, false).deferred();
                    com.projectzero.worldgen.civ.building.Airport.sweep(level, plan, box);
                }
            }
        }

        // Also clean outer Tier 2–4 chunks (>8 chunks from start) whose structure reference wasn't linked by vanilla.
        // Strictly cached-only so a cold cache after server restart never plans a city/capital on the server thread.
        CivilizationSiteIndex.CachedBeyondReach beyond =
                CivilizationSiteIndex.findCachedPlansCoveringBeyondReach(level, cp);
        for (SettlementPlan plan : beyond.plans()) {
            deferred += SettlementVegetationGuard.clear(level, plan, box, loaded,
                    SettlementVegetationGuard.POST_GEN_FLAGS, false).deferred();
            com.projectzero.worldgen.civ.building.Airport.sweep(level, plan, box);
        }
        if (beyond.hadUncachedCandidate()) {
            deferred++;
        }
        return deferred;
    }
}
