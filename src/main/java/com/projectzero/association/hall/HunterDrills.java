package com.projectzero.association.hall;

import com.projectzero.association.AssociationService;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.mastery.WeaponMasteryService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The trainer's drills on the hall's dummies: so many hits in half a minute, or so many swings of the sparring post
 * turned aside. One passed drill a day counts as practice with the weapon it was done with.
 */
public final class HunterDrills {
    private HunterDrills() {}

    public enum Kind { STRIKE, GUARD }

    private static final class Drill {
        final Kind kind;
        final WeaponClass weapon;
        final int tier, goal;
        final long until;
        final double x, y, z;
        int count;

        Drill(Kind kind, WeaponClass weapon, int tier, long now, double x, double y, double z) {
            this.kind = kind;
            this.weapon = weapon;
            this.tier = tier;
            this.goal = kind == Kind.STRIKE ? HallRules.DRILL_STRIKES : HallRules.DRILL_GUARDS;
            this.until = now + (kind == Kind.STRIKE ? HallRules.DRILL_STRIKE_TICKS : HallRules.DRILL_GUARD_TICKS);
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final String KEY = "projectzero:hunter_drill";
    private static final Map<UUID, Drill> RUNNING = new ConcurrentHashMap<>();

    public static @Nullable WeaponClass weapon(ServerPlayer player) {
        WeaponClass wc = WeaponClassRules.classifyByItemType(player.getMainHandItem());
        return wc != null && WeaponMasteryService.hasMastery(wc) ? wc : null;
    }

    public static boolean doneToday(ServerPlayer player) {
        CompoundTag t = player.getPersistentData().getCompound(KEY);
        return t.contains("day") && t.getLong("day") == today(player);
    }

    private static long today(ServerPlayer player) {
        return player.server.overworld().getDayTime() / 24000L;
    }

    public static boolean running(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID());
    }

    public static void start(ServerPlayer player, Kind kind, int hallTier, net.minecraft.world.entity.Entity trainer) {
        WeaponClass wc = weapon(player);
        if (wc == null) return;
        RUNNING.put(player.getUUID(), new Drill(kind, wc, hallTier, player.level().getGameTime(),
                trainer.getX(), trainer.getY(), trainer.getZ()));
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        show(player, RUNNING.get(player.getUUID()));
    }

    /** One hit on a dummy, or one swing of the post guarded, parried or rolled through. */
    public static void count(ServerPlayer player, Kind kind) {
        Drill d = RUNNING.get(player.getUUID());
        if (d == null || d.kind != kind || player.level().getGameTime() > d.until) return;
        if (player.distanceToSqr(d.x, d.y, d.z) > HallRules.DRILL_RANGE * HallRules.DRILL_RANGE) return;
        WeaponClass held = weapon(player);
        if (held == null || held.family() != d.weapon.family()) {
            player.displayClientMessage(Component.translatable("message.projectzero.drill.wrong_weapon",
                    WeaponMasteryService.familyName(d.weapon)).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        d.count++;
        if (d.count < d.goal) {
            show(player, d);
            return;
        }
        RUNNING.remove(player.getUUID());
        CompoundTag t = new CompoundTag();
        t.putLong("day", today(player));
        player.getPersistentData().put(KEY, t);
        int practice = HallRules.drillPractice(d.tier);
        int xp = HallRules.DRILL_XP_PER_RANK * (AssociationService.rank(player).ordinal() + 1);
        WeaponMasteryService.train(player, d.weapon, practice);
        LevelingService.grantXp(player, xp);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        SystemNotices.system(player, NoticeType.QUEST, Component.translatable("message.projectzero.drill.passed",
                practice, WeaponMasteryService.familyName(d.weapon), xp));
    }

    private static void show(ServerPlayer player, Drill d) {
        long left = Math.max(0, (d.until - player.level().getGameTime() + 19) / 20);
        player.displayClientMessage(Component.translatable("message.projectzero.drill." + d.kind.name().toLowerCase(java.util.Locale.ROOT),
                d.count, d.goal, left).withStyle(ChatFormatting.AQUA), true);
    }

    /** Called once a second. */
    static void tick(ServerPlayer player) {
        Drill d = RUNNING.get(player.getUUID());
        if (d == null) return;
        if (player.level().getGameTime() <= d.until) {
            show(player, d);
            return;
        }
        RUNNING.remove(player.getUUID());
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
        SystemNotices.system(player, NoticeType.QUEST, Component.translatable("message.projectzero.drill.failed", d.count, d.goal));
    }

    static void forget(UUID player) {
        RUNNING.remove(player);
    }

    static void clear() {
        RUNNING.clear();
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }
}
