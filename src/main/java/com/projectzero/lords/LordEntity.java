package com.projectzero.lords;

import com.projectzero.combat.PoiseService;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.lairs.LairLord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * A biome lord (DESIGN-DOCUMENT §22j): the fight of a {@link DenBossEntity} out in the open, tied to a lair instead of a
 * gate, with a leap that lands exactly where the ground was marked.
 */
public abstract class LordEntity extends DenBossEntity implements LairLord {
    protected final LordRules.Lord lord;
    private @Nullable Vec3 leapFrom, leapTo;
    private int leapTick, leapTicks;
    private double leapHeight;
    private @Nullable Consumer<ServerLevel> onLanding;

    protected LordEntity(EntityType<? extends Monster> type, Level level, LordRules.Lord lord, BossEvent.BossBarColor color) {
        super(type, level, lord.key, lord.xp, color);
        this.lord = lord;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes(LordRules.Lord l) {
        return bossAttributes(l.health, l.attack, l.speed, l.armor);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 3.6, true); }
    @Override protected boolean leavesBody() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean isInWall() { return false; }
    @Override public boolean causeFallDamage(float distance, float mult, DamageSource source) { return false; }
    @Override public double verticalReach(com.projectzero.combat.enemy.EnemyAttack attack) { return 2.5; }

    /** True while it is doing something that no attack may cut into. */
    protected boolean busy() { return leapTo != null; }
    @Override protected boolean canFightNow() { return !busy() && super.canFightNow(); }
    @Override public boolean canStartAttack(LivingEntity target) { return !busy() && super.canStartAttack(target); }

    // ---------------------------------------------------------------- leap

    /** Flies in an arc to {@code to} in {@code ticks}, whatever stands between, and does {@code landed} there. */
    protected void leap(Vec3 to, int ticks, double height, Consumer<ServerLevel> landed) {
        leapFrom = position();
        leapTo = to;
        leapTicks = Math.max(4, ticks);
        leapTick = 0;
        leapHeight = height;
        onLanding = landed;
        getNavigation().stop();
        setNoGravity(true);
    }

    private void tickLeap(ServerLevel level) {
        if (leapTo == null || leapFrom == null) return;
        if (PoiseService.isStaggered(this)) {
            endLeap();
            return;
        }
        leapTick++;
        double t = Math.min(1, (double) leapTick / leapTicks);
        Vec3 next = leapFrom.lerp(leapTo, t).add(0, leapHeight * 4 * t * (1 - t), 0);
        setDeltaMovement(next.subtract(position()));
        hasImpulse = true;
        faceTo(leapTo);
        boolean blocked = leapTick > leapTicks / 2 && (onGround() || horizontalCollision && leapTick > leapTicks + 4);
        if (leapTick >= leapTicks + 1 && position().distanceTo(leapTo) < 2.5 || blocked || leapTick > leapTicks + 14) {
            Consumer<ServerLevel> done = onLanding;
            endLeap();
            if (done != null) done.accept(level);
        }
    }

    private void endLeap() {
        leapFrom = leapTo = null;
        onLanding = null;
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().scale(0.2));
    }

    protected void faceTo(Vec3 at) {
        double dx = at.x - getX(), dz = at.z - getZ();
        if (dx * dx + dz * dz < 0.3) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 14F));
        yBodyRot = yHeadRot = getYRot();
    }

    // ---------------------------------------------------------------- shared blows

    /** Everybody round {@code at} is struck and thrown away from it, and the ground jumps. */
    protected void slamRound(ServerLevel level, Vec3 at, double radius, double damage, double push, @Nullable Consumer<LivingEntity> also) {
        GroundRipple.send(level, at, (float) radius + 3);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, (int) (radius * 12), radius * 0.4, 0.2, radius * 0.4, 0.08);
        level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.8F, 0.7F);
        for (LivingEntity e : foes(at, radius, 3.5)) {
            if (!e.hurt(damageSources().mobAttack(this), attackPower(damage))) continue;
            throwAway(e, at, push, 0.42);
            if (also != null) also.accept(e);
        }
    }

    protected static void throwAway(LivingEntity e, Vec3 from, double push, double up) {
        Vec3 d = e.position().subtract(from);
        double far = Math.max(0.4, Math.hypot(d.x, d.z));
        e.setDeltaMovement(d.x / far * push, up, d.z / far * push);
        e.hurtMarked = true;
    }

    /** True when {@code e} stands within {@code degrees} either side of where it looks. */
    protected boolean inFront(LivingEntity e, double degrees) {
        Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
        return d.lengthSqr() < 1 || d.normalize().dot(facing()) >= Math.cos(Math.toRadians(degrees));
    }

    /** A row of marks that go off one after the other, away from {@code from} in direction {@code dir}. */
    protected void row(Vec3 from, Vec3 dir, int count, double step, double radius, int first, int each, double damage, ParticleOptions look, @Nullable Consumer<LivingEntity> onHit) {
        for (int i = 0; i < count; i++) mark(from.add(dir.scale(i * step)), radius, first + i * each, damage, look, onHit, null);
    }

    protected void puffAt(ServerLevel level, ParticleOptions p, Vec3 at, int count, double spread) {
        level.sendParticles(p, at.x, at.y, at.z, count, spread, spread * 0.6, spread, 0.05);
    }

    protected void cry(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + getBbHeight() * 0.7, getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** Where its mouth is, by the size of the hitbox. */
    protected Vec3 mouth(double forward, double up) { return position().add(facing().scale(forward)).add(0, up, 0); }

    @Override
    protected final void fightTick(ServerLevel level) {
        fallDistance = 0;
        tickLeap(level);
        lordTick(level);
    }

    protected void lordTick(ServerLevel level) {}

    // ---------------------------------------------------------------- lair

    @Override
    public void resetFight() {
        endLeap();
        super.resetFight();
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        resetFight();
        moveTo(heartPos.getX() + 0.5, heartPos.getY() + 1.0, heartPos.getZ() + 0.5, 0F, 0F);
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack trophy = LordContent.trophy(lord);
        Component name = trophy.getHoverName();
        if (!player.getInventory().add(trophy)) player.drop(trophy, false);
        player.sendSystemMessage(Component.literal("[System] ").withStyle(net.minecraft.ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.lords.trophy", name).withStyle(net.minecraft.ChatFormatting.GOLD)));
    }

    @Override
    public void die(DamageSource source) {
        setNoGravity(false);
        super.die(source);
        if (dead && level() instanceof ServerLevel sl) dismissHelpers(sl);
    }
}
