package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Gravemoth (D-rank Beast, roster round 1): a moth with broad grey dust wings. It flutters in and beats its
 * wings into a dust cloud ({@code dust_veil}) that blinds anyone standing in it until they step out; it also
 * nips ({@code moth_nip}). Light draws it: idle moths drift toward lamps, and a hunter holding a torch or
 * lantern is noticed from much farther away.
 */
public class GravemothEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "gravemoth";

    public GravemothEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BeastRules.MOTH_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BeastRules.MOTH_ATTACK)
                .add(Attributes.FLYING_SPEED, BeastRules.MOTH_FLY_SPEED)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 18.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FlutterAtTargetGoal());
        this.goalSelector.addGoal(5, new SeekLightGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, GravemothEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> holdsLight(p) || p.distanceToSqr(this) < 16 * 16) {
            @Override
            protected double getFollowDistance() {
                return BeastRules.MOTH_LIGHT_LURE_RANGE;
            }
        });
    }

    public static boolean holdsLight(LivingEntity e) {
        return isLight(e.getMainHandItem()) || isLight(e.getOffhandItem());
    }

    private static boolean isLight(ItemStack s) {
        return s.is(Items.TORCH) || s.is(Items.SOUL_TORCH) || s.is(Items.LANTERN) || s.is(Items.SOUL_LANTERN)
                || s.is(Items.GLOWSTONE) || s.is(Items.SHROOMLIGHT) || s.is(Items.SEA_LANTERN) || s.is(ItemTags.CANDLES)
                || s.is(Items.JACK_O_LANTERN) || s.is(Items.REDSTONE_TORCH);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !"dust_veil".equals(attack.id())) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        AreaEffectCloud cloud = new AreaEffectCloud(sLevel, this.getX(), this.getY() - 0.8, this.getZ());
        cloud.setOwner(this);
        cloud.setRadius(BeastRules.DUST_RADIUS);
        cloud.setRadiusOnUse(0F);
        cloud.setRadiusPerTick(0F);
        cloud.setWaitTime(0);
        cloud.setDuration(BeastRules.DUST_CLOUD_TICKS);
        cloud.setParticle(ParticleTypes.WHITE_ASH);
        cloud.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BeastRules.DUST_BLIND_TICKS, 0));
        sLevel.addFreshEntity(cloud);
        sLevel.sendParticles(ParticleTypes.ASH, this.getX(), this.getY(), this.getZ(), 40, 1.2, 0.6, 1.2, 0.02);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isFlapping() {
        return !this.onGround();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && this.random.nextInt(6) == 0) {
            this.level().addParticle(ParticleTypes.WHITE_ASH, this.getRandomX(0.6), this.getY() + 0.3, this.getRandomZ(0.6), 0, -0.02, 0);
        }
    }

    /** Hover around the target at attack height between dives; yields while an attack plays. */
    private class FlutterAtTargetGoal extends Goal {
        FlutterAtTargetGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && attackController.isIdle();
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            double ang = (tickCount * 0.05) + getId();
            Vec3 spot = t.position().add(Math.cos(ang) * 1.8, 1.6, Math.sin(ang) * 1.8);
            getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
            getLookControl().setLookAt(t, 30F, 30F);
        }
    }

    /** With nothing to hunt, drift toward the nearest lamp or lit block and circle it. */
    private class SeekLightGoal extends Goal {
        private @Nullable BlockPos light;
        private int searchCooldown;

        SeekLightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null) return false;
            if (--searchCooldown > 0) return light != null;
            searchCooldown = 60;
            light = findLight();
            return light != null;
        }

        @Override
        public void tick() {
            if (light == null) return;
            double ang = tickCount * 0.08 + getId();
            getMoveControl().setWantedPosition(light.getX() + 0.5 + Math.cos(ang) * 1.3, light.getY() + 1.6,
                    light.getZ() + 0.5 + Math.sin(ang) * 1.3, 0.6);
        }

        private @Nullable BlockPos findLight() {
            BlockPos here = blockPosition();
            int r = BeastRules.MOTH_LIGHT_SEARCH;
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(here.offset(-r, -4, -r), here.offset(r, 4, r))) {
                net.minecraft.world.level.block.state.BlockState st = level().getBlockState(p);
                if (st.getLightEmission(level(), p) < 12) continue;
                // Fire, lava and campfires would burn it: only lamps and lanterns draw it in.
                if (st.is(net.minecraft.tags.BlockTags.FIRE) || st.is(net.minecraft.tags.BlockTags.CAMPFIRES)
                        || st.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)
                        || st.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)) continue;
                double d = p.distSqr(here);
                if (d < bestD) {
                    bestD = d;
                    best = p.immutable();
                }
            }
            return best;
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BAT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.BAT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BAT_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
    @Override protected float getSoundVolume() { return 0.5F; }
    @Override public String debugLabel() { return "Gravemoth"; }
}
