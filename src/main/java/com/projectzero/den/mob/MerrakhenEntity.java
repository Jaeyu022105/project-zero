package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Merrakhen, the Walled King (D to B rank, the Relic Tomb). His treasures circle him and are thrown at whoever keeps
 * away; he calls the kneeling wardens of the hall to their feet, and while any of the court he called still stands
 * part of every blow is taken for him. From half health the hoard comes down from the roof.
 */
public class MerrakhenEntity extends DenBossEntity {
    public static final String MOB_KEY = "merrakhen";

    public MerrakhenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 200, BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.MERRAKHEN_HEALTH, DenRules.MERRAKHEN_ATTACK, DenRules.MERRAKHEN_SPEED, DenRules.MERRAKHEN_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 4.0, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "court_spears" -> "invoke";
            case "sceptre_sweep" -> "sweep";
            case "sceptre_back" -> "claw";
            case "lid_slam" -> "quake";
            case "relic_volley" -> "cast";
            default -> "call";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return attack.id().equals("court_spears") ? !shooting() : !attack.id().equals("wake_the_court") || helperCount() == 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (helperCount() > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= DenRules.COURT_DAMAGE_TAKEN;
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 2.4, getZ(), 6, 0.8, 0.9, 0.8, 0.1);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "relic_volley" -> volley(DenGlobEntity.Kind.RELIC, position().add(facing().scale(1.6)).add(0, 3.2, 0), bossPhase() >= 2 ? 6 : 4, 11, 0.7, 1.35F);
            case "lid_slam" -> puff(DUST, 26, 2.6);
            case "wake_the_court" -> {
                for (GiltWardenEntity w : sl.getEntitiesOfClass(GiltWardenEntity.class, getBoundingBox().inflate(26, 6, 26))) w.wake(getTarget());
                for (int i = 0; i < 2; i++) {
                    Vec3 at = position().add(facing().yRot((i == 0 ? 1 : -1) * Mth.HALF_PI).scale(5));
                    if (callHelper(sl, DenEntities.GILT_WARDEN.get(), at) instanceof GiltWardenEntity w) w.wake(getTarget());
                }
            }
            case "falling_treasure" -> {
                for (LivingEntity foe : foes(position(), 26, 10)) for (int i = 0; i < 7; i++) {
                    Vec3 at = i == 0 ? foe.position() : foe.position().add(random.nextGaussian() * 5, 0, random.nextGaussian() * 5);
                    mark(at, 1.9, 24 + i * 5, 1.0, ParticleTypes.WAX_ON, null, hit -> {
                        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, DenBlocks.GILT_RELIEF.get().defaultBlockState()), hit.x, hit.y + 0.4, hit.z, 26, 0.7, 0.4, 0.7, 0.2);
                        sl.playSound(null, hit.x, hit.y, hit.z, SoundEvents.COPPER_BREAK, SoundSource.HOSTILE, 1.2F, 0.7F);
                    });
                }
            }
            case "court_spears" -> courtSpears();
            default -> { }
        }
    }

    /** Spears fall in rays from the middle of the tomb outwards, like the sun on its wall. The whole sun goes off at once. */
    private void courtSpears() {
        int rays = 7, suns = bossPhase() >= 2 ? 2 : 1;
        for (int s = 0; s < suns; s++) for (int k = 0; k < 4; k++) for (int i = 0; i < rays; i++) {
            double a = (i + s * 0.5) * Math.PI * 2 / rays, r = 3 + k * 3.1;
            shot(s * 70 + k * 9, a, arenaMiddle().add(Math.cos(a) * r, 0, Math.sin(a) * r), GlyphShardEntity.Kind.SPEAR, 50 - k * 9);
        }
    }

    @Override protected SoundEvent roar() { return SoundEvents.WITHER_SKELETON_AMBIENT; }
    @Override public String debugLabel() { return "Merrakhen"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HUSK_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.COPPER_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WITHER_SKELETON_DEATH; }
    @Override public float getVoicePitch() { return 0.45F; }
}
