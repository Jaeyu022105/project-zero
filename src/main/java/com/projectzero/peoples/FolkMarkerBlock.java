package com.projectzero.peoples;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A name stone: set in the wall of a home by elves and dwarves, with the name of whoever sleeps there. The person of
 * the stone comes back to it for as long as it stands (DESIGN-DOCUMENT.md §48).
 */
public class FolkMarkerBlock extends BaseEntityBlock {
    public static final MapCodec<FolkMarkerBlock> CODEC = simpleCodec(p -> new FolkMarkerBlock());
    public static final EnumProperty<People> PEOPLE = EnumProperty.create("people", People.class);

    public FolkMarkerBlock() {
        super(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).noLootTable().sound(SoundType.STONE).lightLevel(s -> 5));
        registerDefaultState(stateDefinition.any().setValue(PEOPLE, People.ELVES));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PEOPLE); }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FolkMarkerBlockEntity(pos, state); }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.NAME_STONE.get(), FolkMarkerBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FolkMarkerBlockEntity be && !be.folkName().isEmpty())
            player.displayClientMessage(Component.translatable("folk.projectzero.name_stone", be.folkName(), be.role().title()), true);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
