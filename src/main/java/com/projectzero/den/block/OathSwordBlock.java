package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.HollowKnightEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** The sword the hollow knights swore on, planted in the floor. A hand on the hilt binds them to their oath again. */
public class OathSwordBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<OathSwordBlock> CODEC = simpleCodec(OathSwordBlock::new);
    /** Lit while the oath can be renewed. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    public OathSwordBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(LIT, true));
    }

    @Override protected MapCodec<OathSwordBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        if (!state.getValue(LIT)) {
            player.displayClientMessage(Component.translatable("message.projectzero.oath.spent").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        sl.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
        sl.scheduleTick(pos, this, DenRules.OATH_SWORD_REST);
        HollowKnightEntity.renewOath(sl, pos.getCenter());
        sl.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.2F, 1.3F);
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 24, 0.2, 0.6, 0.2, 0.04);
        player.displayClientMessage(Component.translatable("message.projectzero.oath.renewed").withStyle(ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.oath_sword").withStyle(ChatFormatting.GRAY));
    }
}
