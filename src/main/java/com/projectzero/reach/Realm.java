package com.projectzero.reach;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The two worlds a plane never lands in (DESIGN-DOCUMENT §16h): above the clouds, and under them. */
public enum Realm {
    UPPER("upper_reach", "upper_reach_angels", 0xFFE9B0),
    UNDER("under_reach", "under_reach_devils", 0xE8703A);

    /** The world that holds the floors of both towers. */
    public static final ResourceKey<Level> FLOORS = ResourceKey.create(Registries.DIMENSION, ProjectZero.id("reach_floors"));

    public final String id, faction;
    public final int color;
    public final ResourceKey<Level> level;

    Realm(String id, String faction, int color) {
        this.id = id;
        this.faction = faction;
        this.color = color;
        this.level = ResourceKey.create(Registries.DIMENSION, ProjectZero.id(id));
    }

    public Realm other() { return this == UPPER ? UNDER : UPPER; }

    public Component title() { return Component.translatable("realm.projectzero." + id).withColor(color); }

    /** The realm this world is the land of, or null (also for the towers' floors). */
    public static @Nullable Realm of(Level level) {
        for (Realm r : values()) if (level.dimension().equals(r.level)) return r;
        return null;
    }

    public static boolean anywhere(Level level) { return of(level) != null || level.dimension().equals(FLOORS); }
}
