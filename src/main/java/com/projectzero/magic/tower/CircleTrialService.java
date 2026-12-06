package com.projectzero.magic.tower;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.equipment.EquipmentService;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.leveling.LevelingService;
import com.projectzero.magic.CircleRank;
import com.projectzero.magic.EnemyCasting;
import com.projectzero.magic.MageProgress;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.SpellProjectileEntity;
import com.projectzero.registry.ModEntities;
import com.projectzero.skills.SkillService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Circle Trials at the Azure Spire (MAGIC-COMBAT-PLAN §10b): a short exam in stages, held in the
 * ring around the examiner's post.
 * <ul>
 *   <li><b>Ward test</b>: the examiner fires telegraphed bolts; land enough Perfect Wards.</li>
 *   <li><b>Reading test</b> (Circle III+): the examiner hides among mana-less doubles; strike the one
 *       whose mana flickers (a Mana Sense pulse makes it flare).</li>
 *   <li><b>Duel</b>: the examiner fights at the gate rank of the Circle; it yields at 15% health.</li>
 *   <li><b>Team stage</b> (Circle V+): hold off three waves beside two NPC candidates; it fails if both fall.</li>
 * </ul>
 * Nobody dies in a trial: under 30% health the trial stops and counts as failed.
 */
public final class CircleTrialService {
    private CircleTrialService() {}

    public enum Stage { WARD, READING, DUEL, TEAM }

    public static final String WAVE_TAG = ProjectZero.MOD_ID + ":trial_wave";

    static final class Session {
        final UUID player;
        final SpireMageEntity examiner;
        final int circle;
        final List<Stage> stages;
        final Vec3 center;
        final BlockPos examinerHome;
        int stage = -1;
        int pause = MagicRules.TRIAL_STAGE_PAUSE;
        int timer;
        int wards, shots, strikes, wave, lastShot;
        final List<Entity> spawned = new ArrayList<>();
        final List<Mob> waveMobs = new ArrayList<>();
        final List<SpireMageEntity> doubles = new ArrayList<>();
        final List<SpireMageEntity> candidates = new ArrayList<>();
        boolean done;

        Session(ServerPlayer p, SpireMageEntity examiner, int circle) {
            this.player = p.getUUID();
            this.examiner = examiner;
            this.circle = circle;
            this.stages = stagesFor(circle);
            BlockPos home = examiner.homePost() != null ? examiner.homePost().above() : examiner.blockPosition();
            this.examinerHome = home;
            this.center = Vec3.atBottomCenterOf(home);
        }

