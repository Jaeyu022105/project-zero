package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.den.CalledNames;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.HaesolEntity;
import com.projectzero.den.mob.NamebearerEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * A bronze bell of the Ledger Court. Rung, it takes back every name that was called near it and shakes the reapers who
 * called them; then it has to come to rest before it can be rung again.
 */
public class NameBellBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<NameBellBlock> CODEC = simpleCodec(NameBellBlock::new);
    public static final BooleanProperty RUNG = BooleanProperty.create("rung");
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public NameBellBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RUNG, false));
    }

    @Override protected MapCodec<NameBellBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, RUNG); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(RUNG) || player.isSpectator()) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl) ring(sl, pos, state, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void ring(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        level.setBlock(pos, state.setValue(RUNG, true), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, DenRules.BELL_PAUSE);
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.55F);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2.0F, 0.8F);
        int r = DenRules.BELL_RANGE;
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            for (int k = 1; k <= 3; k++) level.sendParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5 + Math.cos(a) * r * k / 3, pos.getY() + 0.4, pos.getZ() + 0.5 + Math.sin(a) * r * k / 3, 1, 0, 0.1, 0, 0);
        }
        AABB room = new AABB(pos).inflate(r, 8, r);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, room)) CalledNames.forget(p);
        ServerPlayer by = player instanceof ServerPlayer sp ? sp : null;
        for (NamebearerEntity n : level.getEntitiesOfClass(NamebearerEntity.class, room)) n.hearBell(by);
        for (HaesolEntity h : level.getEntitiesOfClass(HaesolEntity.class, room)) h.hearBell(by);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(RUNG, false), Block.UPDATE_CLIENTS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.name_bell").withStyle(ChatFormatting.GRAY));
    }
}
