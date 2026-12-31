package com.projectzero.reach;

import com.projectzero.ProjectZero;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * What a player has done in the hidden realms: floors conquered in each tower, what the airport's people have told them, and
 * the way back. Kept through death. A tower has {@link #FLOORS} floors; the last one of the Upper tower is the Hall of Hours
 * (the Bound Veilkeeper), the last one of the Under tower is the black hall that waits for the Loom's guardian.
 */
public final class ReachProgress {
    private ReachProgress() {}

    /** Floors of a tower, the last boss's own floor included. */
    public static final int FLOORS = 4;
    private static final String KEY = ProjectZero.MOD_ID + ":reach";

    /** The live tag; write into it directly. */
    public static CompoundTag data(Player p) {
        CompoundTag kept = p.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        if (!p.getPersistentData().contains(ServerPlayer.PERSISTED_NBT_TAG)) p.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        if (!kept.contains(KEY)) kept.put(KEY, new CompoundTag());
        return kept.getCompound(KEY);
    }

    /** Floors of this tower the player has conquered, 0 to {@link #FLOORS}. */
    public static int floor(ServerPlayer player, Realm realm) { return data(player).getInt("floor_" + realm.id); }

    /** Records floor number {@code floor} (1 to {@link #FLOORS}) as conquered. Floors count in order; a lower one again changes nothing. */
    public static void conquer(ServerPlayer player, Realm realm, int floor) {
        if (floor <= floor(player, realm) || floor > FLOORS) return;
        data(player).putInt("floor_" + realm.id, floor);
        SystemNotices.system(player, NoticeType.QUEST, Component.translatable(floor == FLOORS ? "notice.projectzero.reach.tower_done" : "notice.projectzero.reach.floor_done",
                realm.title(), floor));
        if (floor(player, Realm.UPPER) == FLOORS && floor(player, Realm.UNDER) == FLOORS) {
            SystemNotices.system(player, NoticeType.QUEST, Component.translatable("notice.projectzero.reach.both_done"));
        }
    }

    public static void setFloor(ServerPlayer player, Realm realm, int floor) { data(player).putInt("floor_" + realm.id, floor); }

    public static boolean bothConquered(ServerPlayer player) { return floor(player, Realm.UPPER) >= FLOORS && floor(player, Realm.UNDER) >= FLOORS; }

    public static boolean visited(ServerPlayer player, Realm realm) { return data(player).getBoolean("seen_" + realm.id); }

    /** True the first time. */
    static boolean arrive(ServerPlayer player, Realm realm) {
        boolean first = !visited(player, realm);
        data(player).putBoolean("seen_" + realm.id, true);
        return first;
    }

    public static boolean flag(Player player, String name) { return data(player).getBoolean(name); }
    public static void flag(Player player, String name, boolean on) { data(player).putBoolean(name, on); }
    public static int count(Player player, String name) { return data(player).getInt(name); }
    public static void count(Player player, String name, int n) { data(player).putInt(name, n); }
}
