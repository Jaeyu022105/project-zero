package com.projectzero.reach.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.reach.ReachContent;
import com.projectzero.reach.ReachRules;
import com.projectzero.reach.ReachTowers;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Bound Veilkeeper, the Seventh Hour (§28b): a judge twelve blocks tall, chained to four pillars before a clock whose
 * hours are swords. The clock turns, and the sword that comes to the top is the next one down; the chime climbs with the hour.
 * By quarters of his life: chains at three, swords round the dial at six, at nine he breaks two chains and walks, and at
 * twelve every sword comes down round one safe lane that turns with the ring.
 */
public class VeilkeeperEntity extends DenBossEntity {
    public static final String MOB_KEY = "veilkeeper";
    private static final EntityDataAccessor<Integer> QUARTER = SynchedEntityData.defineId(VeilkeeperEntity.class, EntityDataSerializers.INT);
    /** Hours the clock has turned since the fight began. */
    private static final EntityDataAccessor<Integer> HOUR = SynchedEntityData.defineId(VeilkeeperEntity.class, EntityDataSerializers.INT);
    /** One bit for each sword that is not on the clock. */
    private static final EntityDataAccessor<Integer> GONE = SynchedEntityData.defineId(VeilkeeperEntity.class, EntityDataSerializers.INT);
    private static final net.minecraft.resources.ResourceLocation BOUND = com.projectzero.ProjectZero.id("veilkeeper_bound");
    private static final int VOLLEYS = 14, VOLLEY_EVERY = 11;

    private Vec3 line = Vec3.ZERO;
    /** The twelfth hour: volleys left, the direction of the lane and which way it turns. */
    private int volleys, volleyClock;
    private double lane, turning;
    /** The dial attack: hours left to strike. */
    private int striking, strikeClock;
    /** Client: the clock's angle as drawn. */
    public float dial, dialOld;

