package com.projectzero.mobs.vowless;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Vowless Banneret (C-rank, roster round 2): the line's standard-bearer, a tall knight carrying a torn banner
 * on a pole. While it fights, every knight within {@link VowlessRules#BANNER_RADIUS} blocks stands firmer
 * (Resistance I, Strength I). It leads the line rather than stepping out as champion, so it fights only when
 * the line is gone or when struck. Attacks: {@code banner_sweep} (the pole swung low) and {@code rally_cry}
 * (plants the banner: nearby knights shed their wounds a little). Bring it down first. Echo in the roster.
 */
public class VowlessBanneretEntity extends AbstractVowlessKnightEntity {
    public static final String MOB_KEY = "vowless_banneret";

    public VowlessBanneretEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 36);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, VowlessRules.BANNERET_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, VowlessRules.BANNERET_ATTACK)
                .add(Attributes.ARMOR, VowlessRules.BANNERET_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, VowlessRules.BANNERET_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void addCombatGoals() {
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 3.0, 0.25F) {
            @Override public boolean canUse() { return !isSaluting() && isChampion() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !isSaluting() && isChampion() && super.canContinueToUse(); }
        });
    }

    /** It leads; it does not step out of the line to duel unless the line is empty or it is struck. */
    @Override
    protected boolean canBeChampion() {
        return false;
    }

    @Override
    public boolean isChampion() {
        if (super.isChampion()) return true;
        var foe = this.getTarget();
        if (foe == null) return true;
        // Alone with its foe, the Banneret fights.
        return this.level().getEntitiesOfClass(AbstractVowlessKnightEntity.class, foe.getBoundingBox().inflate(VowlessRules.DUEL_SEARCH_RADIUS),
                k -> k != this && k.isAlive() && k.getTarget() == foe).isEmpty();
    }

    @Override
    protected void knightServerTick() {
        super.knightServerTick();
        if (this.getTarget() == null || this.tickCount % VowlessRules.BANNER_REFRESH_TICKS != 0) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        for (AbstractVowlessKnightEntity k : sLevel.getEntitiesOfClass(AbstractVowlessKnightEntity.class,
                this.getBoundingBox().inflate(VowlessRules.BANNER_RADIUS), k -> k.isAlive())) {
            k.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, VowlessRules.BANNER_REFRESH_TICKS + 10, 0, false, true));
            k.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, VowlessRules.BANNER_REFRESH_TICKS + 10, 0, false, true));
        }
        sLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 3.0, this.getZ(), 4, 0.3, 0.2, 0.3, 0.01);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!"rally_cry".equals(attack.id()) || phase != EnemyAttackPhase.STRIKE) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        for (AbstractVowlessKnightEntity k : sLevel.getEntitiesOfClass(AbstractVowlessKnightEntity.class,
                this.getBoundingBox().inflate(VowlessRules.BANNER_RADIUS), k -> k.isAlive())) {
            k.heal(k.getMaxHealth() * 0.08F);
            sLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, k.getX(), k.getEyeY(), k.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
        }
        sLevel.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.0F, 0.6F);
    }

    @Override public String debugLabel() { return "Vowless Banneret"; }
}
