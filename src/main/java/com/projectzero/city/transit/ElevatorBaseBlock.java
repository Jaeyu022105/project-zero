package com.projectzero.city.transit;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The machine at the bottom of a two by two elevator shaft (DESIGN-DOCUMENT §37b), set in the floor of the lowest stop.
 * Part 0 is the front left block, seen from inside facing the door ({@code facing}); it holds the car. Parts 1, 2 and 3
 * are the block to its right, the one behind it, and the one behind that right one.
 */
public class ElevatorBaseBlock extends BaseEntityBlock {
    public static final MapCodec<ElevatorBaseBlock> CODEC = simpleCodec(ElevatorBaseBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    /** How many of the stops are below the ground floor: with 1, the lowest stop is B1F. */
    public static final IntegerProperty BASEMENTS = IntegerProperty.create("basements", 0, 3);

    public ElevatorBaseBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(BASEMENTS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, BASEMENTS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Where a part sits, from part 0. */
    public static BlockPos partPos(BlockPos origin, Direction front, int part) {
        BlockPos p = (part & 1) == 1 ? origin.relative(front.getClockWise()) : origin;
        return part >= 2 ? p.relative(front.getOpposite()) : p;
    }

    public static BlockPos originOf(BlockPos pos, BlockState state) {
        Direction front = state.getValue(FACING);
        BlockPos p = (state.getValue(PART) & 1) == 1 ? pos.relative(front.getCounterClockWise()) : pos;
        return state.getValue(PART) >= 2 ? p.relative(front) : p;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new ElevatorBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.ELEVATOR.get(),
                level.isClientSide ? ElevatorBlockEntity::clientTick : ElevatorBlockEntity::serverTick);
    }

    /** Placed standing in front of the shaft: the door faces you. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        for (int part = 1; part < 4; part++) {
            if (!ctx.getLevel().getBlockState(partPos(ctx.getClickedPos(), s.getValue(FACING), part)).canBeReplaced()) return null;
        }
        return s;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        for (int part = 1; part < 4; part++) {
            level.setBlock(partPos(pos, state.getValue(FACING), part), state.setValue(PART, part), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        if (dir.getAxis().isVertical()) return state;
        Direction front = state.getValue(FACING);
        int part = state.getValue(PART);
        Direction side = (part & 1) == 1 ? front.getCounterClockWise() : front.getClockWise();
        Direction deep = part >= 2 ? front : front.getOpposite();
        return (dir == side || dir == deep) && !neighbour.is(this) ? Blocks.AIR.defaultBlockState() : state;
    }

    /** Sneak and right-click with an empty hand: sets how many stops count as basements. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive() || !player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            BlockPos origin = originOf(pos, state);
            int next = (state.getValue(BASEMENTS) + 1) % 4;
            for (int part = 0; part < 4; part++) {
                BlockPos p = partPos(origin, state.getValue(FACING), part);
                BlockState s = level.getBlockState(p);
                if (s.is(this)) level.setBlock(p, s.setValue(BASEMENTS, next), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            player.displayClientMessage(Component.translatable("message.projectzero.elevator.basements", next), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }
}
