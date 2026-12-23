package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.den.DenRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** A signal on a short post: green, or red while a train is coming on a {@link GhostRailBlock} nearby. */
public class SignalLampBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SignalLampBlock> CODEC = simpleCodec(SignalLampBlock::new);
    public static final BooleanProperty STOP = BooleanProperty.create("stop");
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 24, 12);

    public SignalLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(STOP, false));
    }

    @Override protected MapCodec<SignalLampBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, STOP); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    /** Turns the signals round {@code pos} red for {@code ticks}. */
    static void stopAround(ServerLevel level, BlockPos pos, int ticks) {
        int r = DenRules.SIGNAL_RANGE;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-r, -1, -r), pos.offset(r, 4, r))) {
            BlockState s = level.getBlockState(at);
            if (!(s.getBlock() instanceof SignalLampBlock) || s.getValue(STOP)) continue;
            level.setBlock(at, s.setValue(STOP, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(at.immutable(), s.getBlock(), ticks);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(STOP, false), Block.UPDATE_CLIENTS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.signal_lamp").withStyle(ChatFormatting.GRAY));
    }
}
