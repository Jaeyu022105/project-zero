package com.projectzero.network;

import com.projectzero.client.magic.glyph.ClientGlyphs;
import com.projectzero.combat.enemy.glyph.EnemyGlyph;
import com.projectzero.combat.enemy.glyph.EnemyGlyphs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.List;

/**
 * Server to client: a monster opens the magic circles of an attack, or they end.
 *
 * @param end    {@link #OPEN}, or how the circles end
 * @param target entity the attack is for, -1 for none
 * @param windup ticks until the blow is locked in (circles at the target stop following)
 * @param signal ticks from there until it falls
 */
public record EnemyGlyphPacket(int entity, int end, int target, EnemyGlyphs.Look look, int windup, int signal, List<EnemyGlyph> glyphs) {
    public static final int OPEN = 0, RELEASE = 1, SHATTER = 2, FADE = 3;
    private static final EnemyGlyphs.Look NONE = new EnemyGlyphs.Look("", 0, 0);

    public static EnemyGlyphPacket open(int entity, int target, EnemyGlyphs.Look look, int windup, int signal, List<EnemyGlyph> glyphs) {
        return new EnemyGlyphPacket(entity, OPEN, target, look, windup, signal, glyphs);
    }

    public static EnemyGlyphPacket end(int entity, int how) {
        return new EnemyGlyphPacket(entity, how, -1, NONE, 0, 0, List.of());
    }

    public static void encode(EnemyGlyphPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.entity);
        b.writeByte(m.end);
        if (m.end != OPEN) return;
        b.writeVarInt(m.target + 1);
        b.writeUtf(m.look.style(), 64);
        b.writeInt(m.look.core());
        b.writeInt(m.look.edge());
        b.writeVarInt(m.windup);
        b.writeVarInt(m.signal);
        b.writeCollection(m.glyphs, (buf, g) -> EnemyGlyph.write((FriendlyByteBuf) buf, g));
    }

    public static EnemyGlyphPacket decode(FriendlyByteBuf b) {
        int entity = b.readVarInt(), end = b.readByte();
        if (end != OPEN) return end(entity, end);
        int target = b.readVarInt() - 1;
        EnemyGlyphs.Look look = new EnemyGlyphs.Look(b.readUtf(64), b.readInt(), b.readInt());
        return new EnemyGlyphPacket(entity, OPEN, target, look, b.readVarInt(), b.readVarInt(), b.readList(buf -> EnemyGlyph.read((FriendlyByteBuf) buf)));
    }

    public static void handle(EnemyGlyphPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientGlyphs.apply(m));
        ctx.setPacketHandled(true);
    }
}
