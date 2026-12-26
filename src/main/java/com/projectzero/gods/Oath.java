package com.projectzero.gods;

import com.projectzero.ProjectZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Where a player stands with the gods. Kept in the player's own data; read it, change it, {@link #save}. */
public final class Oath {
    private static final String KEY = ProjectZero.MOD_ID + ":oath";

    public @Nullable God god;
    public int favour;
    /** Bits of the gods this player has beaten, and of those that will not forgive. */
    public int sparks, wrath;
    /** Has refused all four. */
    public boolean defiant;
    public long cursedUntil, beastsAt, deathAt, giftDay = -1;
    public int gifts;

    public static Oath of(Player player) {
        CompoundTag t = player.getPersistentData().getCompound(KEY);
        Oath o = new Oath();
        if (t.isEmpty()) return o;
        o.god = God.byKey(t.getString("god"));
        o.favour = t.getInt("favour");
        o.sparks = t.getInt("sparks");
        o.wrath = t.getInt("wrath");
        o.defiant = t.getBoolean("defiant");
        o.cursedUntil = t.getLong("cursed");
        o.beastsAt = t.getLong("beasts");
        o.deathAt = t.getLong("death");
        o.giftDay = t.getLong("gift_day");
        o.gifts = t.getInt("gifts");
        return o;
    }

    public void save(Player player) {
        CompoundTag t = new CompoundTag();
        if (god != null) t.putString("god", god.key());
        t.putInt("favour", favour);
        t.putInt("sparks", sparks);
        t.putInt("wrath", wrath);
        t.putBoolean("defiant", defiant);
        t.putLong("cursed", cursedUntil);
        t.putLong("beasts", beastsAt);
        t.putLong("death", deathAt);
        t.putLong("gift_day", giftDay);
        t.putInt("gifts", gifts);
        player.getPersistentData().put(KEY, t);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }

    public int rank() { return god == null ? 0 : GodRules.rank(favour); }
    public boolean has(God g) { return (sparks & g.bit()) != 0; }
    public boolean cursed(long now) { return now < cursedUntil; }
    public boolean hatedBy(God g) { return defiant && !has(g) || (wrath & g.bit()) != 0; }

    /** How much of a god's power this player carries, 0 to 5: by oath, or by a spark taken from it. */
    public int power(God g) {
        return Math.max(god == g ? rank() : 0, has(g) ? GodRules.SPARK_POWER : 0);
    }

    /** True for the one who pays this god's price. */
    public boolean pays(God g) { return god == g; }
}
