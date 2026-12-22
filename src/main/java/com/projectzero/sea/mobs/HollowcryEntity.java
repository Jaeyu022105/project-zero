package com.projectzero.sea.mobs;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.registry.ModSounds;
import com.projectzero.sea.SeaGrab;
import com.projectzero.sea.SeaLeviathanTracker;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Hollowcry (Rank A roaming ambush leviathan, edge of The Blue over The Drop, 28 long x 3 thick).
 * Multipart: {@code maw} (front jaw-cage), {@code throat} (weak point x1.75), 4 body links, and {@code tail}.
 * Circles and calls (audible 128 blocks), charges, breaks boats, and grabs with {@link SeaGrab}
 * (drags 8 blocks down, 3 s shake; releases on a hit to {@code maw} or 25 poise damage).
 *
 * <p>Parts for Claude's model: {@code head, maw, throat, jaw_arm_1..4, gill_frills, body_0..3, tail}.
 * Synced state: {@code jaws_open} ({@link #areJawsOpen()}), {@code calling} ({@link #isCalling()}).
 */
public class HollowcryEntity extends WaveSwimmer implements BossHitPart.Owner {
    public static final String MOB_KEY = "hollowcry";
    private static final EntityDataAccessor<Boolean> DATA_JAWS_OPEN =
            SynchedEntityData.defineId(HollowcryEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CALLING =
            SynchedEntityData.defineId(HollowcryEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.THE_BLUE, SeaZone.THE_DROP);

    private final BossHitPart<HollowcryEntity> maw;
    private final BossHitPart<HollowcryEntity> throat;
    private final BossHitPart<HollowcryEntity>[] bodyLinks;
    private final BossHitPart<HollowcryEntity> tail;
    private final PartEntity<?>[] allParts;

    private boolean chainLaid = false;
    private int callingTicks = 0;
    private Vec3 patrolAnchor = null;
    private float orbitAngle = 0.0F;

    @SuppressWarnings("unchecked")
    public HollowcryEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 160);
        this.maw = new BossHitPart<>(this, "maw", 2.6F, 2.2F, 1.0F);
        this.throat = new BossHitPart<>(this, "throat", 2.0F, 1.8F, SeaRules.HOLLOWCRY_THROAT_MULT);
        this.bodyLinks = new BossHitPart[SeaRules.HOLLOWCRY_BODY_LINKS];
        for (int i = 0; i < bodyLinks.length; i++) {
            float sz = SeaRules.HOLLOWCRY_SEGMENT_SIZE * (1.0F - i * 0.08F);
            bodyLinks[i] = new BossHitPart<>(this, "body_" + i, sz, sz, 1.0F);
        }
        this.tail = new BossHitPart<>(this, "tail", 1.8F, 1.6F, 0.9F);
        this.allParts = new PartEntity<?>[2 + bodyLinks.length + 1];
        this.allParts[0] = maw;
        this.allParts[1] = throat;
        for (int i = 0; i < bodyLinks.length; i++) this.allParts[2 + i] = bodyLinks[i];
        this.allParts[this.allParts.length - 1] = tail;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.HOLLOWCRY_HP, SeaRules.HOLLOWCRY_ATTACK, SeaRules.HOLLOWCRY_SPEED, 48.0)
                .add(Attributes.ARMOR, SeaRules.HOLLOWCRY_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_JAWS_OPEN, false);
        builder.define(DATA_CALLING, false);
    }

    public boolean areJawsOpen() { return this.entityData.get(DATA_JAWS_OPEN); }
    public boolean isCalling() { return this.entityData.get(DATA_CALLING); }

    @Override
    protected @Nullable SoundEvent callSound() {
        return ModSounds.SEA_HOLLOWCRY_CALL.get();
    }

    @Override
    protected int roamCallInterval() {
        return SeaRules.HOLLOWCRY_ROAM_CALL_TICKS;
    }

    @Override
    protected int huntCallInterval() {
        return SeaRules.HOLLOWCRY_HUNT_CALL_TICKS;
    }

    @Override
    protected void onCallSoundPlayed() {
        this.callingTicks = 30;
        this.entityData.set(DATA_CALLING, true);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return allParts;
    }

    @Override
    protected @Nullable String leviathanKey() {
        return MOB_KEY;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.05, 5.0, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return switch (attackId) {
            case "cage_grab" -> "bite";
            case "tail_thrash" -> "tail";
            default -> "charge";
        };
    }

    @Override
    public void aiStep() {
        super.aiStep();
        updateMultipartPositions();
    }

    /**
     * Follow-the-leader chain: each link hangs a fixed spacing behind the piece ahead of it and is only pulled
     * when the gap opens (a rope, so the body coils in turns and never jumps). Laid out straight behind the head
     * on the first tick and after a teleport (Claude 2026-12-22: the old position-trail sampler started full of
     * (0,0,0) entries, so for its first seconds, and whenever the Hollowcry held still, the links snapped to the
     * world origin and the body stretched across the map).
     */
    private void updateMultipartPositions() {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad);
        double fz = Mth.cos(rad);
        maw.place(this.getX() + fx * 2.6, this.getY() + 0.5, this.getZ() + fz * 2.6);
        throat.place(this.getX() + fx * 1.4, this.getY() + 0.3, this.getZ() + fz * 1.4);

        double spacing = SeaRules.HOLLOWCRY_SEGMENT_SPACING;
        double whole = spacing * (bodyLinks.length + 1);
        if (!chainLaid || tail.position().distanceToSqr(this.position()) > (whole * 2.5) * (whole * 2.5)) {
            for (int i = 0; i < bodyLinks.length; i++) {
                double d = (i + 1) * spacing;
                bodyLinks[i].place(this.getX() - fx * d, this.getY(), this.getZ() - fz * d);
                bodyLinks[i].snapOld();
            }
            double d = (bodyLinks.length + 0.9) * spacing;
            tail.place(this.getX() - fx * d, this.getY(), this.getZ() - fz * d);
            tail.snapOld();
            chainLaid = true;
            return;
        }
        Vec3 prev = this.position();
        for (int i = 0; i < bodyLinks.length; i++) {
            Vec3 placed = follow(prev, bodyLinks[i].position(), spacing);
            bodyLinks[i].place(placed.x, placed.y, placed.z);
            prev = placed;
        }
        Vec3 tailPos = follow(prev, tail.position(), spacing * 0.9);
        tail.place(tailPos.x, tailPos.y, tailPos.z);
    }

    /** Where a link at {@code at} ends up when the piece ahead of it is at {@code lead}. */
    private static Vec3 follow(Vec3 lead, Vec3 at, double spacing) {
        Vec3 d = at.subtract(lead);
        double len = d.length();
        if (len < 1.0E-4) return lead.add(0, 0, spacing);
        if (len <= spacing) return at;
        return lead.add(d.scale(spacing / len));
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        if (callingTicks > 0) {
            callingTicks--;
            if (callingTicks == 0) this.entityData.set(DATA_CALLING, false);
        }

        if (patrolAnchor == null) {
            patrolAnchor = seaHome();   // saved, so a reload doesn't move the patrol
            orbitAngle = this.random.nextFloat() * Mth.TWO_PI;
        }

        // Lose interest if target leaves the Blue / Drop / Outer Deep (§33b).
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            SeaZone tz = SeaZone.of(this.level(), target.blockPosition());
            if (!tz.isDeepOpen() && !target.isInWater()) {
                this.setTarget(null);
                target = null;
            }
        }

        if (target == null && !SeaGrab.isGrabbing(this)) {
            orbitAngle += 0.018F;
            double ox = patrolAnchor.x + Math.cos(orbitAngle) * 28.0;
            double oz = patrolAnchor.z + Math.sin(orbitAngle) * 28.0;
            swimToward(new Vec3(ox, patrolAnchor.y, oz), SeaRules.HOLLOWCRY_SPEED * 0.72, 6.0F);
        }
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if ("cage_grab".equals(attackId)) {
            this.entityData.set(DATA_JAWS_OPEN, phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE);
        } else if ("leviathan_charge".equals(attackId) && phase == EnemyAttackPhase.STRIKE) {
            LivingEntity t = this.getTarget();
            if (t != null) {
                Vec3 dir = t.position().subtract(this.position()).normalize();
                this.setDeltaMovement(dir.scale(1.18));
                this.hurtMarked = true;
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("cage_grab".equals(attack.id())) {
            SeaGrab.GrabSpec spec = new SeaGrab.GrabSpec(
                    SeaRules.HOLLOWCRY_GRAB_TICKS,
                    2.6, 0.3,
                    SeaRules.HOLLOWCRY_GRAB_DOT, SeaRules.HOLLOWCRY_GRAB_DOT_INTERVAL,
                    0.0, -SeaRules.HOLLOWCRY_GRAB_DRAG_DOWN, 0.0,   // 8 blocks down over the 3 s hold
                    "maw", SeaRules.HOLLOWCRY_RELEASE_POISE, SeaRules.HOLLOWCRY_REGRAB_COOLDOWN);
            SeaGrab.tryGrab(this, target, spec);
        }
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        if (!this.level().isClientSide && "maw".equals(part.partName)) {
            SeaGrab.onPartHit(this, "maw");
        }
        return super.hurt(source, amount * part.damageMult);
    }

    @Override
    public void die(DamageSource source) {
        SeaGrab.releaseGrabber(this);
        super.die(source);   // WaveSwimmer frees the home region and starts its respawn cooldown
    }

    public static boolean canSpawnHollowcry(EntityType<HollowcryEntity> type, ServerLevelAccessor level,
                                            MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (!canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 18, 64)) return false;
        ServerLevel sl = level.getLevel();
        if (!SeaLeviathanTracker.get(sl).canSpawnInRegion(sl, MOB_KEY, pos.getX(), pos.getZ())) return false;
        int r = SeaRules.LEVIATHAN_REGION_CHUNKS * 8;
        return sl.getEntitiesOfClass(HollowcryEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(r, 128, r)).isEmpty();
    }
}
