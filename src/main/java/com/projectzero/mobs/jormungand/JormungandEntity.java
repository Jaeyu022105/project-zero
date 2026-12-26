package com.projectzero.mobs.jormungand;

import com.projectzero.anim.BodyTrail;
import com.projectzero.anim.SpringChain;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.fx.Fx;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.sea.SeaLeviathanTracker;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Jormungand, the World Serpent (DESIGN-DOCUMENT §36n; the owner asked for Nordic bosses in the fourth continent's sea).
 *
 * <p><b>Asleep</b> it lies in a ring in the open sea, and the turf on its back passes for a row of islets. Whoever sails
 * into the ring, or strikes it, wakes it.
 *
 * <p><b>How it moves.</b> As with the long dragon only the head travels, and the body is laid along the way it went
 * ({@link BodyTrail}). The head rises and dips as it swims, so the body follows it over and under the water in humps that
 * stand still while the serpent slides through them.
 *
 * <p><b>How it fights.</b> It rears and strikes, brings its tail down, sweeps venom that stays on the water, dives and
 * comes up under its prey, and lays its coils round a ship and draws them tight. Its blows shove and break ships. At half
 * health it stirs up the sea. After every move it lies with its head on the water beside its prey for a while.
 */
public class JormungandEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner, LairLord {
    public static final String MOB_KEY = "jormungand";
    private static final int FOAM = 0xDDF6F2;
    private static final int VENOM = 0xB4E63C;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.BOOLEAN);
    /** The middle of its ring, at still water. */
    private static final EntityDataAccessor<BlockPos> DATA_HOME =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.BLOCK_POS);
    /** Where the current attack is aimed: the tail's landing spot, or the end of the breath. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM =
            SynchedEntityData.defineId(JormungandEntity.class, EntityDataSerializers.VECTOR3);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;
    private final BossHitPart<?>[] parts;
    private static final int SNOUT = JormungandRules.LINKS / 2;

    // ---- body, both sides. The last entry is the tail plume.
    private final double[] linkDistance = JormungandRules.linkDistances();
    private final BodyTrail trail = new BodyTrail(linkDistance[JormungandRules.LINKS] + 8.0);
    private final Vec3[] body = new Vec3[JormungandRules.LINKS + 1];
    private final Vec3[] bodyOld = new Vec3[JormungandRules.LINKS + 1];
    /** How far each link is pushed off the swum path by the coils it would run through. */
    private final Vec3[] aside = new Vec3[JormungandRules.LINKS + 1];
    private final Vec3[] asideBefore = new Vec3[JormungandRules.LINKS + 1], path = new Vec3[JormungandRules.LINKS + 1];
    private float tailWeight = 0F;
    private Vec3 tailGoal = Vec3.ZERO;
    private final Vec3[] lash = new Vec3[25];
    private final double[] lashLength = new double[25];

    // ---- secondary motion read by the renderer: weed, frill and fins trail behind turns and climbs
    private final SpringChain.Links swayYaw = new SpringChain.Links(7, 0.30F, 0.36F, 50F);
    private final SpringChain.Links swayPitch = new SpringChain.Links(7, 0.30F, 0.36F, 45F);
    private float jawOpen, jawOpenOld, anger, angerOld;
    private double speedOld = 0;

    // ---- server swimming
    private Vec3 heading = Vec3.ZERO;
    private double speed = 0.0;
    /** Blocks swum, which carries it over and under the water. */
    private double swum = 0;
    private double settled = 0;
    private float orbit = 0F;
    private int orbitDir = 1;
    private @Nullable Vec3 lookAt = null;

    // ---- server fight
    private boolean homeSet = false;
    private boolean pendingStorm = false;
    private boolean fromBody = false;
    private boolean struck = false;
    private Vec3 locked = Vec3.ZERO;
    private Vec3 lockedFrom = Vec3.ZERO;
    private final Map<UUID, Integer> lastHit = new HashMap<>();
    private final List<Pool> pools = new ArrayList<>();

    /** Venom that lies on the water. */
    private record Pool(double x, double z, int until) {}

    public JormungandEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 1400;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.bossEvent = new ServerBossEvent(this.getDisplayName(),
                BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.AQUATIC.name());
        this.parts = new BossHitPart<?>[JormungandRules.LINKS / 2 + 1];
        parts[SNOUT] = new BossHitPart<>(this, "snout", JormungandRules.SNOUT_HITBOX, JormungandRules.SNOUT_HITBOX, 1.0F);
        for (int i = 0; i < SNOUT; i++) {
            float size = Math.max(2.4F, JormungandRules.LINK_HITBOX * JormungandRules.girth(i * 2));
            parts[i] = new BossHitPart<>(this, "body" + i, size, size, 1.0F);
        }
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, JormungandRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, JormungandRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, JormungandRules.ARMOR)
                .add(Attributes.FOLLOW_RANGE, JormungandRules.FOLLOW_RANGE);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;   // called from the Entity constructor before the parts exist
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BOSS_PHASE, 1);
        builder.define(DATA_AIM, new Vector3f());
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_HOME, BlockPos.ZERO);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        setHome(this.blockPosition());
        return res;
    }

    private void setHome(BlockPos pos) {
        this.entityData.set(DATA_HOME, pos.immutable());
        this.homeSet = true;
    }

    private Vec3 home() {
        return Vec3.atBottomCenterOf(this.entityData.get(DATA_HOME));
    }

    /** Lays it down in its ring round {@code middle}, asleep. */
    public void sleepAt(BlockPos middle) {
        setHome(middle);
        this.entityData.set(DATA_ASLEEP, true);
        orbit = 0F;
        speed = 0;
        Vec3 p = ringAt(0);
        this.moveTo(p.x, p.y - JormungandRules.HEAD_HEIGHT * 0.5, p.z, 0F, 0F);
    }

    public boolean isAsleep() {
        return this.entityData.get(DATA_ASLEEP);
    }

    private Vec3 ringAt(double angle) {
        Vec3 c = home();
        return new Vec3(c.x + Math.cos(angle) * JormungandRules.RING_RADIUS, still() + JormungandRules.ringHeight(angle),
                c.z + Math.sin(angle) * JormungandRules.RING_RADIUS);
    }

    // ---------------------------------------------------------------- what the World Serpent is not

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean isPushedByFluid(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) { return false; }
    @Override public boolean removeWhenFarAway(double distSq) { return false; }
    @Override protected @Nullable SoundEvent getAmbientSound() { return isAsleep() ? null : SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override protected float getSoundVolume() { return 4.0F; }
    @Override public float getVoicePitch() { return 0.45F + this.random.nextFloat() * 0.1F; }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }

    /** The head only goes where {@link #steer} sends it: no friction, gravity or collision. */
    @Override
    public void travel(Vec3 input) {
        if (this.isControlledByLocalInstance()) this.move(MoverType.SELF, this.getDeltaMovement());
    }

    // ---------------------------------------------------------------- damage taken

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        fromBody = part != parts[SNOUT];       // the snout counts as the head
        try {
            return this.hurt(source, amount * part.damageMult);
        } finally {
            fromBody = false;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!fromBody) amount *= PoiseService.isStaggered(this) ? JormungandRules.STAGGER_HEAD_MULT : JormungandRules.HEAD_MULT;
        boolean hit = super.hurt(source, amount);
        if (hit && isAsleep() && this.level() instanceof ServerLevel level) wake(level);
        return hit;
    }

    // ---------------------------------------------------------------- body

    public Vec3 headCentre() {
        return this.position().add(0, JormungandRules.HEAD_HEIGHT * 0.5, 0);
    }

    /** Head centre between ticks. */
    public Vec3 headCentre(float partial) {
        return this.getPosition(partial).add(0, JormungandRules.HEAD_HEIGHT * 0.5, 0);
    }

    /** Middle of link {@code i} between ticks; index {@link JormungandRules#LINKS} is the root of the tail plume. */
    public Vec3 link(int i, float partial) {
        if (body[i] == null) return headCentre(partial);
        return bodyOld[i].lerp(body[i], partial);
    }

    public Vec3 aim() {
        Vector3f v = this.entityData.get(DATA_AIM);
        return new Vec3(v.x, v.y, v.z);
    }

    private void setAim(Vec3 v) {
        this.entityData.set(DATA_AIM, new Vector3f((float) v.x, (float) v.y, (float) v.z));
    }

    public float swayYaw(int i, float partial) { return swayYaw.get(i, partial); }
    public float swayPitch(int i, float partial) { return swayPitch.get(i, partial); }
    public float jawOpen(float partial) { return Mth.lerp(partial, jawOpenOld, jawOpen); }
    /** How bright its runes burn: 0 asleep to 1 in its rage. */
    public float anger(float partial) { return Mth.lerp(partial, angerOld, anger); }
    public double swimSpeed() { return speedOld; }

    /** Lays the body along the swum path, adds the travelling wave and the tail lash, and moves the hitboxes. */
    private void tickBody() {
        Vec3 head = headCentre();
        Vec3 nose = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 back = heading.lengthSqr() > 0.01 ? heading.scale(-1) : new Vec3(-nose.x, 0.3, -nose.z);
        boolean fresh = trail.isEmpty();
        if (fresh) java.util.Arrays.fill(aside, Vec3.ZERO);
        if (fresh && isAsleep()) layRing();
        trail.push(head, back);
        System.arraycopy(body, 0, bodyOld, 0, body.length);
        trail.sample(linkDistance, body);

        updateTailGoal();
        System.arraycopy(body, 0, path, 0, body.length);
        System.arraycopy(aside, 0, asideBefore, 0, aside.length);
        for (int pass = 0; ; pass++) {
            layLinks(head, nose);
            if (pass == JormungandRules.COIL_PASSES) break;
            partCoils(head, pass == 0);
        }
        if (fresh) System.arraycopy(body, 0, bodyOld, 0, body.length);
        for (int i = 0; i < parts.length; i++) {
            Vec3 c = i == SNOUT ? head.add(nose.scale(JormungandRules.MOUTH_FORWARD)) : body[i * 2];
            parts[i].place(c.x, c.y - parts[i].getBbHeight() * 0.5, c.z);
            if (fresh) parts[i].snapOld();
        }
    }

    /** Lays the links along the swum path: every one its own distance behind the last, and no joint bent too far. */
    private void layLinks(Vec3 head, Vec3 nose) {
        double age = this.level().getGameTime();
        Vec3 ahead = head;
        Vec3 rawAhead = head;
        Vec3 run = nose.scale(-1);     // which way the body runs, from head to tail
        for (int i = 0; i < body.length; i++) {
            Vec3 raw = path[i];
            float along = i / (float) JormungandRules.LINKS;
            Vec3 dir = rawAhead.subtract(raw);
            double h = Math.max(1.0E-4, Math.sqrt(dir.x * dir.x + dir.z * dir.z));
            // the swimming itself makes the humps; this is only the life in it
            double amp = isAsleep() ? 0.12 : 0.15 + 0.7 * along;
            double up = Math.sin(age * 0.06 - i * 0.30) * amp;
            double side = Math.sin(age * 0.05 - i * 0.22 + 1.3) * amp;
            Vec3 want = raw.add(-dir.z / h * side, up, dir.x / h * side);
            if (tailWeight > 0F && i > JormungandRules.LASH_ANCHOR) {
                if (i == JormungandRules.LASH_ANCHOR + 1) bendLash(ahead, run);
                want = want.lerp(lashAt(linkDistance[i] - linkDistance[JormungandRules.LASH_ANCHOR]), tailWeight * tailWeight * (3 - 2 * tailWeight));
            }
            want = want.add(aside[i]);
            // keep every link its own distance from the one ahead, whatever pulled on it
            double gap = i == 0 ? linkDistance[0] : linkDistance[i] - linkDistance[i - 1];
            Vec3 d = want.subtract(ahead);
            double len = d.length();
            run = len < 1.0E-4 ? run : bend(run, d.scale(1 / len), i < JormungandRules.NECK_LINKS ? JormungandRules.NECK_BEND : JormungandRules.LINK_BEND);
            Vec3 at = ahead.add(run.scale(gap));
            body[i] = at;
            ahead = at;
            rawAhead = raw;
        }
    }

    /** {@code to}, but turned no further than {@code most} from {@code from}. Both are unit vectors. */
    private static Vec3 bend(Vec3 from, Vec3 to, double most) {
        double dot = Mth.clamp(from.dot(to), -1, 1);
        if (dot >= Math.cos(most)) return to;
        Vec3 side = to.subtract(from.scale(dot));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(-from.z, 0.2, from.x);
        return from.scale(Math.cos(most)).add(side.normalize().scale(Math.sin(most)));
    }

    /**
     * Where the swum path crosses itself the body would go through itself. Links that come too near an earlier coil are
     * moved off it, over it rather than under, and slide back once they are past.
     */
    private void partCoils(Vec3 head, boolean first) {
        double slide = !first ? 0 : Math.min(1, headCentre().distanceTo(new Vec3(xo, yo + JormungandRules.HEAD_HEIGHT * 0.5, zo)) / JormungandRules.LINK_SPACING);
        Vec3[] next = new Vec3[aside.length];
        double bias = isAsleep() ? -0.6 : 0.6;
        for (int i = 0; i < body.length; i++) {
            // the crossing stays where it is in the sea while the body slides through it
            Vec3 a = (i == 0 ? aside[i] : aside[i].lerp(aside[i - 1], slide)).scale(first ? 0.95 : 1);
            for (int j = -1; j < i - JormungandRules.COIL_APART; j++) {
                Vec3 from = j < 0 ? head : body[j];
                double need = JormungandRules.COIL_GAP * (JormungandRules.girth(Math.min(i, JormungandRules.LINKS - 1)) + (j < 0 ? 1F : JormungandRules.girth(j))) * 0.5;
                Vec3 d = body[i].subtract(from);
                double gap2 = d.lengthSqr();
                if (gap2 >= need * need) continue;
                double gap = Math.sqrt(gap2);
                // straight apart, but over the top where they lie right in each other
                Vec3 way = d.scale(1 / Math.max(gap, 1.0E-3)).add(aside[i].scale(0.12)).add(0, bias * (1 - gap / need), 0);
                a = a.add(way.normalize().scale((need - gap) * (0.45 + 0.4 * (1 - gap / need))));
            }
            double far = a.length();
            if (far > 16) a = a.scale(16 / far);
            // pushed quickly, but never thrown
            Vec3 moved = a.subtract(asideBefore[i]);
            double by = moved.length();
            next[i] = by > JormungandRules.COIL_PUSH ? asideBefore[i].add(moved.scale(JormungandRules.COIL_PUSH / by)) : a;
        }
        // the links beside a crossing give way with it, so the body rises over it in a curve
        for (int pass = 0; pass < 2; pass++) {
            Vec3 before = next[0];
            for (int i = 0; i < next.length; i++) {
                Vec3 here = next[i], after = next[Math.min(next.length - 1, i + 1)];
                aside[i] = here.scale(0.6).add(before.add(after).scale(0.2));
                before = here;
            }
            System.arraycopy(aside, 0, next, 0, next.length);
        }
    }

    /** The body as it lies asleep, from tail to head. */
    private void layRing() {
        double length = linkDistance[JormungandRules.LINKS] + 8.0;
        List<Vec3> way = new ArrayList<>();
        Vec3 last = ringAt(0);
        double walked = 0;
        way.add(last);
        for (double a = 0; walked < length; a -= 0.012) {
            Vec3 p = ringAt(a);
            walked += p.distanceTo(last);
            way.add(last = p);
        }
        for (int i = way.size() - 1; i >= 0; i--) trail.push(way.get(i), new Vec3(0, 0, -1));
    }

    /**
     * Bends the arch the body makes for the lash: up from the shoulders, over, and down to where the tip should be.
     * The arch rises just as high as it takes to use up all of the body behind the shoulders.
     */
    private void bendLash(Vec3 from, Vec3 run) {
        double length = linkDistance[JormungandRules.LINKS] - linkDistance[JormungandRules.LASH_ANCHOR];
        double low = 0, high = 110;
        for (int n = 0; n < 9; n++) {
            double rise = (low + high) * 0.5;
            Vec3 a = from.add(run.scale(Math.min(16, rise * 0.4))).add(0, rise, 0), b = tailGoal.add(0, rise, 0);
            Vec3 last = from;
            double sum = 0;
            lashLength[0] = 0;
            lash[0] = from;
            for (int k = 1; k < lash.length; k++) {
                double t = k / (double) (lash.length - 1), u = 1 - t;
                Vec3 at = from.scale(u * u * u).add(a.scale(3 * u * u * t)).add(b.scale(3 * u * t * t)).add(tailGoal.scale(t * t * t));
                sum += at.distanceTo(last);
                lash[k] = last = at;
                lashLength[k] = sum;
            }
            if (sum > length) high = rise; else low = rise;
        }
    }

    /** The point {@code along} blocks down the arch from the shoulders. */
    private Vec3 lashAt(double along) {
        int k = 1;
        while (k < lash.length - 1 && lashLength[k] < along) k++;
        double span = Math.max(1.0E-4, lashLength[k] - lashLength[k - 1]);
        return lash[k - 1].lerp(lash[k], Mth.clamp((along - lashLength[k - 1]) / span, 0, 1));
    }

    /** The tail lash: rises over the target through the wind-up, holds, comes down in the strike, then eases home. */
    private void updateTailGoal() {
        float goal = 0F;
        if ("tail_fall".equals(syncedAttackId())) {
            EnemyAttackPhase p = syncedAttackPhase();
            int t = syncedPhaseTick();
            Vec3 aim = aim();
            Vec3 raised = aim.add(0, JormungandRules.LASH_LIFT, 0);
            switch (p) {
                case WINDUP -> { goal = 1F; tailGoal = raised; }
                // dips a little further back before it lets go
                case SIGNAL -> { goal = 1F; tailGoal = raised.add(0, 0.4 * t, 0); }
                case STRIKE -> {
                    goal = 1F;
                    double k = Mth.clamp((t + 1) / 6.0, 0, 1);
                    tailGoal = raised.lerp(aim.add(0, 0.8, 0), k * k);
                }
                case END_POSE -> { goal = 1F; tailGoal = aim.add(0, 0.8, 0); }
                default -> goal = 0F;
            }
        }
        tailWeight = goal > tailWeight ? Math.min(goal, tailWeight + 0.03F) : Math.max(goal, tailWeight - 0.022F);
    }

    /** Springs, jaw and runes, ticked on the client for the renderer. */
    private void tickMotion() {
        swayYaw.tick(Mth.wrapDegrees(this.getYRot() - this.yRotO) * 5F);
        swayPitch.tick((this.getXRot() - this.xRotO) * 5F);
        speedOld = this.position().distanceTo(new Vec3(this.xo, this.yo, this.zo));

        EnemyAttackPhase p = syncedAttackPhase();
        boolean open = switch (syncedAttackId()) {
            case "serpent_strike" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE && syncedPhaseTick() < 12;
            case "venom_breath" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE || p == EnemyAttackPhase.WINDUP && syncedPhaseTick() > 20;
            case "breach" -> p == EnemyAttackPhase.STRIKE;
            case "world_coil" -> p == EnemyAttackPhase.SIGNAL || p == EnemyAttackPhase.STRIKE && syncedPhaseTick() > JormungandRules.COIL_CLOSE_TICK;
            default -> p == EnemyAttackPhase.TRANSITION || p == EnemyAttackPhase.STAGGER;
        };
        jawOpenOld = jawOpen;
        jawOpen = Mth.lerp(open ? 0.28F : 0.35F, jawOpen, open || this.isDeadOrDying() ? 1F : 0F);
        angerOld = anger;
        anger = Mth.lerp(0.04F, anger, isAsleep() || this.isDeadOrDying() ? 0F : bossPhase() >= 2 ? 1F : 0.3F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        for (Vec3 v : body) if (v != null) box = box.minmax(new AABB(v, v));
        return box.inflate(12.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 300.0 * 300.0;
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level) {
            if (!this.isDeadOrDying()) tickFight(level);
            else steer(this.position().add(heading.x * 8, this.deathTime < 50 ? 14 : -10, heading.z * 8), this.deathTime < 50 ? 0.4 : 0.25, 6, 0.06);
            applySwim(level);
        }
        tickBody();
        if (this.level().isClientSide()) {
            tickMotion();
            clientWater();
        }
    }

    private void tickFight(ServerLevel level) {
        if (!homeSet) setHome(this.blockPosition());
        SeaLeviathanTracker tracker = SeaLeviathanTracker.get(level);
        Vec3 c = home();
        if (this.tickCount % 200 == 0) tracker.claim(level, MOB_KEY, Mth.floor(c.x), Mth.floor(c.z), this.getUUID());
        if (isAsleep()) {
            sleep(level, c);
            return;
        }
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, c, JormungandRules.ARENA_RADIUS, ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent);
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(this.entityData.get(DATA_HOME)));

        float hp = this.getHealth() / this.getMaxHealth();
        if (bossPhase() == 1 && hp <= JormungandRules.PHASE_TWO_HEALTH_RATIO) pendingStorm = true;
        if (pendingStorm && attackController.isIdle()) beginRage(level);
        SeaService.Sea sea = SeaService.of(level);
        if (sea != null && bossPhase() >= 2) sea.stirredUntil = level.getGameTime() + 100;

        lookAt = null;
        attackController.tick();
        EnemyAttack atk = attackController.currentAttack();
        switch (attackController.phase()) {
            case TRANSITION -> {
                // rears straight up out of the water, looks down on them all and roars
                Vec3 p = this.position();
                boolean up = p.y < still() + 22;
                steer(new Vec3(p.x + heading.x * (up ? 3 : 9), still() + (up ? 40 : 24), p.z + heading.z * (up ? 3 : 9)), up ? 0.8 : 0.08, 14, 0.12);
                LivingEntity t = this.getTarget();
                if (!up && t != null) lookAt = t.getEyePosition();
            }
            case STAGGER -> {
                Vec3 p = this.position();
                steer(new Vec3(p.x + heading.x * 5, surface(p.x, p.z) - 2.0, p.z + heading.z * 5), 0.10, 9, 0.2);
            }
            case IDLE -> swimIdle(level);
            default -> {
                if (atk != null) flyAttack(level, atk, attackController.phase(), attackController.phaseTick());
            }
        }
        tickPools(level);
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
    }

    // ---------------------------------------------------------------- swimming

    /** Still water, or the serpent's own ground where there is no sea. */
    private double still() {
        SeaService.Sea sea = SeaService.of(this.level());
        return sea != null ? sea.cover.still() : home().y;
    }

    /** What the head swims on: the swell, or the land where it goes ashore. */
    private double surface(double x, double z) {
        SeaService.Sea sea = SeaService.of(this.level());
        double land = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return sea != null && sea.here(x, z) ? sea.surface(x, z) : land;
    }

    /** Whether there is water enough here for the body to come up out of. */
    private boolean deep(double x, double z) {
        SeaService.Sea sea = SeaService.of(this.level());
        return sea != null && sea.cover.depth(x, z) > 10;
    }

    /** Turns the heading toward {@code dest} by at most {@code maxDeg} and eases the speed. */
    private void steer(Vec3 dest, double wantSpeed, double maxDeg, double ease) {
        if (heading.lengthSqr() < 0.01) heading = Vec3.directionFromRotation(0, this.getYRot());
        Vec3 to = dest.subtract(this.position());
        if (to.lengthSqr() > 0.04) {
            Vec3 want = to.normalize();
            double dot = Mth.clamp(heading.dot(want), -1, 1);
            double angle = Math.acos(dot), max = Math.min(Math.toRadians(maxDeg), Math.max(speed, 0.05) / JormungandRules.TURN_RADIUS);
            if (angle <= max) {
                heading = want;
            } else {
                Vec3 ortho = want.subtract(heading.scale(dot));
                if (ortho.lengthSqr() < 1.0E-5) ortho = new Vec3(-heading.z, 0.2, heading.x);   // dead astern: pick a side
                heading = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max))).normalize();
            }
        }
        speed += (wantSpeed - speed) * ease;
    }

    /**
     * Turns the way of the head aside where it would run into the ship its prey sails in: the body goes wherever the head
     * went, and would lie across the deck. Only a breach comes up through a ship.
     */
    private Vec3 roundShip(Vec3 v) {
        LivingEntity target = this.getTarget();
        if (target == null || !(target.getVehicle() instanceof ShipEntity ship) || "breach".equals(syncedAttackId())) return v;
        Vec3 d = headCentre().subtract(ship.position());
        if (Math.abs(d.y) > JormungandRules.SHIP_BERTH + 4) return v;
        double yaw = Math.toRadians(ship.getYRot()), half = ship.kind.length * 0.5;
        double along = Mth.clamp(-Math.sin(yaw) * d.x + Math.cos(yaw) * d.z, -half, half);
        Vec3 off = d.subtract(-Math.sin(yaw) * along, 0, Math.cos(yaw) * along).multiply(1, 0, 1);
        double gap = off.length();
        if (gap > JormungandRules.SHIP_BERTH || gap < 0.01) return v;
        Vec3 out = off.scale(1 / gap);
        double in = Math.min(0, v.dot(out));
        Vec3 turned = v.subtract(out.scale(in)).add(out.scale(Math.min(0.5, (JormungandRules.SHIP_BERTH - gap) * 0.25)));
        if (turned.lengthSqr() > 0.01) heading = turned.normalize();
        return turned;
    }

    /** Moves along the heading and points the head (which may look aside from the path). */
    private void applySwim(ServerLevel level) {
        if (heading.lengthSqr() < 0.01) return;
        Vec3 p = this.position();
        Vec3 v = roundShip(heading.scale(speed));
        swum += speed;
        this.setDeltaMovement(v);
        this.hasImpulse = true;

        // where the head breaks the water, coming or going
        double top = surface(p.x, p.z), at = p.y + JormungandRules.HEAD_HEIGHT * 0.5;
        if ((at - top) * (at + v.y - top) <= 0 && speed > 0.25) splash(level, new Vec3(p.x, top, p.z), 3.5, speed);

        Vec3 look = heading;
        if (lookAt != null) {
            Vec3 to = lookAt.subtract(headCentre()).normalize();
            double dot = Mth.clamp(heading.dot(to), -1, 1);
            double max = Math.toRadians(65);
            if (Math.acos(dot) <= max) look = to;
            else {
                Vec3 ortho = to.subtract(heading.scale(dot));
                if (ortho.lengthSqr() > 1.0E-5) look = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max)));
            }
        }
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Math.asin(Mth.clamp(look.y, -1, 1)) * Mth.RAD_TO_DEG);
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 16F));
        this.setXRot(Mth.approachDegrees(this.getXRot(), pitch, 12F));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    /** Height of the swimming head over the sea: up and over, down and under. */
    private double swimHeight() {
        return Math.sin(swum * Math.PI * 2 / JormungandRules.SWIM_WAVE) * JormungandRules.SWIM_RISE - 1.5;
    }

    private void swimIdle(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            swimHome(level);
            return;
        }
        settled = 0;
        double bearing = Math.atan2(this.getZ() - target.getZ(), this.getX() - target.getX()) + 0.6 * orbitDir;
        double x = target.getX() + Math.cos(bearing) * JormungandRules.CIRCLE_RADIUS;
        double z = target.getZ() + Math.sin(bearing) * JormungandRules.CIRCLE_RADIUS;
        steer(new Vec3(x, surface(this.getX(), this.getZ()) + swimHeight() * 1.6, z), JormungandRules.CIRCLE_SPEED, 7, 0.06);
        lookAt = target.getEyePosition();
    }

    /** Swims its ring until the whole body lies in it, then goes to sleep there. */
    private void swimHome(ServerLevel level) {
        Vec3 c = home();
        double r = this.position().subtract(c).multiply(1, 0, 1).length();
        double angle = Math.atan2(this.getZ() - c.z, this.getX() - c.x);
        double ahead = angle + 0.16;
        Vec3 next = ringAt(ahead);
        steer(next.add(0, -JormungandRules.HEAD_HEIGHT * 0.5, 0), JormungandRules.PATROL_SPEED, 14, 0.08);
        if (Math.abs(r - JormungandRules.RING_RADIUS) > 4) settled = 0;
        else settled += speed / JormungandRules.RING_RADIUS;
        // stops where a dip of the ring hides the head
        if (settled > Math.PI * 2 * JormungandRules.SETTLE_ROUNDS && Math.cos(angle * JormungandRules.RING_HUMPS) > 0.97) {
            settled = 0;
            speed = 0;
            this.setDeltaMovement(Vec3.ZERO);
            this.entityData.set(DATA_ASLEEP, true);
            resetLairFight(this.blockPosition());
            closeArena();
        }
    }

    private void sleep(ServerLevel level, Vec3 c) {
        this.setTarget(null);
        this.setDeltaMovement(Vec3.ZERO);
        speed = 0;
        if (this.tickCount % 10 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || p.getRootVehicle() instanceof com.projectzero.transport.AirshipEntity) continue;
            double d = p.position().subtract(c).multiply(1, 0, 1).length();
            if (d < JormungandRules.WAKE_RADIUS && p.getY() < still() + 14) {
                wake(level);
                this.setTarget(p);
                return;
            }
            // it breathes: whoever comes near hears it before they know what it is
            if (d < 90 && this.tickCount % 160 == 0) {
                p.playNotifySound(SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.5F, 0.4F);
            }
        }
    }

    private void wake(ServerLevel level) {
        this.entityData.set(DATA_ASLEEP, false);
        heading = new Vec3(0, 0.5, 1).normalize();
        attackController.startTransition(JormungandRules.WAKE_TICKS);
        roar(level, "message.projectzero.jormungand.wake");
    }

    /** It lies with its head on the water beside the target: every attack ends here. */
    private void swimRest() {
        LivingEntity target = this.getTarget();
        Vec3 c = target != null ? target.position() : home();
        double gap = this.position().subtract(c).multiply(1, 0, 1).length();
        double bearing = Math.atan2(this.getZ() - c.z, this.getX() - c.x) + (gap > 24 ? 0.25 : 0.5) * orbitDir;
        double x = c.x + Math.cos(bearing) * JormungandRules.REST_DISTANCE, z = c.z + Math.sin(bearing) * JormungandRules.REST_DISTANCE;
        double y = Math.max(surface(this.getX(), this.getZ()), target != null && deep(c.x, c.z) ? c.y - 2 : -999);
        steer(new Vec3(x, y - 1.6, z), gap > 24 ? 1.2 : JormungandRules.REST_SPEED, 12, 0.14);
        if (target != null) lookAt = target.getEyePosition();
    }

    private void flyAttack(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t) {
        LivingEntity target = this.getTarget();
        Vec3 tp = target != null ? target.position() : locked;
        Vec3 flat = this.position().subtract(tp).multiply(1, 0, 1);
        Vec3 away = flat.lengthSqr() > 0.01 ? flat.normalize() : new Vec3(1, 0, 0);
        if (phase == EnemyAttackPhase.RECOVER) {
            swimRest();
            return;
        }
        boolean windup = phase == EnemyAttackPhase.WINDUP;
        boolean signal = phase == EnemyAttackPhase.SIGNAL;
        boolean strike = phase == EnemyAttackPhase.STRIKE;
        Vec3 eye = target != null ? target.getEyePosition() : tp;
        switch (atk.id()) {
            case "serpent_strike" -> {
                if (windup) {
                    // rears out of the sea in front of them
                    double gap = flat.length();
                    steer(tp.add(away.scale(24)).add(0, gap < 38 ? JormungandRules.STRIKE_REAR : 3, 0), gap < 38 && t > 12 ? 0.55 : 1.0, 14, 0.12);
                    lookAt = eye;
                } else if (signal) {
                    steer(this.position().add(away.scale(4)).add(0, 2, 0), 0.25, 16, 0.4);
                    lookAt = locked;
                } else if (strike) {
                    Vec3 back = lockedFrom.subtract(locked).multiply(1, 0, 1).normalize();
                    Vec3 to = locked.add(back.scale(JormungandRules.STRIKE_SHORT)).add(0, -2.0, 0);
                    if (this.position().distanceTo(to) < 5) struck = true;
                    if (struck) {
                        // goes under beside them, so that its body doesn't lie across the ship
                        Vec3 aside = new Vec3(-back.z, 0, back.x).scale(orbitDir).add(back.scale(0.5));
                        steer(this.position().add(aside.x * 14, -9, aside.z * 14), 1.0, 13, 0.3);
                        if (t < 14) lookAt = locked;
                    } else {
                        steer(to, JormungandRules.STRIKE_SPEED, t < 4 ? 30 : 8, 0.45);
                        lookAt = locked;
                    }
                    Vec3 mouth = headCentre().add(this.getLookAngle().scale(JormungandRules.MOUTH_FORWARD * 0.6));
                    for (LivingEntity v : victims(level, mouth, JormungandRules.STRIKE_RADIUS)) land(level, atk, v, 1F, mouth, 100, 0.35);
                    rock(level, mouth, 3.0, JormungandRules.SHIP_STRIKE, heading.multiply(0.55, 0, 0.55), 0.09);
                } else {
                    steer(this.position().add(heading.x * 10, 5, heading.z * 10), 0.7, 9, 0.15);
                }
            }
            case "tail_fall" -> {
                if (windup) setAim(new Vec3(tp.x, surface(tp.x, tp.z), tp.z));
                steer(tp.add(away.scale(26)).add(new Vec3(-away.z, 0, away.x).scale(14.0 * orbitDir)).add(0, 6, 0), 0.35, 9, 0.12);
                lookAt = tp;
                if (windup || signal) {
                    Vec3 a = aim();
                    level.sendParticles(ParticleTypes.FALLING_WATER, a.x, a.y + 16, a.z, 10, 3.0, 2.0, 3.0, 0);
                    level.sendParticles(ParticleTypes.SPLASH, a.x, a.y + 0.3, a.z, 10, 3.0, 0.1, 3.0, 0);
                }
                if (strike && t >= 3) lash(level, atk);
                if (phase == EnemyAttackPhase.END_POSE && t == 0) tailLanded(level);
            }
            case "venom_breath" -> {
                if (windup) {
                    steer(tp.add(away.scale(30)).add(0, 15, 0), t < 24 ? 0.9 : 0.25, 12, 0.12);
                    lookAt = tp;
                    if (t > 12) {
                        Vec3 m = mouth();
                        level.sendParticles(Fx.inflow(VENOM, 1.8F), m.x, m.y, m.z, 6, 2.4, 2.4, 2.4, 0.0);
                    }
                } else {
                    steer(tp.add(away.scale(30)).add(0, 15, 0), 0.12, 6, 0.2);
                    Vec3 dir = locked.subtract(lockedFrom).multiply(1, 0, 1).normalize();
                    // it sweeps across them, not along: sideways to the line between
                    Vec3 across = new Vec3(-dir.z, 0, dir.x).scale(orbitDir);
                    double k = strike ? t / (double) Math.max(1, atk.strike() - 1) : signal ? 0 : 1;
                    Vec3 end = locked.add(across.scale(Mth.lerp(k, -JormungandRules.BREATH_BEFORE, JormungandRules.BREATH_PAST)));
                    end = new Vec3(end.x, surface(end.x, end.z), end.z);
                    setAim(end);
                    lookAt = end;
                    if (strike) breath(level, atk, end, t);
                }
            }
            case "breach" -> breach(level, atk, phase, t, tp, away);
            case "world_coil" -> coil(level, atk, phase, t, tp);
            default -> swimIdle(level);
        }
    }

    /** Dives, waits under them while the sea boils, comes up through them and falls back in an arch. */
    private void breach(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 tp, Vec3 away) {
        double sea = still();
        if (phase == EnemyAttackPhase.WINDUP) {
            boolean under = this.getY() < sea - 14;
            steer(new Vec3(under ? tp.x : this.getX() + heading.x * 8, sea - JormungandRules.DIVE_DEPTH, under ? tp.z : this.getZ() + heading.z * 8), 1.4, 14, 0.12);
            return;
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            steer(new Vec3(locked.x, sea - JormungandRules.DIVE_DEPTH, locked.z), 1.2, 24, 0.2);
            boil(level, locked, JormungandRules.BREACH_RADIUS, t);
            return;
        }
        if (phase == EnemyAttackPhase.END_POSE) {
            steer(this.position().add(heading.x * 10, 6, heading.z * 10), 0.8, 9, 0.15);
            return;
        }
        if (t < JormungandRules.BREACH_TURN_TICK) {
            if (t < 6) boil(level, locked, JormungandRules.BREACH_RADIUS, t + 16);
            steer(new Vec3(locked.x, sea + 40, locked.z), JormungandRules.BREACH_SPEED, 40, 0.45);
        } else {
            Vec3 out = lockedFrom.subtract(locked).multiply(1, 0, 1);
            out = out.lengthSqr() > 4 ? out.normalize() : away;
            Vec3 down = locked.add(out.scale(JormungandRules.BREACH_CRASH));
            steer(new Vec3(down.x, sea - 12, down.z), 1.5, 7.5, 0.1);
        }
        Vec3 h = headCentre();
        if (h.y > sea - 8) {
            for (LivingEntity v : victims(level, h, JormungandRules.BREACH_RADIUS)) land(level, atk, v, 1F, h, 100, t < JormungandRules.BREACH_TURN_TICK ? 1.1 : 0.5);
            Vec3 aside = tp.subtract(locked).multiply(1, 0, 1);
            rock(level, h, 5.0, JormungandRules.SHIP_BREACH, (aside.lengthSqr() > 0.01 ? aside.normalize() : away).scale(0.5), 0.16);
        }
    }

    /** Lays itself round the target, draws the ring closed and clenches. Blows on the coils count toward breaking its hold. */
    private void coil(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 tp) {
        if (phase == EnemyAttackPhase.END_POSE) {
            steer(this.position().add(heading.x * 10, 4, heading.z * 10), 0.9, 9, 0.1);
            return;
        }
        boolean strike = phase == EnemyAttackPhase.STRIKE;
        Vec3 c = phase == EnemyAttackPhase.WINDUP ? tp : locked;
        double r = JormungandRules.COIL_RADIUS;
        if (strike && t > JormungandRules.COIL_CLOSE_TICK) {
            double k = Mth.clamp((t - JormungandRules.COIL_CLOSE_TICK) / (double) (JormungandRules.COIL_CLENCH_TICK - JormungandRules.COIL_CLOSE_TICK), 0, 1);
            r = Mth.lerp(k, JormungandRules.COIL_RADIUS, JormungandRules.COIL_TIGHT);
        }
        double bearing = Math.atan2(this.getZ() - c.z, this.getX() - c.x) + Math.min(0.9, 9.0 / r) * orbitDir;
        steer(new Vec3(c.x + Math.cos(bearing) * r, still() - 1.0 + Math.sin(swum * 0.09) * 1.2 - JormungandRules.HEAD_HEIGHT * 0.5, c.z + Math.sin(bearing) * r),
                strike ? JormungandRules.COIL_SPEED : 1.3, strike ? 17 : 12, 0.15);
        if (!strike) return;
        for (LivingEntity v : victims(level, c, JormungandRules.COIL_RADIUS + 6)) {
            if (touching(v, JormungandRules.COIL_TOUCH)) land(level, atk, v, 1F, nearestLink(v.position()), 16, 0.15);
        }
        if (t % 2 == 0) splash(level, new Vec3(this.getX(), still(), this.getZ()), 2.0, 0.6);
        if (t == JormungandRules.COIL_CLENCH_TICK) {
            for (LivingEntity v : victims(level, c.add(0, 1, 0), JormungandRules.COIL_CLENCH_RADIUS)) land(level, atk, v, 3.2F, c, 6, 0.7);
            rock(level, c, JormungandRules.COIL_CLENCH_RADIUS, JormungandRules.SHIP_CLENCH, Vec3.ZERO, 0.2);
            splash(level, new Vec3(c.x, still(), c.z), 8, 2.0);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 3.0F, 0.4F);
        }
    }

    // ---------------------------------------------------------------- strikes

    private Vec3 mouth() {
        return headCentre().add(this.getLookAngle().scale(JormungandRules.MOUTH_FORWARD));
    }

    private List<LivingEntity> victims(ServerLevel level, Vec3 c, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1), e -> {
            if (e == this || !e.isAlive() || e.isSpectator()) return false;
            if (e instanceof Player p ? p.isCreative() : e != this.getTarget()) return false;
            AABB b = e.getBoundingBox();
            double x = Mth.clamp(c.x, b.minX, b.maxX) - c.x, y = Mth.clamp(c.y, b.minY, b.maxY) - c.y, z = Mth.clamp(c.z, b.minZ, b.maxZ) - c.z;
            return x * x + y * y + z * z <= r * r;
        });
    }

    /** One hit of {@code atk}: skipped while rolling, or within {@code again} ticks of its last hit on the same victim. */
    private boolean land(ServerLevel level, EnemyAttack atk, LivingEntity v, float mult, Vec3 from, int again, double lift) {
        Integer last = lastHit.get(v.getUUID());
        if (last != null && this.tickCount - last < again) return false;
        if (v instanceof ServerPlayer sp && DodgeService.isInvulnerable(sp)) return false;
        lastHit.put(v.getUUID(), this.tickCount);
        float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * atk.damage() * mult);
        if (!v.hurt(this.damageSources().mobAttack(this), dmg)) return false;
        v.knockback(atk.knockback(), from.x - v.getX(), from.z - v.getZ());
        if (lift > 0) {
            v.push(0, lift, 0);
            v.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.CRIT, v.getX(), v.getY(0.6), v.getZ(), 10, 0.4, 0.5, 0.4, 0.3);
        if (atk.sounds().impact() != null) {
            SoundEvent s = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(atk.sounds().impact());
            if (s != null) level.playSound(null, v.blockPosition(), s, SoundSource.HOSTILE, 1.4F, 0.8F);
        }
        return true;
    }

    /** What a blow does to ships it finds: planks fly, and the sea heaves under them. */
    private void rock(ServerLevel level, Vec3 at, double r, float damage, Vec3 push, double over) {
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, new AABB(at, at).inflate(r + 14))) {
            Vec3 d = at.subtract(ship.position());
            double yaw = Math.toRadians(ship.getYRot());
            double along = Mth.clamp(-Math.sin(yaw) * d.x + Math.cos(yaw) * d.z, -ship.kind.length * 0.5, ship.kind.length * 0.5);
            Vec3 near = ship.world(0, ship.kind.side * 0.5, along);
            if (near.distanceTo(at) > r + ship.kind.beam * 0.5) continue;
            Integer last = lastHit.get(ship.getUUID());
            if (last != null && this.tickCount - last < 60) continue;
            lastHit.put(ship.getUUID(), this.tickCount);
            ship.shove(push, over);
            ship.hurt(this.damageSources().mobAttack(this), damage);
        }
    }

    /** White water thrown up: {@code force} 1 is the head coming down from a height. */
    private void splash(ServerLevel level, Vec3 at, double r, double force) {
        int n = (int) (14 * r * Math.min(2, 0.4 + force));
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.4, at.z, n, r * 0.5, 0.3, r * 0.5, 0.4 + force * 0.3);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, n / 4, r * 0.4, 0.3, r * 0.4, 0.05 + 0.08 * force);
        level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 2 + force * 2, at.z, n / 2, r * 0.6, 1 + force, r * 0.6, 0);
        if (force > 0.5 && this.tickCount % 3 == 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, (float) Math.min(3, 1 + force), 0.5F);
    }

    /** The sea seethes in a ring over the place it will come up through. */
    private void boil(ServerLevel level, Vec3 c, double r, int t) {
        double y = surface(c.x, c.z);
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI * 2 / 18 + t * 0.2;
            level.sendParticles(ParticleTypes.CLOUD, c.x + Math.cos(a) * r, y + 0.3, c.z + Math.sin(a) * r, 1, 0.2, 0.1, 0.2, 0.01);
        }
        level.sendParticles(ParticleTypes.SPLASH, c.x, y + 0.3, c.z, 30 + t * 2, r * 0.5, 0.1, r * 0.5, 0.3);
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, y - 2, c.z, 24, r * 0.4, 1.5, r * 0.4, 0.4);
    }

    private boolean touching(LivingEntity v, double r) {
        return nearestLink(v.position().add(0, v.getBbHeight() * 0.5, 0)).distanceTo(v.position().add(0, v.getBbHeight() * 0.5, 0)) < r;
    }

    private Vec3 nearestLink(Vec3 p) {
        Vec3 best = headCentre();
        for (Vec3 b : body) if (b != null && b.distanceToSqr(p) < best.distanceToSqr(p)) best = b;
        return best;
    }

    private void lash(ServerLevel level, EnemyAttack atk) {
        for (int i = JormungandRules.LINKS - 12; i <= JormungandRules.LINKS; i++) {
            for (LivingEntity v : victims(level, body[i], JormungandRules.LASH_RADIUS)) land(level, atk, v, 1F, body[i - 4], 100, 0.35);
        }
    }

    private void tailLanded(ServerLevel level) {
        Vec3 a = aim();
        splash(level, a, 7, 2.0);
        for (int i = 0; i < 40; i++) {
            double ang = i * Math.PI * 2 / 40;
            level.sendParticles(ParticleTypes.CLOUD, a.x + Math.cos(ang) * 4, a.y + 0.4, a.z + Math.sin(ang) * 4, 0, Math.cos(ang), 0.12, Math.sin(ang), 0.7);
        }
        Vec3 d = body[JormungandRules.LINKS].subtract(body[JormungandRules.LINKS - 10]).multiply(1, 0, 1);
        rock(level, a, 6.0, JormungandRules.SHIP_TAIL, d.lengthSqr() > 0.01 ? new Vec3(-d.z, 0, d.x).normalize().scale(0.35) : Vec3.ZERO, 0.17);
        level.playSound(null, a.x, a.y, a.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    private void breath(ServerLevel level, EnemyAttack atk, Vec3 end, int t) {
        Vec3 from = mouth();
        Vec3 d = end.subtract(from);
        double len2 = Math.max(1.0E-3, d.lengthSqr());
        for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(4), e -> e != this && e.isAlive())) {
            Vec3 c = v.position().add(0, v.getBbHeight() * 0.5, 0);
            Vec3 on = from.add(d.scale(Mth.clamp(c.subtract(from).dot(d) / len2, 0, 1)));
            if (victims(level, on, JormungandRules.BREATH_RADIUS).contains(v) && land(level, atk, v, 1F, from, 8, 0.0)) venom(v);
        }
        level.sendParticles(Fx.streak(VENOM, 1.8F), end.x, end.y + 0.8, end.z, 10, 1.8, 0.8, 1.8, 0.25);
        level.sendParticles(ParticleTypes.CLOUD, end.x, end.y + 0.4, end.z, 6, 1.4, 0.3, 1.4, 0.08);
        if (t % JormungandRules.POOL_STEP == 0) pools.add(new Pool(end.x, end.z, this.tickCount + JormungandRules.POOL_TICKS));
        if (this.tickCount % 6 == 0) level.playSound(null, end.x, end.y, end.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    private void venom(LivingEntity v) {
        v.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), this);
    }

    /** Venom floats where it fell, rides the swell and burns whoever swims or sails through it. */
    private void tickPools(ServerLevel level) {
        pools.removeIf(p -> this.tickCount >= p.until);
        for (Pool p : pools) {
            if ((this.tickCount + (int) p.x) % 4 != 0) continue;
            double y = surface(p.x, p.z);
            level.sendParticles(Fx.glow(VENOM, 1.7F), p.x, y + 0.25, p.z, 5, JormungandRules.POOL_RADIUS * 0.45, 0.05, JormungandRules.POOL_RADIUS * 0.45, 0.0);
            if (this.tickCount % 12 >= 4) continue;
            for (LivingEntity v : victims(level, new Vec3(p.x, y, p.z), JormungandRules.POOL_RADIUS)) {
                if (v.getY() < y + 1.2) venom(v);
            }
        }
    }

    // ---------------------------------------------------------------- its rage (phase 2)

    private void beginRage(ServerLevel level) {
        pendingStorm = false;
        this.entityData.set(DATA_BOSS_PHASE, 2);
        attackController.startTransition(JormungandRules.RAGE_TICKS);
        refillPoise();
        level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8.0F, 0.6F);
        roar(level, "message.projectzero.jormungand.phase_two");
    }

    private void roar(ServerLevel level, String line) {
        level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.45F);
        level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 6.0F, 0.5F);
        Component text = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(line).withStyle(ChatFormatting.WHITE));
        Vec3 c = home();
        for (ServerPlayer p : level.players()) {
            if (p.position().subtract(c).multiply(1, 0, 1).length() <= JormungandRules.ARENA_RADIUS) p.sendSystemMessage(text);
        }
    }

    private void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    /** Client: water runs off whatever is out of the sea, and foam lies where the body goes through its face. */
    private void clientWater() {
        if (body[0] == null || SeaService.of(this.level()) == null) return;
        Level level = this.level();
        boolean still = isAsleep();
        for (int n = 0; n < (still ? 3 : 16); n++) {
            int i = this.random.nextInt(JormungandRules.LINKS);
            Vec3 b = body[i], old = bodyOld[i];
            double r = 3.6 * JormungandRules.girth(i), top = surface(b.x, b.z);
            double a = this.random.nextDouble() * Math.PI * 2, x = b.x + Math.cos(a) * r, z = b.z + Math.sin(a) * r;
            if (Math.abs(b.y - top) < r) level.addParticle(ParticleTypes.SPLASH, true, x, top + 0.2, z, b.x - old.x, 0.1, b.z - old.z);
            if (!still && b.y > top + r * 0.5) level.addParticle(ParticleTypes.FALLING_WATER, true, x, b.y - r * 0.6, z, 0, 0, 0);
        }
        if (this.isDeadOrDying()) {
            // it goes to foam from the tail forward (the renderer hides the same links)
            int i = Mth.clamp((int) (JormungandRules.LINKS * (1F - this.deathTime / (JormungandRules.DEATH_TICKS * 0.85F))), 0, JormungandRules.LINKS - 1);
            Vec3 b = body[i];
            for (int n = 0; n < 30; n++) {
                double x = b.x + this.random.nextGaussian() * 2.4, y = b.y + this.random.nextGaussian() * 2.4, z = b.z + this.random.nextGaussian() * 2.4;
                level.addParticle(n % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.FALLING_WATER, true, x, y, z, 0, 0.02, 0);
                if (n % 10 == 0) level.addParticle(Fx.glow(n % 20 == 0 ? VENOM : FOAM, 2.2F), true, x, y, z, 0, 0.05, 0);
            }
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= JormungandRules.DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            this.remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- attack framework

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.WINDUP) {
            lastHit.clear();
            struck = false;
            // turn the way the head is already going, so rings and coils never double back on themselves
            LivingEntity t = this.getTarget();
            if (t != null && heading.lengthSqr() > 0.01) {
                Vec3 r = this.position().subtract(t.position());
                orbitDir = r.x * heading.z - r.z * heading.x >= 0 ? 1 : -1;
            }
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            LivingEntity t = this.getTarget();
            locked = t != null ? t.position() : this.position().add(heading.scale(10));
            lockedFrom = this.position();
            setAim(locked);
        }
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return switch (attack.id()) {
            case "tail_fall" -> this.distanceTo(target) < JormungandRules.LASH_REACH;
            // it needs the deep to come up out of, and to lie in
            case "breach", "world_coil" -> deep(target.getX(), target.getZ());
            default -> true;
        };
    }

    /** Every strike here follows the drawn body ({@link #land}), so the framework's own cone never hits. */
    @Override public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) { return false; }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return false; }
    @Override public boolean lockFacingDuringAttack() { return false; }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return bossPhase() >= 2 && attack.minPhase() < 2 ? -JormungandRules.PHASE_TWO_WINDUP_REDUCTION : 0;
    }

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public String debugLabel() { return "Jormungand"; }

    // ---------------------------------------------------------------- reset & saving

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.pendingStorm = false;
        this.pools.clear();
        this.settled = 0;
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
        // no teleport: it swims home and lies down in its ring, so the body never snaps
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null && bossEvent != null) bossEvent.setName(name);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        closeArena();
        Vec3 c = home();
        if (this.level() instanceof ServerLevel level) SeaLeviathanTracker.get(level).markKilled(level, MOB_KEY, Mth.floor(c.x), Mth.floor(c.z));
    }

    @Override
    public void remove(RemovalReason reason) {
        closeArena();
        super.remove(reason);
    }

    private void closeArena() {
        if (this.level() instanceof ServerLevel level) {
            bossEvent.removeAllPlayers();
            BossArenaLockService.unregisterOpenArena(level, this.getUUID());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        tag.putBoolean("Asleep", isAsleep());
        if (homeSet) tag.put("Home", NbtUtils.writeBlockPos(this.entityData.get(DATA_HOME)));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) this.entityData.set(DATA_BOSS_PHASE, Mth.clamp(tag.getInt("BossPhase"), 1, 2));
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        // it swam home and lay down while nobody was there to see
        if (homeSet && this.level() instanceof ServerLevel) {
            this.setHealth(this.getMaxHealth());
            this.entityData.set(DATA_BOSS_PHASE, 1);
            sleepAt(this.entityData.get(DATA_HOME));
        }
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.AQUATIC.name());
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }
}
