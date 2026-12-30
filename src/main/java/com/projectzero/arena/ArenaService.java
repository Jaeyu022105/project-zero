package com.projectzero.arena;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.land.TownLand;
import com.projectzero.land.build.SiteWorkerEntity;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.registry.ModEntities;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownJob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bouts on the sand of a city's arena (DESIGN-DOCUMENT §16d): a hunter pays an entry fee and fights three waves of
 * monsters of a rank for Marks and a place on the ladder. Nobody dies there, and walking off the sand ends it.
 */
public final class ArenaService {
    private ArenaService() {}

    public static final String MONSTER_KEY = ProjectZero.MOD_ID + ":arena_monster";

    private static final class Bout {
        final ServerLevel level;
        final TownLand.Arena arena;
        final UUID fighter;
        final GateRank rank;
        final long fee;
        final ServerBossEvent bar;
        final List<Mob> monsters = new ArrayList<>();
        final List<SiteWorkerEntity> crowd = new ArrayList<>();
        int wave, wait = ArenaRules.COUNTDOWN, offSand, age, waveCount;

        Bout(ServerLevel level, TownLand.Arena arena, ServerPlayer p, GateRank rank, long fee) {
            this.level = level;
            this.arena = arena;
            this.fighter = p.getUUID();
            this.rank = rank;
            this.fee = fee;
            bar = new ServerBossEvent(Component.translatable("arena.projectzero.bar", rank.name(), 1, ArenaRules.WAVES), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
            bar.addPlayer(p);
        }

        Vec3 middle() { return Vec3.atBottomCenterOf(arena.center()); }
        boolean onSand(Entity e, double slack) {
            double r = arena.radius() + slack, dy = e.getY() - arena.center().getY();
            double dx = e.getX() - arena.center().getX() - 0.5, dz = e.getZ() - arena.center().getZ() - 0.5;
            return dx * dx + dz * dz <= r * r && dy > -3 && dy < 12;
        }
    }

    /** By fighter. One bout on each sand at a time. */
    private static final Map<UUID, Bout> BOUTS = new HashMap<>();

    public static boolean fighting(ServerPlayer p) { return BOUTS.containsKey(p.getUUID()); }

    public static boolean busy(ServerLevel level, TownLand.Arena a) {
        return BOUTS.values().stream().anyMatch(b -> b.level == level && b.arena.center().equals(a.center()));
    }

    /** Whose bout this monster belongs to, or null. */
    static @Nullable UUID fighterOf(Entity monster) {
        if (!monster.getPersistentData().getBoolean(MONSTER_KEY)) return null;
        for (Bout b : BOUTS.values()) if (b.monsters.contains(monster)) return b.fighter;
        return null;
    }

    /** Takes the fee and starts the countdown. Checks everything the window showed again. */
    public static Component enter(ServerPlayer p, TownLand.Arena arena, GateRank rank) {
        ServerLevel level = p.serverLevel();
        if (fighting(p) || com.projectzero.combat.pvp.PvpService.inDuel(p)) return Component.translatable("arena.projectzero.already");
        if (busy(level, arena)) return Component.translatable("arena.projectzero.busy");
        if (rank.ordinal() > ArenaData.get(p.server).open(p).ordinal()) return Component.translatable("arena.projectzero.not_yet");
        BlockPos c = arena.center();
        if (!level.hasChunksAt(c.getX() - 24, c.getZ() - 24, c.getX() + 24, c.getZ() + 24)) return Component.translatable("arena.projectzero.busy");
        long fee = ArenaRules.fee(rank);
        if (!WalletService.charge(p, fee)) return Component.translatable("land.projectzero.poor", fee);
        Bout b = new Bout(level, arena, p, rank, fee);
        BOUTS.put(p.getUUID(), b);
        p.stopRiding();
        Vec3 start = b.middle().add(toEntrance(arena).scale(arena.radius() * 0.6));
        p.teleportTo(level, start.x, start.y, start.z, yaw(start, b.middle()), 0);
        seatCrowd(b);
        level.playSound(null, c, SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 40, 1.1F);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("arena.projectzero.start", rank.name()));
        return Component.translatable("arena.projectzero.start", rank.name());
    }

    private static Vec3 toEntrance(TownLand.Arena a) {
        return new Vec3(a.master().getX() - a.center().getX(), 0, a.master().getZ() - a.center().getZ()).normalize();
    }

