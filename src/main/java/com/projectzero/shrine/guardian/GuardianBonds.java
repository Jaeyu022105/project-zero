package com.projectzero.shrine.guardian;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Which guardian answers whom on this server, and who has passed which test. One holder each (DESIGN-DOCUMENT §28c). */
public final class GuardianBonds extends SavedData {
    private static final String NAME = "projectzero_guardians";

    static final class Bond {
        @Nullable UUID holder;
        String name = "";
        long lastSeen;
        /** Game time from which it can be called again. */
        long readyAt;
        final Set<UUID> passed = new HashSet<>();
    }

    private final Map<GuardianKind, Bond> bonds = new EnumMap<>(GuardianKind.class);

    public GuardianBonds() {
        for (GuardianKind k : GuardianKind.values()) bonds.put(k, new Bond());
    }

    public static GuardianBonds get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(GuardianBonds::new, GuardianBonds::load, null), NAME);
    }

    Bond of(GuardianKind kind) { return bonds.get(kind); }

    /** The guardian this player holds, or null. */
    public @Nullable GuardianKind heldBy(UUID player) {
        for (var e : bonds.entrySet()) if (player.equals(e.getValue().holder)) return e.getKey();
        return null;
    }

    public boolean passed(GuardianKind kind, UUID player) { return of(kind).passed.contains(player); }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        for (var e : bonds.entrySet()) {
            Bond b = e.getValue();
            CompoundTag t = new CompoundTag();
            if (b.holder != null) t.putUUID("Holder", b.holder);
            t.putString("Name", b.name);
            t.putLong("LastSeen", b.lastSeen);
            t.putLong("ReadyAt", b.readyAt);
            ListTag list = new ListTag();
            for (UUID id : b.passed) list.add(NbtUtils.createUUID(id));
            t.put("Passed", list);
            tag.put(e.getKey().getSerializedName(), t);
        }
        return tag;
    }

    private static GuardianBonds load(CompoundTag tag, HolderLookup.Provider lookup) {
        GuardianBonds out = new GuardianBonds();
        for (GuardianKind k : GuardianKind.values()) {
            CompoundTag t = tag.getCompound(k.getSerializedName());
            Bond b = out.of(k);
            if (t.hasUUID("Holder")) b.holder = t.getUUID("Holder");
            b.name = t.getString("Name");
            b.lastSeen = t.getLong("LastSeen");
            b.readyAt = t.getLong("ReadyAt");
            for (Tag id : t.getList("Passed", Tag.TAG_INT_ARRAY)) b.passed.add(NbtUtils.loadUUID(id));
        }
        return out;
    }
}
