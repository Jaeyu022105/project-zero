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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * A grate over the foundry's boilers. A player's step (or redstone) makes it hiss; a moment later a column of steam
 * scalds whatever is over it and throws it into the air. Sneaking across is safe.
 */
public class SteamVentBlock extends Block {
    public static final BooleanProperty HISSING = BooleanProperty.create("hissing");

    public SteamVentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HISSING, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HISSING); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof Player p && !p.isSpectator() && !p.isSteppingCarefully()) prime(level, pos, state, DenRules.VENT_DELAY);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved) {
        if (level.hasNeighborSignal(pos)) prime(level, pos, state, 3);
    }

    /** Sets the vent hissing; it goes off after {@code delay} ticks. Does nothing while it is busy or still building up. */
    public static void prime(Level level, BlockPos pos, BlockState state, int delay) {
        if (level.isClientSide || state.getValue(HISSING) || level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) return;
        level.setBlock(pos, state.setValue(HISSING, true), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), delay);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.7F);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.02);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HISSING)) return;                                  // pressure is back
        level.setBlock(pos, state.setValue(HISSING, false), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, DenRules.VENT_PAUSE);
        level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1.0F, 0.6F);
        for (int i = 0; i < 6; i++) level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.2 + i * 0.6, pos.getZ() + 0.5, 6, 0.2, 0.3, 0.2, 0.05);
        Player by = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, DenRules.TRAP_CREDIT_RANGE, false);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.above()).inflate(0.1, 0, 0.1).expandTowards(0, 1.6, 0))) scald(level, e, by);
    }

    private static void scald(ServerLevel level, LivingEntity e, Player by) {
        if (by != null && e instanceof Mob) e.setLastHurtByPlayer(by);
        float share = !(e instanceof Mob) ? DenRules.VENT_PLAYER_RATIO : e.getMaxHealth() > DenRules.TRAP_BIG_HEALTH ? DenRules.TRAP_BIG_RATIO : DenRules.VENT_MOB_RATIO;
        e.hurt(level.damageSources().generic(), e.getMaxHealth() * share);
        double lift = DenRules.VENT_LIFT * (1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (lift <= 0) return;
        e.setDeltaMovement(e.getDeltaMovement().x, lift, e.getDeltaMovement().z);
        e.hurtMarked = true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.steam_vent").withStyle(ChatFormatting.GRAY));
    }
}
