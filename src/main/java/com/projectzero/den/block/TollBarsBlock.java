package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.TollkeeperEntity;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The bars across a stair of the Pyrehold (DESIGN-DOCUMENT §9h). They rise row by row when their Tollkeeper falls. If it is
 * gone in any other way a hand on the bars is enough, so nobody can be shut out for good. Placed by a player they are only
 * a heavy grate.
 */
public class TollBarsBlock extends Block {
    public static final MapCodec<TollBarsBlock> CODEC = simpleCodec(TollBarsBlock::new);
    /** Only the bars the castle was built with have it. */
    public static final BooleanProperty LOCKED = BlockStateProperties.LOCKED;
    private static final int MOST = 400, ROW_TICKS = 4;

    public TollBarsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOCKED, false));
    }

    @Override protected MapCodec<TollBarsBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LOCKED); }

    private static Set<BlockPos> whole(Level level, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(from.immutable());
        while (!open.isEmpty() && seen.size() < MOST) {
            BlockPos at = open.poll();
            BlockState s = level.getBlockState(at);
            if (!(s.getBlock() instanceof TollBarsBlock) || !s.getValue(LOCKED) || !seen.add(at)) continue;
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) if (!seen.contains(n)) open.add(n.immutable());
        }
        return seen;
    }

    /** Raises all the bars that hang together with {@code at}, lowest row first. */
    public static void open(ServerLevel level, BlockPos at) {
        Set<BlockPos> bars = whole(level, at);
        if (bars.isEmpty()) return;
        int low = bars.stream().mapToInt(BlockPos::getY).min().orElse(0);
        for (BlockPos p : bars) level.scheduleTick(p, level.getBlockState(p).getBlock(), 12 + (p.getY() - low) * ROW_TICKS);
        level.playSound(null, at, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2F, 0.6F);
        Component line = Component.translatable("message.projectzero.toll.open").withStyle(ChatFormatting.GOLD);
        for (Player p : level.getEntitiesOfClass(Player.class, new AABB(at).inflate(DenRules.TOLL_RANGE, 24, DenRules.TOLL_RANGE))) p.displayClientMessage(line, true);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LOCKED)) return;
        level.removeBlock(pos, false);
        if (random.nextInt(3) == 0) level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.2F, 0.5F + random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.3, 0.3, 0.3, 0);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(LOCKED)) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        Set<BlockPos> bars = whole(sl, pos);
        List<TollkeeperEntity> keepers = sl.getEntitiesOfClass(TollkeeperEntity.class, new AABB(pos).inflate(DenRules.TOLL_RANGE),
                k -> k.isAlive() && k.door() != null && bars.contains(k.door()));
        if (keepers.isEmpty()) open(sl, pos);
        else {
            player.displayClientMessage(Component.translatable("message.projectzero.toll.barred").withStyle(ChatFormatting.RED), true);
            sl.playSound(null, pos, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1F, 0.5F);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.toll_bars").withStyle(ChatFormatting.GRAY));
    }
}
