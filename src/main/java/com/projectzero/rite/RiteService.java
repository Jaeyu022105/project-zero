package com.projectzero.rite;

import com.projectzero.den.shade.MonarchAuthority;
import com.projectzero.gates.SealedZoneService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncRitePacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Daily Rite (DESIGN-DOCUMENT §24c): at every dawn the System hands a weak Monarch three goals and any one of them is
 * enough. Whoever lets the day pass stands through a {@link ReckoningGround} at the next dawn.
 */
public final class RiteService {
    private RiteService() {}

    /** What is only true while somebody is online. */
    private static final class Live {
        @Nullable Vec3 last;
        @Nullable ResourceKey<Level> where;
        @Nullable ReckoningGround ground;
        boolean toldToMove;
        SyncRitePacket sent = SyncRitePacket.NONE;
    }

    private static final Map<UUID, Live> LIVE = new HashMap<>();

    // ---------------------------------------------------------------- who

    /** Monarchs who are still weak and have never outgrown the rite; once it has said farewell it does not come back. Creative and spectator players are left alone. */
    static boolean bound(ServerPlayer p) {
        return MonarchAuthority.isMonarch(p) && !rite(p).farewell && LevelingService.get(p).level() < RiteRules.LAST_LEVEL;
    }

    private static RiteSavedData.Rite rite(ServerPlayer p) { return RiteSavedData.get(p.server).of(p.getUUID()); }
    private static void dirty(ServerPlayer p) { RiteSavedData.get(p.server).setDirty(); }
    private static Live live(ServerPlayer p) { return LIVE.computeIfAbsent(p.getUUID(), id -> new Live()); }

    /** True while the Reckoning Ground with this id is still open. */
    public static boolean isOpen(UUID ground) {
        for (Live l : LIVE.values()) if (l.ground != null && l.ground.open() && l.ground.id.equals(ground)) return true;
        return false;
    }

    // ---------------------------------------------------------------- the clock

    /** Once a second for every player. */
    static void second(ServerPlayer p) {
        Live l = live(p);
        RiteSavedData.Rite r = rite(p);
        if (!bound(p)) {
            leaveDesert(p, l, r);
            if (!r.farewell && MonarchAuthority.isMonarch(p)) {
                r.farewell = true;
                r.owed = false;
                dirty(p);
                if (r.day >= 0) say(p, NoticeType.QUEST, "farewell");
            }
            send(p, l, SyncRitePacket.NONE);
            return;
        }
        long time = p.server.overworld().getDayTime(), day = Math.floorDiv(time, RiteRules.DAY);
        boolean off = p.isCreative() || p.isSpectator();
        if (day != r.day) dawn(p, r, day, Math.floorMod(time, RiteRules.DAY), off);
        if (off) {
            leaveDesert(p, l, r);
            l.last = null;
            send(p, l, SyncRitePacket.NONE);
            return;
        }
        walk(p, l, r);
        if (l.ground != null && l.ground.over()) {
            if (l.ground.homeNow()) leaveDesert(p, l, r);
            send(p, l, view(p, r, l));
            return;
        }
        // logged out in the desert, or got there by hand: back where they belong
        if (ReckoningWorld.isIn(p) && p.isAlive() && (l.ground == null || !l.ground.open())) leaveDesert(p, l, r);
        if (r.owed) reckon(p, l, r);
        send(p, l, view(p, r, l));
    }

    private static void dawn(ServerPlayer p, RiteSavedData.Rite r, long day, long hour, boolean off) {
        boolean first = r.day < 0, skipped = !first && !r.done && !r.late && !off && day > r.day;
        if (skipped) {
            r.streak = 0;
            // being away costs the streak and nothing else
            if (!r.away && !r.owed) r.owed = true;
        }
        int level = LevelingService.get(p).level();
        r.day = day;
        r.fights = RiteRules.fights(level, r.debt);
        r.gathers = RiteRules.gathers(level, r.debt);
        r.steps = RiteRules.steps(level, r.debt);
        r.fought = r.gathered = 0;
        r.walked = 0;
        r.done = r.away = false;
        r.late = hour > RiteRules.LATE;
        dirty(p);
        if (off || r.owed) return;                 // a Reckoning speaks for itself; the panel shows the new goals
        say(p, NoticeType.QUEST, first ? "first" : r.debt > 0 ? "dawn_debt" : "dawn", r.fights, r.gathers, r.steps);
    }

