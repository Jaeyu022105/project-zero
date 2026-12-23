package com.projectzero.den.block;

import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * A plate full of holes. A player's step (or redstone) sets it clicking, and a moment later the spikes come up and
 * hurt whatever stands on it, so a hunter who keeps moving can lead the monsters behind them over it. Sneaking
 * across does not set it off.
 */
public class SpikeTrapBlock extends Block {
    public static final BooleanProperty OUT = BooleanProperty.create("out");

    public SpikeTrapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OUT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OUT); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof Player p && !p.isSpectator() && !p.isSteppingCarefully()) prime(level, pos, state, DenRules.SPIKE_DELAY);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved) {
        if (level.hasNeighborSignal(pos)) prime(level, pos, state, 2);
    }

    /** Sets the plate off, {@code delay} ticks from now. Does nothing while it is already moving. */
    public static void prime(Level level, BlockPos pos, BlockState state, int delay) {
        if (level.isClientSide || state.getValue(OUT) || level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) return;
        level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.scheduleTick(pos, state.getBlock(), delay);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OUT)) {
            level.setBlock(pos, state.setValue(OUT, false), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4F, 1.6F);
            return;
        }
        level.setBlock(pos, state.setValue(OUT, true), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, DenRules.SPIKE_OUT_TICKS);
        level.playSound(null, pos, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.BLOCKS, 1.0F, 1.3F);
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.1);
        Player by = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, DenRules.TRAP_CREDIT_RANGE, false);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.above()).inflate(0.1, 0, 0.1))) pierce(level, e, by);
    }

    private static void pierce(ServerLevel level, LivingEntity e, Player by) {
        float share = !(e instanceof Mob) ? DenRules.SPIKE_PLAYER_RATIO
                : e.getMaxHealth() > DenRules.TRAP_BIG_HEALTH || e.getType() == DenEntities.PLINTHGUARD.get() ? DenRules.TRAP_BIG_RATIO : DenRules.SPIKE_MOB_RATIO;
        if (by != null && e instanceof Mob) e.setLastHurtByPlayer(by);   // a monster led onto the spikes is the hunter's kill
        e.hurt(level.damageSources().stalagmite(), e.getMaxHealth() * share);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.spike_trap").withStyle(ChatFormatting.GRAY));
    }
}