        Stage current() {
            return stage >= 0 && stage < stages.size() ? stages.get(stage) : null;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    static List<Stage> stagesFor(int circle) {
        List<Stage> s = new ArrayList<>();
        s.add(Stage.WARD);
        if (circle >= 3) s.add(Stage.READING);
        s.add(Stage.DUEL);
        if (circle >= MagicRules.TEAM_FIRST_CIRCLE) s.add(Stage.TEAM);
        return s;
    }

    // ---- queries used by the mage entity ----

    private static @Nullable Session sessionOf(SpireMageEntity e) {
        for (Session s : SESSIONS.values()) {
            if (s.examiner == e || s.doubles.contains(e) || s.candidates.contains(e)) return s;
        }
        return null;
    }

    /** Is this mage part of a running trial (so it stays put)? */
    public static boolean holds(SpireMageEntity e) {
        return sessionOf(e) != null;
    }

    public static boolean owns(SpireMageEntity e) {
        Session s = sessionOf(e);
        return s != null && e != s.examiner;
    }

    public static int duelCircle(SpireMageEntity e) {
        Session s = sessionOf(e);
        return s == null ? 2 : s.circle;
    }

    public static boolean isWaveMob(Mob m) {
        return m.getPersistentData().getBoolean(WAVE_TAG);
    }

    public static @Nullable Mob nearestWaveMob(SpireMageEntity candidate) {
        Session s = sessionOf(candidate);
        if (s == null) return null;
        Mob best = null;
        double bd = Double.MAX_VALUE;
        for (Mob m : s.waveMobs) {
            if (!m.isAlive()) continue;
            double d = m.distanceToSqr(candidate);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    public static boolean inTrial(ServerPlayer p) {
        return SESSIONS.containsKey(p.getUUID());
    }

    // ---- start ----

    /** What the examiner says when the player can't take the next trial yet, or null if they can. */
    public static @Nullable Component blocker(ServerPlayer p) {
        int next = CircleRank.of(p) + 1;
        if (next > CircleRank.MAX) return Component.translatable("magic.projectzero.trial.max");
        int need = MagicRules.CIRCLE_LEVELS[next - 1];
        if (LevelingService.get(p).level() < need) {
            return Component.translatable("magic.projectzero.trial.level", SkillService.roman(next), need);
        }
        if (next == CircleRank.MAX && SpireStanding.rank(p) < MagicRules.GRANDMASTER_STANDING_RANK) {
            return Component.translatable("magic.projectzero.trial.grandmaster", SpireStanding.rankName(MagicRules.GRANDMASTER_STANDING_RANK));
        }
        long wait = SpireStanding.data(p).getLong("retry") - p.serverLevel().getGameTime();
        if (wait > 0) return Component.translatable("magic.projectzero.trial.wait", (wait + 1199) / 1200);
        return null;
    }

    /** Begins the next Circle's trial with {@code examiner}. Returns an error line, or null when it started. */
    public static @Nullable Component start(ServerPlayer p, SpireMageEntity examiner) {
        if (inTrial(p)) return Component.translatable("magic.projectzero.trial.already");
        Component block = blocker(p);
        if (block != null) return block;
        for (Session s : SESSIONS.values()) {
            if (s.examiner == examiner) return Component.translatable("magic.projectzero.trial.busy");
        }
        int next = CircleRank.of(p) + 1;
        long fee = MagicRules.TRIAL_FEE[next];
        if (!p.getAbilities().instabuild && !WalletService.charge(p, fee)) {
            return Component.translatable("magic.projectzero.trial.fee", fee);
        }
        Session s = new Session(p, examiner, next);
        SESSIONS.put(p.getUUID(), s);
        examiner.getNavigation().stop();
        examiner.teleportTo(s.center.x, s.center.y, s.center.z);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("magic.projectzero.trial.title", SkillService.roman(next)),
                Component.translatable("magic.projectzero.trial.begin", s.stages.size()),
                Component.translatable("magic.projectzero.trial.begin_chat", SkillService.roman(next), s.stages.size(),
                        (int) MagicRules.TRIAL_RING).withStyle(ChatFormatting.AQUA));
        return null;
    }

    // ---- tick ----

    public static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(s.player);
            if (p == null || !p.isAlive() || !s.examiner.isAlive() || p.level() != s.examiner.level()) {
                end(s, p, false, "magic.projectzero.trial.fail.gone");
                continue;
            }
            if (p.position().distanceToSqr(s.center) > sq(MagicRules.TRIAL_RING + 4)) {
                end(s, p, false, "magic.projectzero.trial.fail.left");
                continue;
            }
            if (s.pause > 0) {
                if (--s.pause == 0) beginStage(s, p);
                continue;
            }
            Stage st = s.current();
            if (st == null) continue;
            s.timer++;
            switch (st) {
                case WARD -> tickWard(s, p);
                case READING -> tickReading(s, p);
                case DUEL -> tickDuel(s, p);
                case TEAM -> tickTeam(s, p);
            }
        }
    }

    private static void beginStage(Session s, ServerPlayer p) {
        s.stage++;
        s.timer = 0;
        Stage st = s.current();
        if (st == null) {
            end(s, p, true, null);
            return;
        }
        ServerLevel level = p.serverLevel();
        switch (st) {
            case WARD -> {
                s.wards = 0;
                s.shots = 0;
            }
            case READING -> spawnDoubles(s, level);
            case DUEL -> startDuel(s, p);
            case TEAM -> {
                spawnCandidates(s, p, level);
                s.wave = 0;
                spawnWave(s, p, level);
            }
        }
        p.sendSystemMessage(Component.translatable("magic.projectzero.trial.stage." + st.name().toLowerCase(java.util.Locale.ROOT),
                s.stage + 1, s.stages.size(), detail(s, st)).withStyle(ChatFormatting.AQUA));
        level.playSound(null, s.center.x, s.center.y, s.center.z, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.0F, 1.4F);
    }

