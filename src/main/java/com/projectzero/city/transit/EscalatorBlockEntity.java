package com.projectzero.city.transit;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Holds nothing: it only gives the client something to draw the moving steps for. */
public class EscalatorBlockEntity extends BlockEntity {
    public EscalatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ESCALATOR.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 0.5, 0);
    }
}
