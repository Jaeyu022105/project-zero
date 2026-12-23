package com.projectzero.den.block;

import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenGates;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.GhostTrainEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Track of the Lost Line. A player's step (or redstone) lights the whole straight run and turns the signals red; a
 * moment later a {@link GhostTrainEntity} runs it from end to end and hits everything on it, monsters too. Sneaking
 * across does not wake it.
 */
public class GhostRailBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public GhostRailBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS, LIT); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel sl && entity instanceof Player p && !p.isSpectator() && !p.isSteppingCarefully() && call(sl, pos, state)) {
            p.displayClientMessage(Component.translatable("message.projectzero.rail.warning").withStyle(ChatFormatting.RED), true);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved) {
        if (level instanceof ServerLevel sl && sl.hasNeighborSignal(pos)) call(sl, pos, state);
    }

    /** Calls a train along the run this rail belongs to. False while one is already on its way. */
    public static boolean call(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof GhostRailBlock) || state.getValue(LIT)) return false;
        Direction.Axis axis = state.getValue(AXIS);
        Direction along = Direction.fromAxisAndDirection(axis, level.random.nextBoolean() ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        BlockPos start = end(level, pos, along.getOpposite(), axis), stop = end(level, pos, along, axis);
        int length = start.distManhattan(stop) + 1;
        int busy = DenRules.TRAIN_WARNING_TICKS + (int) (length / DenRules.TRAIN_SPEED) + 20;
        for (int i = 0; i < length; i++) {
            BlockPos at = start.relative(along, i);
            BlockState s = level.getBlockState(at);
            if (!isRail(s, axis)) continue;
            level.setBlock(at, s.setValue(LIT, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(at, s.getBlock(), busy);
        }
        SignalLampBlock.stopAround(level, pos, busy);
        Vec3 from = Vec3.atBottomCenterOf(start.above()).subtract(Vec3.atLowerCornerOf(along.getNormal()).scale(1.5));
        level.addFreshEntity(GhostTrainEntity.onRails(level, from, along, length + 3, DenGates.rankAt(level, pos, com.projectzero.gates.GateRank.D)));
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, 1.5F);
        return true;
    }

    private static boolean isRail(BlockState s, Direction.Axis axis) { return s.is(DenBlocks.GHOST_RAIL.get()) && s.getValue(AXIS) == axis; }

    private static BlockPos end(ServerLevel level, BlockPos pos, Direction to, Direction.Axis axis) {
        BlockPos last = pos;
        for (int i = 1; i <= DenRules.TRAIN_MAX_RUN; i++) {
            BlockPos next = pos.relative(to, i);
            if (isRail(level.getBlockState(next), axis)) last = next;
            else if (last.distManhattan(next) > 1) break;                       // one missing sleeper does not stop it
        }
        return last;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.ghost_rail").withStyle(ChatFormatting.GRAY));
    }
}
