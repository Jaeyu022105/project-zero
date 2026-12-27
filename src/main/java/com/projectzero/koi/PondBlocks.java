package com.projectzero.koi;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** What stands in and around a koi pond: a low stone lantern, rounded river stones and the bamboo tipper. */
public final class PondBlocks {
    private PondBlocks() {}

    static final BooleanProperty WET = BlockStateProperties.WATERLOGGED;

    /** A block of any shape that can stand in water. */
    static class Wet extends Block implements SimpleWaterloggedBlock {
        private final VoxelShape shape, solid;

        Wet(Properties p, VoxelShape shape, VoxelShape solid) {
            super(p);
            this.shape = shape;
            this.solid = solid;
            registerDefaultState(defaultBlockState().setValue(WET, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(WET); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(WET, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER);
        }

        @Override
        protected FluidState getFluidState(BlockState s) { return s.getValue(WET) ? Fluids.WATER.getSource(false) : super.getFluidState(s); }

        @Override
        protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor level, BlockPos p, BlockPos np) {
            if (s.getValue(WET)) level.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return s.canSurvive(level, p) ? s : s.getValue(WET) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return shape; }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return solid; }
    }

    /** Rounded stones lying on the ground or the pond's floor. Fish swim over them: the path finder sees open water. */
    static class Pebbles extends Wet {
        Pebbles(Properties p) { super(p, box(0, 0, 0, 16, 4, 16), Shapes.empty()); }

        @Override
        protected boolean canSurvive(BlockState s, LevelReader level, BlockPos p) {
            return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
        }
    }

    /** A bamboo pipe on a pivot that fills from a spout, tips over, pours out in front and knocks on its stone as it swings back. */
    static class Tipper extends BaseEntityBlock implements SimpleWaterloggedBlock {
        static final MapCodec<Tipper> CODEC = simpleCodec(Tipper::new);
        static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape ALONG_Z = box(3, 0, 1, 13, 14, 15), ALONG_X = box(1, 0, 3, 15, 14, 13);

        Tipper(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WET, false));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, WET); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            // Pours away from whoever sets it down.
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection())
                    .setValue(WET, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER);
        }

        @Override
        protected FluidState getFluidState(BlockState s) { return s.getValue(WET) ? Fluids.WATER.getSource(false) : super.getFluidState(s); }

        @Override
        protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor level, BlockPos p, BlockPos np) {
            if (s.getValue(WET)) level.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return s;
        }

        @Override
        protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }

        @Override
        protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }

        @Override
        protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
            return s.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_Z : ALONG_X;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new TipperEntity(p, s); }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState s, BlockEntityType<T> type) {
            return level.isClientSide ? createTickerHelper(type, KoiContent.TIPPER_ENTITY.get(), TipperEntity::clientTick) : null;
        }
    }

    /** Holds no data: every client works the pipe out from the time of day, so all players hear one knock. */
    public static final class TipperEntity extends BlockEntity {
        public TipperEntity(BlockPos p, BlockState s) { super(KoiContent.TIPPER_ENTITY.get(), p, s); }

        /** 0 to 1 through the cycle: fills until 0.62, tips by 0.70, pours until 0.84, back on its stone at 0.90. */
        public float phase(float partial) {
            if (level == null) return 0;
            long t = Math.floorMod(level.getGameTime() + worldPosition.asLong() * 37L, (long) KoiRules.TIPPER_CYCLE);
            return (t + partial) / KoiRules.TIPPER_CYCLE;
        }

        /** The pipe's lean: 0 resting on its stone, 1 mouth down. */
        public float lean(float partial) {
            float f = phase(partial);
            if (f < 0.50F) return 0;
            if (f < 0.62F) return 0.07F * (f - 0.50F) / 0.12F;                             // it starts to give
            if (f < 0.70F) { float k = (f - 0.62F) / 0.08F; return 0.07F + 0.93F * k * k; }
            if (f < 0.84F) return 1 - 0.03F * (float) Math.sin((f - 0.70F) * 60) * (0.84F - f) / 0.14F;
            if (f < 0.90F) { float k = (f - 0.84F) / 0.06F; return 1 - k * k; }
            return f < 0.94F ? 0.05F * (float) Math.sin((f - 0.90F) / 0.04F * Math.PI) : 0; // a small bounce
        }

        static void clientTick(Level level, BlockPos p, BlockState s, TipperEntity be) {
            float f = be.phase(0), last = f - 1F / KoiRules.TIPPER_CYCLE;
            Direction d = s.getValue(Tipper.FACING);
            double cx = p.getX() + 0.5, cz = p.getZ() + 0.5;
            if (f < 0.66F && level.random.nextInt(3) == 0)                                 // the thread of water from the spout
                level.addParticle(ParticleTypes.FALLING_WATER, cx + d.getStepX() * 0.25, p.getY() + 0.84, cz + d.getStepZ() * 0.25, 0, 0, 0);
            if (f > 0.67F && f < 0.80F) for (int i = 0; i < 2; i++)
                level.addParticle(ParticleTypes.SPLASH, cx + d.getStepX() * 0.62 + (level.random.nextDouble() - 0.5) * 0.12, p.getY() + 0.24,
                        cz + d.getStepZ() * 0.62 + (level.random.nextDouble() - 0.5) * 0.12, d.getStepX() * 0.06, 0, d.getStepZ() * 0.06);
            if (last < 0.68F && f >= 0.68F) level.playLocalSound(p, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.08F, 1.8F, false);
            if (last < 0.90F && f >= 0.90F) level.playLocalSound(p, SoundEvents.BAMBOO_WOOD_HIT, SoundSource.BLOCKS, 0.9F, 0.75F, false);
        }
    }
}
