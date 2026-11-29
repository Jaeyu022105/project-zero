package com.projectzero.nature;

import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.MossBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Mana moss spreads across nearby soil when bonemealed, like its vanilla counterpart. */
public final class CrystalMossBlock extends MossBlock {
    public CrystalMossBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (int attempt = 0; attempt < 16; attempt++) {
            BlockPos target = pos.offset(random.nextInt(7) - 3, random.nextInt(5) - 2, random.nextInt(7) - 3);
            if (!level.getBlockState(target).is(BlockTags.DIRT) || !level.getBlockState(target.above()).isAir()) continue;
            BlockState moss = ModNature.CRYSTAL_MOSS.get().defaultBlockState();
            if (!moss.canSurvive(level, target)) continue;
            level.setBlock(target, moss, 3);
            if (random.nextInt(4) == 0) {
                BlockPos carpet = target.above();
                BlockState cover = ModNature.CRYSTAL_MOSS_CARPET.get().defaultBlockState();
                if (cover.canSurvive(level, carpet)) level.setBlock(carpet, cover, 3);
            }
        }
    }
}
