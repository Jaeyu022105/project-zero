package com.projectzero.gates.hidden;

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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Trigger block for Hidden Ruins and Double Dungeons (DESIGN-DOCUMENT.md §9, ROADMAP.md item 9).
 * Claude's overworld ruin structures place this block (dormant, requiring 3 Mana Crystal Shards
 * to unseal); cleared gate dungeons may also awaken one behind the boss dais automatically.
 *
 * <p>The model is a carved disc two blocks across that hangs over the blocks round it ({@code tools/textures/hidden_seal.py}); {@link #FACING} is the side
 * the disc is on. The hidden ruins ({@code tools/worldgen/landmarks.py}) set it in the end wall of a buried chamber.
 */
public class HiddenSealBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<HiddenSealBlock> CODEC = simpleCodec(p -> new HiddenSealBlock());
    public static final BooleanProperty AWAKENED = BooleanProperty.create("awakened");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public HiddenSealBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .sound(SoundType.AMETHYST)
                .lightLevel(state -> state.getValue(AWAKENED) ? 12 : 3)
                .pushReaction(PushReaction.BLOCK));
        this.registerDefaultState(this.stateDefinition.any().setValue(AWAKENED, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKENED, FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Glyphs drift toward a sleeping seal; an open one breathes out rift motes. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction f = state.getValue(FACING);
        double x = pos.getX() + 0.5 + f.getStepX() * 0.7, y = pos.getY() + 0.5, z = pos.getZ() + 0.5 + f.getStepZ() * 0.7;
        double side = (random.nextDouble() - 0.5) * 2.4, up = (random.nextDouble() - 0.5) * 2.0;
        double sx = f.getStepZ() * side, sz = f.getStepX() * side;
        if (state.getValue(AWAKENED)) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, x + sx * 0.4, y + up * 0.4, z + sz * 0.4,
                    f.getStepX() * 0.06, 0.02, f.getStepZ() * 0.06);
        } else if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, x, y, z,
                    sx + f.getStepX() * 1.2, up, sz + f.getStepZ() * 1.2);
        }
        if (random.nextInt(state.getValue(AWAKENED) ? 60 : 200) == 0) {
            level.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 0.5F, false);
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HiddenSealBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel sLevel && player instanceof ServerPlayer sp
                && sLevel.getBlockEntity(pos) instanceof HiddenSealBlockEntity be) {
            be.interact(sLevel, pos, state, sp);
        }
        return InteractionResult.CONSUME;
    }
}