    private static float yaw(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)); }

    // ---------------------------------------------------------------- the bout

    public static void tick(ServerLevel level) {
        for (Bout b : List.copyOf(BOUTS.values())) if (b.level == level) tick(b);
    }

    private static void tick(Bout b) {
        ServerPlayer p = b.level.getServer().getPlayerList().getPlayer(b.fighter);
        if (p == null || !p.isAlive() || p.level() != b.level) {
            lose(b, p, "arena.projectzero.lost.left");
            return;
        }
        b.offSand = b.onSand(p, 1.5) ? 0 : b.offSand + 1;
        if (b.offSand == 1) p.displayClientMessage(Component.translatable("arena.projectzero.come_back"), true);
        if (b.offSand > ArenaRules.GRACE_OFF_SAND) {
            lose(b, p, "arena.projectzero.lost.left");
            return;
        }
        if (++b.age > ArenaRules.LONGEST) {
            lose(b, p, "arena.projectzero.lost.time");
            return;
        }
        b.monsters.removeIf(m -> m.isRemoved() || m.isDeadOrDying());
        if (b.wait > 0) {
            if (b.wait % 20 == 0 && b.wait <= 60) {
                p.displayClientMessage(Component.literal(String.valueOf(b.wait / 20)).withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), true);
                b.level.playSound(null, b.arena.center(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.NEUTRAL, 2, 0.8F);
            }
            if (--b.wait == 0) send(b, p);
            return;
        }
        if (b.monsters.isEmpty()) {
            if (++b.wave >= ArenaRules.WAVES) {
                win(b, p);
                return;
            }
            cheer(b, NpcAnimId.TOAST);
            b.wait = ArenaRules.BETWEEN_WAVES;
            b.bar.setName(Component.translatable("arena.projectzero.bar", b.rank.name(), b.wave + 1, ArenaRules.WAVES));
            b.bar.setProgress(1);
            return;
        }
        float left = 0;
        for (Mob m : b.monsters) {
            left += m.getHealth() / m.getMaxHealth();
            if (m.tickCount % 10 == 0 && m.getTarget() != p) m.setTarget(p);
            // leapt or knocked over the barrier: back onto the sand, away from the seats
            if (!b.onSand(m, 1)) {
                Vec3 in = b.middle().add(m.position().subtract(b.middle()).multiply(1, 0, 1).normalize().scale(b.arena.radius() * 0.5));
                m.teleportTo(in.x, b.arena.center().getY(), in.z);
                m.setDeltaMovement(Vec3.ZERO);
            }
        }
        b.bar.setProgress(Math.max(0, Math.min(1, left / Math.max(1, b.waveCount))));
        if (b.age % 90 == 0 && b.level.random.nextInt(3) == 0) cheer(b, NpcAnimId.LAUGH);
    }

    private static void send(Bout b, ServerPlayer p) {
        int n = ArenaRules.waveSize(b.wave);
        boolean last = b.wave == ArenaRules.WAVES - 1;
        Vec3 far = toEntrance(b.arena).scale(-b.arena.radius() * 0.65);
        for (int i = 0; i < n; i++) {
            double turn = (i - (n - 1) / 2.0) * 0.45;
            Vec3 at = b.middle().add(far.yRot((float) turn));
            boolean champion = last && i == n / 2;
            Mob m = GateDungeonArena.createGateMonsterOfType(b.level, -1, b.rank, champion ? 3 : 0,
                    champion ? ArenaRules.champion(b.rank) : ArenaRules.fighter(b.rank, b.level.random), at, b.level.random);
            if (m == null) continue;
            // no gate behind it: gate rules must not look for one
            m.getPersistentData().remove(GateDungeonArena.DUNGEON_SLOT_KEY);
            m.getPersistentData().putBoolean(MONSTER_KEY, true);
            m.setYRot(yaw(at, p.position()));
            if (champion) {
                var hp = m.getAttribute(Attributes.MAX_HEALTH);
                if (hp != null) hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ProjectZero.id("arena_champion"),
                        ArenaRules.CHAMPION_HEALTH - 1, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                m.setHealth(m.getMaxHealth());
                m.setCustomName(Component.translatable("arena.projectzero.champion", m.getType().getDescription()));
                m.setCustomNameVisible(true);
            }
            m.setTarget(p);
            b.level.addFreshEntity(m);
            b.monsters.add(m);
            b.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, 12, 0.4, 0.5, 0.4, 0.02);
        }
        b.waveCount = b.monsters.size();
        b.level.playSound(null, b.arena.center(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 2, 0.6F);
        cheer(b, NpcAnimId.TOAST);
    }

    private static void win(Bout b, ServerPlayer p) {
        ArenaData data = ArenaData.get(p.server);
        ArenaData.Fighter f = data.of(p);
        long prize = ArenaRules.prize(b.rank, f.wonToday);
        f.won++;
        f.wonToday++;
        f.points += ArenaRules.points(b.rank);
        f.best = Math.max(f.best, b.rank.ordinal());
        end(b);
        WalletService.pay(p, prize);
        b.level.playSound(null, b.arena.center(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.NEUTRAL, 2, 1);
        b.level.sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 3, p.getZ(), 60, 3, 1.5, 3, 0.15);
        SystemNotices.system(p, NoticeType.TITLE, Component.translatable("arena.projectzero.won", b.rank.name(), prize, f.points));
    }

    /** {@code p} may have left the game. */
    private static void lose(Bout b, @Nullable ServerPlayer p, String why) {
        end(b);
        if (p == null) return;
        ArenaData.Fighter f = ArenaData.get(p.server).of(p);
        f.lost++;
        f.points = Math.max(0, f.points - ArenaRules.points(b.rank) / 3);
        SystemNotices.system(p, NoticeType.WARNING, Component.translatable(why, b.rank.name()));
    }

    /** A blow that would have killed the fighter ends the bout instead. Returns whether it did. */
    static boolean knockedOut(ServerPlayer p, float damage) {
        Bout b = BOUTS.get(p.getUUID());
        if (b == null || p.getHealth() + p.getAbsorptionAmount() - damage > 0) return false;
        lose(b, p, "arena.projectzero.lost.down");
        p.setHealth(p.getMaxHealth() * 0.5F);
        p.clearFire();
        p.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        p.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
        Vec3 out = Vec3.atBottomCenterOf(b.arena.master()).add(toEntrance(b.arena).scale(2));
        p.teleportTo(b.level, out.x, out.y, out.z, p.getYRot(), 0);
        return true;
    }

    private static void end(Bout b) {
        BOUTS.remove(b.fighter);
        b.bar.removeAllPlayers();
        for (Mob m : b.monsters) {
            if (m.isRemoved()) continue;
            b.level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.8, m.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
            m.discard();
        }
        b.monsters.clear();
        cheer(b, NpcAnimId.TOAST);
        LEAVING.add(b);
        b.age = 0;
    }

    /** Crowds that still clap after a bout. */
    private static final List<Bout> LEAVING = new ArrayList<>();

    static void tickCrowds(ServerLevel level) {
        LEAVING.removeIf(b -> {
            if (b.level != level || ++b.age < 160) return false;
            b.crowd.forEach(Entity::discard);
            return true;
        });
    }

    /** Logging out or stopping the server: nothing of a bout is kept, and a stopped server owes the fee. */
    static void forget(ServerPlayer p) {
        Bout b = BOUTS.get(p.getUUID());
        if (b != null) lose(b, p, "arena.projectzero.lost.left");
    }

    static void stop(net.minecraft.server.MinecraftServer server) {
        for (Bout b : List.copyOf(BOUTS.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(b.fighter);
            if (p != null) WalletService.pay(p, b.fee);
            end(b);
        }
        for (Bout b : LEAVING) b.crowd.forEach(Entity::discard);
        LEAVING.clear();
    }

    // ---------------------------------------------------------------- the crowd

    private static final TownJob[] CROWD = {TownJob.FARMER, TownJob.SHOPKEEP, TownJob.CARTER, TownJob.BAKER, TownJob.CLERK, TownJob.SCHOLAR, TownJob.TANNER, TownJob.COMMUTER, TownJob.TRAVELLER};

    private static void seatCrowd(Bout b) {
        Vec3 gate = toEntrance(b.arena);
        for (int i = 0; i < ArenaRules.CROWD; i++) {
            double a = Math.PI * 2 * i / ArenaRules.CROWD + b.level.random.nextDouble() * 0.25;
            Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
            if (dir.dot(gate) > 0.9) continue; // the tunnel
            double r = b.arena.radius() + 2.5 + b.level.random.nextInt(4);
            int x = (int) Math.floor(b.arena.center().getX() + 0.5 + dir.x * r), z = (int) Math.floor(b.arena.center().getZ() + 0.5 + dir.z * r);
            BlockPos seat = new BlockPos(x, b.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            if (!(b.level.getBlockState(seat).getBlock() instanceof net.minecraft.world.level.block.StairBlock)) continue;
            SiteWorkerEntity w = ModEntities.SITE_WORKER.get().create(b.level);
            if (w == null) return;
            w.watch(CROWD[b.level.random.nextInt(CROWD.length)], b.level.random.nextInt(3), new Vec3(x + 0.5, seat.getY() + 0.5, z + 0.5), b.arena.center());
            b.level.addFreshEntity(w);
            b.crowd.add(w);
        }
    }

    private static void cheer(Bout b, NpcAnimId how) {
        for (SiteWorkerEntity w : b.crowd) {
            if (b.level.random.nextInt(3) == 0) continue;
            w.cheer(how, 30 + b.level.random.nextInt(40));
            if (b.level.random.nextInt(3) == 0) b.level.playSound(null, w.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1, 0.8F + b.level.random.nextFloat() * 0.4F);
        }
    }

    /** Only the fighter, and what fights for them, may touch the monsters of a bout. */
    static boolean mayHit(LivingEntity monster, @Nullable Entity by) {
        UUID fighter = fighterOf(monster);
        return fighter == null || !(by instanceof ServerPlayer p) || p.getUUID().equals(fighter);
    }
}
