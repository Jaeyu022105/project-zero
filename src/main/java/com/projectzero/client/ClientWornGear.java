package com.projectzero.client;

import com.projectzero.jobs.JobRarity;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Client copy of the gauntlets each visible player wears, keyed by entity id, so the
 * gauntlet layer can draw them on other players too. No client-only imports: the sync
 * packet's handler touches this class on both sides.
 */
public final class ClientWornGear {
    private ClientWornGear() {}

    public record Worn(ResourceLocation itemId, @Nullable JobRarity rarity) {}
    public record WornBackpack(ResourceLocation itemId) {}
    /** Mage mantle and cape (set ordinal, -1 none; dye colour) and the Mage Circle for the mantle rings. */
    public record Garb(int mantleSet, int mantleColor, int cloakSet, int cloakColor, int circle) {
        public static final Garb NONE = new Garb(-1, 0, -1, 0, 0);
    }

    private static final Map<Integer, Garb> GARB = new HashMap<>();

    public static void setGarb(int entityId, Garb garb) {
        if (garb.mantleSet() < 0 && garb.cloakSet() < 0) GARB.remove(entityId);
        else GARB.put(entityId, garb);
    }

    public static Garb garb(int entityId) {
        return GARB.getOrDefault(entityId, Garb.NONE);
    }

    private static final Map<Integer, Worn> GAUNTLETS = new HashMap<>();
    private static final Map<Integer, WornBackpack> BACKPACKS = new HashMap<>();

    public static void setGauntlets(int entityId, @Nullable Worn worn) {
        if (worn == null) GAUNTLETS.remove(entityId);
        else GAUNTLETS.put(entityId, worn);
    }

    public static @Nullable Worn gauntlets(int entityId) {
        return GAUNTLETS.get(entityId);
    }

    public static void setBackpack(int entityId, @Nullable WornBackpack worn) {
        if (worn == null) BACKPACKS.remove(entityId);
        else BACKPACKS.put(entityId, worn);
    }

    public static @Nullable WornBackpack backpack(int entityId) {
        return BACKPACKS.get(entityId);
    }

    public static void clear() {
        GAUNTLETS.clear();
        BACKPACKS.clear();
        GARB.clear();
    }
}
