package com.projectzero.continent;

import com.projectzero.affinity.HuntersNotes;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncContinentsPacket;
import com.projectzero.transport.CapitalsVisited;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What a player has done on each continent (DESIGN-DOCUMENT §16g, §16k): where they awakened, which continents they have
 * set foot on, whose mythical bosses they beat and whose seals their licence carries. Kept through death.
 */
public final class ContinentProgress {
    private ContinentProgress() {}

    private static final String TAG = "pz_continents";
    private static final String START = "Start", REACHED = "Reached", OPEN = "Open", SEALS = "Seals", BOSSES = "Bosses", TRIALS = "Trials";

    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(ServerPlayer.PERSISTED_NBT_TAG)) data.put(ServerPlayer.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag all = data.getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        if (!all.contains(TAG)) all.put(TAG, new CompoundTag());
        return all.getCompound(TAG);
    }

    private static boolean bit(ServerPlayer p, String key, int continent) { return (kept(p).getInt(key) & 1 << continent) != 0; }

    private static boolean set(ServerPlayer p, String key, int continent) {
        CompoundTag t = kept(p);
        int now = t.getInt(key), then = now | 1 << continent;
        if (now == then) return false;
        t.putInt(key, then);
        return true;
    }

    /** The continent this player awakened on. */
    public static int start(ServerPlayer p) { return Math.max(1, kept(p).getInt(START)); }

    public static void setStart(ServerPlayer p, int continent) {
        kept(p).putInt(START, continent);
        set(p, REACHED, continent);
        sync(p);
    }

    public static boolean reached(ServerPlayer p, int continent) { return bit(p, REACHED, continent); }
    public static boolean hasSeal(ServerPlayer p, int continent) { return bit(p, SEALS, continent); }

    /**
     * Whether this player has earned a continent: they awakened there or on a harder one, hold the seal of the one before,
     * or had been there before seals existed. Decides both the ticket and the bosses' lock.
     */
    public static boolean open(ServerPlayer p, int continent) {
        return continent <= start(p) || hasSeal(p, continent - 1) || bit(p, OPEN, continent);
    }

    // ------------------------------------------------------------------ arriving

    /** First login with this in the game: what an older save already shows counts. */
    static void onLogin(ServerPlayer p) {
        CompoundTag t = kept(p);
        if (!t.getBoolean("Checked")) {
            t.putBoolean("Checked", true);
            Continent here = Continent.of(p.level());
            for (Continent c : Continent.values()) {
                if (c.number() > 1 && (c == here || CapitalsVisited.has(p, c.number()))) {
                    set(p, OPEN, c.number());
                    set(p, REACHED, c.number());
                }
                for (EntityType<?> boss : ContinentRules.of(c).bossTypes()) if (HuntersNotes.kills(p, boss) > 0) beat(p, ContinentRules.of(c), boss);
            }
        }
        if (Continent.of(p.level()) != null) set(p, REACHED, Continent.of(p.level()).number());
        sync(p);
    }

    static void onArrive(ServerPlayer p, Continent c) {
        if (!set(p, REACHED, c.number())) return;
        ContinentRules r = ContinentRules.of(c);
        sync(p);
        if (c.number() == start(p)) return;
        SystemNotices.system(p, NoticeType.QUEST, r.title(), Component.translatable("notice.projectzero.continent.band", r.band()),
                Component.translatable("notice.projectzero.continent.entered", r.title(), r.band()));
        if (r.trait() != HostileTrait.NONE && p.serverLevel().getGameRules().getBoolean(ContinentRules.RULE_HOSTILE_LANDS)) {
            Component line = Component.translatable("notice.projectzero.continent.trait", r.trait().text(), r.trait().description(), r.trait().counter());
            SystemNotices.system(p, NoticeType.WARNING, r.trait().text(), r.trait().description(), line);
        }
    }

    // ------------------------------------------------------------------ seals

    static void beat(ServerPlayer p, ContinentRules r, EntityType<?> boss) {
        CompoundTag t = kept(p);
        String id = EntityType.getKey(boss).toString();
        Set<String> done = beaten(p);
        if (done.add(id)) {
            ListTag l = new ListTag();
            for (String s : done) l.add(StringTag.valueOf(s));
            t.put(BOSSES, l);
        }
        check(p, r, boss.getDescription());
    }

    public static Set<String> beaten(ServerPlayer p) {
        Set<String> out = new LinkedHashSet<>();
        for (Tag s : kept(p).getList(BOSSES, Tag.TAG_STRING)) out.add(s.getAsString());
        return out;
    }

    /** A gate cleared on a continent that has no mythical boss yet counts towards its seal instead. */
    public static void onGateCleared(ServerPlayer p, ResourceLocation from, com.projectzero.gates.GateRank rank) {
        for (ContinentRules r : ContinentRules.values()) {
            if (!r.continent().dimension().location().equals(from)) continue;
            if (hasSeal(p, r.number()) || rank.ordinal() < ContinentRules.TRIAL_RANK.ordinal() || !r.bossTypes().isEmpty()) return;
            CompoundTag trials = kept(p).getCompound(TRIALS);
            trials.putInt("c" + r.number(), trials.getInt("c" + r.number()) + 1);
            kept(p).put(TRIALS, trials);
            check(p, r, Component.translatable("notice.projectzero.seal.gate", rank.name()));
        }
    }

    /** Done and needed towards a continent's seal. */
    public static int[] progress(ServerPlayer p, ContinentRules r) {
        List<EntityType<?>> bosses = r.bossTypes();
        if (bosses.isEmpty()) {
            return new int[]{Math.min(ContinentRules.TRIAL_GATES, kept(p).getCompound(TRIALS).getInt("c" + r.number())), ContinentRules.TRIAL_GATES};
        }
        Set<String> done = beaten(p);
        int n = 0;
        for (EntityType<?> b : bosses) if (done.contains(EntityType.getKey(b).toString())) n++;
        return new int[]{n, bosses.size()};
    }

    private static void check(ServerPlayer p, ContinentRules r, Component by) {
        if (hasSeal(p, r.number())) {
            sync(p);
            return;
        }
        int[] at = progress(p, r);
        if (at[0] >= at[1]) grant(p, r);
        else {
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.seal.progress", by, r.title(), at[0], at[1]));
            sync(p);
        }
    }

    public static void grant(ServerPlayer p, ContinentRules r) {
        if (!set(p, SEALS, r.number())) return;
        sync(p);
        SystemNotices.system(p, NoticeType.TITLE, Component.translatable("notice.projectzero.seal.title"),
                Component.translatable("notice.projectzero.seal.earned", r.title()), Component.translatable("notice.projectzero.seal.earned", r.title()));
        if (r.number() < Continent.values().length) {
            ContinentRules next = ContinentRules.byNumber(r.number() + 1);
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.seal.opens", next.title(), next.band(), next.trait().text()));
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.85F);
    }

    static void revoke(ServerPlayer p) {
        CompoundTag t = kept(p);
        for (String key : new String[]{SEALS, OPEN, REACHED, BOSSES, TRIALS}) t.remove(key);
        if (Continent.of(p.level()) != null) set(p, REACHED, Continent.of(p.level()).number());
        sync(p);
    }

    // ------------------------------------------------------------------ to the client

    public static void sync(ServerPlayer p) {
        if (p.connection == null) return;
        List<SyncContinentsPacket.Entry> l = new ArrayList<>();
        Set<String> done = beaten(p);
        for (ContinentRules r : ContinentRules.values()) {
            List<String> names = new ArrayList<>();
            for (EntityType<?> b : r.bossTypes()) if (done.contains(EntityType.getKey(b).toString())) names.add(EntityType.getKey(b).toString());
            int[] at = progress(p, r);
            l.add(new SyncContinentsPacket.Entry(reached(p, r.number()), open(p, r.number()), hasSeal(p, r.number()), at[0], at[1],
                    !r.bossTypes().isEmpty(), names));
        }
        ModNetwork.sendToPlayer(p, new SyncContinentsPacket(start(p), l));
    }
}
