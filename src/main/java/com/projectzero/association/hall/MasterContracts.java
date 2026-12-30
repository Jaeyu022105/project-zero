package com.projectzero.association.hall;

import com.projectzero.association.AssociationService;
import com.projectzero.association.QuestTemplate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Contracts the Association Master hands out in person: one a day, for high ranks, from halls of Tier 4 towns. */
public final class MasterContracts {
    private MasterContracts() {}

    private static final String KEY = "projectzero:master_contract";

    /** Today's contract for this hunter: the same one however often they ask. Null below the Master's rank. */
    public static @Nullable QuestTemplate today(ServerPlayer player) {
        int rank = AssociationService.rank(player).ordinal();
        if (rank < HallRules.MASTER_MIN_RANK.ordinal()) return null;
        List<QuestTemplate> pool = QuestTemplate.STARTERS.stream()
                .filter(q -> q.contract() && q.minimumRank().ordinal() <= rank && q.minimumRank().ordinal() >= rank - 1).toList();
        if (pool.isEmpty()) return null;
        return pool.get((int) Math.floorMod(day(player) * 31L + player.getUUID().getLeastSignificantBits(), (long) pool.size()));
    }

    private static long day(ServerPlayer player) {
        return player.server.overworld().getDayTime() / 24000L;
    }

    public static boolean takenToday(ServerPlayer player) {
        CompoundTag t = player.getPersistentData().getCompound(KEY);
        return t.contains("day") && t.getLong("day") == day(player);
    }

    public static void take(ServerPlayer player) {
        CompoundTag t = new CompoundTag();
        t.putLong("day", day(player));
        player.getPersistentData().put(KEY, t);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }
}