    private static Object detail(Session s, Stage st) {
        return switch (st) {
            case WARD -> MagicRules.WARD_TEST_NEED[s.circle];
            case READING -> MagicRules.READING_STRIKES;
            case DUEL, TEAM -> MagicRules.TEAM_WAVES;
        };
    }

    private static void stagePassed(Session s, ServerPlayer p) {
        cleanupStage(s);
        p.sendSystemMessage(Component.translatable("magic.projectzero.trial.stage_passed").withStyle(ChatFormatting.GREEN));
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.5F);
        s.pause = MagicRules.TRIAL_STAGE_PAUSE;
        if (s.stage + 1 >= s.stages.size()) {
            s.pause = 0;
            end(s, p, true, null);
        }
    }

    // ---- ward test ----

    private static void tickWard(Session s, ServerPlayer p) {
        SpireMageEntity ex = s.examiner;
        ex.getLookControl().setLookAt(p, 30F, 30F);
        int need = MagicRules.WARD_TEST_NEED[s.circle];
        if (s.wards >= need) {
            stagePassed(s, p);
            return;
        }
        if (s.shots >= need + MagicRules.WARD_TEST_SLACK) {
            if (s.timer - s.lastShot > 40) end(s, p, false, "magic.projectzero.trial.fail.ward");
            return;
        }
        int interval = MagicRules.WARD_TEST_INTERVAL[s.circle];
        int t = s.timer % interval;
        if (t == 1) EnemyCasting.showCircle(ex, MagicElement.ARCANE, 0.9F, MagicRules.WARD_TEST_TELL);
        if (t == 1 + MagicRules.WARD_TEST_TELL) {
            EnemyCasting.releaseCircle(ex, MagicElement.ARCANE, 0.9F);
            Vec3 from = ex.getEyePosition();
            Vec3 dir = p.getEyePosition().subtract(from).normalize();
            float dmg = p.getMaxHealth() * MagicRules.WARD_TEST_BOLT;
            SpellProjectileEntity bolt = SpellProjectileEntity.create(ex.level(), ex, MagicElement.ARCANE, 0.3F, dmg, 0F, 0, 60);
            bolt.setPos(from.add(dir.scale(0.8)));
            bolt.setDeltaMovement(dir.scale(0.9 + 0.05 * s.circle));
            ex.level().addFreshEntity(bolt);
            ex.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            // TODO(sound): our own bolt cast.
            ex.level().playSound(null, ex.getX(), ex.getY(), ex.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.7F, 1.6F);
            s.shots++;
            s.lastShot = s.timer;
        }
    }

