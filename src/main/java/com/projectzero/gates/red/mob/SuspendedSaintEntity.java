package com.projectzero.gates.red.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.gates.red.RedEntities;
import com.projectzero.mobs.boss.BossHitPart;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Suspended Saint (the Underside, §28b): a machine a dying people built to pray for them, and which never stopped.
 * It hangs over the Loom by four cables that run up over the great ring and down to four winches on the floor. While
 * they hold it hangs high and shrugs off blows; every winch that is broken lets it down a little, and with none left it
 * has to walk. At half health it tears the rest loose itself.
 */
public class SuspendedSaintEntity extends DenBossEntity implements Hung {
    public static final String MOB_KEY = "suspended_saint";
    private static final int CABLES = 4;
    /** One bit for each cable that holds. */
    private static final EntityDataAccessor<Integer> DATA_CABLES = SynchedEntityData.defineId(SuspendedSaintEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> DATA_MIDDLE = SynchedEntityData.defineId(SuspendedSaintEntity.class, EntityDataSerializers.BLOCK_POS);

    private final BossHitPart<?>[] winches = new BossHitPart<?>[CABLES];
    private final float[] cableHealth = {1F, 1F, 1F, 1F};
    private int sparks, gaze;
    private boolean told;
    private @Nullable Vec3 gazeFrom, gazeTo;
    private double swayX, swayZ;

    public SuspendedSaintEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 400, BossEvent.BossBarColor.WHITE);
        for (int i = 0; i < CABLES; i++) winches[i] = new BossHitPart<>(this, "winch_" + i, 2.6F, 3.2F, 1F);
        setId(ENTITY_COUNTER.getAndAdd(CABLES + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(RedMobRules.SAINT_HEALTH, RedMobRules.SAINT_ATTACK, RedMobRules.SAINT_SPEED, RedMobRules.SAINT_ARMOR);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (winches == null) return;                       // called from the Entity constructor
        for (int i = 0; i < CABLES; i++) if (winches[i] != null) winches[i].setId(id + i + 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CABLES, 0b1111);
        builder.define(DATA_MIDDLE, BlockPos.ZERO);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 5.2, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "hand_sweep" -> "sweep";
            case "reach_down", "great_drop" -> "slam";
            case "cable_lash" -> "haul";
            case "call_down", "falling_sparks" -> "call";
            case "unspool" -> "invoke";
            default -> "cast";
        };
    }

    // ---------------------------------------------------------------- the cables

    public boolean cableHolds(int i) { return (entityData.get(DATA_CABLES) & 1 << i) != 0; }
    public int cablesLeft() { return isShade() ? 0 : Integer.bitCount(entityData.get(DATA_CABLES)); }
    /** True while anything at all still holds it up. */
    public boolean hangs() { return cablesLeft() > 0 && !entityData.get(DATA_MIDDLE).equals(BlockPos.ZERO); }

    private Vec3 middle() { return Vec3.atBottomCenterOf(entityData.get(DATA_MIDDLE)); }

    private Vec3 spoke(int i, double r, double up) {
        double a = Math.PI / 4 + i * Math.PI / 2;
        return middle().add(Math.cos(a) * r, up, Math.sin(a) * r);
    }

    /** Where winch {@code i} stands, for whoever builds the floor, from its middle. */
    public static BlockPos winchSpot(int i) {
        double a = Math.PI / 4 + i * Math.PI / 2;
        return BlockPos.containing(0.5 + Math.cos(a) * RedMobRules.WINCH_RADIUS, 0, 0.5 + Math.sin(a) * RedMobRules.WINCH_RADIUS);
    }

    @Override public boolean isMultipartEntity() { return !isShade(); }
    @Override public PartEntity<?>[] getParts() { return winches; }

