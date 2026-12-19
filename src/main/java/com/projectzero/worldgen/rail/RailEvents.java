package com.projectzero.worldgen.rail;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.town.TownService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Links the spawn Frontier Town (which is not on a structure grid) into the rail network: when it is built
 * its line to the nearest market town is laid at once through the chunks around it that already exist,
 * and chunks generated later lay their part through {@link RailLineFeature}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RailEvents {
    private RailEvents() {}

    /** Chunks around the town (Chebyshev, in chunks) that are laid at once when the town is built. */
    private static final int LIVE_CHUNKS = 24;

    static {
        TownService.registerOnTownBuilt((level, town) -> {
            if (!town.spawnTown()) return;
            RailNetwork.Town t = asNetworkTown(town);
            RailNetwork.addTown(t);
            layLive(level, t);
        });
    }

    private static RailNetwork.Town asNetworkTown(TownSavedData.TownRecord town) {
        return new RailNetwork.Town(1, town.center().getX(), town.center().getZ(), town.radius() + 24, "spawn:" + town.id());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        try {
            TownSavedData.TownRecord spawn = TownSavedData.get(level).spawnTown();
            if (spawn != null && spawn.spawnTown()) RailNetwork.addTown(asNetworkTown(spawn));
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Rail network: could not link the spawn town", e);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RailNetwork.clear();
    }

    private static void layLive(ServerLevel level, RailNetwork.Town town) {
        Optional<RailLine> found = RailNetwork.lineFor(level, town);
        if (found.isEmpty()) {
            ProjectZero.LOGGER.info("Rail network: no market town in reach of the spawn town, no line laid");
            return;
        }
        RailLine line = found.get();
        int ocx = town.x() >> 4, ocz = town.z() >> 4;
        Set<Long> chunks = new LinkedHashSet<>();
        int r = RailLineBuilder.REACH;
        for (int i = 0; i < line.length(); i++) {
            for (int dz = -r; dz <= r; dz += r) {
                for (int dx = -r; dx <= r; dx += r) {
                    int cx = (line.cx[i] + dx) >> 4, cz = (line.cz[i] + dz) >> 4;
                    if (Math.max(Math.abs(cx - ocx), Math.abs(cz - ocz)) <= LIVE_CHUNKS) chunks.add(ChunkPos.asLong(cx, cz));
                }
            }
        }
        int laid = 0;
        for (long key : chunks) {
            int cx = ChunkPos.getX(key), cz = ChunkPos.getZ(key);
            // only chunks that already exist: new ones lay their part during generation
            if (level.getChunkSource().getChunkNow(cx, cz) == null) continue;
            try {
                RailLineBuilder.build(level, level, line, cx << 4, cz << 4, true);
                laid++;
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Rail network: live line failed in chunk {},{}", cx, cz, e);
            }
        }
        ProjectZero.LOGGER.info("Rail network: spawn town line ({} blocks) laid through {} loaded chunks", line.length(), laid);
    }
}
