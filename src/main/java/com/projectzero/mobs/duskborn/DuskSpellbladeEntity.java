package com.projectzero.mobs.duskborn;

import com.projectzero.fx.Fx;
import com.projectzero.magic.CastService;
import com.projectzero.magic.EnemyCasting;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Duskborn Spellblade (C-B, MAGIC-COMBAT-PLAN §8a): a shadow duelist that answers magic with magic.
 * <ul>
 *   <li><b>Counter</b>: when a player within 12 blocks starts a cast it opens a small hex circle and,
 *       8 ticks later, breaks the cast (Backlash). It counters once and then waits 6 s, so a feint
 *       (start a cast, let it go) baits the counter out.</li>
 *   <li><b>Ward</b>: the first spell that reaches it raises a dark ward that soaks spells for 2 s.
 *       Melee breaks the ward at once.</li>
 *   <li><b>Blink</b>: crowded, it steps out of reach in a puff of shadow.</li>
 * </ul>
 * Its Dusk Lance is a learnable spell (Skill Workbench → Spectral Blade).
 */
public class DuskSpellbladeEntity extends AbstractDuskbornEntity {
    public static final String MOB_KEY = "duskborn_spellblade";

    private int counterCooldown;
    private int counterDelay = -1;
    private ServerPlayer counterTarget;
    private int wardTicks;
    private int wardCooldown;
    private int blinkCooldown;

    public DuskSpellbladeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MagicRules.SPELLBLADE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, MagicRules.SPELLBLADE_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, MagicRules.SPELLBLADE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 30.0);
    }

    @Override
    protected double preferredApproachRange() {
        return 3.2;
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }

    public boolean warded() {
        return wardTicks > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        if (counterCooldown > 0) counterCooldown--;
        if (wardCooldown > 0) wardCooldown--;
        if (blinkCooldown > 0) blinkCooldown--;
        if (wardTicks > 0) {
            if (tickCount % 4 == 0) {
                sl.sendParticles(Fx.rune(MagicElement.HEX.edge, 0.8F), getX(), getY(0.6), getZ(), 3, 0.5, 0.6, 0.5, 0.0);
            }
            if (--wardTicks == 0) wardCooldown = MagicRules.SPELLBLADE_WARD_COOLDOWN;
        }
        tickCounter(sl);
        tickBlink(sl);
    }

    private void tickCounter(ServerLevel sl) {
        if (counterDelay >= 0) {
            ServerPlayer p = counterTarget;
            if (counterDelay-- > 0) return;
            counterDelay = -1;
            counterTarget = null;
            counterCooldown = MagicRules.SPELLBLADE_COUNTER_COOLDOWN;
            if (p != null && p.isAlive() && CastService.isCasting(p)) {
                EnemyCasting.releaseCircle(this, MagicElement.HEX, 0.6F);
                CastService.backlash(p, CastService.state(p), false);
                Vec3 from = getEyePosition();
                ModNetwork.sendToTrackingEntity(this, new SpellFxPacket(SpellFxPacket.KIND_ARC, from.x, from.y, from.z,
                        p.getX(), p.getEyeY() - 0.3, p.getZ(), 0.08F, MagicElement.HEX.edge, 6, 0));
                // TODO(sound): our own counter snap.
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 1.5F);
                p.displayClientMessage(Component.translatable("magic.projectzero.spellblade.countered").withStyle(ChatFormatting.RED), true);
            } else {
                // The cast was let go: the feint drew the counter out.
                EnemyCasting.interrupted(this);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, getX(), getY(1.0), getZ(), 8, 0.3, 0.3, 0.3, 0.02);
            }
            return;
        }
        if (counterCooldown > 0 || !attackController.isIdle()) return;
        LivingEntity t = getTarget();
        if (t instanceof ServerPlayer p && CastService.isCasting(p)
                && distanceToSqr(p) <= MagicRules.SPELLBLADE_COUNTER_RANGE * MagicRules.SPELLBLADE_COUNTER_RANGE && hasLineOfSight(p)) {
            counterTarget = p;
            counterDelay = MagicRules.SPELLBLADE_COUNTER_DELAY;
            getNavigation().stop();
            getLookControl().setLookAt(p, 90F, 90F);
            EnemyCasting.showCircle(this, MagicElement.HEX, 0.6F, MagicRules.SPELLBLADE_COUNTER_DELAY);
        }
    }

    private void tickBlink(ServerLevel sl) {
        LivingEntity t = getTarget();
        if (blinkCooldown > 0 || t == null || distanceToSqr(t) > 4.8 || !attackController.isIdle() || random.nextInt(4) != 0) return;
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
        away = away.normalize().yRot((random.nextFloat() - 0.5F) * 2.0F).scale(5.0);
        Vec3 from = position();
        Vec3 to = from.add(away);
        if (randomTeleport(to.x, to.y, to.z, false)) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, from.x, from.y + 1, from.z, 12, 0.3, 0.5, 0.3, 0.02);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 1.5F);
            blinkCooldown = MagicRules.SPELLBLADE_BLINK_COOLDOWN;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide()) return super.hurt(source, amount);
        boolean magic = source.is(DamageTypeTags.WITCH_RESISTANT_TO);
        boolean melee = !magic && source.getDirectEntity() != null && source.getDirectEntity() == source.getEntity();
        if (wardTicks > 0) {
            if (magic) {
                wardFx(false);
                return false;
            }
            if (melee) {
                wardTicks = 0;
                wardCooldown = MagicRules.SPELLBLADE_WARD_COOLDOWN;
                wardFx(true);
            }
        } else if (magic && wardCooldown == 0) {
            wardTicks = MagicRules.SPELLBLADE_WARD_TICKS;
            wardFx(false);
            return false;
        }
        return super.hurt(source, amount);
    }

    private void wardFx(boolean shatter) {
        if (!(level() instanceof ServerLevel sl)) return;
        sl.sendParticles(shatter ? Fx.shard(MagicElement.HEX.edge, 1.0F) : Fx.glow(MagicElement.HEX.edge, 1.4F),
                getX(), getY(0.6), getZ(), shatter ? 12 : 2, 0.4, 0.5, 0.4, shatter ? 0.15 : 0.0);
        // TODO(sound): our own ward hum and shatter.
        sl.playSound(null, getX(), getY(), getZ(), shatter ? SoundEvents.GLASS_BREAK : SoundEvents.AMETHYST_BLOCK_HIT,
                SoundSource.HOSTILE, 0.8F, shatter ? 1.2F : 0.8F);
    }
}
