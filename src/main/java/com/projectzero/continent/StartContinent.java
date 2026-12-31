package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenAwakeningPacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.town.TownService;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Where a new hunter awakens (DESIGN-DOCUMENT §16i, §20). The world creation screen writes the host's choice into the
 * gamerule {@code startContinent}; with 0 every new player is asked after joining, and stands on the first continent
 * until they have answered. Each continent somebody starts on gets a starter town of its own, sheds and mentor included.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StartContinent {
    private StartContinent() {}

    /** In what a player keeps: 1 while they still have to choose, and the choice until they stand there. */
    private static final String ASKED = "pz_start_asked", CHOSEN = "pz_start_chosen";
    private static final TicketType<ChunkPos> TICKET = TicketType.create("pz_start_town", Comparator.comparingLong(ChunkPos::toLong));
    /** Half the ground a starter town needs, in chunks. */
    private static final int SITE = 9;

    /** The making of a starter town: its spot is searched off the server thread, then its land loads, then it is built. */
    private static final class Work {
        BlockPos spot;
        int waited;
    }

    private static final Map<Continent, Work> WORK = new EnumMap<>(Continent.class);

    /** 1 to 4 when the world fixes it, else 0. */
    public static int fixed(MinecraftServer server) {
        int n = server.getGameRules().getInt(ContinentRules.RULE_START);
        return n < 1 || n > Continent.values().length ? 0 : n;
    }

    public static ServerLevel level(MinecraftServer server, int continent) {
        Continent c = Continent.byNumber(continent);
        ServerLevel l = c == null ? null : server.getLevel(c.dimension());
        return l == null ? server.overworld() : l;
    }

    /** The land a player's story begins in: that of the continent they awakened on. */
    public static ServerLevel homeLevel(ServerPlayer p) { return level(p.server, ContinentProgress.start(p)); }

    public static boolean isHome(ServerPlayer p) { return p.serverLevel() == homeLevel(p); }

    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(ServerPlayer.PERSISTED_NBT_TAG)) data.put(ServerPlayer.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(ServerPlayer.PERSISTED_NBT_TAG);
    }

    // ------------------------------------------------------------------ joining

    /** Before a new player is put in their shed: fixes their continent, or notes that they are to be asked. */
    public static void onFirstJoin(ServerPlayer p) {
        int fixed = fixed(p.server);
        ContinentProgress.setStart(p, fixed == 0 ? 1 : fixed);
        if (fixed == 0) kept(p).putBoolean(ASKED, true);
    }

    /** After the login: asks who has not answered yet, and goes on with a move that was cut short. */
    public static void afterLogin(ServerPlayer p) {
        if (kept(p).getInt(CHOSEN) > 1) begin(p, kept(p).getInt(CHOSEN));
        else if (kept(p).getBoolean(ASKED)) ModNetwork.sendToPlayer(p, new OpenAwakeningPacket());
    }

    /** The answer from the client. Counts once, and only from somebody who was asked. */
    public static void choose(ServerPlayer p, int continent) {
        if (!kept(p).getBoolean(ASKED) || Continent.byNumber(continent) == null) return;
        kept(p).remove(ASKED);
        SystemNotices.system(p, NoticeType.STORY, Component.translatable("notice.projectzero.awakening.registered"),
                Component.translatable("notice.projectzero.awakening.chosen", ContinentRules.byNumber(continent).title()), null);
        if (continent == 1) return;
        kept(p).putInt(CHOSEN, continent);
        begin(p, continent);
    }

    private static void begin(ServerPlayer p, int continent) {
        ServerLevel there = level(p.server, continent);
        Continent c = Continent.of(there);
        if (c == null || c.number() != continent) {
            kept(p).remove(CHOSEN);
            return;
        }
        TownSavedData data = TownSavedData.get(there);
        if (data.startTown() != null || !there.getGameRules().getBoolean(com.projectzero.worldgen.town.TownRules.RULE_FRONTIER_START) && spot(there) != null) {
            arrive(p, there, continent);
            return;
        }
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.awakening.preparing", ContinentRules.of(c).title()));
        if (WORK.containsKey(c)) return;
        Work w = new Work();
        WORK.put(c, w);
        CompletableFuture.supplyAsync(() -> TownService.findStartSpot(there), RailNetwork.planner()).whenComplete((spot, ex) -> p.server.execute(() -> {
            if (ex != null) {
                ProjectZero.LOGGER.error("No starter town spot found on continent {}", c.number(), ex);
                WORK.remove(c);
                return;
            }
            ChunkPos at = new ChunkPos(spot);
            there.getChunkSource().addRegionTicket(TICKET, at, SITE + 2, at);
            w.spot = spot;
        }));
    }

    private static final Map<Continent, BlockPos> SPOTS = new EnumMap<>(Continent.class);

    private static BlockPos spot(ServerLevel l) { return SPOTS.get(Continent.of(l)); }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        if (WORK.isEmpty() || event.getServer().getTickCount() % 5 != 0) return;
        for (Map.Entry<Continent, Work> e : Map.copyOf(WORK).entrySet()) {
            Work w = e.getValue();
            ServerLevel level = event.getServer().getLevel(e.getKey().dimension());
            if (w.spot == null || level == null) continue;
            if (!loaded(level, new ChunkPos(w.spot)) && w.waited++ < 20 * 60) continue;
            WORK.remove(e.getKey());
            SPOTS.put(e.getKey(), w.spot);
            TownService.ensureStartTown(level, w.spot);
            ChunkPos at = new ChunkPos(w.spot);
            level.getChunkSource().removeRegionTicket(TICKET, at, SITE + 2, at);
            for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
                if (kept(p).getInt(CHOSEN) == e.getKey().number()) arrive(p, level, e.getKey().number());
            }
        }
    }

    private static boolean loaded(ServerLevel level, ChunkPos c) {
        for (int dx = -SITE; dx <= SITE; dx++) {
            for (int dz = -SITE; dz <= SITE; dz++) if (level.getChunkSource().getChunkNow(c.x + dx, c.z + dz) == null) return false;
        }
        return true;
    }

    private static void arrive(ServerPlayer p, ServerLevel there, int continent) {
        kept(p).remove(CHOSEN);
        ContinentProgress.setStart(p, continent);
        TownSavedData.TownRecord town = TownSavedData.get(there).startTown();
        p.stopRiding();
        if (town != null && TownService.putInShed(p, there, town)) return;
        moveWithoutTown(p, there);
    }

    /** With starter towns switched off a new player stands on the open land where the town would be. */
    public static void moveWithoutTown(ServerPlayer p, ServerLevel there) {
        BlockPos spot = spot(there);
        if (spot == null) SPOTS.put(Continent.orFirst(there), spot = TownService.findStartSpot(there));
        there.getChunk(spot);
        BlockPos at = there.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot);
        p.teleportTo(there, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), 0);
        p.setRespawnPosition(there.dimension(), at, 0, true, false);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WORK.clear();
        SPOTS.clear();
    }
}
