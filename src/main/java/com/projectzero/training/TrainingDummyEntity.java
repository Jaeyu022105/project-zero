package com.projectzero.training;

import com.projectzero.combat.ParryService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.guide.PlayerGuide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A training yard dummy. Two kinds share one entity:
 * <ul>
 *   <li><b>Straw dummy</b>: stands still and takes anything. Every hit is undone at once (it never breaks)
 *   and the attacker sees what the hit did and their damage over the last five seconds, so weapons can be
 *   compared. Hitting one teaches the first lesson.</li>
 *   <li><b>Sparring post</b>: also takes hits, and while a player stands in front of it, it draws its arm
 *   back and sweeps a padded club through the front on a slow, steady beat. Blocking, parrying or rolling
 *   through that sweep teaches the guard, parry and dodge lessons. It stings (two hearts) but never kills.</li>
 * </ul>
 * Rocks on a spring when hit (synced hit tick, push angle and power) and plays its swing from a synced phase.
 */
public class TrainingDummyEntity extends Mob {
    public static final int SWING_IDLE = 0, SWING_WINDUP = 1, SWING_STRIKE = 2, SWING_RECOVER = 3;

    private static final EntityDataAccessor<Boolean> DATA_SPARRING =
            SynchedEntityData.defineId(TrainingDummyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_HIT_TICK =
            SynchedEntityData.defineId(TrainingDummyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HIT_ANGLE =
            SynchedEntityData.defineId(TrainingDummyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HIT_POWER =
            SynchedEntityData.defineId(TrainingDummyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_SWING_PHASE =
            SynchedEntityData.defineId(TrainingDummyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SWING_START =
            SynchedEntityData.defineId(TrainingDummyEntity.class, EntityDataSerializers.INT);

    /** Recent hits per attacker (game time, damage) for the five-second damage readout. */
    private final Map<UUID, Deque<long[]>> recent = new HashMap<>();
    private int restTicks = 0;
    private float facingYaw;
    private boolean faced;

    public TrainingDummyEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.facingYaw = this.getYRot();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, TrainingRules.DUMMY_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.ARMOR, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPARRING, false);
        builder.define(DATA_HIT_TICK, 0);
        builder.define(DATA_HIT_ANGLE, 0F);
        builder.define(DATA_HIT_POWER, 0F);
        builder.define(DATA_SWING_PHASE, SWING_IDLE);
        builder.define(DATA_SWING_START, 0);
    }

    // ---- synced state read by the model ----

    public boolean isSparring() { return entityData.get(DATA_SPARRING); }
    public int hitTick() { return entityData.get(DATA_HIT_TICK); }
    public float hitAngle() { return entityData.get(DATA_HIT_ANGLE); }
    public float hitPower() { return entityData.get(DATA_HIT_POWER); }
    public int swingPhase() { return entityData.get(DATA_SWING_PHASE); }
    public int swingStart() { return entityData.get(DATA_SWING_START); }

    public void setSparring(boolean sparring) {
        entityData.set(DATA_SPARRING, sparring);
        setCustomName(Component.translatable(sparring
                ? "entity.projectzero.training_dummy.sparring" : "entity.projectzero.training_dummy"));
        setCustomNameVisible(false);
    }

    /** Faces the dummy (and keeps it facing) toward {@code yaw}. */
    public void face(float yaw) {
        this.facingYaw = yaw;
        this.faced = true;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.yRotO = yaw;
        this.yBodyRotO = yaw;
    }

    // ---- a post in the ground ----

    @Override protected void registerGoals() {}
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity entity) {}
    @Override public void push(double x, double y, double z) {}
    @Override public void knockback(double strength, double x, double z) {}
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean canBeLeashed() { return false; }

    @Override
    public void travel(Vec3 input) {
        // stays planted, but still settles onto the ground if placed in the air
        this.setDeltaMovement(0, Math.min(0, this.getDeltaMovement().y), 0);
        super.travel(Vec3.ZERO);
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) { return null; }
    @Override
    protected @Nullable SoundEvent getDeathSound() { return SoundEvents.WOOD_BREAK; }
    @Override
    protected @Nullable SoundEvent getAmbientSound() { return null; }

    // ---- taking hits ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!(source.getEntity() instanceof Player)) return false;     // only hunters train here
        return super.hurt(source, amount);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        float dealt = Math.max(0F, before - getHealth());
        setHealth(getMaxHealth());                                      // never breaks
        if (level().isClientSide()) return;

        Entity attacker = source.getEntity();
        Vec3 from = attacker != null ? attacker.position() : position().add(getLookAngle());
        double ang = Math.toDegrees(Math.atan2(getZ() - from.z, getX() - from.x));
        entityData.set(DATA_HIT_ANGLE, (float) ang);
        entityData.set(DATA_HIT_POWER, Math.min(0.5F, 0.12F + dealt * 0.025F));
        entityData.set(DATA_HIT_TICK, Math.max(1, tickCount));

        ServerLevel level = (ServerLevel) level();
        level.playSound(null, getX(), getY() + 1.1, getZ(), SoundEvents.WOOL_HIT, SoundSource.NEUTRAL, 1.0F,
                0.85F + random.nextFloat() * 0.2F);
        level.playSound(null, getX(), getY() + 0.6, getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.5F, 0.7F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()),
                getX(), getY() + 1.1, getZ(), 6 + (int) Math.min(10, dealt), 0.25, 0.3, 0.25, 0.05);

        if (attacker instanceof ServerPlayer player) {
            report(player, dealt);
            TrainingLessons.onDummyHit(player, this);
            com.projectzero.association.hall.HunterDrills.count(player, com.projectzero.association.hall.HunterDrills.Kind.STRIKE);
        }
    }

