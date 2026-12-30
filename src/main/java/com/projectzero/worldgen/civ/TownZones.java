package com.projectzero.worldgen.civ;

import com.projectzero.worldgen.landmark.LandmarkStructure;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Lets big worldgen features stay out of towns (DESIGN-DOCUMENT.md §16a). Giant elder trees, floating islands, sky
 * fragments and arches, and ancient gates are skipped when anything they would build could touch a town, instead
 * of being built and then cut up by the town or the tree cleanup (owner playtests 2026-12-13/14: a gate in a house,
 * elder tree leaf clouds and glow-berry vines floating over the village). Landmarks count too: a lake from the next
 * chunk used to settle on a gorge bridge.
 */
public final class TownZones {
    private TownZones() {}

    /**
     * True when a feature reaching {@code reach} blocks sideways from {@code o} could touch a town or a landmark: a
     * town or landmark structure referenced by the chunks under it,
     * a cached town plan (the spawn town is planned before its chunks generate),
     * or a Tier 2-4 slice beyond vanilla's structure reach.
     */
    public static boolean touchesTown(FeaturePlaceContext<?> ctx, BlockPos o, int reach) {
        WorldGenLevel level = ctx.level();
        for (int cx = (o.getX() - reach) >> 4; cx <= (o.getX() + reach) >> 4; cx++) {
            for (int cz = (o.getZ() - reach) >> 4; cz <= (o.getZ() + reach) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                // In worldgen the region hands out its own chunks. On a live world (the place command) never load
                // or wait: half-loaded chunks at the edge of loaded ground would hang the server tick.
                ChunkAccess chunk = level instanceof net.minecraft.server.level.WorldGenRegion
                        ? level.getChunk(cx, cz)
                        : level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_REFERENCES, false);
                if (chunk == null) continue;
                for (Structure s : chunk.getAllReferences().keySet()) {
                    if (s instanceof FrontierTownStructure || s instanceof CivilizationStructure
                            || s instanceof LandmarkStructure
                            || s instanceof com.projectzero.peoples.settle.SettlementStructure
                            || s instanceof com.projectzero.worldgen.WorldTreeStructure tree && tree.settled()
                            || s instanceof com.projectzero.worldgen.ScaldingGateStructure
                            || s instanceof com.projectzero.worldgen.GlassHollowStructure) return true;
                }
            }
        }
        for (int dx = -reach; dx <= reach; dx += Math.max(1, reach)) {
            for (int dz = -reach; dz <= reach; dz += Math.max(1, reach)) {
                if (SettlementPlanner.findCachedPlanCovering(Continent.orFirst(level.getLevel()), o.getX() + dx, o.getZ() + dz) != null) return true;
            }
        }
        ServerLevel server = level.getLevel();
        if (server != null && Continent.isContinent(server)) {
            ChunkPos cp = new ChunkPos(o);
            if (CivilizationSiteIndex.hasCandidateBeyondReach(server, cp)
                    && !CivilizationSiteIndex.findSitesCoveringBeyondReach(server, cp, ctx.chunkGenerator(), level,
                            server.getChunkSource().randomState()).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
