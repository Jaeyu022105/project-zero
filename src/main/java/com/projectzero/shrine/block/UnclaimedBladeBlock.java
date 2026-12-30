package com.projectzero.shrine.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.fx.GroundRipple;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.shrine.mob.AuriethEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The sword in the top step of the Spirewreck. Anyone may pull at it; what answers is its keeper. */
public class UnclaimedBladeBlock extends BaseEntityBlock {
    public static final MapCodec<UnclaimedBladeBlock> CODEC = simpleCodec(UnclaimedBladeBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** True while its keeper has it. */
    public static final BooleanProperty DRAWN = BooleanProperty.create("drawn");
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 32, 11);

    public UnclaimedBladeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DRAWN, false));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, DRAWN); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return rotate(s, m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return s.getValue(DRAWN) ? Block.box(4, 0, 4, 12, 1, 12) : SHAPE; }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return s.getValue(DRAWN) ? Shapes.empty() : SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BladeBlockEntity(pos, state); }

    /** Puts the sword back wherever its keeper stands near. */
    public static void standAgain(ServerLevel level, BlockPos near) {
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-8, -6, -8), near.offset(8, 6, 8))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof UnclaimedBladeBlock && s.getValue(DRAWN)) level.setBlockAndUpdate(p.immutable(), s.setValue(DRAWN, false));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(DRAWN)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl) || !(level.getBlockEntity(pos) instanceof BladeBlockEntity be)) return InteractionResult.SUCCESS;
        int pulled = be.pull(p.getUUID(), level.getGameTime());
        if (pulled == 0) p.displayClientMessage(Component.translatable("message.projectzero.unclaimed_blade.grip"), true);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()), pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 4 + pulled / 3, 0.5, 0.1, 0.5, 0.1);
        if (pulled % 16 < 4) level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.2F, 0.4F + pulled * 0.006F);
        if (pulled < ShrineRules.DRAW_TICKS) return InteractionResult.CONSUME;
        AuriethEntity keeper = level.getEntitiesOfClass(AuriethEntity.class, new AABB(pos).inflate(40), a -> a.isAlive() && a.unseen()).stream().findFirst().orElse(null);
        if (keeper == null) {
            p.displayClientMessage(Component.translatable("message.projectzero.unclaimed_blade.nobody"), true);
            return InteractionResult.CONSUME;
        }
        level.setBlockAndUpdate(pos, state.setValue(DRAWN, true));
        GroundRipple.send(sl, Vec3.atCenterOf(pos), 12);
        level.playSound(null, pos, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3F, 0.5F);
        Vec3 off = p.position().subtract(Vec3.atCenterOf(pos)).multiply(1, 0, 1).normalize();
        p.push(off.x * 1.1, 0.4, off.z * 1.1);
        p.hurtMarked = true;
        keeper.called(sl, p);
        return InteractionResult.CONSUME;
    }
}
