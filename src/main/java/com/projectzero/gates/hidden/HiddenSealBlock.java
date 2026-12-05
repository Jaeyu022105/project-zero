package com.projectzero.gates.hidden;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Trigger block for Hidden Ruins and Double Dungeons (DESIGN-DOCUMENT.md §9, ROADMAP.md item 9).
 * Claude's overworld ruin structures place this block (dormant, requiring 3 Mana Crystal Shards
 * to unseal); cleared gate dungeons may also awaken one behind the boss dais automatically.
 *
 * <p>TODO(claude-art): custom carved ancient runic seal model, glow overlay, and mirror-door look.
 */
public class HiddenSealBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<HiddenSealBlock> CODEC = simpleCodec(p -> new HiddenSealBlock());
    public static final BooleanProperty AWAKENED = BooleanProperty.create("awakened");

    public HiddenSealBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .sound(SoundType.AMETHYST)
                .lightLevel(state -> state.getValue(AWAKENED) ? 12 : 3)
                .pushReaction(PushReaction.BLOCK));
        this.registerDefaultState(this.stateDefinition.any().setValue(AWAKENED, false));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKENED);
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
