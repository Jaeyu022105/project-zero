package com.projectzero.mobs.beast;

import net.minecraft.server.level.ServerLevel;

/**
 * Pack bookkeeping for the round 1 beasts. Swarm spawning (Gnawers 5-8, Silkfang brood) is still to come:
 * TODO(round1): add spawnGnawerSwarm and hook it into GateDungeonArena.populate and /pz mob pack.
 */
public final class BeastPacks {
    private BeastPacks() {}

    /** A beast that belongs to a pack; members of one pack share an id. */
    public interface PackMember {
        int packId();
        void setPackId(int id);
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
