package com.projectzero.den.shade;

import com.projectzero.gates.GateRank;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.UUID;

/** One shade in the Monarch's host. Kept in the player's data; the body in the world is made from it. */
final class ShadeEntry {
    final UUID id;
    final ResourceLocation boss;
    GateRank rank;
    /** Of the living boss, before the grade takes its share. */
    double health, attack;
    int grade, kills;
    /** How whole it was when it was sent back, and when that was (game time). */
    float whole = 1F;
    long since;
    /** Game time until which a fallen shade cannot be called. */
    long restUntil;

    ShadeEntry(UUID id, ResourceLocation boss, GateRank rank) {
        this.id = id;
        this.boss = boss;
        this.rank = rank;
    }

    EntityType<?> type() { return BuiltInRegistries.ENTITY_TYPE.get(boss); }
    ShadeRules.Grade grade() { return ShadeRules.Grade.of(grade); }
    /** "[Champion] Caldrith". */
    Component title() { return Component.literal("[").append(grade().title()).append("] ").append(type().getDescription()).withStyle(grade().color); }

    float wholeNow(long now) { return Math.min(1F, whole + (now - since) / (float) ShadeRules.MEND_TICKS); }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("Id", id);
        t.putString("Boss", boss.toString());
        t.putString("Rank", rank.name());
        t.putDouble("Health", health);
        t.putDouble("Attack", attack);
        t.putInt("Grade", grade);
        t.putInt("Kills", kills);
        t.putFloat("Whole", whole);
        t.putLong("Since", since);
        t.putLong("Rest", restUntil);
        return t;
    }

    static ShadeEntry load(CompoundTag t) {
        GateRank r = GateRank.byName(t.getString("Rank"));
        ShadeEntry e = new ShadeEntry(t.getUUID("Id"), ResourceLocation.parse(t.getString("Boss")), r == null ? GateRank.E : r);
        e.health = t.getDouble("Health");
        e.attack = t.getDouble("Attack");
        e.grade = t.getInt("Grade");
        e.kills = t.getInt("Kills");
        e.whole = t.getFloat("Whole");
        e.since = t.getLong("Since");
        e.restUntil = t.getLong("Rest");
        return e;
    }
}
