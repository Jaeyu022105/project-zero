package com.projectzero.sudden;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.den.shade.Shades;
import com.projectzero.economy.WalletService;
import com.projectzero.fx.Fx;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.keyed.KeyGateService;
import com.projectzero.hired.HiredHunterEntity;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncSuddenPacket;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModSystemContent;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sudden Quests (DESIGN-DOCUMENT.md §51b): the System names a goal and a clock out of nowhere. Doing it pays; letting the clock
 * run out costs nothing. One at a time for each hunter, gone when they log out.
 */
public final class SuddenQuests {
    private SuddenQuests() {}

    private static final String REST = ProjectZero.MOD_ID + ":sudden_rest_", SLOT = ProjectZero.MOD_ID + ":sudden_slot";
    /** On an ambusher: whose quest it belongs to. */
    private static final String FOE = ProjectZero.MOD_ID + ":sudden_foe";

    private static final class Quest {
        final SuddenKind kind;
        final GateRank rank;
        final int goal, total;
        final long ends;
        int have;
        /** Dungeon slot for the goals inside a gate, else -1. */
        int slot = -1;
        /** Marks on top of the usual ones. */
        long purse;
        final List<UUID> foes = new ArrayList<>();

        Quest(SuddenKind kind, GateRank rank, int goal, int seconds, long now) {
            this.kind = kind;
            this.rank = rank;
            this.goal = goal;
            this.total = seconds;
            this.ends = now + seconds * 20L;
        }
    }

    private static final Map<UUID, Quest> RUNNING = new HashMap<>();
    private static final Map<UUID, Integer> ONLINE = new HashMap<>();

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    // ---------------------------------------------------------------- the clock

    static void second(ServerPlayer p) {
        int online = ONLINE.merge(p.getUUID(), 1, Integer::sum);
        Quest q = RUNNING.get(p.getUUID());
        if (q != null) {
            run(p, q);
            return;
        }
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return;
        if (p.level().dimension().equals(GateService.DUNGEON)) entered(p);
        else if (Continent.isContinent(p.level()) && online > SuddenRules.QUIET_SECONDS) {
            if (online % 5 == 0 && breakNear(p) != null && rested(p, SuddenKind.HOLD)) start(p, SuddenKind.HOLD);
            else if (online % SuddenRules.AMBUSH_EVERY == 0 && p.getRandom().nextFloat() < SuddenRules.AMBUSH_CHANCE && rested(p, SuddenKind.AMBUSH) && wild(p)) start(p, SuddenKind.AMBUSH);
        }
    }

    private static void run(ServerPlayer p, Quest q) {
        ServerLevel level = p.serverLevel();
        if (q.kind == SuddenKind.AMBUSH || q.kind == SuddenKind.BETRAYED) {
            boolean near = false;
            for (UUID id : q.foes) {
                if (!(level.getEntity(id) instanceof Mob m) || !m.isAlive()) continue;
                if (m.distanceToSqr(p) < SuddenRules.ESCAPED * SuddenRules.ESCAPED) near = true;
                if (m.getTarget() == null && p.isAlive()) m.setTarget(p);
            }
            if (!near && q.have < q.goal) { end(p, q, false); return; }
        }
        if (q.slot >= 0 && (!level.dimension().equals(GateService.DUNGEON) || !inSlot(p, q.slot))) { end(p, q, false); return; }
        if (now(p) >= q.ends) end(p, q, false);
    }

    /** Every tick, for the one goal that a single moment can lose. */
    static void tick(ServerPlayer p) {
        Quest q = RUNNING.get(p.getUUID());
        if (q != null && q.kind == SuddenKind.UNBROKEN && p.getHealth() < p.getMaxHealth() * SuddenRules.UNBROKEN_SHARE) end(p, q, false);
    }

    private static boolean rested(ServerPlayer p, SuddenKind kind) { return now(p) >= p.getPersistentData().getLong(REST + kind.id); }

    // ---------------------------------------------------------------- when one comes

