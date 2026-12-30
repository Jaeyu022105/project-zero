package com.projectzero.shrine.npc;

import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** The old cartographer's own drawing of the nearest hidden place. */
final class HermitMap {
    private HermitMap() {}

    private static final TagKey<Structure> HIDDEN = TagKey.create(Registries.STRUCTURE, ProjectZero.id("hermit_knows"));

    static ItemStack draw(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos at = level.findNearestMapStructure(HIDDEN, player.blockPosition(), 200, false);
        if (at == null) return ItemStack.EMPTY;
        ItemStack map = MapItem.create(level, at.getX(), at.getZ(), (byte) 3, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, at, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.projectzero.hermit_map"));
        return map;
    }
}
