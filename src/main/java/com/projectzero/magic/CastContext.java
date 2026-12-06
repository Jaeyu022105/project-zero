package com.projectzero.magic;

import com.projectzero.skills.Skill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Everything a spell needs when it fires (MAGIC-COMBAT-PLAN §12a).
 *
 * @param tier        charge tier reached (0 = quick-cast; 0 for snap spells too)
 * @param maxTier     the spell's charge tiers (0 for snap)
 * @param chargeMult  quick 0.5 .. wand 1.25 / staff 1.6
 * @param scale       spell size: wand 0.65, staff 1.0
 * @param power       catalyst power (0.7 with no catalyst)
 * @param wand        cast at wand scale
 * @param level       player level, or the test wand's test level
 * @param pInt        Intelligence points used for spell power
 * @param skillTierMult the spell's upgrade tier multiplier (tiers II-V)
 * @param chainStep   Mana Bolt chain step (0, 1, 2)
 * @param skillTier   the spell's upgrade tier (1..5): III adds the reaction rider, IV widens areas and
 *                    splits projectiles, V shortens the cooldown (§10f)
 */
public record CastContext(ServerPlayer player, Skill skill, SpellSpec spec, int tier, int maxTier,
                          double chargeMult, double scale, double power, boolean wand, int level, int pInt,
                          double skillTierMult, int chainStep, int skillTier) {

    public boolean quick() {
        return maxTier > 0 && tier == 0;
    }

    public boolean fullCast() {
        return maxTier > 0 && tier >= maxTier;
    }

    /**
     * spellDamage = base × (1 + spellPower) × catalystPower × chargeMult × skill tier × environment.
     * Affinity and reactions apply on hit.
     */
    public double damage(double base) {
        return base * (1.0 + MagicRules.spellPower(pInt)) * power * chargeMult * skillTierMult
                * MagicRules.environmentMult(spec.element(), player.serverLevel(), player.blockPosition())
                * ManaControl.veilDamageMult(player)
                * MageProgress.jobPowerMult(player, spec.element())
                * com.projectzero.magic.armor.MageArmor.powerMult(player, spec.element());
    }

    /** Area and size scale (wand ×0.65). */
    public double size(double base) {
        return base * scale;
    }

    /** Area scale of a non-ultimate spell: wand ×0.65 and tier IV, times the big-spell area knob. */
    public double areaScale() {
        return scale * MagicRules.SPELL_AREA_SCALE;
    }

    /** {@code base} blocks of area, scaled by {@link #areaScale()}. */
    public double area(double base) {
        return base * areaScale();
    }

    /** Where spells leave the catalyst: in front of the main hand, a little below the eye. */
    public Vec3 castOrigin() {
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? Vec3.ZERO : right.normalize();
        double side = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 0.32 : -0.32;
        return player.getEyePosition().add(look.scale(0.6)).add(right.scale(side)).add(0, -0.22, 0);
    }
}
