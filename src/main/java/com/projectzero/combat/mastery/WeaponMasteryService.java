package com.projectzero.combat.mastery;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientWeaponMasteryCache;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncWeaponMasteryPacket;
import com.projectzero.training.TrainingDummyEntity;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Practice with each weapon family, kept on the player and mirrored to their own client. */
public final class WeaponMasteryService {
    private WeaponMasteryService() {}

    private static final String DATA_KEY = "projectzero:weapon_mastery";
    /** The art gauge sits beside the practice, one per family, under this prefix. */
    private static final String ART = "art_";
    /** Ticks of landed swings that fill the gauge: about 25 cuts of a katana. */
    public static final int ART_FULL = 400;
    /** What slipping a blow is worth to the gauge. */
    public static final int SLIP_ART = 40;

    /** Tools, wands and picked-up junk are not weapons anyone masters. */
    public static boolean hasMastery(WeaponClass wc) {
        return wc != WeaponClass.TOOL && wc != WeaponClass.WAND && wc != WeaponClass.IMPROVISED;
    }

    public static int practice(Player player, WeaponClass wc) {
        String id = wc.family().id;
        return player.level().isClientSide() ? ClientWeaponMasteryCache.practice(id)
                : player.getPersistentData().getCompound(DATA_KEY).getInt(id);
    }

    public static WeaponMasteryRank rank(Player player, WeaponClass wc) {
        return WeaponMasteryRank.of(practice(player, wc));
    }

    /**
     * Counts one landed swing. Only a real fight teaches: a monster, or a creature that is after the player.
     *
     * @return whether it counted
     */
    public static boolean practice(ServerPlayer player, WeaponClass wc, MoveDef move, LivingEntity target) {
        if (!hasMastery(wc) || target instanceof TrainingDummyEntity) return false;
        if (!(target instanceof Enemy) && !(target instanceof Mob mob && mob.getTarget() == player)) return false;
        train(player, wc, move.windup() + move.active() + move.recovery());
        return true;
    }

    /** Adds practice outright (a landed swing, or a drill passed under an Association trainer) and tells of a new rank. */
    public static void train(ServerPlayer player, WeaponClass wc, int amount) {
        int before = practice(player, wc);
        if (!hasMastery(wc) || before >= WeaponMasteryRank.MASTER.practice) return;
        set(player, wc, before + amount);
        WeaponMasteryRank rank = rank(player, wc);
        if (rank != WeaponMasteryRank.of(before)) {
            SystemNotices.system(player, NoticeType.LEVEL_UP, Component.translatable("message.projectzero.weapon_mastery." + rank.name().toLowerCase(java.util.Locale.ROOT),
                    familyName(wc), rank.displayName));
        }
    }

    // ---- weapon arts: a Master's gauge, filled by fighting, spent on the next full charge ----

    public static int art(Player player, WeaponClass wc) {
        String id = ART + wc.family().id;
        return player.level().isClientSide() ? ClientWeaponMasteryCache.practice(id)
                : player.getPersistentData().getCompound(DATA_KEY).getInt(id);
    }

    public static boolean artReady(Player player, WeaponClass wc) {
        return art(player, wc) >= ART_FULL && rank(player, wc) == WeaponMasteryRank.MASTER;
    }

    /** A landed swing feeds the gauge, whatever it hit: training dummies too, so arts can be tried out in peace. */
    public static void feedArt(ServerPlayer player, WeaponClass wc, MoveDef move) {
        if (!move.pose().isArt()) feedArt(player, wc, move.windup() + move.active() + move.recovery());
    }

    public static void feedArt(ServerPlayer player, WeaponClass wc, int amount) {
        if (!hasMastery(wc) || rank(player, wc) != WeaponMasteryRank.MASTER) return;
        int before = art(player, wc);
        if (before >= ART_FULL) return;
        setArt(player, wc, Math.min(ART_FULL, before + amount));
        if (before + amount >= ART_FULL) {
            player.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.5F);
            player.displayClientMessage(Component.translatable("message.projectzero.weapon_art.ready")
                    .withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** The art is thrown: the gauge empties and everyone nearby sees it coming. */
    public static void releaseArt(ServerPlayer player, WeaponClass wc, MoveDef move) {
        setArt(player, wc, 0);
        player.displayClientMessage(artName(move.pose()).copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35F, 1.7F);
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI / 9.0;
            level.sendParticles(Fx.spark(0xFFD36A, 1.4F), player.getX() + Math.cos(a) * 0.9, player.getY() + 0.1,
                    player.getZ() + Math.sin(a) * 0.9, 0, -Math.cos(a) * 0.05, 0.22, -Math.sin(a) * 0.05, 1.0);
        }
    }

    public static Component artName(PlayerAnim art) {
        return Component.translatable("weapon_art.projectzero." + art.name().substring(4).toLowerCase(java.util.Locale.ROOT));
    }

    private static void setArt(ServerPlayer player, WeaponClass wc, int value) {
        CompoundTag data = player.getPersistentData().getCompound(DATA_KEY);
        data.putInt(ART + wc.family().id, value);
        player.getPersistentData().put(DATA_KEY, data);
        sync(player);
    }

    public static String familyName(WeaponClass wc) {
        WeaponClass family = wc.family();
        return family == WeaponClass.FIST ? "Unarmed" : family.displayName;
    }

    public static void set(ServerPlayer player, WeaponClass wc, int practice) {
        CompoundTag data = player.getPersistentData().getCompound(DATA_KEY);
        data.putInt(wc.family().id, Math.max(0, Math.min(WeaponMasteryRank.MASTER.practice, practice)));
        player.getPersistentData().put(DATA_KEY, data);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, new SyncWeaponMasteryPacket(player.getPersistentData().getCompound(DATA_KEY).copy()));
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }
}
