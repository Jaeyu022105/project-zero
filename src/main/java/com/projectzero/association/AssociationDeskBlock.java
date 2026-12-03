package com.projectzero.association;

import com.mojang.serialization.MapCodec;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenAssociationPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Hunter Association reception counter. It faces the player who places it, so the paneled
 * front with the Association crest is the side hunters walk up to; the staff side is open with a
 * shelf. It is not a full cube, so it must not hide the blocks around it (noOcclusion in ModBlocks).
 *
 * Overrides are public on purpose, as in AwakeningStoneBlock: that compiles whether Mojang made
 * the parent method public or protected.
 */
public class AssociationDeskBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<AssociationDeskBlock> CODEC = simpleCodec(AssociationDeskBlock::new);

    /** Collision parts for a desk facing north (front panel at low z), matching the block model. */
    private static final double[][] PARTS = {
            {0, 13, 0, 16, 15, 16},  // counter top
            {1, 0, 1, 15, 13, 3},    // front panel
            {1, 0, 3, 3, 13, 15},    // west side panel
            {13, 0, 3, 15, 13, 15},  // east side panel
    };
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] part : PARTS) shape = Shapes.or(shape, rotated(part, d));
            SHAPES.put(d, shape.optimize());
        }
    }

    public AssociationDeskBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<AssociationDeskBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) ModNetwork.sendToPlayer(sp, new OpenAssociationPacket(pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Turns a north-facing box clockwise (seen from above) to match the blockstate's y rotation. */
    private static VoxelShape rotated(double[] b, Direction facing) {
        double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
        int turns = switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        for (int i = 0; i < turns; i++) {
            double nx0 = 16 - z1, nx1 = 16 - z0;
            z0 = x0;
            z1 = x1;
            x0 = nx0;
            x1 = nx1;
        }
        return Block.box(x0, b[1], z0, x1, b[4], z1);
    }
}
