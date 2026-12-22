package com.projectzero.combat.forged;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.combat.hit.HitShapes;
import com.projectzero.combat.moves.MoveDef;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each {@link ForgedWeapon} does when it lands (DESIGN-DOCUMENT.md §18a). Called by the melee resolver:
 * {@link #strike} before the damage is dealt, {@link Strike#landed} after it went through.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgedWeaponTraits {
    private ForgedWeaponTraits() {}

    private static final class Memory {
        @Nullable UUID target;
        int hits;
        long lastHit = Long.MIN_VALUE / 2;
        long lastHeal = Long.MIN_VALUE / 2;
        long veiledRoll = -1L;
    }

    private static final Map<UUID, Memory> MEMORY = new ConcurrentHashMap<>();

    /** One blow with a forged weapon: how much its trait multiplies the damage, and whether the trait showed. */
    public record Strike(@Nullable ForgedWeapon weapon, float multiplier, double extraPoise, boolean triggered) {
        private static final Strike PLAIN = new Strike(null, 1.0F, 0.0, false);

        /** Applies what happens after the blow went through. {@code dealt} is the health the enemy lost. */
        public void landed(ServerPlayer attacker, LivingEntity target, Entity struck, float dealt) {
            if (weapon != null) ForgedWeaponTraits.landed(this, attacker, target, struck, dealt);
        }
    }

    public static Strike strike(ServerPlayer attacker, LivingEntity target, Entity struck, ItemStack stack, MoveDef move) {
        if (!(stack.getItem() instanceof ForgedWeaponItem item)) return Strike.PLAIN;
        ForgedWeapon weapon = item.weapon();
        long now = attacker.serverLevel().getGameTime();
        Memory memory = MEMORY.computeIfAbsent(attacker.getUUID(), id -> new Memory());
        return switch (weapon) {
            case GNAWTOOTH -> scaled(weapon, count(memory, target, now, ForgedWeaponRules.GNAW_MEMORY_TICKS)
                    % ForgedWeaponRules.GNAW_HITS == 0, ForgedWeaponRules.GNAW_MULT);
            case TUSKBREAKER -> {
                boolean charge = "running".equals(move.id());
                yield new Strike(weapon, charge ? ForgedWeaponRules.CHARGE_MULT : 1.0F,
                        charge ? ForgedWeaponRules.CHARGE_POISE : 0.0, charge);
            }
            case LINEHOLDER -> {
                Vec3 chest = HitShapes.chestPos(attacker);
                double min = ForgedWeaponRules.LINE_MIN_DISTANCE;
                yield scaled(weapon, HitShapes.distanceSqPointToBoxXZ(chest.x, chest.z, struck.getBoundingBox()) >= min * min,
                        ForgedWeaponRules.LINE_MULT);
            }
            case OATHKEEPER -> scaled(weapon, target.getHealth() >= target.getMaxHealth() * ForgedWeaponRules.SALUTE_HEALTH,
                    ForgedWeaponRules.SALUTE_MULT);
            case RIMEFANG -> new Strike(weapon, 1.0F, 0.0,
                    count(memory, target, now, ForgedWeaponRules.CHILL_MEMORY_TICKS) % ForgedWeaponRules.CHILL_EVERY == 0);
            case RAVAGERS_CLEAVER -> {
                float health = attacker.getHealth() / Math.max(1.0F, attacker.getMaxHealth());
                float rage = Mth.clamp(1.0F - health / ForgedWeaponRules.RAGE_BELOW_HEALTH, 0.0F, 1.0F);
                yield new Strike(weapon, 1.0F + rage * ForgedWeaponRules.RAGE_MAX_BONUS, 0.0, rage > 0.0F);
            }
            case MIREREAP -> new Strike(weapon, 1.0F, 0.0,
                    now - memory.lastHeal >= ForgedWeaponRules.REGROW_COOLDOWN_TICKS
                            && attacker.getHealth() < attacker.getMaxHealth());
            case DUSKVEIL -> {
                long roll = DodgeService.lastDodgeEnd(attacker);
                boolean veiled = roll >= 0 && now >= roll && now - roll <= ForgedWeaponRules.VEIL_TICKS && memory.veiledRoll != roll;
                yield scaled(weapon, veiled, ForgedWeaponRules.VEIL_MULT);
            }
        };
    }

    private static Strike scaled(ForgedWeapon weapon, boolean triggered, float multiplier) {
        return new Strike(weapon, triggered ? multiplier : 1.0F, 0.0, triggered);
    }

    /** The number this blow would be, counting only blows that landed on the same enemy in a row. */
    private static int count(Memory memory, LivingEntity target, long now, int memoryTicks) {
        boolean same = target.getUUID().equals(memory.target) && now - memory.lastHit <= memoryTicks;
        return same ? memory.hits + 1 : 1;
    }

    private static void landed(Strike strike, ServerPlayer attacker, LivingEntity target, Entity struck, float dealt) {
        ForgedWeapon weapon = strike.weapon();
        ServerLevel level = attacker.serverLevel();
        long now = level.getGameTime();
        Memory memory = MEMORY.computeIfAbsent(attacker.getUUID(), id -> new Memory());
        if (weapon == ForgedWeapon.GNAWTOOTH || weapon == ForgedWeapon.RIMEFANG) {
            memory.hits = count(memory, target, now, weapon == ForgedWeapon.GNAWTOOTH
                    ? ForgedWeaponRules.GNAW_MEMORY_TICKS : ForgedWeaponRules.CHILL_MEMORY_TICKS);
            memory.target = target.getUUID();
            memory.lastHit = now;
        }
        if (!strike.triggered()) return;

        switch (weapon) {
            case GNAWTOOTH -> show(level, attacker, struck, ParticleTypes.CRIT, 14, SoundEvents.FOX_BITE, 0.8F);
            case TUSKBREAKER -> show(level, attacker, struck, ParticleTypes.CLOUD, 12, SoundEvents.RAVAGER_ATTACK, 0.9F);
            case LINEHOLDER -> show(level, attacker, struck, ParticleTypes.ENCHANTED_HIT, 8, SoundEvents.TRIDENT_HIT, 1.2F);
            case OATHKEEPER -> show(level, attacker, struck, ParticleTypes.SOUL_FIRE_FLAME, 16, SoundEvents.BELL_BLOCK, 1.5F);
            case RIMEFANG -> {
                AilmentService.applyElementalAilment(DamageTag.FROST, target, attacker);
                show(level, attacker, struck, ParticleTypes.SNOWFLAKE, 14, SoundEvents.PLAYER_HURT_FREEZE, 1.4F);
            }
            case RAVAGERS_CLEAVER -> show(level, attacker, struck, ParticleTypes.ANGRY_VILLAGER, 3, SoundEvents.RAVAGER_STEP, 0.7F);
            case MIREREAP -> {
                memory.lastHeal = now;
                attacker.heal(Math.min(ForgedWeaponRules.REGROW_MAX, dealt * ForgedWeaponRules.REGROW_SHARE));
                show(level, attacker, attacker, ParticleTypes.HAPPY_VILLAGER, 6, SoundEvents.HONEY_DRINK, 1.3F);
            }
            case DUSKVEIL -> {
                memory.veiledRoll = DodgeService.lastDodgeEnd(attacker);
                show(level, attacker, struck, ParticleTypes.REVERSE_PORTAL, 24, SoundEvents.ENDERMAN_TELEPORT, 1.6F);
            }
        }
    }

    /** The trait's burst, on the side of the struck hitbox that faces the attacker. */
    private static void show(ServerLevel level, ServerPlayer attacker, Entity at, ParticleOptions particle, int count,
                             SoundEvent sound, float pitch) {
        AABB box = at.getBoundingBox();
        Vec3 eye = attacker.getEyePosition();
        Vec3 p = at == attacker ? box.getCenter() : new Vec3(Mth.clamp(eye.x, box.minX, box.maxX),
                Mth.clamp(eye.y - 0.3, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
        level.sendParticles(particle, p.x, p.y, p.z, count, 0.3, 0.35, 0.3, 0.08);
        level.playSound(null, p.x, p.y, p.z, sound, SoundSource.PLAYERS, 0.6F, pitch);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MEMORY.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        MEMORY.clear();
    }
}
