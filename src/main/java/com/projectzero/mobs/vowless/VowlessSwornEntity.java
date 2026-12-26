package com.projectzero.mobs.vowless;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Surface;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Vowless Sworn (C-rank, roster round 2): the line knight, a longsword and a kite shield on an empty suit of
 * plate. Between its own swings it keeps the shield up: frontal hits land at half (a Blunt blow still rings
 * through). Attacks: {@code oath_cut} (a two-step diagonal) and {@code shield_bash}.
 */
public class VowlessSwornEntity extends AbstractVowlessKnightEntity {
    public static final String MOB_KEY = "vowless_sworn";

    public VowlessSwornEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 28);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, VowlessRules.SWORN_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, VowlessRules.SWORN_ATTACK)
                .add(Attributes.ARMOR, VowlessRules.SWORN_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, VowlessRules.SWORN_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void addCombatGoals() {
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 2.6, 0.3F) {
            @Override public boolean canUse() { return !isSaluting() && isChampion() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !isSaluting() && isChampion() && super.canContinueToUse(); }
        });
    }

    @Override
    protected float modifyIncoming(DamageSource source, float amount) {
        if (!attackController.isIdle()) return amount;
        if (AffinityService.incomingTags(source, this).contains(DamageTag.BLUNT)) return amount;
        Entity src = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (src == null) return amount;
        Vec3 to = src.position().subtract(this.position());
        double yaw = Math.toDegrees(Math.atan2(-to.x, to.z));
        if (Math.abs(Mth.wrapDegrees(yaw - this.yBodyRot)) > 65) return amount;
        HitSounds.guard(this, source, Surface.IRON_SHIELD);
        return amount * VowlessRules.SWORN_SHIELD_MULT;
    }

    @Override public String debugLabel() { return "Vowless Sworn"; }
}
