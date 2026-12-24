package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.rite.RiteRules;
import com.projectzero.rite.RiteService;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Tallyback (the Reckoning Ground, DESIGN-DOCUMENT §24c): a centipede as long as a cart with the System's count scratched
 * into every plate. It pinches, whips its tail over its head, and dives to come up under whoever stands still.
 */
public class TallybackEntity extends WaveHostile {
    public static final String MOB_KEY = "tallyback";

    /** The Reckoning Ground it came with; without one (spawn egg, commands) it is an ordinary monster. */
    private @Nullable UUID ground;
    private int sinking;
    private @Nullable Vec3 breach;

    public TallybackEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 9); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(RiteRules.TALLYBACK_HEALTH, RiteRules.TALLYBACK_ATTACK, RiteRules.TALLYBACK_SPEED, 32)
                .add(Attributes.ARMOR, RiteRules.TALLYBACK_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 2.2, true); }

    /** The last wave's elder: larger, tougher, and it hits harder. Call before scaling to a rank. */
    public void makeGreat() {
        base(Attributes.SCALE, RiteRules.GREAT_SCALE);
        base(Attributes.MAX_HEALTH, RiteRules.TALLYBACK_HEALTH * (1 + RiteRules.GREAT_HEALTH));
        base(Attributes.ATTACK_DAMAGE, RiteRules.TALLYBACK_ATTACK * (1 + RiteRules.GREAT_ATTACK));
        base(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, double value) {
        AttributeInstance a = getAttribute(what);
        if (a != null) a.setBaseValue(value);
    }

    public void belongTo(UUID ground) { this.ground = ground; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "undertow" -> "dive";
            case "overhead_lash" -> "lash";
            default -> "pincer";
        };
    }

    @Override public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return super.canPickAttack(attack, target) && (!attack.id().equals("undertow") || onGround() && landing(target) != null);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!id.equals("undertow") || !(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.WINDUP) { breach = null; dust(sl, position(), 30); }
        else if (phase == EnemyAttackPhase.SIGNAL) {
            // fully under by now: it comes up where its prey stands at this moment, so moving on is enough
            breach = t == null ? null : landing(t);
            if (breach == null) breach = position();
            teleportTo(breach.x, breach.y, breach.z);
            setDeltaMovement(Vec3.ZERO);
        } else if (phase == EnemyAttackPhase.STRIKE) dust(sl, position(), 70);
    }

    private @Nullable Vec3 landing(LivingEntity t) {
        if (t.level() != level()) return null;
        for (int y = t.getBlockY() + 1; y >= t.getBlockY() - RiteRules.DIVE_FLOOR; y--) {
            Vec3 at = standAt((ServerLevel) level(), this, t.getX(), y, t.getZ());
            if (at != null) return at;
        }
        return null;
    }

    /** Where {@code beast} would stand in this column with its feet at block {@code y}, or null when it cannot. */
    public static @Nullable Vec3 standAt(ServerLevel level, TallybackEntity beast, double x, int y, double z) {
        BlockPos under = BlockPos.containing(x, y - 1, z);
        if (!level.isLoaded(under) || !level.getFluidState(under.above()).isEmpty()) return null;
        var shape = level.getBlockState(under).getCollisionShape(level, under);
        if (shape.isEmpty()) return null;
        double top = under.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        if (top < y - 0.6 || top > y + 0.01) return null;
        return level.noCollision(beast, beast.getDimensions(beast.getPose()).makeBoundingBox(x, top + 0.01, z)) ? new Vec3(x, top, z) : null;
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (sinking > 0) {
            if (--sinking == 0) discard();
            else if (sinking % 3 == 0) dust(sl, position(), 10);
            return;
        }
        if (ground != null && tickCount % 20 == 0 && !RiteService.isOpen(ground)) sinkAway();
        EnemyAttack now = attackController.currentAttack();
        if (now != null && now.id().equals("undertow")) {
            EnemyAttackPhase p = attackController.phase();
            if (p == EnemyAttackPhase.SIGNAL) {
                // the floor over it shakes until it breaks
                dust(sl, position(), 12);
                if (tickCount % 3 == 0) playSound(SoundEvents.ROOTED_DIRT_HIT, 1.2F, 0.6F);
                getNavigation().stop();
            } else if (p == EnemyAttackPhase.WINDUP) getNavigation().stop();
        }
    }

    /** Back under the ground, for good. */
    public void sinkAway() {
        if (sinking > 0) return;
        sinking = 17;
        setInvulnerable(true);
        setTarget(null);
        attackController.reset();
        getNavigation().stop();
        playAction(ACT_VANISH, 17);
    }

    @Override protected boolean canFightNow() { return sinking == 0; }
    @Override protected boolean canWanderNow() { return sinking == 0; }

    private void dust(ServerLevel sl, Vec3 at, int count) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.3, at.z);
        var floor = sl.getBlockState(under);
        double w = getBbWidth() * 0.5;
        if (!floor.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.15, at.z, count, w, 0.15, w, 0.15);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ground != null) tag.putUUID("ReckoningGround", ground);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("ReckoningGround")) ground = tag.getUUID("ReckoningGround");
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_EGG_CRACK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) { playSound(SoundEvents.SPIDER_STEP, 0.25F, 0.7F); }
    @Override public float getVoicePitch() { return 0.55F; }
}
