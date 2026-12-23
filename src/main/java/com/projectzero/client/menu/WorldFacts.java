package com.projectzero.client.menu;

import com.projectzero.association.HunterRank;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.PlayerStats;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.LevelSummary;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** The hunter level and rank of your own character in a save, read from its level.dat in the background. */
final class WorldFacts {
    private WorldFacts() {}

    record Hunter(int level, HunterRank rank) {}

    private record Key(String id, long played) {}

    private static final Map<Key, Optional<Hunter>> KNOWN = new ConcurrentHashMap<>();

    /** Empty while it is being read, and for worlds never played with the mod. */
    static Optional<Hunter> of(LevelSummary world) {
        Key key = new Key(world.getLevelId(), world.getLastPlayed());
        Optional<Hunter> known = KNOWN.putIfAbsent(key, Optional.empty());
        if (known != null) return known;
        Path file = Minecraft.getInstance().getLevelSource().getBaseDir().resolve(world.getLevelId()).resolve("level.dat");
        Util.ioPool().execute(() -> {
            try {
                CompoundTag player = NbtIo.readCompressed(file, NbtAccounter.create(64L << 20)).getCompound("Data").getCompound("Player");
                CompoundTag data = player.getCompound("ForgeData");
                if (!data.contains(LevelingService.DATA_KEY)) return;
                int level = PlayerStats.load(data.getCompound(LevelingService.DATA_KEY)).level();
                KNOWN.put(key, Optional.of(new Hunter(level, HunterRank.rankFor(level))));
            } catch (Exception ignored) {
                // A save we cannot read simply shows no rank; the list itself reports broken worlds.
            }
        });
        return Optional.empty();
    }

    static int color(HunterRank rank) {
        return switch (rank) {
            case E -> 0xFF4CA8FF;
            case D -> 0xFF55E075;
            case C -> 0xFFFFE14D;
            case B -> 0xFFFF9A3D;
            case A -> 0xFFC26BFF;
            case S -> 0xFFFF4545;
        };
    }
}
