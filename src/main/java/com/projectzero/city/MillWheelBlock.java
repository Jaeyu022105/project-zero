package com.projectzero.city;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModMill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The hub of a windmill's four sails or of a water wheel. Only the hub is a block; the rest is drawn turning by every
 * client from the time of day, so it costs the server nothing and all players see the same turn. A water wheel stands
 * still unless there is water under it.
 */
public class MillWheelBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape HUB_Z = box(4, 4, 0, 12, 12, 16), HUB_X = box(0, 4, 4, 16, 12, 12);
    /** Blocks from the hub to the tip of a sail and to the rim of the wheel. */
    public static final float SAIL = 7.4F, WHEEL = 4;

    public final boolean sails;

    public MillWheelBlock(Properties p, boolean sails) {
        super(p);
        this.sails = sails;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new MillWheelBlock(p, sails)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    /** Sails look back at whoever hangs them; the axle of a wheel runs left and right. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction d = c.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, sails ? d.getOpposite() : d.getClockWise());
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return s.getValue(FACING).getAxis() == Direction.Axis.Z ? HUB_Z : HUB_X;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Entity(p, s); }

    /** The creak of the axle, and spray where the paddles go under. */
    @Override
    public void animateTick(BlockState s, Level level, BlockPos p, RandomSource r) {
        if (!sails && !driven(level, p)) return;
        if (r.nextInt(sails ? 60 : 45) == 0) {
            level.playLocalSound(p, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.12F, 0.5F + r.nextFloat() * 0.15F, false);
        }
        if (sails) return;
        if (r.nextInt(12) == 0) level.playLocalSound(p.below(3), SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.35F, 0.9F + r.nextFloat() * 0.3F, false);
        Direction run = s.getValue(FACING).getClockWise();
        for (int i = 0; i < 5; i++) {
            double u = (r.nextDouble() - 0.5) * 3, v = (r.nextDouble() - 0.5) * 1.1;
            level.addParticle(ParticleTypes.SPLASH, p.getX() + 0.5 + run.getStepX() * u + run.getStepZ() * v, p.getY() - 2.9,
                    p.getZ() + 0.5 + run.getStepZ() * u + run.getStepX() * v, 0, 0.12, 0);
        }
    }

    /** Whether water reaches the lower paddles, or falls on the wheel from one side. */
    static boolean driven(BlockGetter level, BlockPos p) {
        for (int y = 3; y <= 4; y++) if (!level.getFluidState(p.below(y)).isEmpty()) return true;
        return false;
    }

    /** Holds no data. */
    public static final class Entity extends BlockEntity {
        private boolean turning = true;
        private long looked = Long.MIN_VALUE;

        public Entity(BlockPos p, BlockState s) { super(ModMill.WHEEL_ENTITY.get(), p, s); }

        /** Degrees turned by now. */
        public float angle(float partial, boolean sails) {
            if (level == null) return 0;
            long t = level.getGameTime();
            if (!sails) {
                if (looked == Long.MIN_VALUE || t - looked > 40 || t < looked) {
                    turning = driven(level, worldPosition);
                    looked = t;
                }
                return turning ? (Math.floorMod(t, 400L) + partial) * 0.9F : 0;
            }
            // each mill at its own place in the turn, slowing and quickening a little as gusts pass
            double at = Math.floorMod(t, 24000L) + partial + Math.floorMod(worldPosition.asLong() * 31, 997L);
            return (float) ((at * 1.2 + 9 * Math.sin(at * Math.PI / 200) + 5 * Math.sin(at * Math.PI / 75)) % 360);
        }

        public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(getBlockState().getBlock() instanceof MillWheelBlock b && b.sails ? SAIL + 1 : WHEEL + 1); }
    }
}
