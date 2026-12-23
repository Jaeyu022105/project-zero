package com.projectzero.mobs.hydra;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Fallen temple slab beside the drowned temple pools (DESIGN-DOCUMENT.md §33d).
 * When Vashra's Elder Head is downed, right-click to channel for 2 s (interrupted by damage) to seal it
 * and finish the fight as a kill.
 *
 * <p>Art: dark slate cut with the nine-spoke seal glyph ({@code tools/textures/sea_items.py}).
 */
public class HydraCapstoneBlock extends Block {
    public HydraCapstoneBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.DEEPSLATE)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .sound(SoundType.DEEPSLATE_BRICKS));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            List<MireHydraEntity> hydras = sl.getEntitiesOfClass(MireHydraEntity.class,
                    new AABB(pos).inflate(HydraRules.ARENA_RADIUS + 8.0),
                    MireHydraEntity::isElderDowned);
            if (hydras.isEmpty()) {
                sp.displayClientMessage(Component.literal("The capstone is dormant until the Elder Head falls."), true);
                return InteractionResult.CONSUME;
            }
            HydraEvents.startCapstoneChannel(sp, pos, hydras.get(0));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
