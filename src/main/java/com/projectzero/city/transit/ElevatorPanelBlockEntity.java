package com.projectzero.city.transit;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Remembers, on the client, which elevator this panel belongs to so its screen can follow the car. */
public class ElevatorPanelBlockEntity extends BlockEntity {
    private @Nullable ElevatorBlockEntity car;
    private long lookAt;

    public ElevatorPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELEVATOR_PANEL.get(), pos, state);
    }

    public @Nullable ElevatorBlockEntity car() {
        if (level != null && level.getGameTime() >= lookAt && (car == null || car.isRemoved())) {
            lookAt = level.getGameTime() + 40;
            car = ElevatorBlockEntity.near(level, worldPosition);
        }
        return car;
    }
}