    private void report(ServerPlayer player, float dealt) {
        long now = level().getGameTime();
        Deque<long[]> q = recent.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        q.addLast(new long[]{now, Float.floatToIntBits(dealt)});
        while (!q.isEmpty() && now - q.peekFirst()[0] > TrainingRules.DAMAGE_WINDOW_TICKS) q.removeFirst();
        float total = 0F;
        for (long[] h : q) total += Float.intBitsToFloat((int) h[1]);
        long span = Math.max(20L, now - q.peekFirst()[0]);
        float perSecond = q.size() > 1 ? total / (span / 20F) : total;
        player.displayClientMessage(Component.translatable("message.projectzero.training.damage",
                        Component.literal(String.format("%.1f", dealt)).withStyle(ChatFormatting.WHITE),
                        Component.literal(String.format("%.1f", total)).withStyle(ChatFormatting.WHITE),
                        Component.literal(String.valueOf(q.size())).withStyle(ChatFormatting.WHITE),
                        Component.literal(String.format("%.1f", perSecond)).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY), true);
    }

    // ---- the sparring post's swing ----

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        if (!faced) {
            // placed by a spawn egg: turn to face whoever placed it
            Player p = level().getNearestPlayer(this, 8.0);
            face(p != null ? (float) Math.toDegrees(Math.atan2(p.getZ() - getZ(), p.getX() - getX())) - 90F : getYRot());
        }
        if (getYRot() != facingYaw) face(facingYaw);
        if (!isSparring()) return;

