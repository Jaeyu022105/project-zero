package com.projectzero.shrine;

import com.projectzero.lairs.LairSavedData;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ShrineSyncPacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/** What each player has done at the shrines. It stays with them through death. */
public final class ShrineMarks {
    private ShrineMarks() {}

    /** The five beasts whose deaths let go of the Chained Edge, in the order of its haulers. */
    public static final List<String> BEASTS = List.of("varghast", "trimaw", "nithrak", "jormungand", "glasswing");
    public static final int ALL_CHAINS = 31;
    private static final String CHAINS = "pz_chained_edge", DONE = "pz_shrine_done";
    public static final int GRAVEBORN = 1, RECORD = 2, HERMIT_HUNTER = 4, HERMIT_HERBALIST = 8, HERMIT_CARTOGRAPHER = 16;

    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(ServerPlayer.PERSISTED_NBT_TAG)) data.put(ServerPlayer.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(ServerPlayer.PERSISTED_NBT_TAG);
    }

    /** One bit for each chain that has fallen for this player. */
    public static int fallen(ServerPlayer p) { return kept(p).getInt(CHAINS); }
    public static boolean did(ServerPlayer p, int what) { return (kept(p).getInt(DONE) & what) != 0; }

    public static void mark(ServerPlayer p, int what) {
        kept(p).putInt(DONE, kept(p).getInt(DONE) | what);
        sync(p);
    }

    /** A beast has died near this player. */
    static void beast(ServerPlayer p, int index) {
        int was = fallen(p), now = was | 1 << index;
        if (was == now) return;
        kept(p).putInt(CHAINS, now);
        sync(p);
        int left = BEASTS.size() - Integer.bitCount(now);
        SystemNotices.system(p, NoticeType.STORY, left > 0 ? Component.translatable("message.projectzero.chained_edge.chain", left)
                : Component.translatable("message.projectzero.chained_edge.free"));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.4F, 0.5F);
    }

    /** Beasts that were beaten before the sword was in the world count as well. */
    static void lookBack(ServerPlayer p) {
        int mask = fallen(p);
        for (ServerLevel level : p.server.getAllLevels()) {
            LairSavedData lairs = LairSavedData.get(level);
            for (int i = 0; i < BEASTS.size(); i++) if (lairs.hasFirstKill("projectzero:" + BEASTS.get(i), p.getUUID())) mask |= 1 << i;
        }
        kept(p).putInt(CHAINS, mask);
        sync(p);
    }

    public static void sync(ServerPlayer p) {
        ModNetwork.sendToPlayer(p, new ShrineSyncPacket(fallen(p), did(p, GRAVEBORN)));
    }

    /** For tests: all chains back on, everything still to do. */
    static void forget(ServerPlayer p) {
        kept(p).remove(CHAINS);
        kept(p).remove(DONE);
        sync(p);
    }

    static void freeAll(ServerPlayer p) {
        kept(p).putInt(CHAINS, ALL_CHAINS);
        sync(p);
    }
}
