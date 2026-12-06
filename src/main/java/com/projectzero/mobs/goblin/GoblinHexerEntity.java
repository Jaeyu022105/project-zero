package com.projectzero.mobs.goblin;

import com.projectzero.combat.enemy.EnemyAttack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Goblin Hexer: stays behind the pack, pokes weakly in melee, and casts a short-range (8 block)
 * line-of-sight curse that applies Weakness I and Slowness I for 5 seconds. The curse is a spell
 * attack (MAGIC-COMBAT-PLAN §8a): a small Hex circle opens on the Hexer and Counterseal cancels it.
 */
public class GoblinHexerEntity extends AbstractGoblinEntity {
    public GoblinHexerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseGoblinAttributes(GoblinRules.HEXER_HEALTH, GoblinRules.HEXER_ATTACK);
    }

    @Override
    public GoblinRole role() {
        return GoblinRole.HEXER;
    }

    @Override
    protected double preferredCombatDistance() {
        return GoblinRules.HEXER_PREFERRED_DIST;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return data;
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("curse".equals(attack.id())) {
            return this.hasLineOfSight(target);
        }
        return true;
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!"curse".equals(attack.id())) return;
        // Player can dodge the curse by breaking line of sight during the opening wind-up.
        if (!this.hasLineOfSight(target)) return;

        // A Mirror Ward facing the Hexer sends the curse back (MAGIC-COMBAT-PLAN §5d).
        LivingEntity victim = target;
        if (com.projectzero.magic.WardingSpells.reflectsSpell(target, this)) {
            target = this;
            if (victim instanceof net.minecraft.server.level.ServerPlayer sp) {
                com.projectzero.magic.MageProgress.analyse(sp, this, attack, com.projectzero.magic.MagicRules.ANALYSIS_REFLECT);
            }
        } else if (victim instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.projectzero.magic.MageProgress.analyse(sp, this, attack, com.projectzero.magic.MagicRules.ANALYSIS_HIT);
        }

        // Inflicts the real Hex "Curse" ailment (Affinity 2.0 §22b).
        com.projectzero.affinity.AilmentService.applyCurse(target, GoblinRules.CURSE_DURATION_TICKS);

        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1.0, target.getZ(),
                    8, 0.3, 0.4, 0.3, 0.04);
        }
    }
}
