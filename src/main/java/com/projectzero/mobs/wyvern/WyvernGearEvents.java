package com.projectzero.mobs.wyvern;

import com.projectzero.ProjectZero;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full-set bonus for Wyvernhide Armor (§23f):
 * reduced fall damage and a short controlled glide when falling with sneak held.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WyvernGearEvents {
    private WyvernGearEvents() {}

    /** Tracks remaining glide ticks per player UUID (side-keyed via sign bit or separate maps). */
    private static final Map<UUID, Integer> SERVER_GLIDE_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_GLIDE_TICKS = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!WyvernhideArmorItem.hasFullSet(player)) return;
        float dist = Math.max(0.0F, event.getDistance() - WyvernRules.WYVERNHIDE_SAFE_FALL_BONUS);
        event.setDistance(dist);
        event.setDamageMultiplier(event.getDamageMultiplier() * WyvernRules.WYVERNHIDE_FALL_DAMAGE_MULT);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player;
        Map<UUID, Integer> map = player.level().isClientSide() ? CLIENT_GLIDE_TICKS : SERVER_GLIDE_TICKS;
        UUID id = player.getUUID();

        if (player.onGround() || player.isInWater() || player.isPassenger() || player.getAbilities().flying) {
            map.remove(id);
            return;
        }
        if (!WyvernhideArmorItem.hasFullSet(player) || player.isFallFlying()) {
            return;
        }

        Vec3 dm = player.getDeltaMovement();
        if (player.isShiftKeyDown() && dm.y < -WyvernRules.WYVERNHIDE_GLIDE_SINK) {
            int used = map.getOrDefault(id, 0);
            if (used < WyvernRules.WYVERNHIDE_GLIDE_MAX_TICKS) {
                map.put(id, used + 1);
                Vec3 look = player.getLookAngle();
                Vec3 horizLook = new Vec3(look.x, 0.0, look.z);
                if (horizLook.lengthSqr() > 1.0E-4) {
                    horizLook = horizLook.normalize();
                }
                double nx = dm.x + horizLook.x * WyvernRules.WYVERNHIDE_GLIDE_THRUST;
                double nz = dm.z + horizLook.z * WyvernRules.WYVERNHIDE_GLIDE_THRUST;
                double horizSpeed = Math.hypot(nx, nz);
                if (horizSpeed > WyvernRules.WYVERNHIDE_GLIDE_MAX_SPEED) {
                    double s = WyvernRules.WYVERNHIDE_GLIDE_MAX_SPEED / horizSpeed;
                    nx *= s;
                    nz *= s;
                }
                player.setDeltaMovement(nx, -WyvernRules.WYVERNHIDE_GLIDE_SINK, nz);
                player.fallDistance = Math.min(player.fallDistance, 2.0F);
                if (player.level().isClientSide() && (player.tickCount % 3 == 0)) {
                    player.level().addParticle(ParticleTypes.CLOUD,
                            player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.8,
                            player.getY() + 0.3,
                            player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.8,
                            0.0, -0.02, 0.0);
                }
            }
        }
    }
}
