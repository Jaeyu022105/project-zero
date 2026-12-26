package com.projectzero.gods;

import com.projectzero.den.shade.MonarchAuthority;
import com.projectzero.materials.MaterialRules;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Swearing, serving, breaking and defying (DESIGN-DOCUMENT §36q). Every change to a player's {@link Oath} goes through here. */
public final class OathService {
    private OathService() {}

    /** What the gods will take besides the hunters' materials, by worth. */
    private static final Map<Item, Integer> TREASURE = Map.of(Items.GOLD_INGOT, 6, Items.EMERALD, 8, Items.DIAMOND, 40, Items.NETHERITE_INGOT, 160,
            Items.GOLD_BLOCK, 54, Items.EMERALD_BLOCK, 72, Items.DIAMOND_BLOCK, 360, Items.NAUTILUS_SHELL, 14, Items.HEART_OF_THE_SEA, 150, Items.TRIDENT, 120);

    public enum Refusal { MONARCH, SWORN, CURSED, WRATH, DEFIANT }

    /** Why this god will not take the player's oath, or null when it will. */
    public static @Nullable Refusal refusal(ServerPlayer player, God god) {
        Oath o = Oath.of(player);
        if (MonarchAuthority.isMonarch(player)) return Refusal.MONARCH;
        if (o.god != null) return Refusal.SWORN;
        if (o.defiant) return Refusal.DEFIANT;
        if ((o.wrath & god.bit()) != 0) return Refusal.WRATH;
        return o.cursed(now(player)) ? Refusal.CURSED : null;
    }

