package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Wild shrubs (DESIGN-DOCUMENT.md §48): mostly a thicket of one kind, close in its middle and loose at its edge, now and
 * then a single bush. Which kinds grow in a biome is said by the tags {@code shrub/<name>}. It stands on earth and sand,
 * never on what somebody built.
 */
public class WildShrubFeature extends Feature<NoneFeatureConfiguration> {
    private record Kind(TagKey<Biome> where, RegistryObject<Block> block) {}

    private static final List<Kind> KINDS = List.of(kind("bracken", ModNature.BRACKEN), kind("emberleaf", ModNature.EMBERLEAF), kind("dogrose", ModNature.DOGROSE),
            kind("moorbell", ModNature.MOORBELL), kind("silverbrush", ModNature.SILVERBRUSH), kind("juniper", ModNature.JUNIPER),
            kind("broadfan", ModNature.BROADFAN), kind("mirewillow", ModNature.MIREWILLOW));

    private static Kind kind(String name, RegistryObject<Block> block) {
        return new Kind(TagKey.create(Registries.BIOME, ProjectZero.id("shrub/" + name)), block);
    }

    public WildShrubFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        Holder<Biome> biome = level.getBiome(o);
        List<Kind> here = new ArrayList<>();
        for (Kind k : KINDS) if (biome.is(k.where)) here.add(k);
        if (here.isEmpty()) return false;
        BlockState shrub = here.get(r.nextInt(here.size())).block.get().defaultBlockState();
        boolean thicket = r.nextInt(3) > 0;
        double wide = 1.5 + r.nextDouble() * 3.0, long_ = wide * (0.5 + r.nextDouble() * 0.5), turn = r.nextDouble() * Math.PI;
        int tries = thicket ? 6 + (int) (wide * long_ * 1.6) : 1, placed = 0;
        for (int i = 0; i < tries; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = thicket ? r.nextDouble() : 0;       // even in the distance, so closest in the middle
            double u = Math.cos(a) * d * wide, v = Math.sin(a) * d * long_;
            BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    o.offset((int) Math.round(u * Math.cos(turn) - v * Math.sin(turn)), 0, (int) Math.round(u * Math.sin(turn) + v * Math.cos(turn))));
            if (Math.abs(p.getY() - o.getY()) > 12) continue;
            BlockState at = level.getBlockState(p), ground = level.getBlockState(p.below());
            if (!at.isAir() && !(at.canBeReplaced() && at.getFluidState().isEmpty()) || !(ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND))) continue;
            if (at.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) continue;
            level.setBlock(p, shrub, 2);
            placed++;
        }
        return placed > 0;
    }
}
