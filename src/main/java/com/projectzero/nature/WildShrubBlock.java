package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A bush of the wild (DESIGN-DOCUMENT.md §48). One can push through it, and it rustles. */
public final class WildShrubBlock extends BiomeFloraBlock {
    public static final MapCodec<WildShrubBlock> CODEC = simpleCodec(WildShrubBlock::new);

    public WildShrubBlock(Properties properties) { super(properties, 7, 13); }

    @Override protected MapCodec<? extends BushBlock> codec() { return CODEC; }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide || !(entity instanceof LivingEntity) || entity.isSilent()) return;
        double moved = entity.position().subtract(entity.xOld, entity.yOld, entity.zOld).horizontalDistanceSqr();
        if (moved > 0.003 && level.random.nextInt(7) == 0) {
            level.playLocalSound(pos, getSoundType(state, level, pos, entity).getStepSound(), net.minecraft.sounds.SoundSource.BLOCKS,
                    0.18F, 0.8F + level.random.nextFloat() * 0.4F, false);
        }
    }
}
