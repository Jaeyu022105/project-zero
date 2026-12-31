package com.projectzero.reach;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Something that carries: a lightfall lets a player rise while they hold jump and lowers them gently otherwise, an updraft
 * throws everything upward. Runs on both sides, because a player's own client moves them.
 */
public class DraftBlock extends HalfTransparentBlock {
    private static final double RISE = 0.34, SINK = -0.16, THROW = 0.75;
    private final boolean strong;

    public DraftBlock(boolean strong, Properties p) {
        super(p);
        this.strong = strong;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        e.resetFallDistance();
        if (e instanceof Player p && p.getAbilities().flying) return;
        Vec3 v = e.getDeltaMovement();
        if (strong) {
            e.setDeltaMovement(v.x * 0.9, Math.min(THROW, v.y + 0.14), v.z * 0.9);
        } else if (e instanceof Player p) {
            boolean up = level.isClientSide() ? ReachHooks.jumping(p) : v.y > 0.05;
            e.setDeltaMovement(v.x * 0.85, up ? Math.min(RISE, v.y + 0.12) : Math.max(p.isShiftKeyDown() ? SINK * 2.2 : SINK, v.y), v.z * 0.85);
        } else {
            e.setDeltaMovement(v.x, Math.max(SINK, v.y), v.z);
        }
    }

    @Override protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1F; }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(strong ? 5 : 7) != 0) return;
        level.addParticle(strong ? ParticleTypes.LAVA : ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(),
                0, strong ? 0.1 : -0.05, 0);
    }
}
