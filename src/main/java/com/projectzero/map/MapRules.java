package com.projectzero.map;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/** Discovery and transfer limits for the world map. */
public final class MapRules {
    private MapRules() {}

    public static final int DISCOVER_RADIUS_CHUNKS = 4;
    public static final int CAVE_RADIUS_CHUNKS = 2;
    public static final int DUNGEON_RADIUS_CHUNKS = 2;
    public static final int REGIONAL_MAP_RADIUS_CHUNKS = 32;
    public static final int SYNC_CHUNKS_PER_PACKET = 3500;

    public static int discoveryRadius(ServerLevel level, boolean underCeiling) {
        if (level.dimension().location().equals(ProjectZero.id("dungeon"))) {
            return DUNGEON_RADIUS_CHUNKS;
        }
        return underCeiling ? CAVE_RADIUS_CHUNKS : DISCOVER_RADIUS_CHUNKS;
    }
}
