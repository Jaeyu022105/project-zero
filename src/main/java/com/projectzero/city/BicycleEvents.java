package com.projectzero.city;

import com.projectzero.ProjectZero;
import com.projectzero.magic.CatalystItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Combat &amp; dismount rules for {@link BicycleEntity} (§34h): no attacking or casting while riding,
 * and a hit of any size puts the rider off with no fall damage.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BicycleEvents {
    private BicycleEvents() {}

    private static final Map<UUID, Long> FALL_IMMUNE_UNTIL = new ConcurrentHashMap<>();

    /** Dismounts {@code rider} from a bicycle and grants brief fall-damage immunity. */
    public static void knockOffRider(LivingEntity rider) {
        if (rider.getVehicle() instanceof BicycleEntity) {
            rider.stopRiding();
        }
        rider.fallDistance = 0.0F;
        FALL_IMMUNE_UNTIL.put(rider.getUUID(), rider.level().getGameTime() + BicycleRules.KNOCKOFF_FALL_IMMUNITY_TICKS);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().getVehicle() instanceof BicycleEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity().getVehicle() instanceof BicycleEntity)) return;
        Item item = event.getItemStack().getItem();
        if (CatalystItem.isCatalyst(event.getItemStack())
                || item instanceof ProjectileWeaponItem
                || item instanceof TridentItem
                || item instanceof SnowballItem
                || item instanceof EggItem
                || item instanceof EnderpearlItem) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getAmount() > 0.0F && event.getEntity().getVehicle() instanceof BicycleEntity) {
            knockOffRider(event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity e = event.getEntity();
        if (e.getVehicle() instanceof BicycleEntity) {
            event.setDamageMultiplier(0.0F);
            event.setCanceled(true);
            return;
        }
        Long until = FALL_IMMUNE_UNTIL.get(e.getUUID());
        if (until != null) {
            if (e.level().getGameTime() <= until) {
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            } else {
                FALL_IMMUNE_UNTIL.remove(e.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        FALL_IMMUNE_UNTIL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FALL_IMMUNE_UNTIL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FALL_IMMUNE_UNTIL.clear();
    }
}
