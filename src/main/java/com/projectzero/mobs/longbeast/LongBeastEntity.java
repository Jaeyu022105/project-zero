package com.projectzero.mobs.longbeast;

import com.projectzero.anim.BodyTrail;
import com.projectzero.anim.SpringChain;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What every long-bodied beast of ours shares: the head goes where it is steered, through water and rock alike, and the
 * body lies along the way the head went ({@link BodyTrail}). A subclass gives the {@link LongShape}, says where to swim
 * between attacks and where to steer during them, and lands the blows with {@link #land}.
 */
public abstract class LongBeastEntity extends Monster implements EnemyAttackMob, BossHitPart.Owner {
    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(LongBeastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(LongBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(LongBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(LongBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM =
            SynchedEntityData.defineId(LongBeastEntity.class, EntityDataSerializers.VECTOR3);
    /** Drawn and measured this many times its {@link LongShape}. */
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(LongBeastEntity.class, EntityDataSerializers.FLOAT);

    public final LongShape shape;
    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    protected final BossHitPart<?>[] parts;
    private final int snout;

    // ---- body, both sides. The last entry is the root of the tail.
    private final double[] linkDistance, scaledDistance;
    private final BodyTrail trail;
    protected final Vec3[] body, bodyOld;

    // ---- secondary motion read by the renderer
    private final SpringChain.Links swayYaw = new SpringChain.Links(5, 0.30F, 0.36F, 50F);
    private final SpringChain.Links swayPitch = new SpringChain.Links(5, 0.30F, 0.36F, 45F);
    private float jawOpen, jawOpenOld, anger, angerOld;
    private double lastSpeed;

    // ---- server swimming
    protected Vec3 heading = Vec3.ZERO;
    protected double speed = 0;
    /** Blocks swum since it came to be: carries it up and down in humps. */
    protected double swum = 0;
    protected int orbitDir = 1;
    protected @Nullable Vec3 lookAt;

    // ---- server fight
    protected BlockPos home = BlockPos.ZERO;
    protected boolean homeSet = false;
    protected Vec3 locked = Vec3.ZERO, lockedFrom = Vec3.ZERO;
    private boolean fromBody = false;
    private final Map<UUID, Integer> lastHit = new HashMap<>();

    protected LongBeastEntity(EntityType<? extends Monster> type, Level level, LongShape shape, int xp) {
        super(type, level);
        this.shape = shape;
        this.xpReward = xp;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.linkDistance = shape.distances();
        this.scaledDistance = linkDistance.clone();
        this.trail = new BodyTrail(linkDistance[shape.links()] + 6.0);
        this.body = new Vec3[shape.links() + 1];
        this.bodyOld = new Vec3[shape.links() + 1];
        this.snout = (shape.links() + 1) / 2;
        this.parts = new BossHitPart<?>[snout + 1];
        for (int i = 0; i < snout; i++) {
            float size = Math.max(1.2F, shape.linkHitbox() * shape.girth(i * 2)) * hitboxScale();
            parts[i] = new BossHitPart<>(this, "body" + i, size, size, 1F);
        }
        float s = shape.headHeight() * 0.7F * hitboxScale();
        parts[snout] = new BossHitPart<>(this, "snout", s, s, 1F);
        this.setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    /** Parts keep the size they are made with; a smaller kind of the same beast says so here. Called while constructing. */
    protected float hitboxScale() {
        return 1F;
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
        builder.define(DATA_SIZE, 1F);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, this::hunts));
    }

    /** Whether it goes after this player by itself. */
    protected boolean hunts(LivingEntity player) {
        return true;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        setHome(this.blockPosition());
        return res;
    }

    protected void setHome(BlockPos pos) {
        this.home = pos.immutable();
        this.homeSet = true;
    }

    protected Vec3 homeCentre() {
        return Vec3.atBottomCenterOf(home);
    }

    // ---------------------------------------------------------------- what such a beast is not

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean isPushedByFluid(FluidType type) { return false; }
    @Override public boolean canDrownInFluidType(FluidType type) { return false; }
    @Override public boolean removeWhenFarAway(double distSq) { return false; }
    @Override protected float getSoundVolume() { return 3.0F; }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController != null && attackController.phase() == EnemyAttackPhase.TRANSITION && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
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
        fromBody = part != parts[snout];
        try {
            return this.hurt(source, amount * part.damageMult);
        } finally {
            fromBody = false;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount * (fromBody ? bodyMultiplier() : headMultiplier()));
    }

    protected float headMultiplier() {
        return PoiseService.isStaggered(this) ? 1.7F : 1.3F;
    }

    protected float bodyMultiplier() {
        return 1F;
    }

    // ---------------------------------------------------------------- body

    public float bodySize() {
        return this.entityData.get(DATA_SIZE);
    }

    protected void setBodySize(float size) {
        this.entityData.set(DATA_SIZE, size);
    }

    private double headMiddle() {
        return shape.headHeight() * 0.5 * bodySize();
    }

    public Vec3 headCentre() {
        return this.position().add(0, headMiddle(), 0);
    }

    public Vec3 headCentre(float partial) {
        return this.getPosition(partial).add(0, headMiddle(), 0);
    }

    protected Vec3 mouth() {
        return headCentre().add(this.getLookAngle().scale(shape.mouthForward() * bodySize()));
    }

    /** Middle of link {@code i} between ticks; index {@code shape.links()} is the root of the tail. */
    public Vec3 link(int i, float partial) {
        if (body[i] == null) return headCentre(partial);
        return bodyOld[i].lerp(body[i], partial);
    }

    public Vec3 aim() {
        Vector3f v = this.entityData.get(DATA_AIM);
        return new Vec3(v.x, v.y, v.z);
    }

    protected void setAim(Vec3 v) {
        this.entityData.set(DATA_AIM, new Vector3f((float) v.x, (float) v.y, (float) v.z));
    }

    public float swayYaw(int i, float partial) { return swayYaw.get(i, partial); }
    public float swayPitch(int i, float partial) { return swayPitch.get(i, partial); }
    public float jawOpen(float partial) { return Mth.lerp(partial, jawOpenOld, jawOpen); }
    /** How bright whatever glows on it burns: 0 dead to 1 enraged. */
    public float anger(float partial) { return Mth.lerp(partial, angerOld, anger); }
    public double swimSpeed() { return lastSpeed; }

    /** Whether the jaw hangs open right now. */
    protected abstract boolean jawWantsOpen(String attack, EnemyAttackPhase phase, int tick);

    /** How far the body waves about its path, blocks at the tail. */
    protected double waver() {
        return 0.6;
    }

    private void tickBody() {
        Vec3 head = headCentre();
        Vec3 nose = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 back = heading.lengthSqr() > 0.01 ? heading.scale(-1) : new Vec3(-nose.x, 0.05, -nose.z);
        boolean fresh = trail.isEmpty();
        trail.push(head, back);
        System.arraycopy(body, 0, bodyOld, 0, body.length);
        float size = bodySize();
        for (int i = 0; i < linkDistance.length; i++) scaledDistance[i] = linkDistance[i] * size;
        trail.sample(scaledDistance, body);
        layLinks(head, nose);
        if (fresh) System.arraycopy(body, 0, bodyOld, 0, body.length);
        for (int i = 0; i < parts.length; i++) {
            Vec3 c = i == snout ? head.add(nose.scale(shape.mouthForward() * size)) : body[Math.min(i * 2, shape.links())];
            parts[i].place(c.x, c.y - parts[i].getBbHeight() * 0.5, c.z);
            if (fresh) parts[i].snapOld();
        }
    }

    /** Every link its own distance behind the last, no joint bent too far, with a slow life running down the body. */
    private void layLinks(Vec3 head, Vec3 nose) {
        double age = this.level().getGameTime(), waver = this.isDeadOrDying() ? 0 : waver();
        Vec3 ahead = head, rawAhead = head, run = nose.scale(-1);
        for (int i = 0; i < body.length; i++) {
            Vec3 raw = body[i], dir = rawAhead.subtract(raw);
            double h = Math.max(1.0E-4, Math.hypot(dir.x, dir.z)), amp = waver * (0.2 + 0.8 * i / shape.links());
            double up = Math.sin(age * 0.06 - i * 0.30) * amp, side = Math.sin(age * 0.05 - i * 0.24 + 1.3) * amp;
            Vec3 d = raw.add(-dir.z / h * side, up, dir.x / h * side).subtract(ahead);
            double gap = i == 0 ? scaledDistance[0] : scaledDistance[i] - scaledDistance[i - 1], len = d.length();
            if (len > 1.0E-4) run = bend(run, d.scale(1 / len), shape.linkBend());
            body[i] = ahead = ahead.add(run.scale(gap));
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

    private void tickMotion() {
        swayYaw.tick(Mth.wrapDegrees(this.getYRot() - this.yRotO) * 5F);
        swayPitch.tick((this.getXRot() - this.xRotO) * 5F);
        lastSpeed = this.position().distanceTo(new Vec3(this.xo, this.yo, this.zo));
        boolean open = jawWantsOpen(syncedAttackId(), syncedAttackPhase(), syncedPhaseTick());
        jawOpenOld = jawOpen;
        jawOpen = Mth.lerp(open ? 0.28F : 0.35F, jawOpen, open || this.isDeadOrDying() ? 1F : 0F);
        angerOld = anger;
        anger = Mth.lerp(0.05F, anger, this.isDeadOrDying() ? 0F : bossPhase() >= 2 ? 1F : 0.4F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        for (Vec3 v : body) if (v != null) box = box.minmax(new AABB(v, v));
        return box.inflate(8.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 240.0 * 240.0;
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level) {
            if (this.isDeadOrDying()) dying(level);
            else {
                if (!homeSet) setHome(this.blockPosition());
                lookAt = null;
                tickBeast(level);
            }
            applySwim(level);
        }
        tickBody();
        if (this.level().isClientSide()) {
            tickMotion();
            clientEffects();
        }
    }

    /** One server tick of its life: call {@link #tickAttacks} in it. */
    protected abstract void tickBeast(ServerLevel level);

    /** Runs the attack framework and hands the head to whichever of the subclass's steering methods fits. */
    protected void tickAttacks(ServerLevel level) {
        attackController.tick();
        EnemyAttack atk = attackController.currentAttack();
        int t = attackController.phaseTick();
        switch (attackController.phase()) {
            case TRANSITION -> rage(level, t);
            case STAGGER -> stunned(level);
            case IDLE -> between(level);
            default -> {
                if (atk != null) act(level, atk, attackController.phase(), t);
            }
        }
    }

    protected abstract void between(ServerLevel level);
    protected abstract void act(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t);

    protected void rage(ServerLevel level, int t) {
        between(level);
    }

    protected void stunned(ServerLevel level) {
        steer(this.position().add(heading.x * 5, -0.4, heading.z * 5), 0.08, 8, 0.2);
    }

    protected void dying(ServerLevel level) {
        steer(this.position().add(heading.x * 8, -3, heading.z * 8), 0.2, 4, 0.06);
    }

    protected void clientEffects() {}

    // ---------------------------------------------------------------- moving

    /** Turns the heading toward {@code dest} by at most {@code maxDeg}, never tighter than its body allows, and eases the speed. */
    protected void steer(Vec3 dest, double wantSpeed, double maxDeg, double ease) {
        if (heading.lengthSqr() < 0.01) heading = Vec3.directionFromRotation(0, this.getYRot());
        speed += (wantSpeed - speed) * ease;
        Vec3 to = dest.subtract(this.position());
        if (to.lengthSqr() < 0.04) return;
        Vec3 want = to.normalize();
        double dot = Mth.clamp(heading.dot(want), -1, 1), angle = Math.acos(dot);
        double max = Math.min(Math.toRadians(maxDeg), Math.max(Math.toRadians(1.2), speed / (shape.turnRadius() * bodySize())));
        if (angle <= max) {
            heading = want;
            return;
        }
        Vec3 ortho = want.subtract(heading.scale(dot));
        if (ortho.lengthSqr() < 1.0E-5) ortho = new Vec3(-heading.z, 0.2, heading.x);   // dead astern: pick a side
        heading = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max))).normalize();
    }

    private void applySwim(ServerLevel level) {
        if (heading.lengthSqr() < 0.01) return;
        Vec3 p = this.position(), v = heading.scale(speed);
        swum += speed;
        this.setDeltaMovement(v);
        this.hasImpulse = true;
        double top = waterAt(p.x, p.z), at = p.y + headMiddle();
        if (top > -999 && (at - top) * (at + v.y - top) <= 0 && speed > 0.25) splash(level, new Vec3(p.x, top, p.z), 2.6 * bodySize(), speed);
        Vec3 look = heading;
        if (lookAt != null) {
            Vec3 to = lookAt.subtract(headCentre()).normalize();
            double dot = Mth.clamp(heading.dot(to), -1, 1), max = Math.toRadians(65);
            if (Math.acos(dot) <= max) look = to;
            else {
                Vec3 ortho = to.subtract(heading.scale(dot));
                if (ortho.lengthSqr() > 1.0E-5) look = heading.scale(Math.cos(max)).add(ortho.normalize().scale(Math.sin(max)));
            }
        }
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Math.asin(Mth.clamp(look.y, -1, 1)) * Mth.RAD_TO_DEG);
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 16F));
        this.setXRot(Mth.approachDegrees(this.getXRot(), pitch, 13F));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    /** The face of the sea at x, z; far below the world where there is none. */
    protected double waterAt(double x, double z) {
        SeaService.Sea sea = SeaService.of(this.level());
        return sea == null ? this.level().getSeaLevel() : sea.surface(x, z);
    }

    // ---------------------------------------------------------------- strikes

    protected List<LivingEntity> victims(ServerLevel level, Vec3 c, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1), e -> {
            if (e == this || !e.isAlive() || e.isSpectator()) return false;
            if (e instanceof Player p ? p.isCreative() : e != this.getTarget()) return false;
            AABB b = e.getBoundingBox();
            double x = Mth.clamp(c.x, b.minX, b.maxX) - c.x, y = Mth.clamp(c.y, b.minY, b.maxY) - c.y, z = Mth.clamp(c.z, b.minZ, b.maxZ) - c.z;
            return x * x + y * y + z * z <= r * r;
        });
    }

    /** One hit of {@code atk}: skipped while rolling, or within {@code again} ticks of its last hit on the same victim. */
    protected boolean land(ServerLevel level, EnemyAttack atk, LivingEntity v, float mult, Vec3 from, int again, double lift) {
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
            SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(atk.sounds().impact());
            if (s != null) level.playSound(null, v.blockPosition(), s, SoundSource.HOSTILE, 1.4F, 0.8F);
        }
        onAttackHit(atk, v);
        return true;
    }

    /** What a blow does to boats and ships near it. */
    protected void rock(ServerLevel level, Vec3 at, double r, float damage) {
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, new AABB(at, at).inflate(r + 4))) {
            Integer last = lastHit.get(ship.getUUID());
            if (last != null && this.tickCount - last < 60) continue;
            lastHit.put(ship.getUUID(), this.tickCount);
            Vec3 away = ship.position().subtract(at).multiply(1, 0, 1);
            ship.shove(away.lengthSqr() > 0.01 ? away.normalize().scale(0.5) : Vec3.ZERO, 0.12);
            ship.hurt(this.damageSources().mobAttack(this), damage);
        }
        for (Boat boat : level.getEntitiesOfClass(Boat.class, new AABB(at, at).inflate(r))) boat.hurt(this.damageSources().mobAttack(this), damage);
    }

    protected void splash(ServerLevel level, Vec3 at, double r, double force) {
        int n = (int) (14 * r * Math.min(2, 0.4 + force));
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.4, at.z, n, r * 0.5, 0.3, r * 0.5, 0.4 + force * 0.3);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, n / 4, r * 0.4, 0.3, r * 0.4, 0.05 + 0.08 * force);
        level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 2 + force * 2, at.z, n / 2, r * 0.6, 1 + force, r * 0.6, 0);
        if (force > 0.5 && this.tickCount % 3 == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, (float) Math.min(3, 1 + force), 0.5F);
        }
    }

    protected Vec3 nearestLink(Vec3 p) {
        Vec3 best = headCentre();
        for (Vec3 b : body) if (b != null && b.distanceToSqr(p) < best.distanceToSqr(p)) best = b;
        return best;
    }

    protected boolean inWater(double x, double y, double z) {
        return this.level().getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    protected void refillPoise() {
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
    }

    /** A [System] line to everyone within {@code radius} of {@code c}. */
    protected void tell(ServerLevel level, Vec3 c, double radius, String key) {
        Component text = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable(key).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : level.players()) {
            if (p.position().subtract(c).multiply(1, 0, 1).length() <= radius) p.sendSystemMessage(text);
        }
    }

    // ---------------------------------------------------------------- death

    protected abstract int deathTicks();

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= deathTicks() && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    /** Links still to be seen while it falls apart from the tail forward. */
    public int shownLinks(float partial) {
        if (!this.isDeadOrDying()) return shape.links();
        return Mth.clamp((int) (shape.links() * (1F - (this.deathTime + partial) / (deathTicks() * 0.85F))), 0, shape.links());
    }

    public boolean headShown() {
        return this.deathTime < deathTicks() * 0.9F;
    }

    // ---------------------------------------------------------------- attack framework

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        LivingEntity t = this.getTarget();
        if (phase == EnemyAttackPhase.WINDUP) {
            lastHit.clear();
            // turn the way the head is already going, so rings and coils never double back on themselves
            if (t != null && heading.lengthSqr() > 0.01) {
                Vec3 r = this.position().subtract(t.position());
                orbitDir = r.x * heading.z - r.z * heading.x >= 0 ? 1 : -1;
            }
        }
        if (phase == EnemyAttackPhase.SIGNAL) {
            locked = t != null ? t.position() : this.position().add(heading.scale(10));
            lockedFrom = this.position();
            setAim(locked);
        }
    }

    /** Every strike follows the drawn body ({@link #land}), so the framework's own cone never hits. */
    @Override public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) { return false; }
    @Override public boolean applyLungeDuringAttack(EnemyAttack attack) { return false; }
    @Override public boolean lockFacingDuringAttack() { return false; }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int t) { this.entityData.set(DATA_PHASE_TICK, t); }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    protected void setBossPhase(int phase) { this.entityData.set(DATA_BOSS_PHASE, phase); }

    // ---------------------------------------------------------------- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        tag.putFloat("BodySize", bodySize());
        if (homeSet) tag.put("Home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) setBossPhase(Mth.clamp(tag.getInt("BossPhase"), 1, 3));
        if (tag.contains("BodySize")) setBodySize(tag.getFloat("BodySize"));
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
    }
}