    public static boolean swear(ServerPlayer player, God god) {
        if (refusal(player, god) != null) return false;
        Oath o = Oath.of(player);
        o.god = god;
        o.favour = 0;
        o.beastsAt = 0;
        o.save(player);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 60, 0.4, 0.9, 0.4, 0.08);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
        tell(player, NoticeType.STORY, god, "message.projectzero.gods.sworn", god.title());
        GodPowers.refresh(player);
        return true;
    }

    /** The oath is taken back. The god does not take that well. */
    public static void breakOath(ServerPlayer player, @Nullable GodEntity before) {
        Oath o = Oath.of(player);
        God god = o.god;
        if (god == null) return;
        o.god = null;
        o.favour = 0;
        o.wrath |= god.bit();
        o.cursedUntil = now(player) + GodRules.CURSE_TICKS;
        o.beastsAt = 0;
        o.save(player);
        tell(player, NoticeType.WARNING, god, "message.projectzero.gods.broken", god.title());
        GodPowers.refresh(player);
        if (before != null) before.wake(player);
    }

    /** No knee for any of them. */
    public static void defy(ServerPlayer player, @Nullable GodEntity before) {
        Oath o = Oath.of(player);
        if (o.god != null) breakOath(player, null);
        o = Oath.of(player);
        o.defiant = true;
        o.beastsAt = 0;
        o.save(player);
        SystemNotices.system(player, NoticeType.WARNING, Component.translatable("message.projectzero.gods.defied"));
        if (before != null) before.wake(player);
    }

    /** Ends the defiance of somebody who has not beaten any of them yet. */
    public static boolean kneel(ServerPlayer player) {
        Oath o = Oath.of(player);
        if (!o.defiant || o.sparks != 0) return false;
        o.defiant = false;
        o.save(player);
        return true;
    }

    /** {@code player} has helped to beat {@code god} in its own hall. */
    public static void beaten(ServerPlayer player, God god) {
        Oath o = Oath.of(player);
        boolean first = !o.has(god);
        o.sparks |= god.bit();
        if ((o.wrath & god.bit()) != 0) {
            o.wrath &= ~god.bit();
            o.cursedUntil = 0;                      // it has nothing left to curse with
        }
        o.save(player);
        if (first) tell(player, NoticeType.SKILL, god, "message.projectzero.gods.spark." + god.key());
        GodPowers.refresh(player);
        if (o.god == god.rival()) favour(player, GodRules.RIVAL_BEATEN_FAVOUR);
        else if (o.god == null && !o.defiant) notice(player, god.rival(), "beat_rival");
    }

    public static void favour(ServerPlayer player, int points) {
        Oath o = Oath.of(player);
        if (o.god == null || points == 0) return;
        int before = o.rank();
        o.favour = Math.max(0, Math.min(GodRules.FAVOUR_CAP, o.favour + points));
        o.save(player);
        int after = o.rank();
        if (after == before) return;
        tell(player, after > before ? NoticeType.LEVEL_UP : NoticeType.WARNING, o.god,
                after > before ? "message.projectzero.gods.rank_up" : "message.projectzero.gods.rank_down", rankName(after));
        GodPowers.refresh(player);
    }

    public static Component rankName(int rank) { return Component.translatable("gods.projectzero.rank." + rank); }

    public static int worth(ItemStack stack) {
        return stack.isEmpty() ? 0 : Math.max(MaterialRules.sellValue(stack.getItem()), TREASURE.getOrDefault(stack.getItem(), 0));
    }

    /**
     * Lays the held stack down before the player's own god. Takes only as many as the god still wants today.
     *
     * @return favour gained, 0 when the thing is worth nothing, -1 when the god has had enough today
     */
    public static int offer(ServerPlayer player) {
        Oath o = Oath.of(player);
        ItemStack held = player.getMainHandItem();
        int worth = worth(held);
        if (o.god == null || worth <= 0) return 0;
        long day = now(player) / 24000;
        if (o.giftDay != day) {
            o.giftDay = day;
            o.gifts = 0;
        }
        int room = GodRules.GIFT_CAP - o.gifts;
        if (room <= 0) return -1;
        int count = Math.min(held.getCount(), Math.max(1, (room * GodRules.WORTH_PER_FAVOUR + worth - 1) / worth));
        int points = Math.min(room, Math.max(1, worth * count / GodRules.WORTH_PER_FAVOUR));
        held.shrink(count);
        o.gifts += points;
        o.save(player);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(), 24, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8F, 1.2F);
        favour(player, points);
        return points;
    }

    /** A god that has seen something speaks up, and says where its hall stands. Only to those who have not chosen. */
    public static void notice(ServerPlayer player, God god, String why) {
        tell(player, NoticeType.STORY, god, "message.projectzero.gods.notice." + why, god.title());
        GodHalls.point(player, god, false);
    }

    static void tell(ServerPlayer player, NoticeType type, God god, String key, Object... args) {
        Component line = Component.translatable(key, args);
        SystemNotices.system(player, type, god.title(), line, line);
    }

    public static long now(ServerPlayer player) { return player.server.overworld().getGameTime(); }

    // ---------------------------------------------------------------- what an angry god sends

    /** Three or more beasts of {@code god} out of the dark round the player; false when there is no room for them. */
    public static boolean sendBeasts(ServerPlayer player, God god) {
        ServerLevel level = player.serverLevel();
        int want = 2 + Math.max(1, Math.max(Oath.of(player).rank(), Integer.bitCount(Oath.of(player).sparks) + 1)), made = 0;
        for (int tries = 0; tries < 40 && made < want; tries++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = 13 + level.random.nextDouble() * 9;
            int x = (int) Math.floor(player.getX() + Math.cos(a) * r), z = (int) Math.floor(player.getZ() + Math.sin(a) * r);
            var at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new net.minecraft.core.BlockPos(x, 0, z));
            if (Math.abs(at.getY() - player.getY()) > 12 || !level.getFluidState(at.below()).isEmpty()) continue;
            Entity e = ((EntityType<?>) god.beast()).spawn(level, at, MobSpawnType.EVENT);
            if (!(e instanceof Mob mob)) continue;
            mob.setTarget(player);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1, mob.getZ(), 20, 0.5, 0.8, 0.5, 0.02);
            made++;
        }
        if (made == 0) return false;
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8F, 0.7F);
        tell(player, NoticeType.WARNING, god, "message.projectzero.gods.beasts." + god.key());
        return true;
    }

    // ---------------------------------------------------------------- skills

    /** Teaches or takes away each god's skill to match what the player carries now. */
    static void matchSkills(ServerPlayer player, Oath o) {
        for (God g : God.values()) {
            boolean should = o.power(g) >= GodRules.SKILL_RANK, has = SkillService.get(player).hasLearned(g.skill);
            Skill skill = SkillRegistry.get(g.skill);
            if (should && !has && skill != null) SkillService.learn(player, skill, true);
            else if (!should && has) SkillService.forget(player, g.skill);
        }
    }
}