    private static void walk(ServerPlayer p, Live l, RiteSavedData.Rite r) {
        Vec3 now = p.position();
        if (l.last != null && p.isAlive() && p.level().dimension().equals(l.where) && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying) {
            double d = now.subtract(l.last).horizontalDistance();
            if (d > 0.2 && d <= RiteRules.FASTEST_SECOND && !r.done) {
                r.walked += d;
                dirty(p);
                check(p, r);
            }
        }
        l.last = now;
        l.where = p.level().dimension();
    }

    // ---------------------------------------------------------------- doing it

    static void fought(ServerPlayer p) {
        RiteSavedData.Rite r = counting(p);
        if (r == null) return;
        r.fought++;
        dirty(p);
        check(p, r);
    }

    static void gathered(ServerPlayer p) {
        RiteSavedData.Rite r = counting(p);
        if (r == null) return;
        r.gathered++;
        dirty(p);
        check(p, r);
    }

    private static @Nullable RiteSavedData.Rite counting(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || !bound(p)) return null;
        RiteSavedData.Rite r = rite(p);
        return r.day < 0 || r.done ? null : r;
    }

    private static void check(ServerPlayer p, RiteSavedData.Rite r) {
        if (!r.done && (r.fought >= r.fights || r.gathered >= r.gathers || r.walked >= r.steps)) finish(p, r);
    }

    private static void finish(ServerPlayer p, RiteSavedData.Rite r) {
        r.done = true;
        r.streak++;
        r.debt = 0;
        dirty(p);
        int points = RiteRules.reward(r.streak);
        LevelingService.grantStatPoints(p, points);
        say(p, NoticeType.QUEST, "done", points, r.streak);
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    // ---------------------------------------------------------------- the reckoning

    private static void reckon(ServerPlayer p, Live l, RiteSavedData.Rite r) {
        if (l.ground == null) {
            if (!p.isAlive() || !fit(p)) return;
            l.ground = new ReckoningGround();
            l.toldToMove = false;
            say(p, NoticeType.WARNING, "warning", RiteRules.WARNING_SECONDS);
            p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 2F, 0.6F);
            return;
        }
        ReckoningGround g = l.ground;
        if (!g.open()) {
            boolean fit = p.isAlive() && fit(p);
            if (g.warn(p, fit)) {
                g.take(p, r);
                dirty(p);
                say(p, NoticeType.WARNING, "open", RiteRules.RECKONING_SECONDS);
            } else if (g.warning() == 0 && !l.toldToMove) {
                l.toldToMove = true;
                say(p, NoticeType.WARNING, "wait");
            }
            return;
        }
        end(p, l, r, g.tick(p));
    }

    private static void end(ServerPlayer p, Live l, RiteSavedData.Rite r, ReckoningGround.End end) {
        if (end == ReckoningGround.End.NONE || l.ground == null) return;
        r.owed = false;
        switch (end) {
            case SURVIVED -> { r.debt = 0; say(p, NoticeType.QUEST, "survived"); }
            case CLEARED -> {
                r.debt = 0;
                LevelingService.grantStatPoints(p, RiteRules.CLEARED_REWARD);
                say(p, NoticeType.QUEST, "cleared", RiteRules.CLEARED_REWARD);
            }
            case LEFT -> { r.debt = Math.min(RiteRules.MAX_DEBT, r.debt + 1); say(p, NoticeType.WARNING, "left"); }
            default -> say(p, NoticeType.WARNING, "fell");
        }
        dirty(p);
        if (end == ReckoningGround.End.SURVIVED || end == ReckoningGround.End.CLEARED) l.ground.close(true);
        else leaveDesert(p, l, r);
    }

    /** Every tick, so that nobody runs through the arch between two seconds. */
    static void tick(ServerPlayer p) {
        Live l = LIVE.get(p.getUUID());
        if (l != null && l.ground != null && l.ground.walksOut(p)) end(p, l, rite(p), ReckoningGround.End.LEFT);
    }

    /** Anywhere on the two continents, in the Nether or the End, but not out of a sealed zone. Dungeons are waited out. */
    private static boolean fit(ServerPlayer p) {
        var dim = p.level().dimension();
        return (dim == Level.OVERWORLD || dim == Level.NETHER || dim == Level.END || dim.location().equals(com.projectzero.ProjectZero.id("continent_two")))
                && !p.isPassenger() && !SealedZoneService.isTrappedInSealedZone(p);
    }

    /** Ends whatever runs and brings the living back to where they were taken. */
    private static void leaveDesert(ServerPlayer p, Live l, RiteSavedData.Rite r) {
        if (l.ground != null) l.ground.close(false);
        l.ground = null;
        l.last = null;
        // an operator who walked in by command stays
        if (!ReckoningWorld.isIn(p) || !p.isAlive() || r.home.isEmpty() && (p.isCreative() || p.isSpectator())) return;
        ReckoningWorld.sendHome(p, r);
        dirty(p);
        p.playNotifySound(SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    /** What a Monarch carried when they fell in the desert waits where they were taken, since nobody can go back for it. */
    static boolean returnDrops(ServerPlayer p, Collection<ItemEntity> drops) {
        RiteSavedData.Rite r = rite(p);
        ServerLevel to = ReckoningWorld.isIn(p) ? ReckoningWorld.homeLevel(p.server, r) : null;
        if (to == null) return false;
        to.getChunkAt(BlockPos.containing(r.homeX, r.homeY, r.homeZ));
        for (ItemEntity drop : drops) {
            ItemEntity there = new ItemEntity(to, r.homeX, r.homeY + 0.5, r.homeZ, drop.getItem().copy());
            there.setDefaultPickUpDelay();
            to.addFreshEntity(there);
        }
        r.home = "";
        dirty(p);
        return true;
    }

    // ---------------------------------------------------------------- coming and going

    static void joined(ServerPlayer p) {
        LIVE.remove(p.getUUID());
        rite(p).away = true;
        live(p).sent = SyncRitePacket.NONE;
    }

    /** A Reckoning ends when they log out. They come back where they were taken from, and it starts over. */
    static void left(ServerPlayer p) {
        Live l = LIVE.get(p.getUUID());
        if (l != null && l.ground != null) l.ground.close(false);
        LIVE.remove(p.getUUID());
    }

    static void died(ServerPlayer p) {
        Live l = LIVE.get(p.getUUID());
        if (l != null && l.ground != null && l.ground.open()) l.ground.fell = true;
    }

    static void clear() { LIVE.clear(); }

    // ---------------------------------------------------------------- telling

    private static SyncRitePacket view(ServerPlayer p, RiteSavedData.Rite r, Live l) {
        ReckoningGround g = l.ground;
        int state = g == null || g.over() ? 0 : g.open() ? 2 : 1;
        return new SyncRitePacket(true, Math.min(r.fought, r.fights), r.fights, Math.min(r.gathered, r.gathers), r.gathers, Math.min((int) r.walked, r.steps), r.steps,
                r.done, r.streak, state, state == 0 ? 0 : state == 1 ? g.warning() : g.left(), state == 2 ? g.foes() : 0);
    }

    private static void send(ServerPlayer p, Live l, SyncRitePacket now) {
        if (now.equals(l.sent)) return;
        l.sent = now;
        ModNetwork.sendToPlayer(p, now);
    }

    private static void say(ServerPlayer p, NoticeType type, String key, Object... args) {
        MutableComponent body = Component.translatable("message.projectzero.rite." + key, args);
        boolean reckoning = type == NoticeType.WARNING || key.equals("survived") || key.equals("cleared");
        SystemNotices.system(p, type, Component.translatable(reckoning ? "notice.projectzero.reckoning" : "notice.projectzero.rite"), body, body);
    }

    // ---------------------------------------------------------------- testing

    static boolean testReady(ServerPlayer p) {
        if (!MonarchAuthority.isMonarch(p) || LevelingService.get(p).level() >= RiteRules.LAST_LEVEL || p.isCreative() || p.isSpectator()) return false;
        rite(p).farewell = false;
        return true;
    }

    static void testNewDay(ServerPlayer p) { rite(p).day = Math.floorDiv(p.server.overworld().getDayTime(), RiteRules.DAY) - 1; rite(p).done = true; dirty(p); }

    static boolean testFinish(ServerPlayer p) {
        RiteSavedData.Rite r = counting(p);
        if (r != null) finish(p, r);
        return r != null;
    }

    static void testReckon(ServerPlayer p) { rite(p).owed = true; dirty(p); }

    static String describe(ServerPlayer p) {
        RiteSavedData.Rite r = rite(p);
        return "monarch " + MonarchAuthority.isMonarch(p) + ", bound " + bound(p) + ", day " + r.day + ", fought " + r.fought + "/" + r.fights + ", gathered " + r.gathered + "/" + r.gathers
                + ", walked " + (int) r.walked + "/" + r.steps + ", done " + r.done + ", streak " + r.streak + ", debt " + r.debt + ", owed " + r.owed;
    }

}
