package com.projectzero.leveling;

import com.projectzero.ProjectZero;
import com.projectzero.combat.BossAffinity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SensedMobsPacket;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Sense feels every living thing around the player, not only enemies, and reaches farther the higher it is
 * (DESIGN §11, §40). The server decides what is felt, so a client can't look farther than the player's own Sense.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SenseService {
    private SenseService() {}

    private static final int EVERY_TICKS = 10;
    /** A valley far below is felt less far than the open ground around. */
    private static final double HEIGHT_SHARE = 0.75;
    /** Players whose last list was not empty: an empty one is only worth sending once. */
    private static final Set<UUID> HAS_LIST = new HashSet<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        if ((player.tickCount + player.getId()) % EVERY_TICKS != 0) return;
        List<SensedMobsPacket.Sensed> felt = feel(player);
        boolean had = felt.isEmpty() ? HAS_LIST.remove(player.getUUID()) : !HAS_LIST.add(player.getUUID());
        if (!felt.isEmpty() || had) ModNetwork.sendToPlayer(player, new SensedMobsPacket(felt));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HAS_LIST.remove(event.getEntity().getUUID());
    }

    public static double range(ServerPlayer player) {
        return LevelingRules.senseRange(StatEffects.effectiveBonus(player, LevelingService.get(player), Stat.SENSE));
    }

    private static List<SensedMobsPacket.Sensed> feel(ServerPlayer player) {
        double range = range(player);
        AABB box = player.getBoundingBox().inflate(range, range * HEIGHT_SHARE, range);
        List<Mob> near = player.serverLevel().getEntitiesOfClass(Mob.class, box,
                mob -> mob.isAlive() && !mob.isInvisible() && mob.distanceToSqr(player) <= range * range);
        if (near.size() > SensedMobsPacket.MOST) {
            near.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
            near = near.subList(0, SensedMobsPacket.MOST);
        }
        List<SensedMobsPacket.Sensed> felt = new ArrayList<>(near.size());
        for (Mob mob : near) {
            felt.add(new SensedMobsPacket.Sensed(mob.getId(), BuiltInRegistries.ENTITY_TYPE.getId(mob.getType()),
                    (float) mob.getX(), (float) mob.getY(), (float) mob.getZ(), mood(mob, player)));
        }
        return felt;
    }

    private static byte mood(Mob mob, ServerPlayer player) {
        if (mob instanceof TamableAnimal pet && pet.isOwnedBy(player)) return SensedMobsPacket.OWN;
        if (mob.getTarget() == player) return SensedMobsPacket.HUNTING;
        if (mob.getType().is(BossAffinity.BOSSES)) return SensedMobsPacket.HOSTILE;
        if (mob instanceof NeutralMob) return SensedMobsPacket.CALM;
        return mob instanceof Enemy ? SensedMobsPacket.HOSTILE : SensedMobsPacket.CALM;
    }
}
