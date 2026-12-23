package com.projectzero.den.shade;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillFx;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Umbral Monarch's host: calling a fallen boss, keeping the ones that answered, and sending them out. Only den bosses
 * can be raised; the lords of the biomes and the mythical beasts never leave a body.
 */
public final class ShadeService {
    private ShadeService() {}

    private static final String KEY = ProjectZero.MOD_ID + ":umbral_host";
    /** Shades standing in the world, by the id of their entry. Never saved: a shade goes back when its Monarch leaves. */
    private static final Map<UUID, DenBossEntity> OUT = new HashMap<>();

    // ---------------------------------------------------------------- the two skills

    /** Rouse the Fallen: speaks to the closest body. */
    public static boolean castRouse(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player)) return false;
        FallenBossEntity body = player.serverLevel().getEntitiesOfClass(FallenBossEntity.class, player.getBoundingBox().inflate(ShadeRules.ROUSE_RANGE)).stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(player))).orElse(null);
        if (body == null) return deny(player, Component.translatable("message.projectzero.shade.no_corpse"));
        List<ShadeEntry> host = host(player);
        if (host.size() >= ShadeRules.HOST_CAP && host.stream().noneMatch(e -> e.boss.equals(body.boss()))) {
            return deny(player, Component.translatable("message.projectzero.shade.full", ShadeRules.HOST_CAP));
        }
        if (!body.call(player)) return false;
        player.displayClientMessage(Component.translatable("message.projectzero.shade.call", body.bossType().getDescription(), body.chance(),
                ShadeRules.TRIES - body.tries() + 1, ShadeRules.TRIES).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.2F, 0.6F);
        SkillFx.sigil(player.serverLevel(), body.position(), 3.2, 0x5A34D8);
        return true;
    }

    /** Muster the Host: use calls the chosen shade out or back; sneaking chooses the next. */
    public static boolean castMuster(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player)) return false;
        List<ShadeEntry> host = host(player);
        if (host.isEmpty()) return deny(player, Component.translatable("message.projectzero.shade.empty"));
        int at = Math.floorMod(data(player).getInt("Chosen"), host.size());
        if (player.isShiftKeyDown()) {
            at = (at + 1) % host.size();
            CompoundTag d = data(player);
            d.putInt("Chosen", at);
            player.getPersistentData().put(KEY, d);
            player.displayClientMessage(Component.translatable("message.projectzero.shade.chosen", at + 1, host.size(), host.get(at).title(), state(player, host.get(at))), true);
            player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
            return false;
        }
        ShadeEntry e = host.get(at);
        DenBossEntity live = live(e.id);
        if (live != null) {
            live.sendBack();
            return false;
        }
        return summon(player, e);
    }

    // ---------------------------------------------------------------- raising

    static double chance(ServerPlayer player, FallenBossEntity body) {
        var stats = LevelingService.get(player);
        return ShadeRules.chance(body.rank(), body.bossLevel(), stats.level(), stats.get(Stat.INTELLIGENCE));
    }

    /** The body answered. */
    static void answered(ServerPlayer player, FallenBossEntity body) {
        List<ShadeEntry> host = host(player);
        ShadeEntry e = host.stream().filter(s -> s.boss.equals(body.boss())).findFirst().orElse(null);
        boolean twin = e != null;
        if (e == null) {
            e = new ShadeEntry(UUID.randomUUID(), body.boss(), body.rank());
            e.grade = ShadeRules.startGrade(body.rank()).ordinal();
            e.kills = e.grade().kills;
            host.add(e);
        }
        DenBossEntity old = live(e.id);
        if (old != null) {
            old.discard();
            OUT.remove(e.id);
        }
        // The stronger of the two bodies is the one that stands up.
        if (body.rank().ordinal() > e.rank.ordinal()) e.rank = body.rank();
        e.health = Math.max(e.health, body.bossHealth());
        e.attack = Math.max(e.attack, body.bossAttack());
        e.whole = 1F;
        e.restUntil = 0;
        save(player, host);
        if (twin) count(player, e.id, ShadeRules.KILLS_FROM_TWIN);
        SystemNotices.system(player, NoticeType.STORY, Component.translatable(twin ? "message.projectzero.shade.twin" : "message.projectzero.shade.answered", e.title()).withStyle(ChatFormatting.WHITE));
        ShadeEntry now = find(player, e.id);
        if (now == null) return;
        makeRoom(player);
        spawn(player, now, body.position(), body.getYRot(), true);
    }

    private static void makeRoom(ServerPlayer player) {
        List<DenBossEntity> out = out(player);
        for (int i = 0; i <= out.size() - ShadeRules.outAtOnce(LevelingService.get(player).level()); i++) out.get(i).sendBack();
    }

    private static boolean summon(ServerPlayer player, ShadeEntry e) {
        long now = player.level().getGameTime();
        if (now < e.restUntil) return deny(player, Component.translatable("message.projectzero.shade.resting", e.title(), (e.restUntil - now) / 20));
        int most = ShadeRules.outAtOnce(LevelingService.get(player).level());
        if (out(player).size() >= most) return deny(player, Component.translatable("message.projectzero.shade.enough", most));
        Vec3 ahead = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        return spawn(player, e, ahead, player.getYRot(), false);
    }

    private static boolean spawn(ServerPlayer player, ShadeEntry e, Vec3 at, float yaw, boolean first) {
        ServerLevel level = player.serverLevel();
        if (!(e.type().create(level) instanceof DenBossEntity shade)) return false;
        shade.becomeShade(player, e.id, e.grade(), e.title(), e.health * e.grade().healthShare(), e.attack * e.grade().attackShare(), e.wholeNow(level.getGameTime()));
        shade.moveTo(at.x, at.y, at.z, yaw, 0);
        if (!level.noCollision(shade)) shade.moveTo(player.getX(), player.getY(), player.getZ(), yaw, 0);
        if (!level.addFreshEntity(shade)) return false;
        OUT.put(e.id, shade);
        level.playSound(null, shade.blockPosition(), first ? SoundEvents.WARDEN_EMERGE : SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.6F, first ? 1.2F : 0.6F);
        SkillFx.sigil(level, shade.position(), first ? 4.5 : 2.6, 0x5A34D8);
        SkillFx.column(level, shade.position(), first ? 7 : 4, 1.1, first ? 90 : 40, ParticleTypes.SQUID_INK);
        if (first) SkillFx.shockwave(level, shade.position().add(0, 0.2, 0), 1, 9, 14, ParticleTypes.SOUL_FIRE_FLAME);
        return true;
    }

    // ---------------------------------------------------------------- what the shades report back

    /** A shade goes back into the shadow, whole or not. */
    public static void onSentBack(@Nullable ServerPlayer owner, UUID id, float whole) {
        OUT.remove(id);
        change(owner, id, e -> {
            e.whole = whole;
            e.since = owner.level().getGameTime();
        });
    }

    public static void onFell(@Nullable ServerPlayer owner, UUID id) {
        OUT.remove(id);
        change(owner, id, e -> {
            e.whole = 1F;
            e.restUntil = owner.level().getGameTime() + ShadeRules.REST_TICKS;
            say(owner, Component.translatable("message.projectzero.shade.fell", e.title(), ShadeRules.REST_TICKS / 1200).withStyle(ChatFormatting.GRAY));
        });
    }

    /** Kills raise a shade through the grades, up to warlord. */
    static void count(ServerPlayer owner, UUID id, int kills) {
        change(owner, id, e -> {
            e.kills += kills;
            ShadeRules.Grade next = e.grade().next();
            if (next == e.grade() || e.kills < next.kills) return;
            e.grade = next.ordinal();
            DenBossEntity live = live(id);
            if (live != null) live.setGrade(next, e.title(), e.health * next.healthShare(), e.attack * next.attackShare());
            SystemNotices.system(owner, NoticeType.LEVEL_UP, Component.translatable("message.projectzero.shade.promoted", e.type().getDescription(), next.title()).withStyle(ChatFormatting.WHITE));
        });
    }

    // ---------------------------------------------------------------- the roster

    static void dismissAll(ServerPlayer player) {
        for (DenBossEntity b : out(player)) b.sendBack();
    }

    static List<DenBossEntity> out(ServerPlayer player) {
        List<DenBossEntity> list = new ArrayList<>();
        for (ShadeEntry e : host(player)) {
            DenBossEntity b = live(e.id);
            if (b != null) list.add(b);
        }
        return list;
    }

    private static @Nullable DenBossEntity live(UUID id) {
        DenBossEntity b = OUT.get(id);
        if (b != null && (b.isRemoved() || !b.isAlive())) {
            OUT.remove(id);
            return null;
        }
        return b;
    }

    static List<Component> describe(ServerPlayer player) {
        List<Component> lines = new ArrayList<>();
        for (ShadeEntry e : host(player)) {
            lines.add(e.title().copy().append(Component.literal(" " + e.rank.name() + ", " + e.kills + " kills, ").withStyle(ChatFormatting.GRAY)).append(state(player, e)));
        }
        return lines;
    }

    private static Component state(ServerPlayer player, ShadeEntry e) {
        long now = player.level().getGameTime();
        if (live(e.id) != null) return Component.translatable("shade.projectzero.state.out").withStyle(ChatFormatting.AQUA);
        if (now < e.restUntil) return Component.translatable("shade.projectzero.state.resting", (e.restUntil - now) / 20).withStyle(ChatFormatting.RED);
        return Component.translatable("shade.projectzero.state.ready", Math.round(e.wholeNow(now) * 100)).withStyle(ChatFormatting.GREEN);
    }

    private static CompoundTag data(ServerPlayer player) { return player.getPersistentData().getCompound(KEY); }

    private static List<ShadeEntry> host(ServerPlayer player) {
        List<ShadeEntry> out = new ArrayList<>();
        for (Tag t : data(player).getList("Host", Tag.TAG_COMPOUND)) out.add(ShadeEntry.load((CompoundTag) t));
        return out;
    }

    private static void save(ServerPlayer player, List<ShadeEntry> host) {
        ListTag list = new ListTag();
        host.forEach(e -> list.add(e.save()));
        CompoundTag d = data(player);
        d.put("Host", list);
        player.getPersistentData().put(KEY, d);
    }

    private static @Nullable ShadeEntry find(ServerPlayer player, UUID id) {
        return host(player).stream().filter(e -> e.id.equals(id)).findFirst().orElse(null);
    }

    private static void change(@Nullable ServerPlayer player, UUID id, java.util.function.Consumer<ShadeEntry> what) {
        if (player == null) return;
        List<ShadeEntry> host = host(player);
        for (ShadeEntry e : host) if (e.id.equals(id)) {
            what.accept(e);
            save(player, host);
            return;
        }
    }

    static void copy(net.minecraft.world.entity.player.Player from, net.minecraft.world.entity.player.Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }

    static void serverStopped() { OUT.clear(); }

    private static boolean holds(ServerPlayer player) {
        return MonarchAuthority.isMonarch(player) || deny(player, Component.translatable("message.projectzero.monarch.not_you"));
    }

    private static boolean deny(ServerPlayer player, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    static void say(ServerPlayer player, Component line) {
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA).append(line));
    }
}
