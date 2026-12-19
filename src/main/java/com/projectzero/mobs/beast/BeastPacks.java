package com.projectzero.mobs.beast;

import net.minecraft.server.level.ServerLevel;

/**
 * Pack bookkeeping for the round 1 beasts: Crystal Gnawers spawn as swarms of 5-8 that share a pack id
 * (gates: {@code GateDungeonArena.populate}; natural spawns group through the biome modifier counts and get
 * their pack id on spawn; {@code /pz mob pack gnawer <rank>}).
 */
public final class BeastPacks {
    private BeastPacks() {}

    /** A beast that belongs to a pack; members of one pack share an id. */
    public interface PackMember {
        int packId();
        void setPackId(int id);
    }

    public static int swarmSize(net.minecraft.util.RandomSource random) {
        return BeastRules.GNAWER_PACK_MIN + random.nextInt(BeastRules.GNAWER_PACK_MAX - BeastRules.GNAWER_PACK_MIN + 1);
    }

    public static int newPackId(net.minecraft.util.RandomSource random) {
        return 1 + random.nextInt(Integer.MAX_VALUE - 1);
    }

    /** Spawns a scaled swarm around {@code center} for {@code /pz mob pack gnawer}. */
    public static java.util.List<CrystalGnawerEntity> spawnGnawerSwarm(ServerLevel level, net.minecraft.world.phys.Vec3 center,
                                                                     com.projectzero.gates.GateRank rank, int mobLevel) {
        java.util.List<CrystalGnawerEntity> out = new java.util.ArrayList<>();
        int pack = newPackId(level.random);
        int n = swarmSize(level.random);
        for (int i = 0; i < n; i++) {
            CrystalGnawerEntity g = com.projectzero.registry.ModEntities.CRYSTAL_GNAWER.get().create(level);
            if (g == null) continue;
            g.moveTo(center.x + level.random.nextDouble() * 3 - 1.5, center.y, center.z + level.random.nextDouble() * 3 - 1.5,
                    level.random.nextFloat() * 360F, 0F);
            g.finalizeSpawn(level, level.getCurrentDifficultyAt(g.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
            g.setPackId(pack);
            com.projectzero.gates.MobScaling.apply(g, rank, mobLevel);
            level.addFreshEntity(g);
            out.add(g);
        }
        return out;
    }

    /** Tells the dead gnawer's living packmates nearby, so two deaths make the swarm scatter. */
    public static void onGnawerDied(ServerLevel level, CrystalGnawerEntity dead) {
        int pack = dead.packId();
        if (pack == 0) return;
        for (CrystalGnawerEntity mate : level.getEntitiesOfClass(CrystalGnawerEntity.class,
                dead.getBoundingBox().inflate(BeastRules.GNAWER_PACK_RADIUS),
                g -> g != dead && g.isAlive() && g.packId() == pack)) {
            mate.onPackmateDied();
        }
    }
}
