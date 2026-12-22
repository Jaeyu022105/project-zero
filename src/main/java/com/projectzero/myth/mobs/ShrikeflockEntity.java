package com.projectzero.myth.mobs;

import com.projectzero.myth.MythRules;
import com.projectzero.myth.projectile.BronzeQuillArrowEntity;
import com.projectzero.registry.ModItems;
import com.projectzero.wave.base.WaveFlyer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Shrikeflock (Rank C, Beast — DESIGN-DOCUMENT.md §33e).
 * Circles at height and fires 3 staggered bronze quill arrows at a target.
 * A loud noise within 24 blocks (bell, firework, goat horn, Captain's War Horn) scatters the flock for 20 s.
 *
 * <p>Parts for Claude's model: {@code body, head, beak, wing_l, wing_r, tail_fan, leg_l, leg_r}.
 * Synced state: {@code scattered} (boolean), action byte from {@link WaveFlyer}.
 * TODO(claude-sound): replace vanilla parrot/arrow sounds with metallic bronze feather shriek.
 */
public class ShrikeflockEntity extends WaveFlyer {
    private static final EntityDataAccessor<Boolean> DATA_SCATTERED =
            SynchedEntityData.defineId(ShrikeflockEntity.class, EntityDataSerializers.BOOLEAN);

    private int scatterTicks = 0;
    private @Nullable Vec3 scatterAwayFrom = null;
    private int volleyCooldown = 40;
    private int volleyRemaining = 0;
    private int volleyDelay = 0;
    private double orbitAngle = 0.0;

    public ShrikeflockEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 20;
        this.orbitAngle = level.getRandom().nextDouble() * Math.PI * 2.0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(28.0, 0.55)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SCATTERED, false);
    }

    public boolean isScattered() {
        return entityData.get(DATA_SCATTERED);
    }

    public void scatterFrom(Vec3 sourcePos, int ticks) {
        scatterTicks = ticks;
        scatterAwayFrom = sourcePos;
        entityData.set(DATA_SCATTERED, true);
        volleyRemaining = 0;
        setTarget(null);
        playSound(SoundEvents.PARROT_IMITATE_PHANTOM, 1.1F, 1.4F);
    }

    /** Scatters every Shrikeflock bird within {@code radius} of {@code pos}. */
    public static int scatterFromNoise(ServerLevel level, Vec3 pos, double radius) {
        AABB box = new AABB(pos.x - radius, pos.y - radius, pos.z - radius,
                pos.x + radius, pos.y + radius, pos.z + radius);
        int count = 0;
        for (ShrikeflockEntity bird : level.getEntitiesOfClass(ShrikeflockEntity.class, box)) {
            if (bird.position().distanceToSqr(pos) <= radius * radius) {
                bird.scatterFrom(pos, MythRules.SHRIKEFLOCK_SCATTER_TICKS);
                count++;
            }
        }
        return count;
    }

    @Override
    protected void addOwnGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> !isScattered()));
    }

    @Override
    protected void waveServerTick() {
        if (isScattered()) {
            scatterTicks--;
            if (scatterAwayFrom != null) {
                Vec3 away = position().subtract(scatterAwayFrom);
                double hLen = Math.hypot(away.x, away.z);
                if (hLen < 0.01) {
                    away = new Vec3(random.nextGaussian(), 0, random.nextGaussian()).normalize();
                } else {
                    away = new Vec3(away.x / hLen, 0, away.z / hLen);
                }
                Vec3 dest = position().add(away.x * 12.0, 4.0, away.z * 12.0);
                getMoveControl().setWantedPosition(dest.x, dest.y, dest.z, 1.6);
            }
            if (scatterTicks <= 0) {
                entityData.set(DATA_SCATTERED, false);
                scatterAwayFrom = null;
            }
            return;
        }

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;

        // Circle high above the target.
        orbitAngle += 0.08;
        double r = 9.0;
        double tx = target.getX() + Math.cos(orbitAngle) * r;
        double ty = target.getY() + 8.0 + Math.sin(orbitAngle * 0.7) * 1.5;
        double tz = target.getZ() + Math.sin(orbitAngle) * r;
        getMoveControl().setWantedPosition(tx, ty, tz, 1.25);
        getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (volleyRemaining > 0) {
            if (--volleyDelay <= 0) {
                fireQuill(target);
                volleyRemaining--;
                volleyDelay = MythRules.SHRIKEFLOCK_VOLLEY_SPACING;
            }
        } else if (--volleyCooldown <= 0 && distanceToSqr(target) < 28.0 * 28.0 && hasLineOfSight(target)) {
            volleyRemaining = MythRules.SHRIKEFLOCK_VOLLEY_COUNT;
            volleyDelay = 4;
            volleyCooldown = MythRules.SHRIKEFLOCK_VOLLEY_COOLDOWN + random.nextInt(40);
            playAction(ACT_COIL, 10);
        }
    }

    private void fireQuill(LivingEntity target) {
        BronzeQuillArrowEntity arrow = new BronzeQuillArrowEntity(level(), this,
                new ItemStack(ModItems.BRONZE_QUILL_ARROW.get()), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        double dx = target.getX() - getX();
        double dy = target.getY(0.55) - arrow.getY();
        double dz = target.getZ() - getZ();
        double horiz = Math.hypot(dx, dz);
        arrow.shoot(dx, dy + horiz * 0.12, dz, 1.7F, 4.5F);
        level().addFreshEntity(arrow);
        level().playSound(null, blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 0.9F, 1.4F);
        playAction(ACT_STRIKE, 6);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }
}
