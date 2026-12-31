package com.projectzero.giants;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.HoarCold;
import com.projectzero.fx.GroundRipple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The two kinds of giant that walk the islands (DESIGN-DOCUMENT §36s), sworn enemies of each other. The frost giant is the
 * slower and tougher in its feet: a glacier for a club, a stamp that freezes the ground in rings, ice falling in its second
 * half. The fire giant is all reach: a burning cleaver, a road of fire along the ground, embers from the sky. Rain and water
 * weaken it, as heat hurts the other.
 */
public class ElementGiantEntity extends GiantEntity {
    private static final ResourceLocation WET = com.projectzero.ProjectZero.id("giant_wet");
    private final boolean fire;

    public static ElementGiantEntity frost(EntityType<? extends Monster> type, Level level) { return new ElementGiantEntity(type, level, false); }
    public static ElementGiantEntity fire(EntityType<? extends Monster> type, Level level) { return new ElementGiantEntity(type, level, true); }

    private ElementGiantEntity(EntityType<? extends Monster> type, Level level, boolean fire) {
        super(type, level, fire ? "fire_giant" : "frost_giant", GiantRules.XP, fire ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
        this.fire = fire;
        if (fire) getPersistentData().putString("pz_boss_kind", com.projectzero.combat.BossAffinity.Kind.INFERNAL.name());
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, ElementGiantEntity.class, 20, true, false, this::isRival));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(GiantRules.HEALTH, GiantRules.ATTACK, GiantRules.SPEED, GiantRules.ARMOR).add(Attributes.FOLLOW_RANGE, 36);
    }

    public boolean isFire() { return fire; }
    private boolean isRival(LivingEntity e) { return e instanceof ElementGiantEntity g && g.fire != fire; }

    @Override protected void registerGoals() { standardGoals(1.0, 4.4, true); }
    @Override public boolean removeWhenFarAway(double d) { return !hasCustomName() || getHealth() >= getMaxHealth(); }
    @Override public boolean isValidAttackVictim(LivingEntity e, boolean valid) { return isRival(e) || super.isValidAttackVictim(e, valid); }
    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override public boolean canFreeze() { return fire && super.canFreeze(); }

    /** Any light, out in the open, rarely, and never two near each other. */
    public static boolean canSpawn(EntityType<? extends Mob> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (reason != MobSpawnType.NATURAL) return reason != MobSpawnType.CHUNK_GENERATION;
        return random.nextInt(GiantRules.SPAWN_ONE_IN) == 0 && level.canSeeSky(pos) && level.getFluidState(pos.below()).isEmpty()
                && level.getEntitiesOfClass(ElementGiantEntity.class, new AABB(pos).inflate(GiantRules.SPAWN_APART)).isEmpty();
    }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "wide_sweep" -> "claw";
            case "stamp" -> "quake";
            case "boulder" -> "shoot";
            case "fire_road" -> "thrust";
            case "icefall", "ember_rain" -> "invoke";
            default -> "slam";
        };
    }

    private ParticleOptions look() { return fire ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE; }

    private void touch(LivingEntity e) {
        if (fire) e.igniteForSeconds(4);
        else {
            HoarCold.chill(e, 90);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
        }
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (id.equals("boulder")) {
            throwAt(phase, fire ? GiantBoulderEntity.Kind.MAGMA : GiantBoulderEntity.Kind.ICE, 1.0);
            return;
        }
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        boolean two = bossPhase() >= 2;
        Vec3 f = facing();
        switch (id) {
            case "great_slam" -> {
                Vec3 at = position().add(f.scale(5));
                puffAt(sl, at, 60);
                if (two) for (int i = -2; i <= 2; i++) if (i != 0) mark(at.add(f.yRot(i * 0.75F).scale(4.2)), 1.7, 14, 0.6, look(), this::touch, null);
            }
            case "stamp" -> {                                       // rings going out from the foot; stand still between two of them
                GroundRipple.send(sl, position(), 9);
                for (int ring = 0; ring < (two ? 3 : 2); ring++) {
                    double r = 4.2 + ring * 4.0;
                    int n = (int) Math.round(r * 1.25);
                    for (int i = 0; i < n; i++) {
                        double a = (i + ring * 0.5) * Math.PI * 2 / n;
                        mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.5, 14 + ring * 13, 0.55, look(), this::touch, null);
                    }
                }
            }
            case "fire_road" -> {
                for (int arm = two ? -1 : 0; arm <= (two ? 1 : 0); arm++) {
                    Vec3 d = f.yRot(arm * 0.5F);
                    for (int i = 0; i < 8; i++) mark(position().add(d.scale(5 + i * 2.6)), 1.7, 10 + i * 3, 0.8, look(), this::touch, null);
                }
            }
            case "icefall", "ember_rain" -> {
                for (LivingEntity e : foes(position(), 28, 12)) drop(sl, e.position(), 22);
                for (int i = 0; i < 11; i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 15;
                    drop(sl, position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 20 + i * 4);
                }
            }
            default -> { }
        }
    }

    /** Something falls out of the sky onto a marked place. */
    private void drop(ServerLevel level, Vec3 at, int ticks) {
        mark(at, 2.0, ticks, 0.85, look(), this::touch, p -> {
            for (int i = 0; i < 9; i++) level.sendParticles(look(), p.x, p.y + 8 - i * 0.9, p.z, 6, 0.15, 0.3, 0.15, 0.02);
            level.playSound(null, p.x, p.y, p.z, fire ? SoundEvents.FIRECHARGE_USE : SoundEvents.GLASS_BREAK, getSoundSource(), 1.2F, 0.6F);
        });
    }

    private void puffAt(ServerLevel level, Vec3 at, int n) {
        level.sendParticles(look(), at.x, at.y + 0.4, at.z, n, 1.8, 0.4, 1.8, 0.08);
    }

    @Override protected void restTick(ServerLevel level) { super.restTick(level); weather(level); }

    @Override protected void fightTick(ServerLevel level) { super.fightTick(level); weather(level); }

    private void weather(ServerLevel level) {
        if (tickCount % 4 == 0) level.sendParticles(fire ? ParticleTypes.LAVA : ParticleTypes.SNOWFLAKE, getX(), getY() + 5.2, getZ(), fire ? 1 : 3, 1.0, 1.4, 1.0, 0.02);
        if (!fire || tickCount % 10 != 0) return;
        boolean wet = isInWaterRainOrBubble();
        for (var what : java.util.List.of(Attributes.ATTACK_DAMAGE, Attributes.MOVEMENT_SPEED)) {
            var a = getAttribute(what);
            if (a == null || a.hasModifier(WET) == wet) continue;
            if (wet) a.addTransientModifier(new AttributeModifier(WET, what == Attributes.ATTACK_DAMAGE ? GiantRules.WET_ATTACK : GiantRules.WET_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            else a.removeModifier(WET);
        }
        if (wet) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 4, getZ(), 14, 1.4, 1.8, 1.4, 0.03);
            level.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, getSoundSource(), 0.6F, 0.6F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(fire ? DamageTypeTags.IS_FREEZING : DamageTypeTags.IS_FIRE)) amount *= GiantRules.WEAKNESS;
        return super.hurt(source, amount);
    }

    @Override public void onAttackHit(com.projectzero.combat.enemy.EnemyAttack attack, LivingEntity target) { touch(target); }
}
