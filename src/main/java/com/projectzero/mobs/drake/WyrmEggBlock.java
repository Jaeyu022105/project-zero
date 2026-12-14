package com.projectzero.mobs.drake;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Placeable wyrm egg block ({@code projectzero:<kind>_egg}, DESIGN-DOCUMENT.md §26d Task 3).
 *
 * <p>Hatches after 3 in-game days ({@value WyrmRules#EGG_HATCH_TICKS} ticks) when kept in the
 * environmental condition its kind requires, bonding the newborn hatchling to the nearest player.
 *
 * <p>TODO(claude-art): replace placeholder vanilla dragon_egg block model &amp; egg item icon with
 * per-kind egg textures and models.
 */
public class WyrmEggBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);

    private final WyrmKind kind;

    public WyrmEggBlock(WyrmKind kind) {
        super(BlockBehaviour.Properties.of()
                .strength(1.5F, 6.0F)
                .noOcclusion()
                .sound(net.minecraft.world.level.block.SoundType.STONE));
        this.kind = kind;
    }

    public WyrmKind wyrmKind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(props -> new WyrmEggBlock(this.kind));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(this.asItem()));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WyrmEggBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return createTickerHelper(type, ModBlockEntities.WYRM_EGG.get(), WyrmEggBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level instanceof ServerLevel sl
                && sl.getBlockEntity(pos) instanceof WyrmEggBlockEntity egg) {
            int pct = Math.min(100, (int) Math.round(100.0 * egg.hatchTicks() / WyrmRules.EGG_HATCH_TICKS));
            boolean ok = WyrmEggBlockEntity.isIncubationConditionMet(sl, pos, kind);
            String status = ok
                    ? kind.displayName() + " Egg — " + pct + "% (incubating)"
                    : kind.displayName() + " Egg — " + pct + "% (" + WyrmEggBlockEntity.conditionHint(kind) + ")";
            player.displayClientMessage(Component.literal(status)
                    .withStyle(ok ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
