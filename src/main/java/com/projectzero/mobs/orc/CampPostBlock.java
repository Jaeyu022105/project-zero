package com.projectzero.mobs.orc;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * War camp anchor post for Orc warbands (DESIGN-DOCUMENT.md §22f).
 * Claude's war-camp structures place this block; nearby orcs automatically bind to it as their
 * camp home post via {@link AbstractOrcEntity#bindNearestCampPost()}.
 *
 * <p>TODO(claude-art): custom totem-banner post model & texture.
 */
public class CampPostBlock extends Block {
    public CampPostBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.5F, 6.0F)
                .noLootTable()
                .sound(SoundType.WOOD)
                .pushReaction(PushReaction.BLOCK));
    }
}
