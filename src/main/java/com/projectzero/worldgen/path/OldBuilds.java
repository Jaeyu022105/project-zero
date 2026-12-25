package com.projectzero.worldgen.path;

import com.projectzero.worldgen.landmark.LandmarkStructure;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.List;

/** Where the old temples and other landmarks of a stretch of land will stand, whether it exists yet or not. */
final class OldBuilds {
    private OldBuilds() {}

    /** Furthest a landmark settles from the chunk it starts in, with its own half width. */
    private static final int REACH = 130;

    /** The ground each one takes up, for every landmark that comes near the box. Slow: never on the server thread. */
    static List<BoundingBox> near(ServerLevel level, int x0, int z0, int x1, int z1) {
        List<BoundingBox> out = new ArrayList<>();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        for (Holder<StructureSet> h : state.possibleStructureSets()) {
            StructureSet set = h.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement p) || set.structures().size() != 1) continue;
            Structure s = set.structures().get(0).structure().value();
            if (!(s instanceof LandmarkStructure)) continue;
            int cell = p.spacing() * 16;
            for (int cz = Math.floorDiv(z0 - REACH, cell); cz <= Math.floorDiv(z1 + REACH, cell); cz++) {
                for (int cx = Math.floorDiv(x0 - REACH, cell); cx <= Math.floorDiv(x1 + REACH, cell); cx++) {
                    ChunkPos c = p.getPotentialStructureChunk(state.getLevelSeed(), cx * p.spacing(), cz * p.spacing());
                    if (!p.isStructureChunk(state, c.x, c.z)) continue;
                    s.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), gen, gen.getBiomeSource(),
                            level.getChunkSource().randomState(), level.getStructureManager(), state.getLevelSeed(), c, level,
                            s.biomes()::contains)).ifPresent(stub -> out.add(stub.getPiecesBuilder().getBoundingBox()));
                }
            }
        }
        return out;
    }
}
