package com.projectzero.furniture;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * A chair or armchair (DESIGN-DOCUMENT §17a furniture). Right-click to sit; sneak or jump off to stand.
 * It faces the player who places it, so you sit looking back the way you came. The model is drawn
 * facing north: the seat's front edge at low z, the backrest at high z.
 */
public class SeatBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SeatBlock> CODEC = simpleCodec(p -> new SeatBlock(p, new double[][]{{0, 0, 0, 16, 9, 16}}, 9));

    private final Map<Direction, VoxelShape> shapes;
    /** Height of the seat surface in pixels, where the sitter rests. */
    private final double seatPx;

    public SeatBlock(Properties properties, double[][] northParts, double seatPx) {
        super(properties);
        this.shapes = FurnitureShapes.byFacing(northParts);
        this.seatPx = seatPx;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<? extends HorizontalDirectionalBlock> codec() {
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
        return shapes.get(state.getValue(FACING));
    }

    public double seatHeight() {
        return seatPx / 16.0;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return FurnitureService.sit(player, pos, state.getValue(FACING), seatHeight())
                ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    // Wood and cloth burn like planks and wool do (Forge reads these from IForgeBlock).
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return 20;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return 5;
    }
}
