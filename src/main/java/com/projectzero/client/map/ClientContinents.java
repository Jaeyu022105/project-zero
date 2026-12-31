package com.projectzero.client.map;

import com.projectzero.network.SyncContinentsPacket;
import org.jetbrains.annotations.Nullable;

/** This player's progress on the continents as the server last told it. Only a method body names a client class, so a packet may refer to it. */
public final class ClientContinents {
    private ClientContinents() {}

    private static @Nullable SyncContinentsPacket last;

    public static void set(@Nullable SyncContinentsPacket m) { last = m; }

    public static @Nullable SyncContinentsPacket.Entry of(int continent) {
        return last == null || continent < 1 || continent > last.continents().size() ? null : last.continents().get(continent - 1);
    }

    /** The numbers of this player's seals, if the license is theirs. */
    public static String sealsOf(@Nullable String owner) {
        if (last == null || owner == null || !owner.equals(net.minecraft.client.Minecraft.getInstance().getUser().getName())) return "";
        StringBuilder b = new StringBuilder();
        String[] roman = {"I", "II", "III", "IV"};
        for (int i = 0; i < last.continents().size(); i++) if (last.continents().get(i).seal()) b.append(b.isEmpty() ? "" : " ").append(roman[i]);
        return b.toString();
    }

    public static int start() { return last == null ? 1 : last.start(); }
}
