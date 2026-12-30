package com.projectzero.mobs.coil;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Locale;

/**
 * The stone on top of each tower of the Coil's ring that holds up the sea cave below. While part of the serpent lies in
 * that cave the stone glows; a blow then brings the cave down on it ({@link CoilEntity#keystoneStruck}). Once a fight.
 */
public class CoilKeystoneBlock extends Block {
    public enum State implements StringRepresentable {
        WHOLE, READY, SPENT;

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<State> STATE = EnumProperty.create("state", State.class);

    public CoilKeystoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STATE, State.WHOLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        strike(state, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        strike(state, level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void strike(BlockState state, Level level, BlockPos pos, Player player) {
        if (!(level instanceof ServerLevel server)) return;
        if (state.getValue(STATE) == State.READY) {
            for (CoilEntity coil : server.getEntitiesOfClass(CoilEntity.class, new AABB(pos).inflate(CoilRules.ARENA_RADIUS))) {
                if (coil.keystoneStruck(server, pos, player)) return;
            }
        }
        server.playSound(null, pos, SoundEvents.DEEPSLATE_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
        player.displayClientMessage(Component.translatable(state.getValue(STATE) == State.SPENT
                ? "message.projectzero.coil_beneath.keystone_spent" : "message.projectzero.coil_beneath.keystone_idle"), true);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STATE) != State.READY) return;
        for (int i = 0; i < 4; i++) {
            level.addParticle(net.minecraft.core.particles.ParticleTypes.GLOW, pos.getX() + random.nextDouble() * 1.4 - 0.2,
                    pos.getY() + 1 + random.nextDouble() * 0.6, pos.getZ() + random.nextDouble() * 1.4 - 0.2, 0, 0.15, 0);
        }
    }
}
