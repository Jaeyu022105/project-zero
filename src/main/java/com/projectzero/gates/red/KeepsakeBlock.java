package com.projectzero.gates.red;

import com.projectzero.gates.red.world.QuietAfterWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something somebody left behind: a music box, a toy boat, a teacup or a framed picture. In the Quiet After, taking it up brings a little of the world back. */
public class KeepsakeBlock extends Block {
    /** 0 music box, 1 toy boat, 2 teacup, 3 picture frame. */
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 3);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

    public KeepsakeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(KIND, 0).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KIND, BlockStateProperties.HORIZONTAL_FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(KIND, ctx.getLevel().random.nextInt(4)).setValue(BlockStateProperties.HORIZONTAL_FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        if (QuietAfterWorld.takeUp(sl, pos, sp)) {
            sl.removeBlock(pos, false);
            ItemStack photo = new ItemStack(RedBlocks.FADED_PHOTO.get());
            if (!sp.getInventory().add(photo)) sp.drop(photo, false);
        } else {
            // Anywhere else it only plays a few notes.
            sl.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7F, 0.7F + sl.random.nextInt(8) * 0.1F);
            sl.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.4);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos p, RandomSource r) {
        if (r.nextInt(4) == 0) level.addParticle(ParticleTypes.END_ROD, p.getX() + 0.3 + r.nextDouble() * 0.4, p.getY() + 0.5, p.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.02, 0);
    }
}