    public VeilkeeperEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 2400, BossEvent.BossBarColor.WHITE);
        addPart("chest", 3.6F, 4.0F, 1F, 0, 5.0);
        addPart("head", 2.2F, 2.8F, 1.3F, 0.2, 9.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(QUARTER, 1);
        b.define(HOUR, 0);
        b.define(GONE, 0);
    }

    public int quarter() { return entityData.get(QUARTER); }
    public boolean onClock(int hour) { return (entityData.get(GONE) & 1 << hour % 12) == 0; }

    /** Attacks unlock by quarter. */
    @Override public int bossPhase() { return quarter(); }
    /** His loose chains show once he walks. */
    @Override public int waveForm() { return quarter() >= 3 ? 2 : 1; }
    @Override protected void registerGoals() { standardGoals(1.0, 5.0, true); }
    @Override protected boolean leavesBody() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(14, 16, 14); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "chain_lash" -> "claw";
            case "chain_snare" -> "haul";
            case "hour_cleave" -> "slam";
            case "judges_step" -> "charge";
            case "bound_kick" -> "shove";
            case "round_the_dial", "twelfth_hour" -> "cast";
            default -> "invoke";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if (volleys > 0 || striking > 0) return attack.id().equals("chain_lash") || attack.id().equals("bound_kick");
        return true;
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected void fightTick(ServerLevel level) {
        int q = Mth.clamp(4 - (int) Math.floor(getHealth() / getMaxHealth() * 4 - 1.0E-4), 1, 4);
        if (q > quarter() && isAlive()) next(level, quarter() + 1);
        bind(quarter() < 3);
        // A missing sword is back in its place some time later.
        if (tickCount % 34 == 0 && entityData.get(GONE) != 0 && volleys == 0) entityData.set(GONE, entityData.get(GONE) & entityData.get(GONE) - 1);
        if (striking > 0 && --strikeClock <= 0) {
            strikeClock = quarter() >= 4 ? 7 : 9;
            striking--;
            strikeHour(level);
        }
        if (volleys > 0 && --volleyClock <= 0) {
            volleyClock = VOLLEY_EVERY;
            volleys--;
            spiral(level);
        }
        if (quarter() < 3 && tickCount % 4 == 0 && getTarget() != null) chains(level);
        if (tickCount % 5 == 0) level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 12, getZ(), 2, 5, 7, 1, 0.01);
    }

    private void next(ServerLevel level, int quarter) {
        entityData.set(QUARTER, quarter);
        attackController.startTransition(44);
        com.projectzero.combat.PoiseService.endStagger(this);
        playAction(ACT_SPECIAL, 44);
        level.playSound(null, getX(), getY() + 6, getZ(), roar(), SoundSource.HOSTILE, 3F, 0.5F);
        for (int i = 0; i < quarter * 3; i++) chime(level, i, 0.4F);
        Component said = Component.translatable("message.projectzero.veilkeeper.quarter_" + quarter).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC);
        for (ServerPlayer p : fighters(level)) p.sendSystemMessage(said);
        if (quarter == 3) {
            GroundRipple.send(level, position(), 16);
            level.playSound(null, getX(), getY() + 4, getZ(), SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 3F, 0.5F);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 6, getZ(), 160, 5, 3, 5, 0.6);
        }
        if (quarter == 4) {
            striking = 0;
            twelve();
        }
    }

    /** While he is bound he turns on his spot and nothing more. */
    private void bind(boolean bound) {
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(BOUND) == bound) return;
        if (bound) speed.addTransientModifier(new AttributeModifier(BOUND, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else speed.removeModifier(BOUND);
    }

    /** From his wrists and shoulders to the four pillars. */
    private void chains(ServerLevel level) {
        Vec3 mid = arenaMiddle();
        int i = random.nextInt(4);
        Vec3 pillar = mid.add((i & 1) == 0 ? -13 : 13, 15, (i & 2) == 0 ? -13 : 13), hand = position().add(0, i < 2 ? 5 : 9, 0);
        Vec3 d = pillar.subtract(hand);
        for (int k = 1; k < 16; k++) {
            Vec3 at = hand.add(d.scale(k / 16.0)).add(0, -2.4 * Math.sin(k / 16.0 * Math.PI), 0);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    private void chime(ServerLevel level, int hour, float loud) {
        level.playSound(null, getX(), getY() + 8, getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 3F * loud, 0.55F + Math.floorMod(hour, 12) * 0.12F);
        level.playSound(null, getX(), getY() + 8, getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.6F * loud, 0.5F + Math.floorMod(hour, 12) * 0.05F);
    }

    /** The clock moves on by one; the sword now at the top leaves it. */
    private int turn(ServerLevel level) {
        int h = entityData.get(HOUR) + 1;
        entityData.set(HOUR, h);
        entityData.set(GONE, entityData.get(GONE) | 1 << h % 12);
        chime(level, h, 1F);
        return h;
    }

    /** One sword over a spot: it hangs, it falls, the floor under it breaks. */
    private void blade(ServerLevel level, Vec3 at, int hang, double radius, double damage) {
        HourBladeEntity b = ReachContent.HOUR_BLADE.get().create(level);
        if (b != null) {
            b.setPos(at.x, arenaMiddle().y, at.z);
            b.setYRot(random.nextFloat() * 360F);
            level.addFreshEntity(b.set(hang, 30));
        }
        mark(at, radius, hang, damage, ParticleTypes.END_ROD, null, p -> GroundRipple.send(level, p, radius + 1.5));
    }

    /** Where hour {@code h} lies on the clock in the floor: twelve is at the far wall, behind him. */
    private Vec3 dialSpot(int h, double r) {
        double a = h * Math.PI / 6;
        return arenaMiddle().add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private void strikeHour(ServerLevel level) {
        int h = turn(level);
        for (double r = 6; r <= 18; r += 6) blade(level, dialSpot(h, r), 22, 2.6, 1.0);
        if (quarter() >= 4) blade(level, dialSpot(h + 6, 9), 22, 2.6, 1.0);
    }

    private void twelve() {
        LivingEntity t = getTarget();
        Vec3 d = (t == null ? facing() : t.position().subtract(arenaMiddle())).multiply(1, 0, 1);
        lane = Math.atan2(d.z, d.x);
        turning = random.nextBoolean() ? 1 : -1;
        volleys = VOLLEYS;
        volleyClock = 26;
    }

    /** Everything but the lane is struck; the lane moves on by a step a person can walk. */
    private void spiral(ServerLevel level) {
        turn(level);
        lane += turning * 0.26;
        Vec3 mid = arenaMiddle();
        boolean odd = volleys % 2 == 0;
        for (int ring = 0; ring < 3; ring++) {
            double r = (odd ? 5.2 : 7.4) + ring * 5.4;
            int n = 4 + ring * 2;
            for (int i = 0; i < n; i++) {
                double off = 0.62 + (Math.PI * 2 - 1.24) * (i + (odd ? 0.25 : 0.75)) / n;
                blade(level, mid.add(Math.cos(lane + off) * r, 0, Math.sin(lane + off) * r), 24, 2.3, 1.15);
            }
        }
        // The lane itself is lit, so that it can be read.
        for (double r = 3; r < 20; r += 1.2) level.sendParticles(ParticleTypes.WAX_OFF, mid.x + Math.cos(lane) * r, mid.y + 0.3, mid.z + Math.sin(lane) * r, 3, 0.5, 0.05, 0.5, 0);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 hand = position().add(facing().scale(2)).add(0, 5.5, 0);
        if (id.equals("chain_snare") && phase == EnemyAttackPhase.SIGNAL && t != null) {
            line = t.position().add(0, 0.9, 0).subtract(hand).normalize();
            ReachRules.trail(sl, hand, line, 7, ParticleTypes.CRIT);
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "chain_lash" -> {
                for (int i = -5; i <= 5; i++) ReachRules.trail(sl, hand, facing().yRot(i * 0.2F).add(0, -0.45, 0).normalize(), 9, ParticleTypes.CRIT);
                GroundRipple.send(sl, position().add(facing().scale(5)), 7);
            }
            case "chain_snare" -> {
                ReachRules.trail(sl, hand, line, 24, ParticleTypes.ENCHANTED_HIT);
                ReachRules.hook(this, hand, line, 24, 1.5, attackPower(0.45), 2.9);
            }
            case "hour_falls" -> {
                if (t == null) return;
                int n = quarter() + 1;
                for (int i = 0; i < n; i++) {
                    turn(sl);
                    Vec3 step = t.position().subtract(t.xo, t.yo, t.zo).multiply(1, 0, 1).scale(10);
                    blade(sl, t.position().add(step.scale(i * 0.5)).add((random.nextDouble() - 0.5) * 3 * i, 0, (random.nextDouble() - 0.5) * 3 * i), 20 + i * 8, 2.7, 1.15);
                }
            }
            case "round_the_dial" -> {
                striking = 12;
                strikeClock = 1;
            }
            case "hour_cleave" -> {
                turn(sl);
                GroundRipple.send(sl, position().add(facing().scale(5)), 9);
                for (int i = 1; i <= 7; i++) mark(position().add(facing().scale(2 + i * 2.4)), 2.0, 3 + i * 2, 1.0, ParticleTypes.CRIT, null, null);
            }
            case "judges_step" -> GroundRipple.send(sl, position(), 10);
            case "twelfth_hour" -> twelve();
            default -> { }
        }
    }

    // ------------------------------------------------------------------ the clock, as seen

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        dialOld = dial;
        float to = -entityData.get(HOUR) * 30F;
        dial = Math.abs(to - dial) > 400 ? to : dial + (to - dial) * 0.28F;
        if (dial == to) dialOld = to;
    }

    // ------------------------------------------------------------------ housekeeping

    @Override
    public void resetFight() {
        super.resetFight();
        entityData.set(QUARTER, 1);
        entityData.set(GONE, 0);
        volleys = striking = 0;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl) {
            for (int i = 0; i < 12; i++) chime(sl, i, 0.6F);
            ReachTowers.onFell(sl, this);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Quarter", quarter());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(QUARTER, Mth.clamp(tag.getInt("Quarter"), 1, 4));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.WITHER_SPAWN; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.CHAIN_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_DAMAGE; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BEACON_DEACTIVATE; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override protected float getSoundVolume() { return 3F; }
}
