package com.projectzero.worldgen;

import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

/**
 * Every build of ours that stands in the wild: ruins, temples, lairs, World Trees, towers. A subclass only says whether
 * the ground suits it ({@link #findSite}); whether it may really stand there, with the other builds and the towns
 * around, is settled in one place for all of them ({@link WildSpacing}, DESIGN-DOCUMENT §47).
 */
public abstract class WildBuild extends Structure {
    protected WildBuild(StructureSettings settings) {
        super(settings);
    }

    /** A place for the build in this chunk, looking at nothing but the land. */
    protected abstract Optional<GenerationStub> findSite(GenerationContext ctx);

    /** Half the ground it takes up, in blocks. */
    public abstract int halfWidth();

    @Override
    protected final Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        // the quick questions first: most sites fall through on the land alone
        return findSite(ctx).filter(stub -> WildSpacing.mayStand(this, ctx));
    }

    /** As {@link #findValidGenerationPoint}, but without asking who else wants the place. */
    final boolean landSuits(GenerationContext ctx) {
        return findSite(ctx).filter(stub -> ctx.validBiome().test(ctx.biomeSource().getNoiseBiome(
                stub.position().getX() >> 2, stub.position().getY() >> 2, stub.position().getZ() >> 2, ctx.randomState().sampler()))).isPresent();
    }
}
