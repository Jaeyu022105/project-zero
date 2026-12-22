package com.projectzero.city.transit;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Client-side slide of one elevator door leaf. */
public class ElevatorDoorBlockEntity extends BlockEntity {
    private float open, openOld;

    public ElevatorDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELEVATOR_DOOR.get(), pos, state);
    }

    void slide(boolean opening) {
        openOld = open;
        open = Math.clamp(open + (opening ? 0.09F : -0.09F), 0F, 1F);
    }

    public float open(float partial) {
        return openOld + (open - openOld) * partial;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1, 0, 1).expandTowards(0, 1, 0);
    }
}
