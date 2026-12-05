package com.projectzero.mobs.hobgoblin;

import com.projectzero.combat.PoiseRules;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Hobgoblin Shieldbearer: advances steadily with its shield raised, blocking every melee and
 * projectile hit from its front 120° (converting hits into poise damage and bouncing melee
 * attackers back). Flank it, parry its {@code short_chop}, or break its poise (hammers/maces
 * deal triple guard-break poise damage).
 */
public class HobgoblinShieldbearerEntity extends AbstractHobgoblinEntity {
    private int shieldDropRecovery = 0;
    private boolean wasStaggered = false;
    private @Nullable Vec3 cachedFormationSlot;
    private int formationTimer = 0;

    public HobgoblinShieldbearerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseHobgoblinAttributes(
                HobgoblinRules.SHIELDBEARER_HEALTH,
                HobgoblinRules.SHIELDBEARER_ATTACK,
                HobgoblinRules.SHIELDBEARER_SPEED,
                HobgoblinRules.SHIELDBEARER_ARMOR,
                HobgoblinRules.SHIELDBEARER_KB_RESIST);
    }

    @Override
    public HobgoblinRole role() {
        return HobgoblinRole.SHIELDBEARER;
    }

    @Override
    protected double preferredCombatDistance() {
        return 2.3;
    }

    @Override
    protected boolean shouldUseDefaultApproach() {
        return !formationActive || cachedFormationSlot == null;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        if (this.getOffhandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        }
        return data;
    }

    @Override
    public boolean isBlocking() {
        return isShieldRaised();
    }

    /**
     * Only the front-arc check in {@link #hurt} may block. Without this, vanilla's own shield check
     * (a 180 degree front) would also block hits from the side, which must land.
     */
    @Override
    public boolean isDamageSourceBlocked(DamageSource source) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        boolean staggered = PoiseService.isStaggered(this);
        if (wasStaggered && !staggered) {
            shieldDropRecovery = HobgoblinRules.SHIELD_DROP_RECOVERY_TICKS;
        }
        wasStaggered = staggered;
        if (shieldDropRecovery > 0) {
            shieldDropRecovery--;
        }

        // Shield is up whenever not staggered, not recovering from guard break, and not mid-chop strike.
        boolean openForChop = "short_chop".equals(syncedAttackId())
                && (attackController.phase() == EnemyAttackPhase.STRIKE
                || attackController.phase() == EnemyAttackPhase.END_POSE);
        setShieldRaised(!staggered && shieldDropRecovery <= 0 && !openForChop && this.isAlive());
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (!formationActive || formationCaptainId == null || target == null || !target.isAlive()) {
            cachedFormationSlot = null;
            return;
        }
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        Entity capEnt = sLevel.getEntity(formationCaptainId);
        if (!(capEnt instanceof HobgoblinCaptainEntity captain) || !captain.isAlive()) {
            clearFormation();
            cachedFormationSlot = null;
            return;
        }

        if (--formationTimer <= 0) {
            formationTimer = HobgoblinRules.FORMATION_RECALC_INTERVAL;
            cachedFormationSlot = HobgoblinPack.computeShieldSlot(this, captain, target);
        }

        if (cachedFormationSlot != null) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSq = this.distanceToSqr(cachedFormationSlot);
            if (distSq > 0.36) {
                this.getNavigation().moveTo(cachedFormationSlot.x, cachedFormationSlot.y, cachedFormationSlot.z, 1.0);
            } else {
                this.getNavigation().stop();
                // Keep facing the player while holding the wall.
                double dx = target.getX() - this.getX();
                double dz = target.getZ() - this.getZ();
                float desired = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                this.setYRot(Mth.approachDegrees(this.getYRot(), desired, 12.0F));
                this.yBodyRot = this.getYRot();
                this.yHeadRot = this.getYRot();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && isShieldRaised() && amount > 0.0F
                && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && isBlockableHit(source)
                && isFromFront(source)) {
            handleFrontShieldBlock(source);
            return false;
        }
        return super.hurt(source, amount);
    }

    private static boolean isBlockableHit(DamageSource source) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return true;
        Entity direct = source.getDirectEntity();
        return direct instanceof LivingEntity && direct == source.getEntity();
    }

    private boolean isFromFront(DamageSource source) {
        Vec3 srcPos = source.getSourcePosition();
        if (srcPos == null && source.getDirectEntity() != null) {
            srcPos = source.getDirectEntity().position();
        }
        if (srcPos == null && source.getEntity() != null) {
            srcPos = source.getEntity().position();
        }
        if (srcPos == null) return false;

        float rad = this.yBodyRot * ((float) Math.PI / 180.0F);
        Vec3 fwd = new Vec3(-Mth.sin(rad), 0.0, Mth.cos(rad));
        Vec3 toSrc = new Vec3(srcPos.x - this.getX(), 0.0, srcPos.z - this.getZ());
        if (toSrc.lengthSqr() < 1.0E-5) return true;
        return fwd.dot(toSrc.normalize()) >= HobgoblinRules.SHIELD_FRONT_DOT_THRESHOLD;
    }

    private void handleFrontShieldBlock(DamageSource source) {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 1.1, this.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.9F, 0.9F);
        }

        Entity direct = source.getDirectEntity();
        Entity attacker = source.getEntity();
        boolean broke = false;

        if (direct instanceof LivingEntity livingAttacker && direct == attacker) {
            // Bounce melee attacker's weapon back slightly.
            livingAttacker.knockback(HobgoblinRules.SHIELD_BOUNCE_PUSHBACK,
                    this.getX() - livingAttacker.getX(),
                    this.getZ() - livingAttacker.getZ());

            if (livingAttacker instanceof ServerPlayer player) {
                double atkSpeed = WeaponFeelRules.attackSpeed(player);
                WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), atkSpeed);
                double poiseDmg = PoiseRules.meleePoiseDamage(player.getMainHandItem(), atkSpeed);
                if (wc != null && WeaponClassRules.breaksGuards(wc)) {
                    poiseDmg *= 3.0;
                }
                // Cap single-hit guard-break poise so hammers break the wall in 2-3 hits across ranks.
                double maxSingle = PoiseService.maxPoise(this) * HobgoblinRules.MAX_SINGLE_HIT_POISE_FRACTION;
                poiseDmg = Math.min(poiseDmg, maxSingle);
                broke = PoiseService.damagePoise(this, poiseDmg, player);
            } else {
                broke = PoiseService.damagePoise(this, 6.0, null);
            }
        } else if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            ServerPlayer shooter = attacker instanceof ServerPlayer sp ? sp : null;
            broke = PoiseService.damagePoise(this, HobgoblinRules.PROJECTILE_SHIELD_POISE, shooter);
        }

        if (broke) {
            shieldDropRecovery = HobgoblinRules.SHIELD_DROP_RECOVERY_TICKS;
            setShieldRaised(false);
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, this.getX(), this.getY() + 1.1, this.getZ(),
                        SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 0.85F);
            }
        }
    }
}
