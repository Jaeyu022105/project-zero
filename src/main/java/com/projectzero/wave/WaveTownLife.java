package com.projectzero.wave;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Supplier;

/**
 * Town animals: while a player is inside a town, the town slowly fills up with the wave's lifestyle mobs
 * (Furrowbacks, Downhens, Burrwool, Hearthkits, Postwings, Packstriders) up to a small cap, always out of the
 * player's sight line distance so nothing pops in next to them. Granary Nibblers creep in at night.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WaveTownLife {
    private WaveTownLife() {}

    public static final int CHECK_TICKS = 400;
    public static final int TOWN_CAP = 10;
    public static final int NIBBLER_CAP = 3;
    public static final int MIN_DIST = 20;

    private static final List<Supplier<? extends EntityType<? extends Mob>>> TOWN_ANIMALS = List.of(
            WaveEntities.FURROWBACK, WaveEntities.DOWNHEN, WaveEntities.DOWNHEN, WaveEntities.BURRWOOL,
            WaveEntities.BURRWOOL, WaveEntities.HEARTHKIT, WaveEntities.POSTWING, WaveEntities.PACKSTRIDER);

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        if (player.tickCount % CHECK_TICKS != 0 || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        if (!com.projectzero.worldgen.continent.Continent.isContinent(level)) return;
        var town = TownSavedData.get(level).findNearest(player.blockPosition());
        if (town == null) return;
        int radius = Math.max(32, town.radius());
        if (town.center().distSqr(player.blockPosition()) > (double) radius * radius) return;

        AABB area = new AABB(town.center()).inflate(radius, 48, radius);
        long animals = level.getEntitiesOfClass(Mob.class, area, m -> isTownAnimal(m.getType())).size();
        if (animals < TOWN_CAP) {
            var type = TOWN_ANIMALS.get(level.random.nextInt(TOWN_ANIMALS.size())).get();
            int n = type == WaveEntities.DOWNHEN.get() ? 2 : 1;
            for (int i = 0; i < n; i++) spawnNear(level, player, town.center(), radius, type);
        }
        if (!level.isDay()) {
            long nibblers = level.getEntitiesOfClass(Mob.class, area,
                    m -> m.getType() == WaveEntities.GRANARY_NIBBLER.get()).size();
            if (nibblers < NIBBLER_CAP && level.random.nextInt(3) == 0) {
                spawnNear(level, player, town.center(), radius, WaveEntities.GRANARY_NIBBLER.get());
            }
        }
    }

    private static boolean isTownAnimal(EntityType<?> t) {
        for (var s : TOWN_ANIMALS) if (s.get() == t) return true;
        return false;
    }

    private static void spawnNear(ServerLevel level, ServerPlayer player, BlockPos center, int radius,
                                  EntityType<? extends Mob> type) {
        for (int tries = 0; tries < 10; tries++) {
            int x = center.getX() + level.random.nextInt(radius * 2) - radius;
            int z = center.getZ() + level.random.nextInt(radius * 2) - radius;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos p = new BlockPos(x, y, z);
            if (p.distSqr(player.blockPosition()) < MIN_DIST * MIN_DIST) continue;
            var below = level.getBlockState(p.below());
            if (!below.isSolid() || !level.getFluidState(p).isEmpty() || !level.getBlockState(p).isAir()) continue;
            if (!level.isLoaded(p)) continue;
            Mob mob = type.create(level);
            if (mob == null) return;
            mob.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360F, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
            if (type != WaveEntities.GRANARY_NIBBLER.get()) mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            return;
        }
    }
}