    private static boolean wild(ServerPlayer p) {
        if (LevelingService.get(p).level() < SuddenRules.AMBUSH_LEVEL || p.isPassenger() || p.isFallFlying() || p.isInWater() || !p.level().canSeeSky(p.blockPosition())
                || com.projectzero.npc.dialogue.DialogueService.isInDialogue(p) || p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return false;
        var town = TownSavedData.get(p.serverLevel()).findNearest(p.blockPosition());
        double far = town == null ? 0 : town.radius() + SuddenRules.TOWN_MARGIN;
        return town == null || town.center().distSqr(p.blockPosition()) > far * far;
    }

    private static @Nullable Mob breakNear(ServerPlayer p) {
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(SuddenRules.HOLD_RANGE, 32, SuddenRules.HOLD_RANGE),
                m -> m.isAlive() && m.getPersistentData().contains(GateService.BREAK_WAVE_KEY))) return m;
        return null;
    }

    private static @Nullable DungeonSavedData.DungeonRecord gate(ServerPlayer p) {
        return !p.level().dimension().equals(GateService.DUNGEON) ? null : DungeonSavedData.get(p.serverLevel()).record(p.getPersistentData().getInt(GateService.ACTIVE_SLOT_KEY));
    }

    private static boolean inSlot(ServerPlayer p, int slot) { return p.getPersistentData().getInt(GateService.ACTIVE_SLOT_KEY) == slot; }

    /** The first second inside a gate decides once whether it has a bonus goal. */
    private static void entered(ServerPlayer p) {
        var rec = gate(p);
        if (rec == null || rec.cleared || rec.proving || rec.hidden || rec.scriptedKneelingCourt || rec.broken) return;
        int seen = p.getPersistentData().contains(SLOT) ? p.getPersistentData().getInt(SLOT) : -1;
        if (seen == rec.slot) return;
        p.getPersistentData().putInt(SLOT, rec.slot);
        if (p.getRandom().nextFloat() >= SuddenRules.GATE_CHANCE) return;
        start(p, switch (p.getRandom().nextInt(3)) { case 0 -> SuddenKind.SWIFT; case 1 -> SuddenKind.CULL; default -> SuddenKind.UNBROKEN; });
    }

    /** Starts one now. False when it cannot happen here. */
    public static boolean start(ServerPlayer p, SuddenKind kind) {
        if (RUNNING.containsKey(p.getUUID())) return false;
        var rec = gate(p);
        boolean inside = kind == SuddenKind.SWIFT || kind == SuddenKind.CULL || kind == SuddenKind.UNBROKEN;
        if (inside && rec == null || kind == SuddenKind.BETRAYED) return false;
        GateRank rank = rec != null ? rec.rank : GateRank.byName(AssociationService.rank(p).name());
        if (rank == null) rank = GateRank.E;
        List<Mob> foes = kind == SuddenKind.AMBUSH ? ambush(p, rank) : List.of();
        if (kind == SuddenKind.AMBUSH && foes.isEmpty()) return false;
        int goal = switch (kind) {
            case AMBUSH -> foes.size();
            case CULL -> SuddenRules.CULL_MIN + p.getRandom().nextInt(SuddenRules.CULL_EXTRA + 1);
            case HOLD -> SuddenRules.HOLD_KILLS;
            default -> 1;
        };
        Quest q = new Quest(kind, rank, goal, rec != null && inside ? kind.secondsFor(rec.size) : kind.seconds, now(p));
        if (inside) q.slot = rec.slot;
        begin(p, q, foes);
        return true;
    }

    /** Those who were paid to stand by {@code p} have turned: put every one of them down. */
    public static void betrayed(ServerPlayer p, GateRank rank, List<? extends Mob> traitors, long purse) {
        RUNNING.remove(p.getUUID());
        Quest q = new Quest(SuddenKind.BETRAYED, rank, traitors.size(), SuddenKind.BETRAYED.seconds, now(p));
        q.purse = purse;
        begin(p, q, traitors);
    }

    private static void begin(ServerPlayer p, Quest q, List<? extends Mob> foes) {
        for (Mob m : foes) {
            q.foes.add(m.getUUID());
            m.getPersistentData().putUUID(FOE, p.getUUID());
        }
        RUNNING.put(p.getUUID(), q);
        p.getPersistentData().putLong(REST + q.kind.id, now(p) + (q.kind == SuddenKind.HOLD ? SuddenRules.HOLD_REST : SuddenRules.AMBUSH_REST));
        MutableComponent body = Component.translatable("sudden.projectzero." + q.kind.id + ".ask", q.goal, clock(q.total));
        SystemNotices.system(p, q.kind == SuddenKind.AMBUSH || q.kind == SuddenKind.BETRAYED ? NoticeType.WARNING : NoticeType.QUEST, Component.translatable("notice.projectzero.sudden"), body, body);
        p.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8F, 1.3F);
        send(p, q, SyncSuddenPacket.RUNNING);
    }

    private static String clock(int seconds) { return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60; }

    private static List<Mob> ambush(ServerPlayer p, GateRank rank) {
        ServerLevel level = p.serverLevel();
        var r = p.getRandom();
        int count = SuddenRules.FOES_MIN + r.nextInt(SuddenRules.FOES_MAX - SuddenRules.FOES_MIN + 1);
        boolean rogues = LevelingService.get(p).level() >= SuddenRules.ROGUE_LEVEL && r.nextFloat() < SuddenRules.ROGUE_CHANCE;
        int slot = r.nextInt(4096), world = GateDungeonArena.worldIndexFor(slot, rank, false);
        List<Mob> out = new ArrayList<>();
        double turn = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            Vec3 at = null;
            for (int t = 0; t < 8 && at == null; t++) at = ground(level, p, turn + i * Math.PI * 2 / count + t * 0.35, SuddenRules.FOE_NEAR + r.nextDouble() * (SuddenRules.FOE_FAR - SuddenRules.FOE_NEAR));
            if (at == null) continue;
            Mob m = rogues ? rogue(level, rank, at) : GateDungeonArena.createGateMonster(level, slot, world, rank, 0, false, at, r);
            if (m == null) continue;
            m.getPersistentData().remove(GateDungeonArena.DUNGEON_SLOT_KEY);         // it belongs to no dungeon
            m.setTarget(p);
            m.lookAt(p, 360, 360);
            level.addFreshEntity(m);
            level.sendParticles(Fx.mote(0x3FD0FF, 1.2F), at.x, at.y + 1, at.z, 16, 0.4, 0.8, 0.4, 0.05);
            out.add(m);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, SoundSource.HOSTILE, 0.9F, 0.7F);
        return out;
    }

    /** An Ashen Hand cutthroat of this rank. */
    public static @Nullable Mob rogue(ServerLevel level, GateRank rank, Vec3 at) {
        Mob m = ModEntities.ASHEN_ROGUE.get().create(level);
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        m.setPersistenceRequired();
        MobScaling.apply(m, rank, rank.randomLevel(level.random));
        return m;
    }

    private static @Nullable Vec3 ground(ServerLevel level, ServerPlayer p, double angle, double far) {
        int x = (int) Math.floor(p.getX() + Math.cos(angle) * far), z = (int) Math.floor(p.getZ() + Math.sin(angle) * far);
        if (!level.isLoaded(new BlockPos(x, p.getBlockY(), z))) return null;
        BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return Math.abs(at.getY() - p.getY()) > 7 || !level.getFluidState(at.below()).isEmpty() ? null : Vec3.atBottomCenterOf(at);
    }

    // ---------------------------------------------------------------- doing it

    /** The player who struck, or whose shade, pet or hired hunter did. */
    public static @Nullable ServerPlayer behind(@Nullable Entity e) {
        if (e instanceof ServerPlayer p) return p;
        if (e == null) return null;
        if (e instanceof HiredHunterEntity h) return h.employer();
        ServerPlayer lord = Shades.owner(e);
        return lord != null ? lord : e instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p ? p : null;
    }

    static void died(LivingEntity dead, @Nullable ServerPlayer by) {
        if (dead instanceof ServerPlayer p) {
            Quest q = RUNNING.get(p.getUUID());
            if (q != null) end(p, q, false);
            return;
        }
        var tag = dead.getPersistentData();
        if (tag.hasUUID(FOE) && dead.getServer() != null) {
            // whoever or whatever put an ambusher down, it is down
            ServerPlayer p = dead.getServer().getPlayerList().getPlayer(tag.getUUID(FOE));
            Quest q = p == null ? null : RUNNING.get(p.getUUID());
            if (q != null && q.foes.contains(dead.getUUID())) count(p, q);
            return;
        }
        if (tag.getBoolean(MobScaling.GATE_BOSS_KEY)) {
            // the boss counts for everybody in its dungeon who was asked for it
            for (ServerPlayer p : List.copyOf(((ServerLevel) dead.level()).players())) {
                Quest q = RUNNING.get(p.getUUID());
                if (q != null && q.kind.boss() && q.slot == tag.getInt(GateDungeonArena.DUNGEON_SLOT_KEY)) count(p, q);
            }
        }
        Quest q = by == null ? null : RUNNING.get(by.getUUID());
        if (q == null) return;
        if (q.kind == SuddenKind.HOLD && tag.contains(GateService.BREAK_WAVE_KEY) || q.kind == SuddenKind.CULL && tag.getBoolean(MobScaling.GATE_MONSTER_KEY) && by.level() == dead.level()) count(by, q);
    }

    private static void count(ServerPlayer p, Quest q) {
        q.have++;
        if (q.have >= q.goal) end(p, q, true);
        else send(p, q, SyncSuddenPacket.RUNNING);
    }

    private static void end(ServerPlayer p, Quest q, boolean won) {
        RUNNING.remove(p.getUUID());
        send(p, q, won ? SyncSuddenPacket.DONE : SyncSuddenPacket.LOST);
        if (!won) {
            leave(p, q);
            SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.sudden"), Component.translatable("sudden.projectzero.lost"), Component.translatable("sudden.projectzero.lost"));
            return;
        }
        int r = q.rank.ordinal();
        long marks = SuddenRules.marks(r) + q.purse, xp = Math.max(10, Math.round(LevelingService.get(p).xpToNext() * SuddenRules.XP_SHARE));
        LevelingService.grantStatPoints(p, q.kind.points);
        LevelingService.grantXp(p, xp);
        WalletService.pay(p, marks);
        MutableComponent body = Component.translatable("sudden.projectzero.won", q.kind.points, marks);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.sudden_won"), body, body);
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.1F);
        float luck = p.getRandom().nextFloat();
        ItemStack more = luck < SuddenRules.KIND_CHANCE ? new ItemStack(ModSystemContent.KIND_CASKET.get())
                : luck < SuddenRules.KIND_CHANCE + SuddenRules.GRIM_CHANCE ? new ItemStack(ModSystemContent.GRIM_CASKET.get())
                : luck < SuddenRules.KIND_CHANCE + SuddenRules.GRIM_CHANCE + SuddenRules.KEY_CHANCE ? KeyGateService.key(q.rank) : ItemStack.EMPTY;
        give(p, more);
    }

    /** Hands over a System gift and names it. */
    public static void give(ServerPlayer p, ItemStack stack) {
        if (stack.isEmpty()) return;
        Component body = Component.translatable("message.projectzero.system_gift", stack.getHoverName(), stack.getCount());
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        SystemNotices.system(p, NoticeType.ITEM, Component.translatable("notice.projectzero.system_gift"), body, body);
    }

    /** Ambushers who were not beaten slip away; hired traitors take the same road. */
    private static void leave(ServerPlayer p, Quest q) {
        for (UUID id : q.foes) {
            for (ServerLevel level : p.server.getAllLevels()) {
                if (!(level.getEntity(id) instanceof Mob m) || !m.isAlive()) continue;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 14, 0.3, 0.7, 0.3, 0.02);
                m.discard();
            }
        }
    }

    private static void send(ServerPlayer p, Quest q, int state) {
        ModNetwork.sendToPlayer(p, new SyncSuddenPacket(state, q.kind.ordinal(), q.have, q.goal, (int) Math.max(0, (q.ends - now(p) + 19) / 20), q.total));
    }

    // ---------------------------------------------------------------- coming, going and testing

    static void left(ServerPlayer p) {
        Quest q = RUNNING.remove(p.getUUID());
        if (q != null) leave(p, q);
        ONLINE.remove(p.getUUID());
    }

    static void clear() {
        RUNNING.clear();
        ONLINE.clear();
    }

    static boolean finish(ServerPlayer p) {
        Quest q = RUNNING.get(p.getUUID());
        if (q == null) return false;
        leave(p, q);
        end(p, q, true);
        return true;
    }

    static boolean drop(ServerPlayer p) {
        Quest q = RUNNING.get(p.getUUID());
        if (q != null) end(p, q, false);
        return q != null;
    }

    static String describe(ServerPlayer p) {
        Quest q = RUNNING.get(p.getUUID());
        return q == null ? "no sudden quest" : q.kind.id + " " + q.have + "/" + q.goal + ", rank " + q.rank + ", " + Math.max(0, (q.ends - now(p)) / 20) + " s left, slot " + q.slot + ", foes " + q.foes.size();
    }
}
