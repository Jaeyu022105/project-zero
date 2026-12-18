package com.projectzero.worldgen;

import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Crystal Tundra outcrop: a cluster of tilted glowing mana-crystal shards, 4 to 16 blocks long,
 * bursting from a calcite base, with small mana crystals growing on the shards.
 */
public class CrystalOutcropFeature extends Feature<NoneFeatureConfiguration> {
    public CrystalOutcropFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        // Stay out of towns (owner playtest 2026-12-18: tsingy needles grew up through Alderbrook).
        if (com.projectzero.worldgen.civ.TownZones.touchesTown(ctx, ctx.origin(), 16)) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin().below();
        BlockState crystal = ModNature.MANA_CRYSTAL_BLOCK.get().defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // Calcite base.
        int br = 2 + r.nextInt(2);
        for (int dx = -br; dx <= br; dx++) for (int dz = -br; dz <= br; dz++) for (int dy = -2; dy <= 0; dy++) {
            if (dx * dx + dz * dz + dy * dy * 3 > br * br + 1) continue;
            p.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
            BlockState cur = level.getBlockState(p);
            if (cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.DIRT) || cur.is(BlockTags.SNOW) || cur.is(BlockTags.BASE_STONE_OVERWORLD))
                level.setBlock(p, Blocks.CALCITE.defaultBlockState(), 2);
        }
        int shards = 3 + r.nextInt(3);
        for (int s = 0; s < shards; s++) {
            double yaw = r.nextDouble() * Math.PI * 2, tilt = (s == 0 ? 0.16 : 0.42 + r.nextDouble() * 0.36);
            double dx = Math.sin(tilt) * Math.cos(yaw), dy = Math.cos(tilt), dz = Math.sin(tilt) * Math.sin(yaw);
            int len = (s == 0 ? 6 : 4) + r.nextInt(s == 0 ? 4 : 3);
            double rad = s == 0 ? 1.8 : 1.25 + r.nextDouble() * 0.35;
            for (int k = 0; k <= len; k++) {
                double t = k / (double) len;
                double rr = rad * (1 - t * 0.85);
                double cx = dx * k, cy = dy * k, cz = dz * k;
                int ri = (int) Math.ceil(rr);
                for (int ox = -ri; ox <= ri; ox++) for (int oy = -ri; oy <= ri; oy++) for (int oz = -ri; oz <= ri; oz++) {
                    // Diamond-cut cross sections make angular crystal faces instead of rounded trunks.
                    if (Math.abs(ox) + Math.abs(oy) + Math.abs(oz) > rr * 1.65 + 0.5) continue;
                    p.set(o.getX() + Mth.floor(cx + ox + 0.5), o.getY() + 1 + Mth.floor(cy + oy + 0.5), o.getZ() + Mth.floor(cz + oz + 0.5));
                    BlockState cur = level.getBlockState(p);
                    if (cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.SNOW)) level.setBlock(p, crystal, 2);
                }
            }
        }
        // Little crystals sprouting on the shards.
        for (int i = 0; i < 7; i++) {
            BlockPos at = o.offset(r.nextInt(5) - 2, 1 + r.nextInt(6), r.nextInt(5) - 2);
            if (!level.getBlockState(at).isAir()) continue;
            for (Direction d : Direction.values()) {
                if (!level.getBlockState(at.relative(d.getOpposite())).is(crystal.getBlock())) continue;
                level.setBlock(at, ModBlocks.MANA_CRYSTAL.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, d), 2);
                break;
            }
        }
        return true;
    }
}
