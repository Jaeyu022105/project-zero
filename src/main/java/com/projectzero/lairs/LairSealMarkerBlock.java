package com.projectzero.lairs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Marker block placed by lair structures at doorway/perimeter openings.
 * Invisible and non-solid when {@link #SEALED} is false; becomes an unbreakable translucent
 * mist barrier when the lair lord engages a player.
 *
 * <p>TODO(claude-art): replace placeholder mist-wall texture on the sealed state.
 */
public class LairSealMarkerBlock extends Block {
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");

    public LairSealMarkerBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .noOcclusion()
                .sound(SoundType.GLASS)
                .lightLevel(state -> state.getValue(SEALED) ? 7 : 0)
                .isViewBlocking((s, l, p) -> false)
                .isSuffocating((s, l, p) -> false)
                .pushReaction(PushReaction.BLOCK));
        this.registerDefaultState(this.stateDefinition.any().setValue(SEALED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEALED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(SEALED) ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(SEALED) ? Shapes.block() : Shapes.empty();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(SEALED) ? Shapes.block() : Shapes.empty();
    }
}
