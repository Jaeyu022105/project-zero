package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.den.DenGates;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.gates.GateRank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.List;

/** A stone face that spits a dart when a {@link TripTileBlock} or redstone sets it off. */
public class DartWallBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<DartWallBlock> CODEC = simpleCodec(DartWallBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public DartWallBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override protected MapCodec<DartWallBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, POWERED); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved) {
        boolean on = level.hasNeighborSignal(pos);
        if (on == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, on), Block.UPDATE_CLIENTS);
        if (on && level instanceof ServerLevel sl) fire(sl, pos, state);
    }

    public void fire(ServerLevel level, BlockPos pos, BlockState state) {
        Direction out = state.getValue(FACING);
        if (level.getBlockState(pos.relative(out)).blocksMotion()) return;
        double x = pos.getX() + 0.5 + out.getStepX() * 0.75, y = pos.getY() + 0.45, z = pos.getZ() + 0.5 + out.getStepZ() * 0.75;
        float damage = DenRules.DART_DAMAGE + DenRules.DART_DAMAGE_PER_RANK * DenGates.rankAt(level, pos, GateRank.D).ordinal();
        DenGlobEntity dart = new DenGlobEntity(level, DenGlobEntity.Kind.DART, damage);
        dart.setPos(x, y, z);
        dart.shoot(out.getStepX(), 0.03, out.getStepZ(), DenRules.DART_SPEED, 1.5F);
        level.addFreshEntity(dart);
        level.playSound(null, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 0.8F, 1.3F);
        level.sendParticles(ParticleTypes.SMOKE, x, y, z, 5, 0.05, 0.05, 0.05, 0.02);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.dart_wall").withStyle(ChatFormatting.GRAY));
    }
}
