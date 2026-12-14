package com.projectzero.transport.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A train's sliding door. It keeps the vanilla door's states and pairing (a second door next
 * to the first gets the other hinge), but the leaf sits in the middle of the wall and slides
 * sideways into the car body instead of swinging. Models: tools/textures/train_parts.py.
 */
public class TrainSlidingDoorBlock extends DoorBlock {
    public static final MapCodec<TrainSlidingDoorBlock> CODEC = simpleCodec(TrainSlidingDoorBlock::new);
    private static final Map<Direction, VoxelShape> CLOSED = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> OPEN_LEFT = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> OPEN_RIGHT = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            CLOSED.put(d, TrainPartBlock.rotated(new double[]{0, 0, 6.5, 16, 16, 9.5}, d));
            OPEN_LEFT.put(d, TrainPartBlock.rotated(new double[]{0, 0, 6.5, 3, 16, 9.5}, d));
            OPEN_RIGHT.put(d, TrainPartBlock.rotated(new double[]{13, 0, 6.5, 16, 16, 9.5}, d));
        }
    }

    public TrainSlidingDoorBlock(Properties properties) {
        super(BlockSetType.COPPER, properties);
    }

    @Override
    public MapCodec<TrainSlidingDoorBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction f = state.getValue(FACING);
        if (!state.getValue(OPEN)) return CLOSED.get(f);
        return state.getValue(HINGE) == DoorHingeSide.LEFT ? OPEN_LEFT.get(f) : OPEN_RIGHT.get(f);
    }
}