    @Override
    public void aiStep() {
        super.aiStep();
        boolean placed = !entityData.get(DATA_MIDDLE).equals(BlockPos.ZERO) && !isShade();
        for (int i = 0; i < CABLES; i++) {
            Vec3 w = placed && cableHolds(i) ? spoke(i, RedMobRules.WINCH_RADIUS, -0.1) : position().add(0, 2, 0);   // a broken winch hides in the body
            winches[i].place(w.x, w.y, w.z);
        }
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        int i = part.partName.charAt(part.partName.length() - 1) - '0';
        if (!cableHolds(i) || isShade()) return hurt(source, amount);
        if (!(level() instanceof ServerLevel sl) || !isAlive() || source.getEntity() == null || sameSide(this, source.getEntity())) return false;
        cableHealth[i] -= amount / (getMaxHealth() * RedMobRules.CABLE_SHARE);
        Vec3 w = part.position().add(0, 1.4, 0);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, w.x, w.y, w.z, 14, 0.7, 0.8, 0.7, 0.3);
        sl.playSound(null, w.x, w.y, w.z, SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.6F, 0.5F + 0.5F * Math.max(0, cableHealth[i]));
        if (getTarget() == null && source.getEntity() instanceof LivingEntity foe) setTarget(foe);
        if (cableHealth[i] <= 0) cut(sl, i, source.getEntity() instanceof ServerPlayer p ? p : null, true);
        return true;
    }

    private void cut(ServerLevel level, int i, @Nullable ServerPlayer by, boolean stagger) {
        if (!cableHolds(i)) return;
        entityData.set(DATA_CABLES, entityData.get(DATA_CABLES) & ~(1 << i));
        for (double r = 0; r <= 1; r += 0.125) {
            Vec3 p = spoke(i, Mth.lerp(r, RedMobRules.WINCH_RADIUS, RedMobRules.RING_RADIUS), r * 30);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 10, 0.3, 0.8, 0.3, 0.25);
        }
        Vec3 w = spoke(i, RedMobRules.WINCH_RADIUS, 1);
        level.sendParticles(ParticleTypes.EXPLOSION, w.x, w.y, w.z, 3, 0.6, 0.6, 0.6, 0);
        level.playSound(null, w.x, w.y, w.z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 3F, 0.5F);
        level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2F, 0.5F);
        // The end that comes loose whips across the floor.
        for (int k = 1; k <= 5; k++) mark(spoke(i, RedMobRules.WINCH_RADIUS - k * 2.6, 0), 1.5, 10 + k * 2, 0.7, ParticleTypes.CRIT, null, null);
        if (stagger) {
            attackController.cancelCurrentAttack();
            PoiseService.forceStagger(this, by, RedMobRules.CUT_STAGGER_TICKS);
            if (by != null) setTarget(by);
            for (ServerPlayer p : fighters(level)) p.sendSystemMessage(Component.translatable(cablesLeft() > 0 ? "message.projectzero.suspended_saint.cut" : "message.projectzero.suspended_saint.fallen", cablesLeft())
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    // ---------------------------------------------------------------- moving

    @Override public boolean isNoGravity() { return hangs() || super.isNoGravity(); }

    /** Hanging, it swings after its prey instead of walking, and never past the ring of winches. */
    @Override
    public void travel(Vec3 input) {
        if (!hangs() || !isAlive()) {
            super.travel(input);
            return;
        }
        if (level() instanceof ServerLevel && !isNoAi()) {
            Vec3 mid = middle();
            boolean down = PoiseService.isStaggered(this);
            double high = down ? 0 : cablesLeft() * RedMobRules.HANG_PER_CABLE + Math.sin(tickCount * 0.045) * 0.25;
            Vec3 want = position();
            LivingEntity t = getTarget();
            if (t == null) want = mid;
            else if (attackController.isIdle() && !down) {
                Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
                double off = d.length() - 4.6;
                Vec3 side = new Vec3(-d.z, 0, d.x).normalize().scale(Math.sin(tickCount * 0.02) * 1.8);
                want = position().add(d.normalize().scale(Mth.clamp(off, -2, 6))).add(side);
            }
            Vec3 flat = want.subtract(mid).multiply(1, 0, 1);
            if (flat.length() > RedMobRules.SAINT_ROAM) flat = flat.normalize().scale(RedMobRules.SAINT_ROAM);
            Vec3 go = mid.add(flat).subtract(position());
            double pace = gaze > 0 ? 0 : 0.2;
            swayX = Mth.lerp(0.08, swayX, Mth.clamp(go.x * 0.08, -pace, pace));
            swayZ = Mth.lerp(0.08, swayZ, Mth.clamp(go.z * 0.08, -pace, pace));
            double rise = Mth.clamp((mid.y + high - getY()) * 0.18, down ? -0.7 : -0.35, 0.22);
            Vec3 push = getDeltaMovement();                 // an attack may have thrown it somewhere
            boolean thrown = !attackController.isIdle() && push.horizontalDistanceSqr() > 0.09;
            setDeltaMovement(thrown ? push.scale(0.95) : new Vec3(swayX, rise, swayZ));
        }
        move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override public double verticalReach(EnemyAttack attack) { return hangs() ? 4.2 : 1.4; }

    // ---------------------------------------------------------------- fight

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return switch (attack.id()) {
            case "call_down" -> helperCount() < 3;
            case "falling_sparks" -> sparks <= 0;
            default -> true;
        };
    }

    private Vec3 lamp() { return position().add(0, getBbHeight() * 0.86, 0).add(facing().scale(0.8)); }

    @Override
    protected void fightTick(ServerLevel level) {
        if (entityData.get(DATA_MIDDLE).equals(BlockPos.ZERO) && !isShade()) entityData.set(DATA_MIDDLE, BlockPos.containing(arenaMiddle()));
        LivingEntity t = getTarget();
        if (t != null && !told && hangs()) {
            told = true;
            for (ServerPlayer p : fighters(level)) p.sendSystemMessage(Component.translatable("message.projectzero.suspended_saint.hangs").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        if (tickCount % 6 == 0) for (int i = 0; i < CABLES; i++) if (cableHolds(i) && !isShade() && random.nextInt(4) == 0) {        // light runs down what still holds
            Vec3 p = spoke(i, RedMobRules.WINCH_RADIUS, 1.5 + random.nextDouble() * 8);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.1, 0.5, 0.1, 0.02);
        }
        if (sparks > 0 && tickCount % 4 == 0) {
            sparks--;
            List<LivingEntity> near = foes(position().subtract(0, 2, 0), 34, 12);
            if (!near.isEmpty()) {
                LivingEntity e = near.get(random.nextInt(near.size()));
                double a = random.nextDouble() * Math.PI * 2, r = sparks % 3 == 0 ? 0 : 2 + random.nextDouble() * 5;
                mark(e.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.6, 20, 0.9, ParticleTypes.ELECTRIC_SPARK, v -> v.igniteForSeconds(2), at -> {
                    for (int i = 0; i < 16; i++) level.sendParticles(ParticleTypes.LAVA, at.x, at.y + i * 0.7, at.z, 1, 0.05, 0, 0.05, 0);
                });
            }
        }
        if (gaze > 0) gazeTick(level);
    }

    /** The lamp in its halo draws a burning line over the floor, from the near side of its prey to the far side. */
    private void gazeTick(ServerLevel level) {
        gaze--;
        if (gazeFrom == null || gazeTo == null) return;
        Vec3 at = gazeFrom.lerp(gazeTo, 1 - gaze / 30.0), l = lamp();
        for (int i = 1; i < 14; i++) {
            Vec3 p = l.lerp(at, i / 14.0);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.002);
        }
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.1, at.z, 6, 0.4, 0.05, 0.4, 0.02);
        for (LivingEntity e : foes(at, 1.3, 2.6)) if (e.hurt(damageSources().mobAttack(this), attackPower(1.0))) e.igniteForSeconds(4);
        if (gaze % 3 == 0) mark(at, 1.2, 24, 0.5, ParticleTypes.SMALL_FLAME, e -> e.igniteForSeconds(3), null);
        if (gaze % 6 == 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.9F, 1.5F);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (t == null || !(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.SIGNAL && id.equals("lamp_gaze")) {
            Vec3 l = lamp();
            sl.sendParticles(ParticleTypes.FLASH, l.x, l.y, l.z, 1, 0, 0, 0, 0);
            sl.playSound(null, l.x, l.y, l.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2F, 1.6F);
            Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize(), side = new Vec3(-d.z, 0, d.x).scale(random.nextBoolean() ? 1 : -1);
            gazeFrom = t.position().subtract(d.scale(3)).subtract(side.scale(7));
            gazeTo = t.position().add(d.scale(2)).add(side.scale(8));
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        Vec3 floor = new Vec3(getX(), t.getY(), getZ());
        switch (id) {
            case "lamp_gaze" -> gaze = 30;
            case "reach_down" -> {
                Vec3 at = position().add(facing().scale(4.4)).subtract(0, hangs() ? cablesLeft() * RedMobRules.HANG_PER_CABLE : 0, 0);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), at.x, at.y + 0.2, at.z, 50, 1.2, 0.2, 1.2, 0.2);
            }
            case "cable_lash" -> {
                Vec3 d = t.position().subtract(floor).multiply(1, 0, 1).normalize();
                int n = (int) Math.min(22, floor.distanceTo(t.position()) + 5);
                for (int i = 3; i < n; i += 2) mark(floor.add(d.scale(i)), 1.4, 8 + i / 2, 0.9, ParticleTypes.CRIT, e -> {
                    Vec3 in = position().subtract(e.position()).multiply(1, 0, 1).normalize();
                    e.setDeltaMovement(in.x * 1.25, 0.42, in.z * 1.25);
                    e.hurtMarked = true;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                }, null);
            }
            case "great_drop" -> {
                Vec3 at = t.position();
                Vec3 d = at.subtract(position());
                setDeltaMovement(d.x * 0.16, 0.1, d.z * 0.16);
                hasImpulse = true;
                mark(at, 4.2, 16, 1.5, ParticleTypes.CLOUD, e -> e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0)), b -> {
                    sl.playSound(null, b.x, b.y, b.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2F, 0.5F);
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), b.x, b.y + 0.3, b.z, 120, 2.4, 0.3, 2.4, 0.3);
                });
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    mark(at.add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 1.7, 30, 0.9, ParticleTypes.CLOUD, null, null);
                }
            }
            case "call_down" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 3 : 2); i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    Mob m = callHelper(sl, RedEntities.LATTICE_HUSK.get(), t.position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7));
                    if (m instanceof LatticeHuskEntity h) h.comeDown(16 + i * 5);
                }
            }
            case "falling_sparks" -> sparks = bossPhase() >= 2 ? 20 : 13;
            case "unspool" -> {
                // Four arms of loose cable turn once round it; the gaps between them turn too.
                double turn = random.nextDouble() * Math.PI * 2;
                for (int step = 0; step < 14; step++) for (int arm = 0; arm < 4; arm++) {
                    double a = turn + arm * Math.PI / 2 + step * 0.12;
                    for (int r = 3 + step % 2; r < 20; r += 4) mark(floor.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.25, 16 + step * 5, 0.9, ParticleTypes.CRIT, null, null);
                }
            }
            default -> { }
        }
    }

    @Override
    protected void onPhaseTwo(ServerLevel level) {
        for (int i = 0; i < CABLES; i++) cut(level, i, null, false);
        puff(ParticleTypes.CLOUD, 50, 2.5);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : amount * (1F - RedMobRules.CABLE_GUARD * cablesLeft()));
    }

    @Override
    public void resetFight() {
        super.resetFight();
        java.util.Arrays.fill(cableHealth, 1F);
        entityData.set(DATA_CABLES, 0b1111);
        sparks = gaze = 0;
        told = false;
    }

    // ---------------------------------------------------------------- what the client draws

    @Override
    public List<Strand> strands(float partial) {
        List<Strand> out = new ArrayList<>();
        if (!hangs()) return out;
        Vec3 at = getPosition(partial);
        for (int i = 0; i < CABLES; i++) {
            if (!cableHolds(i)) continue;
            Vec3 ring = spoke(i, RedMobRules.RING_RADIUS, RedMobRules.RING_HEIGHT), winch = spoke(i, RedMobRules.WINCH_RADIUS, 1.3);
            Vec3 out2 = ring.subtract(at).multiply(1, 0, 1).normalize();
            out.add(new Strand(at.add(out2.scale(0.9)).add(0, getBbHeight() * 0.72, 0), ring, 0.16F));
            out.add(new Strand(winch, spoke(i, RedMobRules.WINCH_RADIUS, RedMobRules.RING_HEIGHT), 0.16F));
        }
        return out;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return hangs() ? new AABB(middle(), middle()).inflate(24, 0, 24).expandTowards(0, 92, 0).minmax(getBoundingBox()) : super.getBoundingBoxForCulling().inflate(3);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Cables", entityData.get(DATA_CABLES));
        tag.putLong("Middle", entityData.get(DATA_MIDDLE).asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("Cables")) return;
        entityData.set(DATA_CABLES, tag.getInt("Cables"));
        entityData.set(DATA_MIDDLE, BlockPos.of(tag.getLong("Middle")));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.BELL_RESONATE; }
    @Override public String debugLabel() { return "Suspended Saint"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.CONDUIT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.COPPER_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BELL_BLOCK; }
    @Override public float getVoicePitch() { return 0.5F; }
}
