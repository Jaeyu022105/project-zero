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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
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

import java.util.List;

/**
 * A watcher's favour, let into the floor of the Watching Stage. The first to stand on it in a fight is blessed, hunter
 * or monster; then it goes dark for a while.
 */
public class FavorPlateBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public FavorPlateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!(level instanceof ServerLevel sl) || !state.getValue(LIT) || !(entity instanceof LivingEntity e) || e.isSpectator()) return;
        // A monster only takes it once it is fighting, so wandering ones do not eat every favour before anyone arrives.
        if (!(e instanceof Player) && !(e instanceof Enemy && e instanceof Mob m && m.getTarget() != null)) return;
        sl.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
        sl.scheduleTick(pos, this, DenRules.FAVOR_PAUSE);
        e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DenRules.FAVOR_TICKS, 0));
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DenRules.FAVOR_TICKS, 0));
        e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, DenRules.FAVOR_TICKS / 2, 1));
        sl.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.5F);
        for (int i = 0; i < 14; i++) sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1 + i * 0.5, pos.getZ() + 0.5, 2, 0.15, 0.1, 0.15, 0.005);
        if (e instanceof Player p) p.displayClientMessage(Component.translatable("message.projectzero.favor.taken").withStyle(ChatFormatting.YELLOW), true);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.favor_plate").withStyle(ChatFormatting.GRAY));
    }
}
