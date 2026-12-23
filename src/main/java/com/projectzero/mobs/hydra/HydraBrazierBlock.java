package com.projectzero.mobs.hydra;

import com.projectzero.combat.WeaponClassRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Drowned temple brazier (DESIGN-DOCUMENT.md §33d): right-click with a torch or flint-and-steel to light.
 * Touching a lit brazier with a held melee weapon sets it alight for 10 s (counts as cauterising hydra stumps).
 *
 * <p>Model: a carved stone bowl on an iron stem ({@code models/block/hydra_brazier[_lit].json}); art in
 * {@code tools/textures/sea_items.py}.
 */
public class HydraBrazierBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public HydraBrazierBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(3.5F, 6.0F)
                .noLootTable()
                .sound(SoundType.STONE)
                .noOcclusion()
                .lightLevel(s -> s.getValue(LIT) ? 14 : 0));
        registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(1, 9, 1, 15, 15, 15), Block.box(6, 4, 6, 10, 9, 10), Block.box(3, 0, 3, 13, 4, 13));

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        boolean lit = state.getValue(LIT);
        if (!lit) {
            if (stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.FLINT_AND_STEEL)) {
                if (!level.isClientSide) {
                    level.setBlock(pos, state.setValue(LIT, true), 3);
                    level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 0.9F);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Lit brazier: touching with a held melee weapon ignites it for 10 s.
        if (!stack.isEmpty() && WeaponClassRules.isMelee(stack)) {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                HydraEvents.igniteWeapon(sp, HydraRules.BRAZIER_IGNITE_TICKS);
                sl.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9F, 1.1F);
                sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                        12, 0.25, 0.3, 0.25, 0.04);
                sp.displayClientMessage(Component.literal("Weapon set alight (10 s)!"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
