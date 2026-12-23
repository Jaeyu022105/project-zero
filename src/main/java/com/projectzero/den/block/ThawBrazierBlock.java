package com.projectzero.den.block;

import com.projectzero.den.DenRules;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** The only warmth in the Hoarfrost Hold: lit by hand, burns out after a while and has to dry before it takes again. */
public class ThawBrazierBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public ThawBrazierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(SPENT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT, SPENT); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LIT)) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        if (state.getValue(SPENT)) {
            say(player, "message.projectzero.thaw.spent", ChatFormatting.GRAY);
            sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
            return InteractionResult.CONSUME;
        }
        sl.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
        sl.scheduleTick(pos, this, DenRules.THAW_BURN_TICKS);
        sl.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 26, 0.25, 0.3, 0.25, 0.05);
        say(player, "message.projectzero.thaw.lit", ChatFormatting.GOLD);
        return InteractionResult.CONSUME;
    }

    private static void say(Player player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) putOut(level, pos, state);
        else if (state.getValue(SPENT)) level.setBlock(pos, state.setValue(SPENT, false), Block.UPDATE_CLIENTS);
    }

    /** Burnt down, or blown out by a storm. */
    public static void putOut(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(LIT, false).setValue(SPENT, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), DenRules.THAW_REST_TICKS);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.9F, 0.7F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.25, 0.2, 0.25, 0.02);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        if (state.getValue(LIT)) {
            if (random.nextInt(8) == 0) level.playLocalSound(x, pos.getY() + 1, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 0.9F, false);
            level.addParticle(ParticleTypes.SMALL_FLAME, x + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 1.0, z + (random.nextDouble() - 0.5) * 0.6, 0, 0.04, 0);
        } else if (state.getValue(SPENT) && random.nextInt(3) == 0) level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.8, z, 0, 0.02, 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.thaw_brazier").withStyle(ChatFormatting.GRAY));
    }
}
