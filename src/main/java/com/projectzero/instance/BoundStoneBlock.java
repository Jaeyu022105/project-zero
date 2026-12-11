package com.projectzero.instance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Unbreakable, blast-proof outer skin block for Project Zero instanced dimensions
 * ({@code projectzero:dungeon}, {@code projectzero:red_gate}, {@code projectzero:library})
 * and sealed structures (DESIGN-DOCUMENT.md §14).
 *
 * <p>Variants reuse existing vanilla textures via block model parents so players digging
 * to the edge of a themed dungeon meet matching stone that simply does not yield.
 */
public class BoundStoneBlock extends Block {
    public BoundStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }
}
