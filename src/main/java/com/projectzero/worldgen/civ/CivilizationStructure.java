package com.projectzero.worldgen.civ;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.town.TownRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Worldgen structure for Civilization Tiers 2–4 (Market Town, City, Kingdom Capital; DESIGN-DOCUMENT.md §16a, §16i).
 *
 * <p>Uses the exact same {@link SettlementPlanner} and {@link SettlementStructurePieces} pipeline as
 * Tier 1 {@link FrontierTownStructure}, never spawns near the origin spawn town, skips unsuitable sites
 * rather than forcing them, and runs {@link SettlementTreeCleanup} on newly loaded chunks.
 *
 * <p>TODO(continents): enforce one Tier 4 Kingdom Capital per continent dimension once §16g continents exist.
 */
public class CivilizationStructure extends Structure {
    public static final MapCodec<CivilizationStructure> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            settingsCodec(inst),
            Codec.intRange(2, 4).fieldOf("tier").forGetter(s -> s.tierNumber)
    ).apply(inst, CivilizationStructure::new));

    private final int tierNumber;

    public CivilizationStructure(StructureSettings settings, int tierNumber) {
        super(settings);
        this.tierNumber = tierNumber;
    }

    public int tierNumber() {
        return tierNumber;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        CivilizationTier tier = CivilizationTierRegistry.tier(tierNumber);
        if (!tier.implemented()) {
            return Optional.empty();
        }

        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();

        // Never place a Tier 2-4 city right on top of the Tier 1 spawn town near world origin
        double minOriginDist = switch (tierNumber) {
            case 2 -> 900.0;
            case 3 -> 1600.0;
            default -> 2400.0;
        };
        if (Math.hypot(x, z) < minOriginDist) {
            return Optional.empty();
        }

        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState());

        // Fast site check across the tier's footprint radius (zero chunk loading)
        SettlementPlanner.SiteScore score = SettlementPlanner.scoreSite(sampler, x, z, tier.maxDiameter() / 2);
        if (!score.suitable()) {
            return Optional.empty();
        }

        long townSeed = ctx.seed() ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L) ^ ((long) tierNumber * 9973L);
        SettlementPlan plan = SettlementPlanner.plan(sampler, x, z, townSeed, tier);
        int minRequiredLots = Math.max(24, tier.minBuildings() / 2);
        if (plan.lots.size() < minRequiredLots) {
            return Optional.empty();
        }

        BlockPos anchor = new BlockPos(x, score.centerY(), z);
        String name = TownRules.TOWN_NAMES.get(Math.floorMod((int) (townSeed ^ (townSeed >>> 19)), TownRules.TOWN_NAMES.size()));

        return Optional.of(new GenerationStub(plan.squareCenter, builder -> {
            builder.addPiece(new SettlementStructurePieces.TerrainPiece(plan, anchor, name));
            for (SettlementPlan.BuildingLot lot : plan.lots) {
                builder.addPiece(new SettlementStructurePieces.BuildingPiece(lot, plan.paletteId));
            }
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CIVILIZATION.get();
    }
}
