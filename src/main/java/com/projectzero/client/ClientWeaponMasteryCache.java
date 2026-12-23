package com.projectzero.client;

import net.minecraft.nbt.CompoundTag;

/** Client-side mirror of the local player's weapon practice, by weapon family id (§26a "mastery"). */
public final class ClientWeaponMasteryCache {
    private ClientWeaponMasteryCache() {}

    private static CompoundTag practice = new CompoundTag();

    public static void update(CompoundTag data) {
        practice = data;
    }

    public static void clear() {
        practice = new CompoundTag();
    }

    public static int practice(String family) {
        return practice.getInt(family);
    }
}