    /** A Perfect Ward landed: in the ward test, it counts. */
    public static void perfectWard(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null || s.pause > 0 || s.current() != Stage.WARD) return;
        s.wards++;
        p.displayClientMessage(Component.translatable("magic.projectzero.trial.ward_count", s.wards,
                MagicRules.WARD_TEST_NEED[s.circle]).withStyle(ChatFormatting.AQUA), true);
    }

    // ---- reading test ----

    private static void spawnDoubles(Session s, ServerLevel level) {
        s.strikes = 0;
        int n = MagicRules.READING_DOUBLES[s.circle];
        for (int i = 0; i < n; i++) {
            SpireMageEntity d = ModEntities.SPIRE_MAGE.get().create(level);
            if (d == null) continue;
            d.setRole(SpireRole.DOUBLE);
            d.markTrialOnly();
            d.moveTo(s.center.x, s.center.y, s.center.z, 0F, 0F);
            level.addFreshEntity(d);
            s.doubles.add(d);
            s.spawned.add(d);
        }
        shuffle(s, level);
    }

    /** Everyone in the reading ring swaps places in a puff of mana. */
    private static void shuffle(Session s, ServerLevel level) {
        List<SpireMageEntity> all = new ArrayList<>(s.doubles);
        all.add(s.examiner);
        Collections.shuffle(all, new java.util.Random(level.random.nextLong()));
        int n = all.size();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double x = s.center.x + Math.cos(a) * 5.0, z = s.center.z + Math.sin(a) * 5.0;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            SpireMageEntity m = all.get(i);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, m.getX(), m.getY(1.0), m.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            m.teleportTo(x, Math.max(y, s.center.y), z);
            m.getNavigation().stop();
        }
        level.playSound(null, s.center.x, s.center.y, s.center.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.NEUTRAL, 0.8F, 1.0F);
    }

    private static void tickReading(Session s, ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (s.timer > MagicRules.READING_TIME) {
            end(s, p, false, "magic.projectzero.trial.fail.reading_time");
            return;
        }
        if (s.timer % MagicRules.READING_SHUFFLE == 0) shuffle(s, level);
        int every = MagicRules.READING_FLICKER[s.circle];
        if (every > 0 && s.timer % every == every / 2) flicker(s.examiner, level, 2);
    }

    /** The real caster's mana leaks: a faint flicker of motes at the chest. */
    private static void flicker(SpireMageEntity ex, ServerLevel level, int count) {
        level.sendParticles(Fx.mote(MagicElement.ARCANE.edge, 0.7F), ex.getX(), ex.getY(0.65), ex.getZ(), count, 0.18, 0.25, 0.18, 0.005);
    }

    /** A Mana Sense pulse in the reading test makes the real caster flare. */
    public static void onManaSense(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null || s.pause > 0 || s.current() != Stage.READING) return;
        flicker(s.examiner, p.serverLevel(), 16);
    }

    /** A hit on a mage in the reading ring: the examiner passes the stage, a double is a strike. */
    public static boolean readingHit(SpireMageEntity mage, ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null || s.pause > 0 || s.current() != Stage.READING) return false;
        if (mage == s.examiner) {
            stagePassed(s, p);
            return true;
        }
        if (!s.doubles.contains(mage)) return false;
        ServerLevel level = p.serverLevel();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, mage.getX(), mage.getY(0.5), mage.getZ(), 20, 0.3, 0.6, 0.3, 0.03);
        level.playSound(null, mage.getX(), mage.getY(), mage.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.NEUTRAL, 1.0F, 0.6F);
        s.doubles.remove(mage);
        mage.discard();
        s.strikes++;
        if (s.strikes >= MagicRules.READING_STRIKES) end(s, p, false, "magic.projectzero.trial.fail.reading");
        else p.displayClientMessage(Component.translatable("magic.projectzero.trial.strike", s.strikes, MagicRules.READING_STRIKES)
                .withStyle(ChatFormatting.RED), true);
        return true;
    }

    // ---- duel ----

    private static GateRank rankFor(int circle) {
        GateRank[] r = GateRank.values();
        return r[Math.max(0, Math.min(r.length - 1, circle - 1))];
    }

    private static void startDuel(Session s, ServerPlayer p) {
        SpireMageEntity ex = s.examiner;
        MobScaling.apply(ex, rankFor(s.circle), MagicRules.CIRCLE_LEVELS[s.circle - 1]);
        ex.setCustomName(Component.translatable(SpireRole.EXAMINER.titleKey()));
        ex.setCustomNameVisible(false);
        ex.setHealth(ex.getMaxHealth());
        ex.setDueling(true);
        ex.setTarget(p);
    }

    private static void tickDuel(Session s, ServerPlayer p) {
        if (s.timer > MagicRules.DUEL_TIME) end(s, p, false, "magic.projectzero.trial.fail.duel_time");
    }

    private static void endDuel(SpireMageEntity ex) {
        if (!ex.isDueling() && !MobScaling.isScaled(ex)) return;
        ex.setDueling(false);
        AttributeInstance hp = ex.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.removeModifier(MobScaling.HEALTH_MODIFIER_ID);
        AttributeInstance atk = ex.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) atk.removeModifier(MobScaling.DAMAGE_MODIFIER_ID);
        ex.getPersistentData().remove(MobScaling.SCALED_KEY);
        ex.setHealth(ex.getMaxHealth());
        ex.setCustomName(Component.translatable(SpireRole.EXAMINER.titleKey()));
        ex.setCustomNameVisible(false);
        EnemyCasting.clear(ex);
    }

    // ---- team stage ----

    private static void spawnCandidates(Session s, ServerPlayer p, ServerLevel level) {
        for (int i = 0; i < 2; i++) {
            SpireMageEntity c = ModEntities.SPIRE_MAGE.get().create(level);
            if (c == null) continue;
            c.setRole(SpireRole.CANDIDATE);
            c.markTrialOnly();
            double side = i == 0 ? -2.0 : 2.0;
            Vec3 at = p.position().add(p.getLookAngle().yRot((float) Math.PI / 2).multiply(side, 0, side));
            c.moveTo(at.x, p.getY(), at.z, p.getYRot(), 0F);
            MobScaling.apply(c, rankFor(s.circle), MagicRules.CIRCLE_LEVELS[s.circle - 1]);
            c.setCustomName(Component.translatable(SpireRole.CANDIDATE.titleKey()));
            c.setCustomNameVisible(true);
            level.addFreshEntity(c);
            s.candidates.add(c);
            s.spawned.add(c);
        }
    }

    private static List<Supplier<? extends EntityType<? extends Mob>>> wavePool(int circle) {
        if (circle <= 5) return List.of(ModEntities.HOBGOBLIN_SPEARMAN, ModEntities.HOBGOBLIN_SHIELDBEARER, ModEntities.ORC_BRUTE);
        if (circle == 6) return List.of(ModEntities.ORC_BRUTE, ModEntities.ORC_RAVAGER, ModEntities.DUSK_BLADE);
        return List.of(ModEntities.ORC_RAVAGER, ModEntities.DUSK_BLADE, ModEntities.DUSK_WARDEN);
    }

    private static void spawnWave(Session s, ServerPlayer p, ServerLevel level) {
        s.waveMobs.removeIf(m -> !m.isAlive());
        var pool = wavePool(s.circle);
        int count = 2 + s.wave;
        for (int i = 0; i < count; i++) {
            Mob m = pool.get(level.random.nextInt(pool.size())).get().create(level);
            if (m == null) continue;
            double a = level.random.nextDouble() * Math.PI * 2;
            double x = s.center.x + Math.cos(a) * (MagicRules.TRIAL_RING - 2), z = s.center.z + Math.sin(a) * (MagicRules.TRIAL_RING - 2);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            m.moveTo(x, y, z, level.random.nextFloat() * 360F, 0F);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null);
            MobScaling.apply(m, rankFor(s.circle), MagicRules.CIRCLE_LEVELS[s.circle - 1]);
            m.getPersistentData().putBoolean(WAVE_TAG, true);
            m.setPersistenceRequired();
            LivingEntity target = level.random.nextBoolean() || s.candidates.isEmpty() ? p
                    : s.candidates.get(level.random.nextInt(s.candidates.size()));
            m.setTarget(target);
            level.addFreshEntity(m);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, x, y + 1, z, 30, 0.4, 0.8, 0.4, 0.4);
            s.waveMobs.add(m);
            s.spawned.add(m);
        }
        s.wave++;
    }

    private static void tickTeam(Session s, ServerPlayer p) {
        if (s.timer > MagicRules.TEAM_TIME) {
            end(s, p, false, "magic.projectzero.trial.fail.team_time");
            return;
        }
        long up = s.candidates.stream().filter(c -> c.isAlive() && c.getHealth() >= c.getMaxHealth() * MagicRules.CANDIDATE_DOWNED).count();
        if (up == 0) {
            end(s, p, false, "magic.projectzero.trial.fail.team");
            return;
        }
        // Wave mobs that lost their target pick the nearest of the team again.
        for (Mob m : s.waveMobs) {
            if (m.isAlive() && (m.getTarget() == null || !m.getTarget().isAlive())) m.setTarget(p);
        }
        if (s.waveMobs.stream().noneMatch(Mob::isAlive)) {
            if (s.wave >= MagicRules.TEAM_WAVES) stagePassed(s, p);
            else spawnWave(s, p, p.serverLevel());
        }
    }

    // ---- damage hooks ----

    /**
     * Lethal-range hits on the candidate end the trial instead (failed); the examiner yields at 15%.
     * Returns true when the hit should be cancelled.
     */
    public static boolean onHurt(LivingEntity victim, float amount) {
        if (victim instanceof ServerPlayer p) {
            Session s = SESSIONS.get(p.getUUID());
            if (s == null) return false;
            if (p.getHealth() - amount < p.getMaxHealth() * MagicRules.TRIAL_MIN_HEALTH) {
                end(s, p, false, "magic.projectzero.trial.fail.health");
                return true;
            }
            return false;
        }
        if (victim instanceof SpireMageEntity ex && ex.isDueling()) {
            for (Session s : SESSIONS.values()) {
                if (s.examiner != ex) continue;
                if (ex.getHealth() - amount <= ex.getMaxHealth() * MagicRules.DUEL_YIELD) {
                    ServerPlayer p = ex.getServer() == null ? null : ex.getServer().getPlayerList().getPlayer(s.player);
                    if (p != null) {
                        p.sendSystemMessage(Component.translatable("magic.projectzero.trial.yield").withStyle(ChatFormatting.AQUA));
                        stagePassed(s, p);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    // ---- end ----

    private static void cleanupStage(Session s) {
        endDuel(s.examiner);
        for (Entity e : s.spawned) if (e.isAlive()) e.discard();
        s.spawned.clear();
        s.doubles.clear();
        s.candidates.clear();
        s.waveMobs.clear();
        s.examiner.teleportTo(s.center.x, s.center.y, s.center.z);
    }

    private static void end(Session s, @Nullable ServerPlayer p, boolean passed, @Nullable String reason) {
        if (s.done) return;
        s.done = true;
        SESSIONS.remove(s.player);
        cleanupStage(s);
        if (p == null) return;
        if (!passed) {
            CompoundTag t = SpireStanding.data(p);
            t.putLong("retry", p.serverLevel().getGameTime() + MagicRules.TRIAL_RETRY_TICKS);
            SpireStanding.save(p, t);
            SystemNotices.system(p, NoticeType.WARNING, Component.translatable("magic.projectzero.trial.failed"),
                    Component.translatable(reason == null ? "magic.projectzero.trial.fail.gone" : reason),
                    Component.translatable("magic.projectzero.trial.failed_chat",
                            Component.translatable(reason == null ? "magic.projectzero.trial.fail.gone" : reason),
                            MagicRules.TRIAL_RETRY_TICKS / 1200).withStyle(ChatFormatting.RED));
            return;
        }
        CircleRank.set(p, s.circle);
        SpireStanding.add(p, MagicRules.STANDING_TRIAL_BASE + MagicRules.STANDING_TRIAL_PER_CIRCLE * s.circle);
        Component roman = Component.literal(SkillService.roman(s.circle));
        SystemNotices.system(p, NoticeType.LEVEL_UP, Component.translatable("magic.projectzero.trial.passed"),
                Component.translatable("magic.projectzero.trial.passed_body", roman),
                Component.translatable("magic.projectzero.trial.passed_chat", roman).withStyle(ChatFormatting.AQUA));
        if (s.circle == CircleRank.MAX) {
            SpireStanding.setPurity(p);
            p.sendSystemMessage(Component.translatable("magic.projectzero.trial.purity").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        MageProgress.grantRitual(p);
        EquipmentService.refreshEffects(p);
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    public static void abort(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s != null) end(s, p, false, "magic.projectzero.trial.fail.gone");
    }

    public static void clearAll() {
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            s.done = true;
            cleanupStage(s);
        }
        SESSIONS.clear();
    }

    private static double sq(double d) {
        return d * d;
    }
}
