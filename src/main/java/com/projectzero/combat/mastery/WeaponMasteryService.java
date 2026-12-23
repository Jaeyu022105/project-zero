package com.projectzero.combat.mastery;

import com.projectzero.client.ClientWeaponMasteryCache;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncWeaponMasteryPacket;
import com.projectzero.training.TrainingDummyEntity;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Practice with each weapon family, kept on the player and mirrored to their own client. */
public final class WeaponMasteryService {
    private WeaponMasteryService() {}

    private static final String DATA_KEY = "projectzero:weapon_mastery";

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
        int before = practice(player, wc);
        if (before >= WeaponMasteryRank.MASTER.practice) return true;
        set(player, wc, before + move.windup() + move.active() + move.recovery());
        WeaponMasteryRank rank = rank(player, wc);
        if (rank != WeaponMasteryRank.of(before)) {
            SystemNotices.system(player, NoticeType.LEVEL_UP, Component.translatable("message.projectzero.weapon_mastery.rank_up",
                    familyName(wc), rank.displayName));
        }
        return true;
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
