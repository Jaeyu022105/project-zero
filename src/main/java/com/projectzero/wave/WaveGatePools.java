package com.projectzero.wave;

import com.projectzero.gates.GateRank;
import net.minecraft.world.entity.EntityType;

import java.util.List;

/**
 * Where the wave's dungeon mobs live inside gates. Coffer Maws can turn up in any gate from D rank; Riftleeches
 * in every gate world; the rest belong to the worlds that suit them. Glyph Wardens and Hushfangs are C rank and
 * up. A/S gates get the tougher ones, which also replaces some of their vanilla stand-ins.
 */
public final class WaveGatePools {
    private WaveGatePools() {}

    public static void add(List<EntityType<?>> out, GateRank rank, int world) {
        int r = rank.ordinal();
        boolean cUp = r >= GateRank.C.ordinal();
        boolean aUp = r >= GateRank.A.ordinal();
        if (r >= GateRank.D.ordinal()) out.add(WaveEntities.COFFER_MAW.get());
        out.add(WaveEntities.RIFTLEECH.get());
        switch (world) {
            case 0 -> { // Crystal Grotto
                out.add(WaveEntities.DELVE_EEL.get());
                if (cUp) out.add(WaveEntities.GLYPH_WARDEN.get());
            }
            case 1 -> { // Sunken Ruins
                out.add(WaveEntities.DELVE_EEL.get());
                if (cUp) out.add(WaveEntities.GLYPH_WARDEN.get());
            }
            case 2 -> out.add(WaveEntities.ROTSPINNER.get()); // Fungal Hollow
            case 3 -> { // Frozen Tomb
                if (cUp) out.add(WaveEntities.GLYPH_WARDEN.get());
                if (cUp) out.add(WaveEntities.HUSHFANG.get());
            }
            case 4 -> { // Ember Depths
                out.add(WaveEntities.CINDERLING.get());
                out.add(WaveEntities.CINDERLING.get());
            }
            case 5 -> { // Bone Ossuary
                out.add(WaveEntities.ROTSPINNER.get());
                if (cUp) out.add(WaveEntities.HUSHFANG.get());
            }
            case 6 -> { // Sculk Abyss: the blind hunters fit here best
                out.add(WaveEntities.HUSHFANG.get());
                out.add(WaveEntities.HUSHFANG.get());
                out.add(WaveEntities.DELVE_EEL.get());
            }
            default -> { // Mossy Crypt
                out.add(WaveEntities.ROTSPINNER.get());
                if (cUp) out.add(WaveEntities.GLYPH_WARDEN.get());
            }
        }
        if (aUp) {
            out.removeIf(t -> t == EntityType.SKELETON || t == EntityType.DROWNED);
            out.add(WaveEntities.GLYPH_WARDEN.get());
            out.add(WaveEntities.HUSHFANG.get());
        }
    }
}
