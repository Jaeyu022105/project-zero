package com.projectzero.giants.titan;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.stamina.StaminaService;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.giants.GiantBoulderEntity;
import com.projectzero.giants.GiantRules;
import com.projectzero.mobs.boss.BossHitPart;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kronos, the chained titan (DESIGN-DOCUMENT §36u): buried to the hips, as tall as a tower, and far too thick-skinned to be
 * beaten from the ground. His hands are the way up. A climber holds on to him, crawls over him and pays for it in stamina;
 * three golden seals keep him bound to his pain, on both shoulders and on the nape, and only when all three are broken does
 * the brow stand open. He sweeps, he pounds, he makes the hours go round; and he shakes and swats at whoever hangs on him.
 */
public class TitanEntity extends DenBossEntity {
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.VECTOR3);
    /** Which hand: 1 left, -1 right. */
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEALS = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.INT);
    /** Whoever hangs on him: id, bone and the place on it. */
    private static final EntityDataAccessor<CompoundTag> CLIMBERS = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.COMPOUND_TAG);

    public static final int DYING = 90, SEAL_COUNT = 3, ALL_SEALS = 7;

    /** A climber's hold, in the bone's own space. */
    private static final class Grip {
        int bone;
        final Vector3f at = new Vector3f(), drawn = new Vector3f();
        Vector3f out = new Vector3f(0, 1, 0);
        final Vector3f wall = new Vector3f();     // the way out of the last upright face
        float ahead, left;
        boolean leap, fresh = true;
        int held;
    }

    private final float[] pose = new float[TitanRig.SIZE], poseO = new float[TitanRig.SIZE];
    private Matrix4f[] bones;
    private boolean posed;
    private final Map<Integer, Grip> grips = new HashMap<>();
    private final float[] sealHealth = {GiantRules.SEAL_HEALTH, GiantRules.SEAL_HEALTH, GiantRules.SEAL_HEALTH};
    private final TitanPart[] parts;
    private final Map<UUID, Long> swept = new HashMap<>();
    private int alone;

    public TitanEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, "kronos", GiantRules.TITAN_XP, BossEvent.BossBarColor.YELLOW);
        parts = new TitanPart[]{
                new TitanPart(this, "hips", 11, 6, true), new TitanPart(this, "chest", 13, 10, false), new TitanPart(this, "head", 7, 7.4F, false),
                new TitanPart(this, "upper_l", 6, 7, false), new TitanPart(this, "fore_l", 5.6F, 6, false), new TitanPart(this, "wrist_l", 5, 4.4F, false), new TitanPart(this, "hand_l", 5.4F, 3.6F, false),
                new TitanPart(this, "upper_r", 6, 7, false), new TitanPart(this, "fore_r", 5.6F, 6, false), new TitanPart(this, "wrist_r", 5, 4.4F, false), new TitanPart(this, "hand_r", 5.4F, 3.6F, false),
                new TitanPart(this, "seal_l", 3, 2.4F, false), new TitanPart(this, "seal_r", 3, 2.4F, false), new TitanPart(this, "seal_nape", 3.4F, 3, false), new TitanPart(this, "brow", 3.6F, 2.6F, false)};
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        setNoGravity(true);
        getPersistentData().putString("pz_boss_kind", com.projectzero.combat.BossAffinity.Kind.CONSTRUCT.name());
        noCulling = true;
        setPersistenceRequired();
        goals(pose);
        bones = TitanRig.solve(pose);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(GiantRules.TITAN_HEALTH, GiantRules.TITAN_ATTACK, 0, GiantRules.TITAN_ARMOR).add(Attributes.FOLLOW_RANGE, GiantRules.TITAN_FORGET);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ASLEEP, true);
        builder.define(TURN, 0F);
        builder.define(AIM, new Vector3f(0, 0, 18));
        builder.define(SIDE, 1);
        builder.define(SEALS, ALL_SEALS);
        builder.define(CLIMBERS, new CompoundTag());
    }

    public boolean asleep() { return entityData.get(ASLEEP); }
    public boolean seal(int i) { return (entityData.get(SEALS) >> i & 1) != 0; }
    public boolean open() { return entityData.get(SEALS) == 0; }
    private EnemyAttackPhase phase() { return syncedAttackPhase(); }
    private String doing() { return syncedAttackId() == null ? "" : syncedAttackId(); }

    // ---------------------------------------------------------------- a body that stays where it is

    @Override protected void registerGoals() {}
    @Override protected boolean leavesBody() { return false; }
    @Override protected boolean resting() { return asleep(); }
    @Override protected boolean canFightNow() { return !asleep() && super.canFightNow(); }
    @Override protected boolean isImmobile() { return true; }
    @Override public void travel(Vec3 input) { setDeltaMovement(Vec3.ZERO); }
    @Override public void push(double x, double y, double z) {}
    @Override public void push(Entity e) {}
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean canBeSeenAsEnemy() { return !asleep() && super.canBeSeenAsEnemy(); }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean isInWall() { return false; }
    @Override public boolean lockFacingDuringAttack() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 256 * 256; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(24, 8, 24); }
    @Override protected SoundEvent roar() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DEEPSLATE_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override protected @Nullable SoundEvent getAmbientSound() { return asleep() ? null : SoundEvents.WARDEN_AMBIENT; }
    @Override public float getVoicePitch() { return 0.4F; }
    @Override protected float getSoundVolume() { return 5F; }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        for (int i = 0; i < parts.length; i++) parts[i].setId(packet.getId() + i + 1);
    }

    // ---------------------------------------------------------------- pose

    /** Bones between two ticks, for drawing and for riders. */
    public Matrix4f[] bones(float partial) {
        float[] p = new float[TitanRig.SIZE];
        for (int i = 0; i < p.length; i++) p[i] = Mth.lerp(partial, poseO[i], pose[i]);
        return TitanRig.solve(p);
    }

    public float turn(float partial) { return Mth.rotLerp(partial, poseO[TitanRig.YAW], pose[TitanRig.YAW]); }

    private Vec3 world(Vector3f p) {
        float yaw = pose[TitanRig.YAW] * Mth.DEG_TO_RAD, s = Mth.sin(yaw), c = Mth.cos(yaw);
        return new Vec3(getX() + p.x * c - p.z * s, getY() + p.y, getZ() + p.x * s + p.z * c);
    }

    private Vector3f body(Vec3 w) {
        float yaw = pose[TitanRig.YAW] * Mth.DEG_TO_RAD, s = Mth.sin(yaw), c = Mth.cos(yaw);
        double x = w.x - getX(), z = w.z - getZ();
        return new Vector3f((float) (x * c + z * s), (float) (w.y - getY()), (float) (-x * s + z * c));
    }

    private Vec3 turned(Vector3f d) {
        float yaw = pose[TitanRig.YAW] * Mth.DEG_TO_RAD, s = Mth.sin(yaw), c = Mth.cos(yaw);
        return new Vec3(d.x * c - d.z * s, d.y, d.x * s + d.z * c);
    }

    private static void hand(float[] g, int side, float x, float y, float z, float flat) {
        int i = side > 0 ? TitanRig.LX : TitanRig.RX;
        g[i] = x;
        g[i + 1] = y;
        g[i + 2] = z;
        g[i + 3] = flat;
    }

    /** Lays a palm on a place: the wrist stays a palm's length nearer to him. */
    private static void palm(float[] g, int side, Vector3f at, float above) {
        float far = Math.max(1, Mth.sqrt(at.x * at.x + at.z * at.z)), k = Math.max(8.5F, far - 2.6F) / far;
        hand(g, side, at.x * k, at.y + above, at.z * k, 1);
    }

    /** What the body is trying to do right now; {@link #settlePose} goes there. Returns how fast. */
    private float goals(float[] g) {
        float t = tickCount, breath = Mth.sin(t * 0.045F);
        java.util.Arrays.fill(g, 1, g.length, 0F);
        if (isDeadOrDying()) {
            float k = Mth.clamp(deathTime / 45F, 0, 1);
            g[TitanRig.LEAN] = 0.15F + 0.75F * k;
            g[TitanRig.HEAD_PITCH] = 0.9F * k;
            g[TitanRig.SINK] = -14F * Mth.clamp((deathTime - 40) / 50F, 0, 1);
            hand(g, 1, 9.5F, 1.4F + g[TitanRig.SINK], 13, 1);
            hand(g, -1, -9.5F, 1.4F + g[TitanRig.SINK], 13, 1);
            return 0.1F;
        }
        if (asleep()) {
            g[TitanRig.LEAN] = 0.42F + 0.015F * breath;
            g[TitanRig.HEAD_PITCH] = 0.75F;
            hand(g, 1, 10, 1.3F, 12.5F, 1);
            hand(g, -1, -10, 1.3F, 12.5F, 1);
            return 0.06F;
        }
        Vector3f aim = entityData.get(AIM);
        int side = entityData.get(SIDE);
        float toward = (float) Mth.atan2(aim.x, Math.max(2, aim.z));
        g[TitanRig.LEAN] = 0.14F + 0.02F * breath;
        g[TitanRig.TWIST] = toward * 0.25F;
        g[TitanRig.HEAD_YAW] = Mth.clamp(toward * 0.6F, -0.7F, 0.7F);
        g[TitanRig.HEAD_PITCH] = 0.35F;
        hand(g, 1, 13, 8 + 0.6F * breath, 10, 0.2F);
        hand(g, -1, -13, 8 - 0.6F * breath, 10, 0.2F);
        EnemyAttackPhase phase = phase();
        int pt = syncedPhaseTick();
        if (phase == EnemyAttackPhase.STAGGER) {
            g[TitanRig.LEAN] = 0.55F;
            g[TitanRig.HEAD_PITCH] = 0.8F;
            hand(g, 1, 10, 1.3F, 14, 1);
            hand(g, -1, -10, 1.3F, 14, 1);
            return 0.12F;
        }
        if (phase == EnemyAttackPhase.TRANSITION) {
            g[TitanRig.LEAN] = -0.18F;
            g[TitanRig.HEAD_PITCH] = -0.5F;
            hand(g, 1, 17, 17, 4, 0);
            hand(g, -1, -17, 17, 4, 0);
            g[TitanRig.TWIST] = Mth.sin(t * 0.9F) * 0.06F;
            return 0.12F;
        }
        boolean ready = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean blow = phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE;
        if (!ready && !blow) return 0.09F;
        int since = phase == EnemyAttackPhase.END_POSE ? pt + 4 : pt;
        switch (doing()) {
            case "palm_slam" -> {
                palm(g, side, aim, ready ? 16 : 1.3F);
                g[TitanRig.LEAN] = ready ? 0F : 0.4F;
                g[TitanRig.TWIST] = toward * 0.35F - (ready ? side * 0.15F : 0);
                return ready ? 0.14F : 0.42F;
            }
            case "both_palms" -> {
                hand(g, 1, 8, ready ? 27 : 1.3F, ready ? 6 : 14, ready ? 0 : 1);
                hand(g, -1, -8, ready ? 27 : 1.3F, ready ? 6 : 14, ready ? 0 : 1);
                g[TitanRig.LEAN] = ready ? -0.16F : 0.45F;
                g[TitanRig.TWIST] = 0;
                return ready ? 0.13F : 0.42F;
            }
            case "arm_sweep" -> {
                float a = ready ? 1.75F : Mth.lerp(Mth.clamp(since / 22F, 0, 1), 1.75F, -1.0F);
                float r = 16.5F;
                hand(g, side, side * Mth.sin(a) * r, 1.6F, Mth.cos(a) * r, 0.75F);
                g[TitanRig.LEAN] = 0.36F;
                g[TitanRig.TWIST] = side * (ready ? 0.45F : Mth.lerp(Mth.clamp(since / 22F, 0, 1), 0.45F, -0.45F));
                return ready ? 0.13F : 0.5F;
            }
            case "swat" -> {
                Vector3f from = new Vector3f(aim.x, 0, aim.z);
                if (from.lengthSquared() < 1) from.set(0, 0, 1);
                from.normalize().mul(ready ? 11 : 1.5F);
                Vector3f at = new Vector3f(aim).add(from);
                hand(g, side, at.x + side * 2, at.y + (ready ? 3 : 0), at.z, 0);
                return ready ? 0.15F : 0.45F;
            }
            case "shake" -> {
                if (ready) {
                    g[TitanRig.LEAN] = 0.5F;
                    hand(g, 1, 9, 6, 13, 0);
                    hand(g, -1, -9, 6, 13, 0);
                    return 0.12F;
                }
                g[TitanRig.LEAN] = 0.1F + 0.1F * Mth.sin(since * 0.55F);
                g[TitanRig.TWIST] = 0.42F * Mth.sin(since * 0.42F);
                g[TitanRig.SWAY] = 0.13F * Mth.cos(since * 0.42F);
                hand(g, 1, 17, 12, 5, 0);
                hand(g, -1, -17, 12, 5, 0);
                return 0.5F;
            }
            case "stone_rain" -> {
                hand(g, 1, ready ? 8 : 9, ready ? 2 : 27, ready ? 14 : 7, ready ? 0.6F : 0);
                hand(g, -1, ready ? -8 : -9, ready ? 2 : 27, ready ? 14 : 7, ready ? 0.6F : 0);
                g[TitanRig.LEAN] = ready ? 0.5F : -0.1F;
                return ready ? 0.12F : 0.3F;
            }
            case "still_hour" -> {
                hand(g, 1, 18, 21, 6, 0);
                hand(g, -1, -18, 21, 6, 0);
                g[TitanRig.LEAN] = -0.1F;
                g[TitanRig.HEAD_PITCH] = -0.35F;
                return 0.13F;
            }
            default -> { return 0.09F; }
        }
    }

    private void settlePose() {
        float[] g = new float[TitanRig.SIZE];
        float rate = goals(g);
        g[TitanRig.YAW] = entityData.get(TURN);
        System.arraycopy(pose, 0, poseO, 0, pose.length);
        for (int i = 1; i < pose.length; i++) pose[i] = posed ? pose[i] + (g[i] - pose[i]) * rate : g[i];
        pose[TitanRig.YAW] = posed ? Mth.approachDegrees(pose[TitanRig.YAW], g[TitanRig.YAW], 3F) : g[TitanRig.YAW];
        if (!posed) System.arraycopy(pose, 0, poseO, 0, pose.length);
        posed = true;
        bones = TitanRig.solve(pose);
        placeParts();
    }

    private void placeParts() {
        place(0, new Vector3f(0, 3 + pose[TitanRig.SINK], 0));
        place(1, TitanRig.at(bones, TitanRig.TORSO, 0, 30, 0));
        place(2, TitanRig.at(bones, TitanRig.HEAD, 0, 9, 1));
        for (int s = 0; s < 2; s++) {
            int bone = s == 0 ? TitanRig.UPPER_L : TitanRig.UPPER_R, at = 3 + s * 4;
            place(at, TitanRig.at(bones, bone, 0, -11, 0));
            place(at + 1, TitanRig.at(bones, bone + 1, 0, -5, 0));
            place(at + 2, TitanRig.at(bones, bone + 1, 0, -20, 0));
            place(at + 3, TitanRig.at(bones, bone + 2, 0, -8, 0));
        }
        for (int i = 0; i < 4; i++) place(11 + i, TitanRig.spot(bones, i));
    }

    private void place(int i, Vector3f middle) {
        Vec3 w = world(middle);
        parts[i].place(w.x, w.y - parts[i].getBbHeight() / 2, w.z);
        if (tickCount < 3) parts[i].snapOld();
    }

    /** Where a hand's palm is. */
    private Vector3f palmAt(int side) { return TitanRig.at(bones, side > 0 ? TitanRig.HAND_L : TitanRig.HAND_R, 0, -7, 0); }

    // ---------------------------------------------------------------- every tick

    @Override
    public void tick() {
        super.tick();
        float yaw = entityData.get(TURN);
        setYRot(yaw);
        yBodyRot = yHeadRot = yBodyRotO = yHeadRotO = yRotO = yaw;
        settlePose();
        if (level().isClientSide) readGrips();
        else if (level() instanceof ServerLevel sl) climb(sl);
    }

    @Override
    protected void restTick(ServerLevel level) {
        if (tickCount % 90 == 0) level.playSound(null, getX(), getY() + 12, getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 4F, 0.4F);
        if (tickCount % 10 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive() || p.isShiftKeyDown()) continue;
            if (p.distanceToSqr(this) < GiantRules.TITAN_WAKE * GiantRules.TITAN_WAKE && Math.abs(p.getY() - getY()) < 26 || p.getVehicle() == this) {
                wake(p);
                return;
            }
        }
    }

    public void wake(@Nullable LivingEntity by) {
        if (!asleep() || !(level() instanceof ServerLevel sl)) return;
        entityData.set(ASLEEP, false);
        alone = 0;
        attackController.startTransition(50);
        if (by != null) setTarget(by);
        sl.playSound(null, getX(), getY() + 14, getZ(), roar(), SoundSource.HOSTILE, 6F, 0.4F);
        GroundRipple.send(sl, position(), 24);
        rubble(sl, new Vector3f(0, 14, 4), 200, 7);
        for (ServerPlayer p : fighters(sl)) p.displayClientMessage(Component.translatable("message.projectzero.kronos.wake"), false);
    }

    /** Back to sleep, whole. */
    public void settle() {
        ejectPassengers();
        resetFight();
        java.util.Arrays.fill(sealHealth, GiantRules.SEAL_HEALTH);
        entityData.set(SEALS, ALL_SEALS);
        entityData.set(ASLEEP, true);
    }

    private void rubble(ServerLevel level, Vector3f at, int n, double spread) {
        Vec3 w = world(at);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), w.x, w.y, w.z, n, spread, spread * 0.6, spread, 0.1);
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (tickCount % 10 == 0) choose(level);
        LivingEntity t = getTarget();
        alone = t == null ? alone + 1 : 0;
        if (alone > 200) {
            settle();
            return;
        }
        String id = doing();
        EnemyAttackPhase phase = phase();
        boolean fixed = phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE || phase == EnemyAttackPhase.STAGGER;
        if (t != null && !fixed) {
            Vector3f to = body(t.position());
            float off = (float) Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG;
            if (Math.abs(off) > 12 && !attackController.isAttacking()) entityData.set(TURN, Mth.wrapDegrees(entityData.get(TURN) + Mth.clamp(off, -1.1F, 1.1F)));
            if (!id.equals("swat")) aimAt(to);
        }
        int pt = syncedPhaseTick();
        if (id.equals("swat") && phase == EnemyAttackPhase.WINDUP) aimAtClimber(level);
        if (id.equals("arm_sweep") && (phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE && pt < 20)) sweep(level);
        if (id.equals("shake") && phase == EnemyAttackPhase.END_POSE && pt % 12 == 0) level.playSound(null, getX(), getY() + 16, getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 4F, 0.4F);
        if (phase == EnemyAttackPhase.END_POSE && pt == 1) land(level, id);
    }

    private void aimAt(Vector3f to) {
        float far = Mth.sqrt(to.x * to.x + to.z * to.z), k = Mth.clamp(far, 10F, 21F) / Math.max(1, far);
        Vector3f at = new Vector3f(to.x * k, Mth.clamp(to.y, -2, 6), to.z * k);
        entityData.set(AIM, at);
        if (!attackController.isAttacking() || phase() == EnemyAttackPhase.WINDUP && syncedPhaseTick() < 2) entityData.set(SIDE, at.x >= 0 ? 1 : -1);
    }

    private void aimAtClimber(ServerLevel level) {
        for (Entity e : getPassengers()) {
            Grip g = grips.get(e.getId());
            if (g == null) continue;
            entityData.set(AIM, bones[g.bone].transformPosition(new Vector3f(g.at)));
            // never the hand he hangs on
            entityData.set(SIDE, g.bone >= TitanRig.UPPER_R ? 1 : g.bone >= TitanRig.UPPER_L ? -1 : entityData.get(AIM).x >= 0 ? 1 : -1);
            return;
        }
    }

    /** Whoever is nearest, but a climber now and then before anybody else. */
    private void choose(ServerLevel level) {
        LivingEntity now = getTarget(), best = null;
        double near = GiantRules.TITAN_FORGET * GiantRules.TITAN_FORGET;
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this) * (p.getVehicle() == this ? 0.4 : 1) * (p == now ? 0.7 : 1);
            if (d < near) {
                near = d;
                best = p;
            }
        }
        if (best != null || now == null || !now.isAlive() || now instanceof Player) setTarget(best);
    }

    // ---------------------------------------------------------------- blows

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        boolean climbed = target.getVehicle() == this;
        return switch (attack.id()) {
            case "shake", "swat" -> climbed && grips.containsKey(target.getId()) && grips.get(target.getId()).held > GiantRules.CLIMB_GRACE;
            case "palm_slam", "arm_sweep", "both_palms" -> !climbed && target.getY() < getY() + 9;
            default -> !climbed;
        };
    }

    @Override protected String styleFor(String id) { return "slam"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.WINDUP) swept.clear();
        if (phase == EnemyAttackPhase.SIGNAL && id.equals("palm_slam")) {
            Vec3 at = world(entityData.get(AIM));                         // dust runs down where the hand will come
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.3, at.z, 24, 2.2, 0.1, 2.2, 0.01);
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "stone_rain" -> {
                int n = bossPhase() >= 2 ? 7 : 5;
                for (int i = 0; i < n; i++) {
                    GiantBoulderEntity b = GiantBoulderEntity.lift(this, GiantBoulderEntity.Kind.STONE, attackPower(0.8), world(new Vector3f(random.nextInt(17) - 8, 27, 8)));
                    double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 4 + random.nextDouble() * 9;
                    Vec3 to = t != null ? t.position() : world(new Vector3f(0, 0, 20));
                    b.hurl(to.add(Math.cos(a) * r, 0, Math.sin(a) * r), Vec3.ZERO);
                }
            }
            case "still_hour" -> {                                      // twelve strokes, one after the other, round the clock
                float start = t == null ? 0 : (float) Math.atan2(t.getZ() - getZ(), t.getX() - getX()) - 1.2F;
                for (int h = 0; h < 12; h++) for (int r = 0; r < 3; r++) {
                    double a = start + h * Math.PI / 6, far = 11 + r * 6;
                    mark(position().add(Math.cos(a) * far, 0, Math.sin(a) * far), 2.7, 26 + h * 7, 0.75, ParticleTypes.WAX_ON,
                            e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)), null);
                }
                sl.playSound(null, getX(), getY() + 12, getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 5F, 0.5F);
            }
            default -> { }
        }
    }

    /** The hand is down. */
    private void land(ServerLevel level, String id) {
        switch (id) {
            case "palm_slam" -> pound(level, world(palmAt(entityData.get(SIDE))), 5.2, 1.5);
            case "both_palms" -> {
                pound(level, world(palmAt(1)), 5.6, 1.6);
                pound(level, world(palmAt(-1)), 5.6, 1.6);
                for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 18; i++) {
                    double a = i * Math.PI / 9, r = 15 + ring * 6;
                    mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.4, 12 + ring * 12, 0.6, DUST, e -> e.push(0, 0.6, 0), null);
                }
            }
            case "swat" -> {
                Vec3 at = world(palmAt(entityData.get(SIDE)));
                level.playSound(null, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 3F, 0.6F);
                for (Entity e : List.copyOf(getPassengers())) {
                    if (!(e instanceof ServerPlayer p) || p.position().add(0, 1, 0).distanceTo(world(entityData.get(AIM))) > 4.2) continue;
                    if (p.hurt(damageSources().mobAttack(this), attackPower(1.1))) letGo(p, 0.9, 0.35);
                }
            }
            default -> { }
        }
    }

    private void pound(ServerLevel level, Vec3 at, double radius, double damage) {
        GroundRipple.send(level, at, 11);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4F, 0.5F);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 50, 3, 0.4, 3, 0.05);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), at.x, at.y, at.z, 160, 3, 0.5, 3, 0.3);
        for (LivingEntity e : foes(at, radius, 4)) {
            if (e.getVehicle() == this || !e.hurt(damageSources().mobAttack(this), attackPower(damage))) continue;
            Vec3 d = e.position().subtract(at).multiply(1, 0, 1).normalize();
            e.push(d.x * 0.9, 0.6, d.z * 0.9);
            e.hurtMarked = true;
        }
    }

    /** The whole forearm along the ground; one can jump over the fingers, not over the elbow. */
    private void sweep(ServerLevel level) {
        int bone = entityData.get(SIDE) > 0 ? TitanRig.FORE_L : TitanRig.FORE_R;
        Vec3 a = world(TitanRig.at(bones, bone, 0, -6, 0)), b = world(TitanRig.at(bones, bone + 1, 0, -15, 0));
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, b.x, getY() + 0.4, b.z, 8, 1.4, 0.2, 1.4, 0.02);
        if (syncedPhaseTick() % 6 == 0) level.playSound(null, b.x, b.y, b.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 4F, 0.4F);
        Vec3 along = b.subtract(a);
        for (LivingEntity e : foes(position(), GiantRules.TITAN_REACH + 2, 10)) {
            if (e.getVehicle() == this || swept.containsKey(e.getUUID())) continue;
            double k = Mth.clamp(e.position().subtract(a).dot(along) / along.lengthSqr(), 0, 1);
            Vec3 at = a.add(along.scale(k)), d = e.position().subtract(at);
            if (Math.hypot(d.x, d.z) > 2.7 || d.y > 2.2 || d.y < -4.5) continue;
            swept.put(e.getUUID(), level.getGameTime());
            if (!e.hurt(damageSources().mobAttack(this), attackPower(1.2))) continue;
            Vec3 way = turned(new Vector3f(-entityData.get(SIDE) * 1F, 0, 0.5F));
            e.push(way.x * 1.3, 0.6, way.z * 1.3);
            e.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- climbing

    /** Takes hold of him where the player reaches him. */
    InteractionResult grab(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive() || player.isPassenger() || player.isSpectator() || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        Vec3 eye = player.getEyePosition();
        Vector3f p = body(eye);
        TitanRig.Hold h = TitanRig.settle(bones, p);
        if (world(p).distanceTo(eye) > 5.5) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer sp) || !StaminaService.canAfford(sp, 4)) return InteractionResult.FAIL;
        return take(player, p, h) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    /** For the test command: sets a player on him beside a seal (0 and 1 shoulders, 2 nape) or before the brow (3), facing it. */
    public void put(ServerPlayer player, int seal) {
        player.stopRiding();
        Vector3f spot = TitanRig.spot(bones, Mth.clamp(seal, 0, SEAL_COUNT)), p = new Vector3f(spot).add(seal == 0 ? -1.6F : 1.6F, 0.6F, seal == 2 ? -1.2F : -0.4F);
        take(player, p, TitanRig.settle(bones, p));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, world(spot));
    }

    private boolean take(Player player, Vector3f p, TitanRig.Hold h) {
        Grip g = new Grip();
        hold(g, h, p);
        grips.put(player.getId(), g);
        if (!player.startRiding(this, true)) {
            grips.remove(player.getId());
            return false;
        }
        tellGrips();
        level().playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.4F, 0.6F);
        player.displayClientMessage(Component.translatable("message.projectzero.kronos.climb"), true);
        return true;
    }

    private void hold(Grip g, TitanRig.Hold h, Vector3f p) {
        g.bone = h.bone();
        g.out = new Vector3f(h.out());
        if (Math.abs(g.out.y) < 0.62F) g.wall.set(g.out.x, 0, g.out.z).normalize();
        g.at.set(new Matrix4f(bones[g.bone]).invertAffine().transformPosition(new Vector3f(p)));
    }

    /** What the climber's keys say: ahead and left from -1 to 1, and whether they leap. */
    public void told(ServerPlayer player, float ahead, float left, boolean leap) {
        Grip g = grips.get(player.getId());
        if (g == null) return;
        g.ahead = Mth.clamp(ahead, -1, 1);
        g.left = Mth.clamp(left, -1, 1);
        g.leap |= leap;
    }

    /** A climber's own blow, with the weapon in hand and a hold kept with the other; their timing is checked here again. */
    public void blow(ServerPlayer player) {
        if (!grips.containsKey(player.getId()) || !isAlive() || player.isSpectator() || player.getAttackStrengthScale(0.5F) < 0.7F) return;
        if (!player.isCreative() && !StaminaService.trySpend(player, GiantRules.BLOW_COST)) return;
        player.attack(parts[0]);
        player.swing(InteractionHand.MAIN_HAND);
    }

    private void climb(ServerLevel level) {
        boolean changed = grips.keySet().removeIf(id -> getPassengers().stream().noneMatch(e -> e.getId() == id));
        boolean shaking = doing().equals("shake") && (phase() == EnemyAttackPhase.STRIKE || phase() == EnemyAttackPhase.END_POSE);
        for (Entity e : List.copyOf(getPassengers())) {
            Grip g = grips.get(e.getId());
            if (!(e instanceof ServerPlayer p) || g == null) {
                e.stopRiding();
                continue;
            }
            g.held++;
            p.fallDistance = 0;
            if (!isAlive() && deathTime > 40) {
                letGo(p, 0.4, 0.3);
                continue;
            }
            if (g.leap && g.held > 6) {
                letGo(p, 0.55, 0.62);
                continue;
            }
            g.leap = false;
            Vector3f at = bones[g.bone].transformPosition(new Vector3f(g.at));
            boolean moves = Math.abs(g.ahead) + Math.abs(g.left) > 0.05F && !shaking, stands = g.out.y > 0.62F;
            if (moves) {
                Vector3f way = way(p, g);
                at.add(way.mul((float) GiantRules.CLIMB_SPEED * (stands ? 1.7F : 1)));
                changed = true;
            }
            TitanRig.Hold h = TitanRig.settle(bones, at);
            hold(g, h, at);
            changed |= tickCount % 5 == 0;
            float cost = (shaking ? GiantRules.SHAKE_COST : 0) + (stands ? 0 : GiantRules.GRIP_COST * (moves ? 2 : 1));
            if (cost > 0 && tickCount % 5 == 0 && !p.isCreative() && !StaminaService.trySpend(p, cost / 4)) {
                p.displayClientMessage(Component.translatable("message.projectzero.kronos.slip"), true);
                letGo(p, 0.3, 0.1);
            }
        }
        if (changed) tellGrips();
    }

    /** Which way over the surface the keys point: by the eyes on his back and shoulders, up and across on a wall. */
    private Vector3f way(Player p, Grip g) {
        Vector3f n = g.out, d;
        if (n.y > 0.62F) {
            float yaw = (p.getYRot() - pose[TitanRig.YAW]) * Mth.DEG_TO_RAD;
            Vector3f ahead = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)), left = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
            d = ahead.mul(g.ahead).add(left.mul(g.left));
        } else {
            Vector3f up = new Vector3f(0, 1, 0), right = new Vector3f(n).negate().cross(up);
            if (n.y < -0.62F) {                                        // under a ledge: out along it, round its edge and up again
                up = g.wall.lengthSquared() > 0.01F ? new Vector3f(g.wall) : new Vector3f(g.at.x, 0, g.at.z).normalize(new Vector3f());
                right = new Vector3f(up).negate().cross(0, 1, 0);
            }
            if (right.lengthSquared() > 1e-4F) right.normalize();
            d = up.mul(g.ahead).sub(right.mul(g.left));
        }
        d.sub(new Vector3f(n).mul(d.dot(n)));
        return d.lengthSquared() < 1e-4F ? d.zero() : d.normalize();
    }

    /** Throws a climber off, or lets them leap: out from the surface and up. */
    private void letGo(ServerPlayer p, double out, double up) {
        Grip g = grips.remove(p.getId());
        p.stopRiding();
        Vec3 n = g == null ? Vec3.ZERO : turned(g.out);
        p.setDeltaMovement(n.x * out, up + Math.max(0, n.y) * out * 0.4, n.z * out);
        p.hurtMarked = true;
        TitanFalls.leaving(p);
        tellGrips();
    }

    private void tellGrips() {
        CompoundTag all = new CompoundTag();
        ListTag list = new ListTag();
        grips.forEach((id, g) -> {
            CompoundTag t = new CompoundTag();
            t.putInt("id", id);
            t.putByte("b", (byte) g.bone);
            t.putFloat("x", g.at.x);
            t.putFloat("y", g.at.y);
            t.putFloat("z", g.at.z);
            list.add(t);
        });
        all.put("all", list);
        entityData.set(CLIMBERS, all);
    }

    private void readGrips() {
        ListTag list = entityData.get(CLIMBERS).getList("all", Tag.TAG_COMPOUND);
        java.util.Set<Integer> there = new java.util.HashSet<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            int id = t.getInt("id"), bone = Mth.clamp(t.getByte("b"), 0, TitanRig.BONES - 1);
            there.add(id);
            Grip g = grips.computeIfAbsent(id, k -> new Grip());
            Vector3f now = new Vector3f(t.getFloat("x"), t.getFloat("y"), t.getFloat("z"));
            if (g.bone != bone && !g.fresh) {                             // the same place, told from the next bone
                Vector3f was = bones[g.bone].transformPosition(new Vector3f(g.drawn));
                g.drawn.set(new Matrix4f(bones[bone]).invertAffine().transformPosition(was));
            }
            g.bone = bone;
            if (g.fresh) g.drawn.set(now);
            g.fresh = false;
            g.drawn.lerp(now, 0.5F);
            g.at.set(g.drawn);
            Vector3f p = bones[bone].transformPosition(new Vector3f(g.at));
            g.out.lerp(TitanRig.nearest(bones, p.add(new Vector3f(g.out).mul(0.05F))).out(), 0.4F);
            if (g.out.lengthSquared() < 0.01F) g.out.set(0, 1, 0);
            g.out.normalize();
        }
        grips.keySet().retainAll(there);
    }

    /** The way out of the surface a climber holds, in the world; null when they hold nothing. */
    public @Nullable Vec3 outward(Entity climber) {
        Grip g = grips.get(climber.getId());
        return g == null ? null : turned(g.out);
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        Grip g = grips.get(rider.getId());
        if (g == null) return;
        Vec3 at = world(bones[g.bone].transformPosition(new Vector3f(g.at))), n = turned(g.out);
        double stands = Mth.clamp(n.y, 0, 1);
        Vec3 to = new Vec3(at.x + n.x * 0.42, at.y - 1.15 * (1 - stands) + Math.min(0, n.y) * 0.9, at.z + n.z * 0.42);
        for (int i = 0; i < 3; i++) {                                 // nobody's eyes end up inside his neck or arm
            TitanRig.Hold near = TitanRig.nearest(bones, body(to.add(0, rider.getEyeHeight(), 0)));
            if (near.distance() > 0.44F) break;
            Vec3 off = turned(new Vector3f(near.out())).scale(0.46 - near.distance());
            to = to.add(off.x, Math.abs(off.y) > 0.9 ? 0 : off.y, off.z);
        }
        move.accept(rider, to.x, to.y, to.z);
    }

    @Override protected boolean canAddPassenger(Entity e) { return e instanceof Player && getPassengers().size() < 8; }
    @Override public boolean shouldRiderSit() { return false; }
    @Override public boolean showVehicleHealth() { return false; }
    @Override public boolean dismountsUnderwater() { return false; }
    /** Whoever logs out on him must not take him along. */
    @Override public boolean hasExactlyOnePlayerPassenger() { return false; }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) { return e.position(); }

    @Override
    protected void removePassenger(Entity e) {
        super.removePassenger(e);
        if (e instanceof ServerPlayer p) TitanFalls.leaving(p);
    }

    // ---------------------------------------------------------------- seals

    @Override public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) { return hurt(source, amount); }

    /** Which spot a blow lands on: along the eyes of whoever strikes, or where the missile is. -1 for plain hide. */
    private int struck(DamageSource source) {
        Entity by = source.getDirectEntity();
        if (by == null) return -1;
        Vec3 from = by instanceof LivingEntity l ? l.getEyePosition() : by.position(), dir = by instanceof LivingEntity l ? l.getLookAngle().scale(5.5) : by.getDeltaMovement();
        if (by instanceof LivingEntity && source.getEntity() != by) return -1;
        int best = -1;
        double near = 1.9;
        boolean climbs = grips.containsKey(by.getId());               // who hangs beside a seal can hardly miss it
        for (int i = 0; i < 4; i++) {
            if (i < SEAL_COUNT ? !seal(i) : !open()) continue;
            Vec3 at = world(TitanRig.spot(bones, i));
            double k = dir.lengthSqr() < 1e-6 ? 0 : Mth.clamp(at.subtract(from).dot(dir) / dir.lengthSqr(), 0, 1), d = from.add(dir.scale(k)).distanceTo(at);
            if (climbs && from.distanceTo(at) < 3.4) d = Math.min(d, from.distanceTo(at) * 0.5);
            if (d < near) {
                near = d;
                best = i;
            }
        }
        return best;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel sl) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (source.getEntity() == this || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)) return false;
        if (asleep()) {
            if (source.getEntity() instanceof LivingEntity l) wake(l);
            return false;
        }
        int at = struck(source);
        if (at < 0) return super.hurt(source, amount * (open() ? GiantRules.HIDE_OPEN : GiantRules.HIDE));
        if (at == SEAL_COUNT) return super.hurt(source, amount * GiantRules.BROW);
        if (invulnerableTime > 10) return false;
        invulnerableTime = 20;
        sealHealth[at] -= amount;
        Vec3 p = world(TitanRig.spot(bones, at));
        sl.sendParticles(ParticleTypes.WAX_ON, p.x, p.y, p.z, 14, 0.8, 0.5, 0.8, 0.4);
        sl.playSound(null, p.x, p.y, p.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.7F, 1.3F);
        if (source.getEntity() instanceof ServerPlayer sp)
            sp.displayClientMessage(Component.translatable("message.projectzero.kronos.seal", Math.max(0, Mth.ceil(sealHealth[at] / GiantRules.SEAL_HEALTH * 100))), true);
        if (sealHealth[at] <= 0) breakSeal(sl, at, source, p);
        return true;
    }

    private void breakSeal(ServerLevel level, int i, DamageSource source, Vec3 p) {
        entityData.set(SEALS, entityData.get(SEALS) & ~(1 << i));
        level.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), p.x, p.y, p.z, 90, 1, 0.8, 1, 0.3);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 3F, 0.6F);
        level.playSound(null, p.x, p.y, p.z, roar(), SoundSource.HOSTILE, 6F, 0.5F);
        if (source.getEntity() instanceof Player who) setLastHurtByPlayer(who);
        setHealth(Math.max(getMaxHealth() * 0.1F, getHealth() - getMaxHealth() * GiantRules.SEAL_SHARE));
        attackController.cancelCurrentAttack();
        attackController.startTransition(40);
        Component line = Component.translatable(open() ? "message.projectzero.kronos.open" : "message.projectzero.kronos.broken");
        for (ServerPlayer pl : fighters(level)) pl.displayClientMessage(line, false);
    }

    // ---------------------------------------------------------------- the end of him

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl) GroundRipple.send(sl, position(), 24);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel sl)) return;
        if (deathTime % 6 == 0) rubble(sl, new Vector3f(random.nextInt(21) - 10, 4 + random.nextInt(18), 4), 40, 3);
        if (deathTime == 45) GroundRipple.send(sl, world(new Vector3f(0, 0, 14)), 20);
        if (deathTime < DYING || isRemoved()) return;
        ejectPassengers();
        remove(RemovalReason.KILLED);
    }

    /** What he leaves lies before him, not under him. */
    @Override
    public @Nullable ItemEntity spawnAtLocation(ItemStack stack, float up) {
        if (stack.isEmpty() || level().isClientSide) return null;
        Vec3 at = world(new Vector3f((random.nextFloat() - 0.5F) * 6, 1.5F, 13));
        ItemEntity item = new ItemEntity(level(), at.x, at.y, at.z, stack);
        item.setDefaultPickUpDelay();
        level().addFreshEntity(item);
        return item;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", asleep());
        tag.putFloat("Turn", entityData.get(TURN));
        tag.putInt("Seals", entityData.get(SEALS));
        for (int i = 0; i < SEAL_COUNT; i++) tag.putFloat("Seal" + i, sealHealth[i]);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("Turn")) return;
        entityData.set(ASLEEP, tag.getBoolean("Asleep"));
        entityData.set(TURN, tag.getFloat("Turn"));
        entityData.set(SEALS, tag.getInt("Seals"));
        for (int i = 0; i < SEAL_COUNT; i++) sealHealth[i] = tag.getFloat("Seal" + i);
    }

    public void face(float yaw) { entityData.set(TURN, Mth.wrapDegrees(yaw)); }
}
