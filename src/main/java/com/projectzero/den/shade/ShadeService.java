package com.projectzero.den.shade;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.skills.Skill;
import com.projectzero.mobs.elder.AncientDragonEntity;
import com.projectzero.mobs.elder.AncientDragonRules;
import com.projectzero.network.HostActionPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncHostPacket;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Umbral Monarch's host: calling the fallen, keeping the ones that answered, and sending them out. Bosses are named
 * and few, ordinary monsters are soldiers. The mythical beasts never leave a body.
 */
public final class ShadeService {
    private ShadeService() {}

    private static final String KEY = ProjectZero.MOD_ID + ":umbral_host";
    /** Shades standing in the world, by the id of their entry. Never saved: a shade goes back when its Monarch leaves. */
    private static final Map<UUID, Mob> OUT = new HashMap<>();

    // ---------------------------------------------------------------- the two skills

    /** Rouse the Fallen: speaks to the closest boss and to every ordinary body around, all at once. */
    public static boolean castRouse(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player)) return false;
        List<FallenBossEntity> bodies = player.serverLevel().getEntitiesOfClass(FallenBossEntity.class, player.getBoundingBox().inflate(ShadeRules.ROUSE_RANGE + AncientDragonRules.BODY_REACH),
                b -> player.getBoundingBox().inflate(ShadeRules.ROUSE_RANGE + (AncientDragonEntity.isOne(b.bossType()) ? AncientDragonRules.BODY_REACH : 0)).intersects(b.getBoundingBox()));
        if (bodies.isEmpty()) return deny(player, Component.translatable("message.projectzero.shade.no_corpse"));
        List<ShadeEntry> host = host(player);
        FallenBossEntity boss = bodies.stream().filter(FallenBossEntity::isBoss).min(Comparator.comparingDouble(b -> b.distanceToSqr(player))).orElse(null);
        Component why = null;
        if (boss != null && bosses(host) >= ShadeRules.HOST_CAP && host.stream().noneMatch(e -> e.isBoss && e.monster.equals(boss.boss()))) {
            why = Component.translatable("message.projectzero.shade.full", ShadeRules.HOST_CAP);
        } else if (boss != null && boss.call(player)) {
            player.displayClientMessage(Component.translatable("message.projectzero.shade.call", boss.bossType().getDescription(), boss.chance(),
                    ShadeRules.TRIES - boss.tries() + 1, ShadeRules.TRIES).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            SkillFx.sigil(player.serverLevel(), boss.position(), 3.2, 0x5A34D8);
            soldiersCalled(player, bodies, host);
            return heard(player);
        }
        int called = soldiersCalled(player, bodies, host);
        if (called > 0) {
            player.displayClientMessage(Component.translatable("message.projectzero.shade.call_many", called).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return heard(player);
        }
        if (why == null && soldiers(host) >= ShadeRules.SOLDIER_CAP) why = Component.translatable("message.projectzero.shade.soldiers_full", ShadeRules.SOLDIER_CAP);
        return why != null && deny(player, why);
    }

    private static int soldiersCalled(ServerPlayer player, List<FallenBossEntity> bodies, List<ShadeEntry> host) {
        int room = ShadeRules.SOLDIER_CAP - soldiers(host), called = 0;
        for (FallenBossEntity b : bodies) if (!b.isBoss() && called < room && b.call(player)) called++;
        return called;
    }

    private static boolean heard(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.2F, 0.6F);
        SkillFx.ring(player.serverLevel(), player.position().add(0, 0.1, 0), ShadeRules.ROUSE_RANGE, SkillFx.dust(0x3A1E8C, 2F));
        return true;
    }

    /** Muster the Host: calls everyone who is marked, as far as the limits go, or sends everyone back; sneaking opens the host screen. */
    public static boolean castMuster(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player)) return false;
        if (player.isShiftKeyDown()) {
            sync(player, true);
            return false;
        }
        List<ShadeEntry> host = host(player);
        if (host.isEmpty()) return deny(player, Component.translatable("message.projectzero.shade.empty"));
        if (!out(player).isEmpty()) {
            dismissAll(player);
            return false;
        }
        return muster(player, host) > 0 || deny(player, Component.translatable("message.projectzero.shade.nobody_ready"));
    }

    private static int muster(ServerPlayer player, List<ShadeEntry> host) {
        int level = LevelingService.get(player).level(), came = 0;
        int bosses = ShadeRules.outAtOnce(level) - count(player, true), soldiers = ShadeRules.soldiersAtOnce(level) - count(player, false);
        long now = player.level().getGameTime();
        for (ShadeEntry e : host) {
            if (!e.marked || now < e.restUntil || live(e.id) != null || (e.isBoss ? bosses : soldiers) <= 0) continue;
            double a = Math.toRadians(player.getYRot() + 90) + (came % 2 == 0 ? 1 : -1) * (came + 1) / 2 * 0.5;
            if (!spawn(player, e, Shades.floorNear(player.serverLevel(), player.position(), a, e.isBoss ? 4.5 : 3 + came % 3), player.getYRot(), false)) continue;
            if (e.isBoss) bosses--;
            else soldiers--;
            came++;
        }
        return came;
    }

    /** A button on the host screen. */
    public static void onScreen(ServerPlayer player, HostActionPacket.Action action, UUID id) {
        if (!MonarchAuthority.holds(player, MonarchAuthority.UMBRAL_MONARCH) || !player.isAlive() || player.isSpectator()) return;
        switch (action) {
            case REFRESH -> { }
            case CALL_OR_RETURN -> {
                Mob live = live(id);
                ShadeEntry e = find(player, id);
                if (e == null) return;
                if (live != null) Shades.sendBack(live);
                else summon(player, e);
            }
            case MARK -> change(player, id, e -> e.marked = !e.marked);
            case RELEASE -> {
                Mob live = live(id);
                List<ShadeEntry> host = host(player);
                if (host.removeIf(e -> e.id.equals(id))) save(player, host);
                else return;
                if (live != null) Shades.sendBack(live);
            }
            case CALL_ALL -> muster(player, host(player));
            case RETURN_ALL -> dismissAll(player);
        }
        sync(player, false);
    }

    private static void sync(ServerPlayer player, boolean open) {
        int level = LevelingService.get(player).level();
        long now = player.level().getGameTime();
        List<SyncHostPacket.Row> rows = new ArrayList<>();
        for (ShadeEntry e : host(player)) {
            Mob live = live(e.id);
            boolean resting = now < e.restUntil;
            rows.add(new SyncHostPacket.Row(e.id, e.monster, e.isBoss, e.rank.ordinal(), e.grade, e.kills, e.marked,
                    (int) Math.round(e.health * e.healthShare()), (int) Math.round(e.attack * e.grade().attackShare()), live != null ? 0 : resting ? 1 : 2,
                    live != null ? Math.round(100 * live.getHealth() / live.getMaxHealth()) : resting ? (int) ((e.restUntil - now) / 20) : Math.round(e.wholeNow(now) * 100)));
        }
        ModNetwork.sendToPlayer(player, new SyncHostPacket(open, count(player, true), ShadeRules.outAtOnce(level), count(player, false), ShadeRules.soldiersAtOnce(level),
                ShadeRules.HOST_CAP, ShadeRules.SOLDIER_CAP, rows));
    }

    private static int bosses(List<ShadeEntry> host) { return (int) host.stream().filter(e -> e.isBoss).count(); }
    private static int soldiers(List<ShadeEntry> host) { return host.size() - bosses(host); }
    /** How many of one kind stand beside the Monarch now. */
    private static int count(ServerPlayer player, boolean boss) { return (int) host(player).stream().filter(e -> e.isBoss == boss && live(e.id) != null).count(); }

    // ---------------------------------------------------------------- raising

    static double chance(ServerPlayer player, FallenBossEntity body) {
        var stats = LevelingService.get(player);
        double c = ShadeRules.chance(body.rank(), body.bossLevel(), stats.level(), stats.get(Stat.INTELLIGENCE));
        return body.isBoss() ? c : Math.min(ShadeRules.MAX_CHANCE, c + ShadeRules.SOLDIER_CHANCE_BONUS);
    }

    /** The body answered. */
    static void answered(ServerPlayer player, FallenBossEntity body) {
        List<ShadeEntry> host = host(player);
        ShadeEntry e = body.isBoss() ? host.stream().filter(s -> s.isBoss && s.monster.equals(body.boss())).findFirst().orElse(null) : null;
        boolean twin = e != null;
        if (e == null) {
            e = new ShadeEntry(UUID.randomUUID(), body.boss(), body.rank());
            e.isBoss = body.isBoss();
            e.grade = (e.isBoss ? ShadeRules.startGrade(body.rank()) : ShadeRules.Grade.THRALL).ordinal();
            e.kills = e.grade().kills;
            host.add(e);
        }
        Mob old = live(e.id);
        if (old != null) {
            old.discard();
            Shades.forget(old);
            OUT.remove(e.id);
        }
        // The stronger of the two bodies is the one that stands up.
        if (body.rank().ordinal() > e.rank.ordinal()) e.rank = body.rank();
        e.health = Math.max(e.health, body.bossHealth());
        e.attack = Math.max(e.attack, body.bossAttack());
        e.whole = 1F;
        e.restUntil = 0;
        save(player, host);
        if (!e.isBoss) {
            player.displayClientMessage(Component.translatable("message.projectzero.shade.joined", e.type().getDescription(), soldiers(host), ShadeRules.SOLDIER_CAP).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            // Those there is no room for stand up all the same and step into the shadow at once.
            spawn(player, e, body.position(), body.getYRot(), true);
            Mob now = live(e.id);
            if (now != null && count(player, false) > ShadeRules.soldiersAtOnce(LevelingService.get(player).level())) Shades.sendBack(now);
            return;
        }
        if (twin) count(player, e.id, ShadeRules.KILLS_FROM_TWIN);
        SystemNotices.system(player, NoticeType.STORY, Component.translatable(twin ? "message.projectzero.shade.twin" : "message.projectzero.shade.answered", e.title()).withStyle(ChatFormatting.WHITE));
        ShadeEntry now = find(player, e.id);
        if (now == null) return;
        makeRoom(player);
        spawn(player, now, body.position(), body.getYRot(), true);
    }

    private static void makeRoom(ServerPlayer player) {
        List<Mob> out = new ArrayList<>();
        for (ShadeEntry e : host(player)) if (e.isBoss && live(e.id) != null) out.add(live(e.id));
        for (int i = 0; i <= out.size() - ShadeRules.outAtOnce(LevelingService.get(player).level()); i++) Shades.sendBack(out.get(i));
    }

    private static boolean summon(ServerPlayer player, ShadeEntry e) {
        long now = player.level().getGameTime();
        if (now < e.restUntil) return deny(player, Component.translatable("message.projectzero.shade.resting", e.title(), (e.restUntil - now) / 20));
        int level = LevelingService.get(player).level(), most = e.isBoss ? ShadeRules.outAtOnce(level) : ShadeRules.soldiersAtOnce(level);
        if (count(player, e.isBoss) >= most) return deny(player, Component.translatable(e.isBoss ? "message.projectzero.shade.enough" : "message.projectzero.shade.enough_soldiers", most));
        double ahead = Math.toRadians(player.getYRot() + 90) + (player.getRandom().nextDouble() - 0.5) * (e.isBoss ? 0 : 2);
        return spawn(player, e, Shades.floorNear(player.serverLevel(), player.position(), ahead, 4), player.getYRot(), false);
    }

    private static boolean spawn(ServerPlayer player, ShadeEntry e, Vec3 at, float yaw, boolean first) {
        ServerLevel level = player.serverLevel();
        if (!(e.type().create(level) instanceof Mob shade)) return false;
        Shades.raise(shade, player, e.id, e.grade(), e.title(), e.isBoss, e.health * e.healthShare(), e.attack * e.grade().attackShare(), e.wholeNow(level.getGameTime()));
        shade.moveTo(at.x, at.y, at.z, yaw, 0);
        AncientDragonEntity dragon = shade instanceof AncientDragonEntity d ? d : null;
        boolean falling = dragon != null && !first && falling(player);
        if (falling) {
            Vec3 below = floorBelow(player, 26);
            shade.moveTo(below.x, below.y, below.z, player.getYRot(), 0);
        } else if (dragon != null && !room(level, dragon, player)) {
            Shades.forget(shade);
            return deny(player, Component.translatable("message.projectzero.ancient.no_room"));
        } else if (dragon == null && !level.noCollision(shade)) shade.moveTo(player.getX(), player.getY(), player.getZ(), yaw, 0);
        if (!level.addFreshEntity(shade)) {
            Shades.forget(shade);
            return false;
        }
        OUT.put(e.id, shade);
        if (falling) dragon.catchRider();
        else if (dragon != null) {
            SkillFx.sigil(level, shade.position().add(0, 0.1, 0), 5.5, 0x5A34D8);
            dragon.rise();
        }
        boolean loud = first && e.isBoss;
        level.playSound(null, shade.blockPosition(), loud ? SoundEvents.WARDEN_EMERGE : SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, e.isBoss ? 1.6F : 0.5F, loud ? 1.2F : 0.6F);
        SkillFx.sigil(level, shade.position(), loud ? 4.5 : e.isBoss ? 2.6 : 1.2, 0x5A34D8);
        SkillFx.column(level, shade.position(), loud ? 7 : e.isBoss ? 4 : 2.2, e.isBoss ? 1.1 : 0.5, loud ? 90 : e.isBoss ? 40 : 14, ParticleTypes.SQUID_INK);
        if (loud) SkillFx.shockwave(level, shade.position().add(0, 0.2, 0), 1, 9, 14, ParticleTypes.SOUL_FIRE_FLAME);
        return true;
    }

    // ---------------------------------------------------------------- the raised dragon (§22k)

    private static boolean isDragon(ShadeEntry e) { return AncientDragonEntity.isOne(e.type()); }

    /** Wings of the Fallen: the raised dragon comes, under a falling Monarch if need be, or goes. Sneaking picks another one. */
    public static boolean castWings(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player)) return false;
        List<ShadeEntry> dragons = host(player).stream().filter(ShadeService::isDragon).toList();
        if (dragons.isEmpty()) return deny(player, Component.translatable("message.projectzero.ancient.none"));
        for (ShadeEntry e : dragons) if (live(e.id) instanceof AncientDragonEntity d) {
            if (d.isVehicle() && !d.nearGroundOrWater(3)) return deny(player, Component.translatable("message.projectzero.ancient.land_first"));
            if (falling(player)) {                                          // it is out already: it comes to them
                d.catchRider();
                return true;
            }
            Shades.sendBack(d);
            return false;
        }
        String wanted = data(player).getString("Dragon");
        int at = 0;
        for (int i = 0; i < dragons.size(); i++) if (dragons.get(i).monster.toString().equals(wanted)) at = i;
        if (player.isShiftKeyDown() && !falling(player)) {
            ShadeEntry next = dragons.get((at + 1) % dragons.size());
            CompoundTag d = data(player);
            d.putString("Dragon", next.monster.toString());
            player.getPersistentData().put(KEY, d);
            player.displayClientMessage(Component.translatable("message.projectzero.ancient.chosen", next.type().getDescription()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return false;
        }
        ShadeEntry e = dragons.get(at);
        long now = player.level().getGameTime();
        if (now < e.restUntil) return deny(player, Component.translatable("message.projectzero.shade.resting", e.title(), (e.restUntil - now) / 20));
        makeRoom(player);
        return spawn(player, e, Shades.floorNear(player.serverLevel(), player.position(), Math.toRadians(player.getYRot() + 90), 7), player.getYRot(), false);
    }

    /** In the air with nothing close below. */
    private static boolean falling(ServerPlayer p) {
        return !p.onGround() && !p.isInWater() && !p.isPassenger() && !p.getAbilities().flying && !p.onClimbable()
                && p.level().noCollision(p, p.getBoundingBox().expandTowards(0, -7, 0));
    }

    private static Vec3 floorBelow(ServerPlayer p, int most) {
        var at = p.blockPosition().mutable();
        for (int i = 0; i < most && p.level().getBlockState(at).getCollisionShape(p.level(), at).isEmpty(); i++) at.move(0, -1, 0);
        return new Vec3(p.getX(), at.getY(), p.getZ());
    }

    /** Ground for its feet and air for its head, where it was called or a little beside it. */
    private static boolean room(ServerLevel level, AncientDragonEntity dragon, ServerPlayer player) {
        float yaw = dragon.getYRot();
        for (double turn : new double[]{0, 35, -35, 75, -75, 180}) for (double far : new double[]{0, 4}) {
            Vec3 at = turn == 0 && far == 0 ? dragon.position() : Shades.floorNear(level, player.position(), Math.toRadians(player.getYRot() + 90 + turn), 7 + far);
            if (!level.noCollision(dragon, dragon.getDimensions(dragon.getPose()).makeBoundingBox(at.add(0, 0.05, 0)).expandTowards(0, 3, 0))) continue;
            dragon.moveTo(at.x, at.y, at.z, yaw, 0);
            return true;
        }
        return false;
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
            e.restUntil = owner.level().getGameTime() + (e.isBoss ? ShadeRules.REST_TICKS : ShadeRules.SOLDIER_REST_TICKS);
            if (!e.isBoss) return;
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
            Mob live = live(id);
            if (live != null) Shades.setGrade(live, next, e.title(), e.isBoss, e.health * e.healthShare(), e.attack * next.attackShare());
            SystemNotices.system(owner, NoticeType.LEVEL_UP, Component.translatable("message.projectzero.shade.promoted", e.type().getDescription(), next.title()).withStyle(ChatFormatting.WHITE));
        });
    }

    // ---------------------------------------------------------------- the roster

    static void dismissAll(ServerPlayer player) {
        for (Mob b : out(player)) Shades.sendBack(b);
    }

    /** The army goes with the crown; what the new Monarch may have kept from an earlier reign is added as far as there is room. */
    static void handOver(ServerPlayer from, ServerPlayer to) {
        dismissAll(from);
        List<ShadeEntry> host = host(from), kept = host(to);
        for (ShadeEntry e : kept) {
            boolean twin = e.isBoss && host.stream().anyMatch(h -> h.isBoss && h.monster.equals(e.monster));
            if (!twin && (e.isBoss ? bosses(host) < ShadeRules.HOST_CAP : soldiers(host) < ShadeRules.SOLDIER_CAP)) host.add(e);
        }
        save(to, host);
        save(from, new ArrayList<>());
    }

    static List<Mob> out(ServerPlayer player) {
        List<Mob> list = new ArrayList<>();
        for (ShadeEntry e : host(player)) {
            Mob b = live(e.id);
            if (b != null) list.add(b);
        }
        return list;
    }

    private static @Nullable Mob live(UUID id) {
        Mob b = OUT.get(id);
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

    static void serverStopped() {
        OUT.clear();
        Shades.clear();
    }

    private static boolean holds(ServerPlayer player) {
        return MonarchAuthority.holds(player, MonarchAuthority.UMBRAL_MONARCH) || deny(player, Component.translatable("message.projectzero.monarch.not_you"));
    }

    private static boolean deny(ServerPlayer player, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    static void say(ServerPlayer player, Component line) {
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA).append(line));
    }
}
