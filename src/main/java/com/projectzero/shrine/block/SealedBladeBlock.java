package com.projectzero.shrine.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.shrine.ShrineContent;
import com.projectzero.shrine.ShrineMarks;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Graveborn Edge, held down by five chains. Each falls for a player when one of the five great beasts dies by their side. */
public class SealedBladeBlock extends BaseEntityBlock {
    public static final MapCodec<SealedBladeBlock> CODEC = simpleCodec(SealedBladeBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 32, 11);

    public SealedBladeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return rotate(s, m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BladeBlockEntity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        if (ShrineMarks.did(p, ShrineMarks.GRAVEBORN)) {
            p.displayClientMessage(Component.translatable("message.projectzero.chained_edge.taken"), true);
            return InteractionResult.CONSUME;
        }
        int left = ShrineMarks.BEASTS.size() - Integer.bitCount(ShrineMarks.fallen(p));
        if (left > 0) {
            if (level.getBlockEntity(pos) instanceof BladeBlockEntity be && be.pull(p.getUUID(), level.getGameTime()) == 0) {
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < ShrineMarks.BEASTS.size(); i++) {
                    if ((ShrineMarks.fallen(p) & 1 << i) != 0) continue;
                    if (!names.isEmpty()) names.append(", ");
                    names.append(Component.translatable("entity.projectzero." + ShrineMarks.BEASTS.get(i)).getString());
                }
                SystemNotices.system(p, NoticeType.STORY, Component.translatable("message.projectzero.chained_edge.held", left, names.toString()));
                level.playSound(null, pos, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1.6F, 0.5F);
            }
            return InteractionResult.CONSUME;
        }
        if (!(level.getBlockEntity(pos) instanceof BladeBlockEntity be)) return InteractionResult.CONSUME;
        int pulled = be.pull(p.getUUID(), level.getGameTime());
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.3, 0.6, 0.3, 0.02);
        if (pulled % 16 < 4) level.playSound(null, pos, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1.2F, 0.5F);
        if (pulled < ShrineRules.DRAW_TICKS) return InteractionResult.CONSUME;
        ShrineMarks.mark(p, ShrineMarks.GRAVEBORN);
        ItemStack blade = new ItemStack(ShrineContent.GRAVEBORN_EDGE.get());
        if (!p.getInventory().add(blade)) p.drop(blade, false);
        level.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 1.6F, 0.6F);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 60, 0.6, 1.2, 0.6, 0.08);
        SystemNotices.system(p, NoticeType.ITEM, Component.translatable("message.projectzero.chained_edge.drawn"));
        return InteractionResult.CONSUME;
    }
}
