package com.projectzero.worldgen.town;

import com.projectzero.association.PlayerQuests;
import com.projectzero.association.QuestService;
import com.projectzero.association.hall.HunterRecord;
import com.projectzero.guide.GuideService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.rail.RailNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Which towns a player has seen. The map used to show every town that stood anywhere, also those only other players
 * had been to; now a town goes on it when its player first comes near.
 */
public final class TownKnowledge {
    private TownKnowledge() {}

    private static final String KEY = "projectzero:known_towns";
    /** A town counts as seen this far outside its edge. */
    private static final int SIGHT = 48;
    /** How far a "find a new town" job looks, and how many towns of one size it checks. */
    private static final int LEAD_REACH = 12_000, LEAD_TRIES = 6;

    private static String key(ServerLevel level, String townId) {
        return level.dimension().location() + "|" + townId;
    }

    public static boolean knows(ServerPlayer p, ServerLevel level, TownSavedData.TownRecord town) {
        return p.getPersistentData().getCompound(KEY).contains(key(level, town.id()));
    }

    private static void learn(ServerPlayer p, ServerLevel level, TownSavedData.TownRecord town) {
        CompoundTag t = p.getPersistentData().getCompound(KEY);
        t.putBoolean(key(level, town.id()), true);
        p.getPersistentData().put(KEY, t);
    }

    /** Players from before towns had to be found keep what their map already showed. */
    static void migrate(ServerPlayer p) {
        if (p.getPersistentData().contains(KEY)) return;
        p.getPersistentData().put(KEY, new CompoundTag());
        if (!p.getPersistentData().getBoolean(TownService.TAG_FRONTIER_STARTED)) return;
        for (ServerLevel level : p.server.getAllLevels()) {
            for (TownSavedData.TownRecord town : TownSavedData.get(level).all()) learn(p, level, town);
        }
    }

    /** Looks round every two seconds. */
    static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (TownSavedData.TownRecord town : TownSavedData.get(level).all()) {
            double dx = town.center().getX() - p.getX(), dz = town.center().getZ() - p.getZ();
            double reach = town.radius() + SIGHT;
            if (dx * dx + dz * dz > reach * reach || knows(p, level, town)) continue;
            learn(p, level, town);
            TownService.syncToPlayer(p);
            GuideService.bump(p, HunterRecord.TOWNS, 1);
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("message.projectzero.town.found", town.name()));
            QuestService.townFound(p);
            return;
        }
    }

    // ---- a lead for the "find a new town" job ----

    public static @Nullable BlockPos lead(ServerPlayer p) {
        CompoundTag t = PlayerQuests.extra(p);
        return t.contains("town") && t.getString("dim").equals(p.level().dimension().location().toString())
                ? BlockPos.of(t.getLong("town")) : null;
    }

    /** Finds the nearest town this player has not seen, off the server thread, and marks it when it is known. */
    public static void pointToNewTown(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        String quest = PlayerQuests.active(p);
        int x = p.getBlockX(), z = p.getBlockZ();
        List<int[]> seen = new ArrayList<>();
        for (TownSavedData.TownRecord town : TownSavedData.get(level).all()) {
            if (knows(p, level, town)) seen.add(new int[]{town.center().getX(), town.center().getZ(), town.radius() + SIGHT});
        }
        RailNetwork.planner().execute(() -> {
            RailNetwork.Town best = null;
            double bestD = LEAD_REACH;
            for (int tier = 1; tier <= 4; tier++) {
                double from = 0;
                for (int i = 0; i < LEAD_TRIES; i++) {
                    RailNetwork.Town t = RailNetwork.nearestTown(level, tier, x, z, from, (int) bestD);
                    if (t == null) break;
                    double d = Math.hypot(t.x() - x, t.z() - z);
                    from = d + 1;
                    if (seen.stream().anyMatch(s -> Math.hypot(s[0] - t.x(), s[1] - t.z()) < s[2])) continue;
                    best = t;
                    bestD = d;
                    break;
                }
            }
            RailNetwork.Town found = best;
            level.getServer().execute(() -> mark(level.getServer().getPlayerList().getPlayer(p.getUUID()), level.dimension().location(), quest, found));
        });
    }

    private static void mark(@Nullable ServerPlayer p, ResourceLocation dim, String quest, @Nullable RailNetwork.Town t) {
        if (p == null || t == null || !PlayerQuests.active(p).equals(quest)) return;
        CompoundTag e = new CompoundTag();
        e.putLong("town", new BlockPos(t.x(), 80, t.z()).asLong());
        e.putString("dim", dim.toString());
        PlayerQuests.setExtra(p, e);
        QuestService.syncObjective(p);
        long far = Math.round(Math.hypot(t.x() - p.getX(), t.z() - p.getZ()) / 50) * 50;
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("message.projectzero.town.lead", far));
    }

    static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }
}
