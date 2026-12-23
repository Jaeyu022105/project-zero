package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Izkarath, King of the Pyre (A and S rank, the Pyrehold). Drags in whoever stays away and burns the floor under whoever
 * stays close, one half of it at a time. From half health his wings are open, and once in a while every debt falls due:
 * everybody is pulled to his feet and has to be gone again before it goes off.
 */
public class IzkarathEntity extends DenBossEntity implements PyreDemon {
    public static final String MOB_KEY = "izkarath";
    private static final int RISE_TICKS = 44;
    private boolean risen;
    /** Ticks of white lightning still to come. */
    private int judging;
    private Vec3 hookLine = Vec3.ZERO;

    public IzkarathEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 520, BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.IZKARATH_HEALTH, DenRules.IZKARATH_ATTACK, DenRules.IZKARATH_SPEED, DenRules.IZKARATH_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 4.8, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "settling_cut" -> "sweep";
            case "settling_return" -> "claw";
            case "haul_in" -> "haul";
            case "wing_fall" -> "quake";
            case "call_the_bailiffs" -> "call";
            case "white_judgement", "all_debts_due" -> "invoke";
            default -> "slam";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return switch (attack.id()) {
            case "call_the_bailiffs" -> helperCount() < 2;
            case "white_judgement" -> judging <= 0;
            default -> true;
        };
    }

    @Override
    protected void fightTick(ServerLevel level) {
        LivingEntity t = getTarget();
        if (!risen && t != null && !isShade()) {
            risen = true;
            attackController.startTransition(RISE_TICKS);
            playAction(ACT_SALUTE, RISE_TICKS);
            playSound(SoundEvents.BLAZE_AMBIENT, 2.0F, 0.4F);
            Component line = Component.translatable("message.projectzero.izkarath.rise").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC);
            for (ServerPlayer p : fighters(level)) p.displayClientMessage(line, true);
        }
        if (judging > 0 && t != null && judging-- % DenRules.JUDGEMENT_STEP == 0) {
            // Each bolt goes where its prey is heading, so running in a straight line is the one thing that does not help.
            Vec3 ahead = t.position().subtract(t.xo, t.yo, t.zo).multiply(1, 0, 1).scale(DenRules.JUDGEMENT_WARNING * 0.7);
            if (ahead.lengthSqr() > 36) ahead = ahead.normalize().scale(6);
            mark(t.position().add(ahead), 1.8, DenRules.JUDGEMENT_WARNING, 1.05, ParticleTypes.ELECTRIC_SPARK, null, this::bolt);
        }
        if (bossPhase() >= 2 && tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + getBbHeight() * 0.9, getZ(), 3, 0.9, 0.5, 0.9, 0.02);
            if (onGround() && getDeltaMovement().horizontalDistanceSqr() > 0.004) level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.1, getZ(), 1, 0.4, 0, 0.4, 0);
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        risen = false;
        judging = 0;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!(level() instanceof ServerLevel sl)) return;
        if (id.equals("haul_in") && phase == EnemyAttackPhase.SIGNAL && t != null) {
            hookLine = t.getEyePosition().subtract(hookFrom()).normalize();
            chain(sl, 6, ParticleTypes.CRIT);
        }
        if (id.equals("wing_fall") && phase == EnemyAttackPhase.END_POSE) land(sl);
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "settling_fall" -> {
                for (int i = 1; i <= (bossPhase() >= 2 ? 8 : 5); i++)
                    mark(position().add(facing().scale(2.4 + i * 2)), 1.4, 4 + i * 3, 0.9, ParticleTypes.FLAME, this::burn, null);
                puff(ParticleTypes.LAVA, 12, 1.0);
            }
            case "haul_in" -> haul(sl);
            case "brand_the_floor" -> brand();
            case "wing_fall" -> push(0, 0.62, 0);
            case "call_the_bailiffs" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 3 : 2); i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, i == 2 ? DenEntities.PYRE_CANTOR.get() : DenEntities.PYRE_BAILIFF.get(), position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7));
                }
            }
            case "white_judgement" -> judging = DenRules.JUDGEMENT_TICKS + (bossPhase() >= 2 ? 36 : 0);
            case "all_debts_due" -> {
                for (LivingEntity e : foes(position(), DenRules.DEBTS_PULL, 10)) drag(sl, e, 1.9);
                mark(position(), DenRules.DEBTS_RADIUS, DenRules.DEBTS_FUSE, 2.0, ParticleTypes.FLAME, this::burn, at -> {
                    for (int i = 0; i < 5; i++) bolt(at.add(Math.cos(i * 1.257) * 5, 0, Math.sin(i * 1.257) * 5));
                    puff(ParticleTypes.LAVA, 60, 4);
                });
            }
            default -> { }
        }
    }

    /** Six slices of floor round him: three burn, then the other three. The gaps are where the fire has been. */
    private void brand() {
        double turn = Math.atan2(facing().z, facing().x) + (random.nextBoolean() ? 0 : Math.PI / 3);
        for (int slice = 0; slice < 6; slice++) for (int ring = 0; ring < 4; ring++) {
            int n = ring == 0 ? 1 : ring == 3 ? 3 : 2;
            double r = 3.2 + ring * 3.5;
            for (int i = 0; i < n; i++) {
                double a = turn + slice * Math.PI / 3 + (i - (n - 1) * 0.5) * 0.3;
                mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.8, slice % 2 == 0 ? 16 + ring * 2 : 46 + ring * 2, 1.15, ParticleTypes.FLAME, this::burn, null);
            }
        }
    }

    private Vec3 hookFrom() { return position().add(facing().yRot((float) (Math.PI / 4))).add(0, getBbHeight() * 0.55, 0); }

    /** The hook flies down the line it was aimed along a moment ago; whoever has stepped off it is not there. */
    private void haul(ServerLevel level) {
        chain(level, DenRules.HAUL_RANGE, ParticleTypes.ENCHANTED_HIT);
        Vec3 from = hookFrom();
        for (LivingEntity e : foes(position(), DenRules.HAUL_RANGE, 10)) {
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(from);
            double along = to.dot(hookLine);
            if (along < 1 || to.subtract(hookLine.scale(along)).length() > DenRules.HAUL_HALF_WIDTH + e.getBbWidth() * 0.5 || !hasLineOfSight(e)) continue;
            if (e.hurt(damageSources().mobAttack(this), attackPower(0.5))) drag(level, e, 2.3);
        }
    }

    private void drag(ServerLevel level, LivingEntity e, double most) {
        Vec3 d = position().subtract(e.position()).multiply(1, 0, 1);
        double far = d.length() - 2.6;
        if (far <= 0.5) return;
        d = d.normalize().scale(Math.min(most, far * 0.19));
        e.setDeltaMovement(d.x, 0.32, d.z);
        e.hurtMarked = true;
        level.playSound(null, e.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    private void chain(ServerLevel level, double reach, ParticleOptions look) {
        Vec3 from = hookFrom();
        for (double d = 0.5; d < reach; d += 0.35) {
            Vec3 at = from.add(hookLine.scale(d));
            if (level.getBlockState(net.minecraft.core.BlockPos.containing(at)).isSolid()) return;
            level.sendParticles(look, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    private void land(ServerLevel level) {
        for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 8 + ring * 5; i++) {
            double a = i * Math.PI * 2 / (8 + ring * 5), r = 5 + ring * 3.4;
            mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.5, 6 + ring * 9, 0.9, ParticleTypes.FLAME, this::burn, null);
        }
        puff(DUST, 20, 1.6);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2F, 0.6F);
    }

    private void burn(LivingEntity e) { e.igniteForSeconds(3); }

    /** The flash and the thunder only; the mark under it does the harm. */
    private void bolt(Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        if (bolt == null) return;
        bolt.moveTo(at);
        bolt.setVisualOnly(true);
        level().addFreshEntity(bolt);
    }

    @Override protected void onPhaseTwo(ServerLevel level) {
        for (int i = 0; i < 6; i++) bolt(position().add(Math.cos(i * Math.PI / 3) * 6, 0, Math.sin(i * Math.PI / 3) * 6));
        attackController.putCooldown("all_debts_due", 60);
    }

    @Override public void onAttackHit(EnemyAttack attack, LivingEntity target) { if (bossPhase() >= 2) burn(target); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public String debugLabel() { return "Izkarath"; }

    @Override public boolean fireImmune() { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BLAZE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PIGLIN_BRUTE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.45F; }
}
