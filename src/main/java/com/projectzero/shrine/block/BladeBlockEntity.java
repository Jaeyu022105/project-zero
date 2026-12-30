package com.projectzero.shrine.block;

import com.projectzero.shrine.ShrineContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/** Drawn by the client: the great sword standing in its stone, and the chains on it. Also counts how long someone has pulled. */
public class BladeBlockEntity extends BlockEntity {
    private UUID puller;
    private long since, last;

    public BladeBlockEntity(BlockPos pos, BlockState state) {
        super(ShrineContent.BLADE_ENTITY.get(), pos, state);
    }

    /** Ticks that {@code who} has been pulling without letting go. */
    int pull(UUID who, long now) {
        if (!who.equals(puller) || now - last > 9) {
            puller = who;
            since = now;
        }
        last = now;
        return (int) (now - since);
    }

    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(14, 12, 14); }
}
