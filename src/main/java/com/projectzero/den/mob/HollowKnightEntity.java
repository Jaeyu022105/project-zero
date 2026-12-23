package com.projectzero.den.mob;

import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What the knights of the Vacant Throne share: their oath. One of them steps forward, the others stand at the salute and
 * wait their turn. Whoever strikes a knight that is waiting has broken the oath, and then all of them come at once, until
 * enough time has passed or somebody lays a hand on an oath sword.
 */
public abstract class HollowKnightEntity extends WaveHostile {
    /** The oath counts as broken for this knight until then. */
    private long brokenUntil;
    /** This one's turn. */
    private boolean champion;

    protected HollowKnightEntity(EntityType<? extends Monster> type, Level level, String key, int xp) {
        super(type, level, key, xp);
    }

    protected static AttributeSupplier.Builder knightAttributes(double health, double attack, double speed, double armor) {
        return hostileAttributes(health, attack, speed, 28).add(Attributes.ARMOR, armor).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1.0);
    }

    private boolean oathBroken() { return level().getGameTime() < brokenUntil; }
    public boolean mayFight() { return champion || oathBroken(); }

    @Override protected boolean canFightNow() { return mayFight(); }
    @Override public boolean canStartAttack(LivingEntity target) { return mayFight(); }

    private static List<HollowKnightEntity> order(Level level, Vec3 at) {
        return level.getEntitiesOfClass(HollowKnightEntity.class, new AABB(at, at).inflate(DenRules.OATH_RANGE, 8, DenRules.OATH_RANGE), LivingEntity::isAlive);
    }

    @Override
    protected void waveServerTick() {
        LivingEntity t = getTarget();
        if (t == null) {
            champion = false;
            if (actions.action() == ACT_SALUTE) playAction(ACT_NONE, 0);
            return;
        }
        if (!champion && tickCount % 10 == 0 && !oathBroken()) {
            // Every hunter gets an opponent of their own; the nearest knight that is free takes the turn.
            boolean taken = false;
            for (HollowKnightEntity k : order(level(), position())) {
                if (k == this || k.getTarget() != t) continue;
                taken |= k.champion || k.distanceToSqr(t) < distanceToSqr(t);
            }
            if (!taken) {
                champion = true;
                playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.4F, 0.6F);
            }
        }
        if (mayFight()) {
            if (actions.action() == ACT_SALUTE) playAction(ACT_NONE, 0);
            return;
        }
        getNavigation().stop();
        lookAt(t, 20, 20);
        yBodyRot = getYRot();
        if (actions.action() != ACT_SALUTE) playAction(ACT_SALUTE, 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean waiting = !mayFight() && getTarget() != null;
        boolean hurt = super.hurt(source, amount);
        if (hurt && waiting && !level().isClientSide && source.getEntity() instanceof Player p) breakOath(p);
        return hurt;
    }

    private void breakOath(Player who) {
        if (!(level() instanceof ServerLevel sl)) return;
        for (HollowKnightEntity k : order(sl, position())) {
            k.brokenUntil = sl.getGameTime() + DenRules.OATH_BROKEN_TICKS;
            if (k.getTarget() == null && !who.isCreative()) k.setTarget(who);
            sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, k.getX(), k.getEyeY() + 0.5, k.getZ(), 3, 0.2, 0.1, 0.2, 0);
        }
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.6F);
        who.displayClientMessage(Component.translatable("message.projectzero.oath.broken").withStyle(ChatFormatting.RED), true);
    }

    /** A hand on the oath sword: one at a time again. */
    public static void renewOath(ServerLevel level, Vec3 at) {
        for (HollowKnightEntity k : order(level, at)) {
            k.brokenUntil = 0;
            k.champion = false;
            k.attackController.cancelCurrentAttack();
            level.sendParticles(ParticleTypes.END_ROD, k.getX(), k.getEyeY(), k.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ARMOR_EQUIP_CHAIN.value(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.NETHERITE_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE.value(); }
    @Override public float getVoicePitch() { return 0.6F; }
}
