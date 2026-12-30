package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.mobs.boss.BossHitPart;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ninelamp of the Spirit Bamboo Sea: a fox with a lantern at the end of each of its nine tails. Every lantern that burns
 * makes its fire longer. Soul puts one out at a blow; steel has to work at the tails. With all nine dark it is only a fox.
 */
public class NinelampEntity extends LordEntity {
    private static final EntityDataAccessor<Integer> LAMPS_LIT = SynchedEntityData.defineId(NinelampEntity.class, EntityDataSerializers.INT);
    private float tailHurt;
    private int relight, dark, lastSoul;

    public NinelampEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.NINELAMP, BossEvent.BossBarColor.BLUE);
        addPart("head", 1.9F, 1.8F, 1.1F, 2.6, 3.4);
        addPart("tails", 3.8F, 4.6F, 1.0F, -3.0, 2.2);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LAMPS_LIT, LordRules.LAMPS); }
    public int lamps() { return entityData.get(LAMPS_LIT); }

    @Override protected SoundEvent roar() { return SoundEvents.FOX_SCREECH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.FOX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "paw_flurry" -> "claw";
            case "lantern_volley", "fox_lanes", "ninefold_fire" -> "fans";
            case "ghost_step" -> "pounce";
            default -> "bite";
        };
    }

    // ---------------------------------------------------------------- lanterns

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        boolean hit = super.hurtFromPart(part, source, amount);
        if (hit && part.partName.equals("tails") && lamps() > 0) {
            tailHurt += amount;
            if (tailHurt >= getMaxHealth() * LordRules.LAMP_HEALTH_SHARE) {
                tailHurt = 0;
                putOut();
            }
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean soul = !level().isClientSide && source.getEntity() != null && AffinityService.incomingTags(source, this).contains(DamageTag.SOUL);
        boolean hit = super.hurt(source, amount);
        if (hit && soul && tickCount - lastSoul > 8) {
            lastSoul = tickCount;
            putOut();
        }
        return hit;
    }

    private void putOut() {
        if (lamps() <= 0 || !(level() instanceof ServerLevel sl)) return;
        entityData.set(LAMPS_LIT, lamps() - 1);
        relight = LordRules.RELIGHT_TICKS;
        cry(SoundEvents.CANDLE_EXTINGUISH, 2F, 0.8F);
        puffAt(sl, ParticleTypes.SMOKE, position().add(facing().scale(-3)).add(0, 4.5, 0), 24, 1.2);
        if (lamps() == 0) {
            dark = LordRules.DARK_TICKS;
            attackController.cancelCurrentAttack();
            PoiseService.damagePoise(this, PoiseService.maxPoise(this), source() );
        }
    }

    private net.minecraft.server.level.ServerPlayer source() { return getTarget() instanceof net.minecraft.server.level.ServerPlayer p ? p : null; }

    /** How many of a move's {@code most} pieces the burning lanterns still allow. */
    private int share(int most) { return Math.max(1, Math.round(most * lamps() / (float) LordRules.LAMPS)); }

    @Override
    protected void lordTick(ServerLevel level) {
        if (lamps() > 0 && tickCount % 6 == 0) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() - facing().x * 3, getY() + 4.6, getZ() - facing().z * 3, 1, 1.8, 0.9, 1.8, 0.005);
        if (dark > 0) {
            if (--dark == 0) {
                entityData.set(LAMPS_LIT, LordRules.LAMPS);
                cry(SoundEvents.FIRECHARGE_USE, 2F, 0.6F);
                puffAt(level, ParticleTypes.SOUL_FIRE_FLAME, position().add(0, 3, 0), 80, 3);
            }
        } else if (lamps() < LordRules.LAMPS && --relight <= 0) {
            relight = LordRules.RELIGHT_TICKS;
            entityData.set(LAMPS_LIT, lamps() + 1);
            cry(SoundEvents.FLINTANDSTEEL_USE, 1.4F, 0.7F);
        }
    }

    // ---------------------------------------------------------------- fight

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "lantern_volley" -> volley(DenGlobEntity.Kind.FOXFIRE, position().add(facing().scale(-0.5)).add(0, 6, 0), share(9), 8F, 0.55, 1.35F);
            case "fox_lanes" -> {
                // foxes of light run across the ground; between two of them there is always room
                Vec3 mid = t == null ? position() : t.position();
                double turn = random.nextDouble() * Math.PI;
                int lanes = share(two ? 6 : 4);
                for (int pass = 0; pass < (two ? 2 : 1); pass++) {
                    Vec3 dir = new Vec3(Math.cos(turn + pass * Math.PI / 2), 0, Math.sin(turn + pass * Math.PI / 2)), side = new Vec3(-dir.z, 0, dir.x);
                    for (int i = 0; i < lanes; i++) {
                        Vec3 from = mid.add(side.scale((i - (lanes - 1) * 0.5) * 5.2)).subtract(dir.scale(15));
                        row(from, dir, 11, 3, 1.5, 18 + pass * 34, 2, 0.75, ParticleTypes.SOUL_FIRE_FLAME, e -> e.igniteForSeconds(2));
                    }
                }
            }
            case "ghost_step" -> {
                if (t == null) return;
                Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                puffAt(sl, ParticleTypes.SOUL_FIRE_FLAME, position().add(0, 2, 0), 60, 1.6);
                mark(position(), 3, 24, 0.8, ParticleTypes.SOUL_FIRE_FLAME, null, null);   // what it leaves behind burns
                leap(behind, 9, 0.8, l -> {
                    puffAt(l, ParticleTypes.SOUL_FIRE_FLAME, position().add(0, 2, 0), 40, 1.4);
                    attackController.forceNextAttack("paw_flurry");
                });
            }
            case "ninefold_fire" -> {
                int arms = share(9);
                double turn = random.nextDouble() * Math.PI;
                for (int step = 0; step < 6; step++) for (int a = 0; a < arms; a++) {
                    double q = turn + a * Math.PI * 2 / arms + step * 0.16, r = 4 + step * 2.9;
                    mark(position().add(Math.cos(q) * r, 0, Math.sin(q) * r), 1.6, 20 + step * 7, 0.85, ParticleTypes.SOUL_FIRE_FLAME, e -> e.igniteForSeconds(3), null);
                }
            }
            default -> { }
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        entityData.set(LAMPS_LIT, LordRules.LAMPS);
        dark = relight = 0;
        tailHurt = 0;
    }
}
