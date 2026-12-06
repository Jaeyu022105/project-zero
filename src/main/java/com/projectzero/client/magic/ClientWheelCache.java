package com.projectzero.client.magic;

import com.projectzero.network.SpellWheelDataPacket;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** The held catalyst's spell list for the wheel, as the server sent it (§3e). No client-only imports. */
public final class ClientWheelCache {
    private ClientWheelCache() {}

    private static List<SpellWheelDataPacket.Entry> entries = new ArrayList<>();
    private static ResourceLocation loaded;
    private static int version;

    public static void apply(SpellWheelDataPacket m) {
        entries = new ArrayList<>(m.entries());
        loaded = m.loaded();
        version++;
    }

    public static List<SpellWheelDataPacket.Entry> entries() {
        return entries;
    }

    public static ResourceLocation loaded() {
        return loaded;
    }

    public static int version() {
        return version;
    }

    public static void clear() {
        entries = new ArrayList<>();
        loaded = null;
    }
}