        int phase = swingPhase();
        int t = tickCount - swingStart();
        switch (phase) {
            case SWING_IDLE -> {
                if (restTicks > 0) {
                    restTicks--;
                } else if (tickCount % 5 == 0 && sparringPartner() != null) {
                    setPhase(SWING_WINDUP);
                    level().playSound(null, getX(), getY() + 1.6, getZ(), SoundEvents.WOODEN_TRAPDOOR_OPEN,
                            SoundSource.NEUTRAL, 0.6F, 0.55F);       // the creak of the arm drawing back
                }
            }
            case SWING_WINDUP -> {
                if (t >= TrainingRules.SWING_WINDUP_TICKS) {
                    setPhase(SWING_STRIKE);
                    level().playSound(null, getX(), getY() + 1.6, getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                            SoundSource.NEUTRAL, 0.8F, 0.7F);
                }
            }
            case SWING_STRIKE -> {
                if (t == TrainingRules.SWING_HIT_TICK) resolveSwing();
                if (t >= TrainingRules.SWING_STRIKE_TICKS) setPhase(SWING_RECOVER);
            }
            case SWING_RECOVER -> {
                if (t >= TrainingRules.SWING_RECOVER_TICKS) {
                    setPhase(SWING_IDLE);
                    restTicks = TrainingRules.SWING_REST_TICKS;
                }
            }
            default -> setPhase(SWING_IDLE);
        }
    }

    private void setPhase(int phase) {
        entityData.set(DATA_SWING_PHASE, phase);
        entityData.set(DATA_SWING_START, tickCount);
    }

    /** A survival player standing in front of the post, close enough to spar. */
    private @Nullable ServerPlayer sparringPartner() {
        ServerPlayer best = null;
        double bestD = TrainingRules.SPAR_WAKE_RANGE * TrainingRules.SPAR_WAKE_RANGE;
        for (Player p : level().players()) {
            if (!(p instanceof ServerPlayer sp) || sp.isSpectator() || sp.isCreative()) continue;
            double d = sp.distanceToSqr(this);
            if (d <= bestD && inFront(sp, TrainingRules.SPAR_ARC_DEGREES)) {
                best = sp;
                bestD = d;
            }
        }
        return best;
    }

    private boolean inFront(Entity e, double halfArc) {
        Vec3 to = new Vec3(e.getX() - getX(), 0, e.getZ() - getZ());
        if (to.lengthSqr() < 1.0E-4) return true;
        double yaw = Math.toRadians(facingYaw);
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        double cos = to.normalize().dot(fwd);
        return cos >= Math.cos(Math.toRadians(halfArc));
    }

    /** The club passes through the front: whoever is in reach is blocked, parried, dodged or hit. */
    private void resolveSwing() {
        ServerLevel level = (ServerLevel) level();
        double reach2 = TrainingRules.SPAR_REACH * TrainingRules.SPAR_REACH;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) continue;
            double d2 = player.distanceToSqr(getX(), player.getY(), getZ());
            boolean near = d2 <= TrainingRules.SPAR_WAKE_RANGE * TrainingRules.SPAR_WAKE_RANGE
                    && Math.abs(player.getY() - getY()) < 2.5;
            if (!near) continue;
            boolean inReach = d2 <= reach2 && inFront(player, TrainingRules.SPAR_ARC_DEGREES);
            if (DodgeService.isRolling(player) || DodgeService.isInvulnerable(player)) {
                TrainingLessons.complete(player, TrainingLessons.Lesson.DODGE);   // rolled through or out of it
                turnedAside(player);
                continue;
            }
            if (!inReach) continue;
            if (player.getHealth() <= TrainingRules.SPAR_SPARE_HEALTH && !ParryService.isGuarding(player)) {
                // never finishes anyone off: a soft tap and a warning instead of a hit
                player.displayClientMessage(Component.translatable("message.projectzero.training.spared")
                        .withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            int parriesBefore = PlayerGuide.get(player).counter("parries");
            boolean landed = player.hurt(damageSources().mobAttack(this), TrainingRules.SPAR_DAMAGE);
            if (PlayerGuide.get(player).counter("parries") > parriesBefore) {
                TrainingLessons.complete(player, TrainingLessons.Lesson.PARRY);
                turnedAside(player);
            } else if (ParryService.wasBlockedThisTick(player)) {
                TrainingLessons.complete(player, TrainingLessons.Lesson.GUARD);
                turnedAside(player);
            } else if (!landed && DodgeService.isInvulnerable(player)) {
                TrainingLessons.complete(player, TrainingLessons.Lesson.DODGE);
                turnedAside(player);
            }
        }
    }

    private static void turnedAside(ServerPlayer player) {
        com.projectzero.association.hall.HunterDrills.count(player, com.projectzero.association.hall.HunterDrills.Kind.GUARD);
    }

    // ---- save ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sparring", isSparring());
        tag.putFloat("Facing", facingYaw);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSparring(tag.getBoolean("Sparring"));
        if (tag.contains("Facing")) face(tag.getFloat("Facing"));
        else faced = false;
    }
}
