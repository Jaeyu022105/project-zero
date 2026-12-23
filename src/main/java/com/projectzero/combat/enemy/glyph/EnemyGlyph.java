package com.projectzero.combat.enemy.glyph;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * One magic circle of a monster's attack (DESIGN-DOCUMENT §38), read from {@code data/<ns>/enemy_glyphs/<mob>.json}.
 * Lengths are blocks.
 *
 * @param at     where the circle hangs
 * @param radius size of the circle
 * @param height above (or below) the place {@code at} names
 * @param dist   how far from the body; for rows and stacks, the gap between two circles
 * @param count  circles in the fan, orbit, stack or row
 * @param delay  ticks after the wind-up starts before it begins to draw
 * @param hold   ticks it stays lit after the strike
 * @param tilt   degrees it leans out of its usual plane
 * @param wall   letters stand upright on the rim
 * @param part   the model part a {@link At#WEAPON} circle is threaded on
 * @param along  where on that part, 0 = grip end, 1 = tip
 * @param style  a design other than the monster's own, or empty
 */
public record EnemyGlyph(At at, float radius, float height, float dist, int count, int delay, int hold, float tilt,
                         boolean wall, String part, float along, String style) {
    public enum At {
        /** Flat on the floor under the monster. */
        FEET,
        /** Flat above its head, one over the other when there are several. */
        OVERHEAD,
        /** Upright behind its back. */
        BACK,
        /** Upright before it, several in a row like a barrel. */
        FRONT,
        /** Small ones in an arch over the shoulders, lit one after another. */
        FAN,
        /** Small ones circling the body. */
        ORBIT,
        /** Bands that turn round the body on different axes. */
        CAGE,
        /** Threaded on a weapon or a hand. */
        WEAPON,
        /** On the floor under whoever the attack is for; it stops following when the blow is locked in. */
        TARGET,
        /** Over the target, looking down on it with a cone of light. */
        ABOVE_TARGET,
        /** A row on the floor from the monster towards its target. */
        TRAIL
    }

    static EnemyGlyph parse(JsonObject j) {
        At at = At.valueOf(GsonHelper.getAsString(j, "at").toUpperCase(Locale.ROOT));
        return new EnemyGlyph(at,
                Mth.clamp(GsonHelper.getAsFloat(j, "radius", 1.5F), 0.1F, 24F),
                GsonHelper.getAsFloat(j, "height", 0F),
                GsonHelper.getAsFloat(j, "dist", 1F),
                Mth.clamp(GsonHelper.getAsInt(j, "count", 1), 1, 24),
                Math.max(0, GsonHelper.getAsInt(j, "delay", 0)),
                Mth.clamp(GsonHelper.getAsInt(j, "hold", 0), 0, 400),
                GsonHelper.getAsFloat(j, "tilt", 0F),
                GsonHelper.getAsBoolean(j, "wall", false),
                GsonHelper.getAsString(j, "part", ""),
                GsonHelper.getAsFloat(j, "along", 1F),
                GsonHelper.getAsString(j, "style", ""));
    }

    public static void write(FriendlyByteBuf b, EnemyGlyph g) {
        b.writeEnum(g.at);
        b.writeFloat(g.radius);
        b.writeFloat(g.height);
        b.writeFloat(g.dist);
        b.writeByte(g.count);
        b.writeVarInt(g.delay);
        b.writeVarInt(g.hold);
        b.writeFloat(g.tilt);
        b.writeBoolean(g.wall);
        b.writeUtf(g.part, 64);
        b.writeFloat(g.along);
        b.writeUtf(g.style, 64);
    }

    public static EnemyGlyph read(FriendlyByteBuf b) {
        return new EnemyGlyph(b.readEnum(At.class), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte(), b.readVarInt(),
                b.readVarInt(), b.readFloat(), b.readBoolean(), b.readUtf(64), b.readFloat(), b.readUtf(64));
    }
}
