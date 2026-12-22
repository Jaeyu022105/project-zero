package com.projectzero.city.transit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** How an escalator moves whoever stands on it, and how it is reversed (DESIGN-DOCUMENT §37a). */
public final class EscalatorRide {
    private EscalatorRide() {}

    /** Blocks travelled along the ground each tick (1.9 a second), and as much in height. Walking adds to it. */
    public static final double SPEED = 3 / 32.0;
    private static final int MAX_RUN = 1024;

    /** Last tick each rider was moved: a rider touches several step blocks at once. One map for each side. */
    private static final Map<Entity, Integer> CLIENT = new WeakHashMap<>(), SERVER = new WeakHashMap<>();

    /** Players move themselves on their own client; everything else is moved by the server. */
    static void carry(BlockState state, Level level, Entity e) {
        if (e.isPassenger() || e.noPhysics || e.isSpectator() || !e.onGround()) return;
        if (e instanceof Player p ? !level.isClientSide || !p.isLocalPlayer() || p.getAbilities().flying : level.isClientSide) return;
        Integer last = (level.isClientSide ? CLIENT : SERVER).put(e, e.tickCount);
        if (last != null && last == e.tickCount) return;

        Direction climb = state.getValue(HorizontalDirectionalBlock.FACING);
        boolean up = state.getValue(EscalatorBlock.UP);
        double go = up ? SPEED : -SPEED;
        float walked = e.walkDist, moved = e.moveDist;
        // Along first, then down onto the ramp: a single slanted move is stopped by the ramp itself and leaves the
        // rider in the air every other tick. Going up, the rider is lifted first: the game's own step-up takes only the
        // lowest of the ramp's slices in the way, which made the ride up three times too slow.
        e.move(MoverType.SHULKER_BOX, new Vec3(climb.getStepX() * go, up ? SPEED + 0.001 : -0.001, climb.getStepZ() * go));
        e.move(MoverType.SHULKER_BOX, new Vec3(0, -SPEED - 0.04, 0));
        e.walkDist = walked; // no footsteps from standing still
        e.moveDist = moved;
        e.resetFallDistance();
    }

    /** Which way a newly placed slope should run: like the one it joins, else up. */
    static boolean runsUp(BlockGetter level, BlockPos pos, Direction climb) {
        BlockPos[] near = {pos.relative(climb).above(), pos.relative(climb.getOpposite()).below(),
                pos.relative(climb.getClockWise()), pos.relative(climb.getCounterClockWise())};
        for (BlockPos p : near) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof EscalatorBlock && s.getValue(HorizontalDirectionalBlock.FACING) == climb) return s.getValue(EscalatorBlock.UP);
        }
        return true;
    }

    /** Sneak and right-click with an empty hand: the whole lane runs the other way. */
    static InteractionResult reverse(Level level, BlockPos pos, Player player) {
        if (!player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty() || !player.mayBuild()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockState start = level.getBlockState(pos);
        Direction climb = start.getValue(HorizontalDirectionalBlock.FACING);
        boolean up = start.getValue(EscalatorBlock.UP);
        Set<BlockPos> lane = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(pos);
        while (!todo.isEmpty() && lane.size() < MAX_RUN) {
            BlockPos p = todo.poll();
            if (lane.contains(p) || !level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            boolean slope = s.getBlock() instanceof EscalatorBlock, plate = s.getBlock() instanceof EscalatorLandingBlock;
            if (!slope && !plate || s.getValue(HorizontalDirectionalBlock.FACING) != climb || s.getValue(EscalatorBlock.UP) != up) continue;
            lane.add(p);
            todo.add(p.relative(climb.getClockWise()));
            todo.add(p.relative(climb.getCounterClockWise()));
            todo.add(p.relative(climb).above());
            todo.add(p.relative(climb.getOpposite()).below());
            todo.add(p.relative(climb));
            todo.add(p.relative(climb.getOpposite()));
        }
        // No shape updates until every block has turned, or the halves of a wide lane would put rails between them.
        for (BlockPos p : lane) {
            level.setBlock(p, level.getBlockState(p).setValue(EscalatorBlock.UP, !up), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, up ? 0.8F : 1.1F);
        player.displayClientMessage(Component.translatable(up ? "message.projectzero.escalator.down" : "message.projectzero.escalator.up"), true);
        return InteractionResult.SUCCESS;
    }
}
