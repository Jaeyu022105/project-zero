package com.projectzero.network;

import com.projectzero.client.magic.ClientMagicFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: a one-off spell visual the client draws as a mesh (beams, shockwave rings),
 * so the particle budget stays for impacts (MAGIC-COMBAT-PLAN §9b, §9d, §9i).
 *
 * @param kind  {@code KIND_*}
 * @param width beam width or ring radius in blocks
 * @param rgb   element edge color
 * @param ticks lifetime
 * @param extra beam: charge tier; ring: start radius ×100
 */
public record SpellFxPacket(int kind, double x0, double y0, double z0, double x1, double y1, double z1,
                            float width, int rgb, int ticks, int extra) {
    public static final int KIND_BEAM = 0, KIND_RING = 1, KIND_BLINK = 2;
    /** Jagged lightning between two points, re-jittered every tick (Arc Lash, Conduct, Ball Lightning). */
    public static final int KIND_ARC = 3;
    /** An ice spike erupting at (x0,y0,z0) to height y1-y0, width = base radius (Glacial Spire). */
    public static final int KIND_SPIKE = 4;
    /** The caster's own sigil on the ground (only the caster gets it); ticks = 0 removes the one at that spot. */
    public static final int KIND_SIGIL = 5;
    /** A full-screen flash for this client (Flashpoint); width = strength. Respects the flashes option. */
    public static final int KIND_FLASH = 6;
    /** Cracks at the screen edges for this client (Ward Break, §9e); width = strength. */
    public static final int KIND_CRACK = 7;
    /** Mirror Ward pane: (x0,y0,z0) centre, (x1,z1) facing, width = half size. */
    public static final int KIND_MIRROR = 8;
    /** Ultimate sky circle: (x0,y0,z0) centre in the sky, width = radius, extra = element ordinal. */
    public static final int KIND_SKY = 9;
    /** A falling meteor from (x0..) to (x1..) over {@code ticks}, width = head size. */
    public static final int KIND_METEOR = 10;
    /**
     * Ultimate cinematic for the caster only (§9g): the camera pulls out to frame the spell. (x0,y0,z0) =
     * the spot to frame, width = the spell's radius, ticks = length, extra = element ordinal.
     */
    public static final int KIND_CINEMATIC = 11;
    /** Manga-burst impact frame over this client's screen; ticks = frames to show (3-4). */
    public static final int KIND_IMPACT_FRAME = 12;
    /**
     * A click bolt's small circle conjured beside the caster: (x0,y0,z0) centre, (x1,y1,z1) launch direction,
     * width = radius, ticks = life; extra = element ordinal | launch tick << 4 | caster entity id << 8.
     */
    public static final int KIND_CONJURE = 13;
    /** A tumbling chunk of a broken block: (x0..) start, (x1..) velocity per tick, width = size, extra = block state id. */
    public static final int KIND_DEBRIS = 14;
    /** A dome of the element's fire or light: (x0..) base centre, width = radius, extra = element ordinal. */
    public static final int KIND_DOME = 15;
    /** Great Lattice: (x0..) centre, (x1..) normal, width = half width, extra = half height ×100. */
    public static final int KIND_LATTICE = 16;
    /**
     * Ground torn loose by an ultimate's wind-up: (x0..) where it starts, (x1..) where it hovers, width = size,
     * rgb = ticks to rise, extra = block state id. extra -1 instead drops every lifted chunk within width of (x0..).
     */
    public static final int KIND_LIFT = 17;
    /** One quad of God Wand's Blue/Red/Purple shader (spheres, bolts, smoke, rifts): see {@code magic.VoidFx}. */
    public static final int KIND_VOID = 18;
    /**
     * A block ripped loose spiralling into a singularity: (x0..) where it starts, (x1..) the core, width = size,
     * rgb = ticks to reach its tight orbit, extra = block state id. extra -1 instead clears every one within
     * width of (x0..). A KIND_VOID with ticks 0 likewise clears the void effects within width of (x0..).
     */
    public static final int KIND_SPIRAL = 19;

    public static void encode(SpellFxPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.kind);
        buf.writeDouble(m.x0); buf.writeDouble(m.y0); buf.writeDouble(m.z0);
        buf.writeDouble(m.x1); buf.writeDouble(m.y1); buf.writeDouble(m.z1);
        buf.writeFloat(m.width);
        buf.writeInt(m.rgb);
        buf.writeVarInt(m.ticks);
        buf.writeVarInt(m.extra);
    }

    public static SpellFxPacket decode(FriendlyByteBuf buf) {
        return new SpellFxPacket(buf.readByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readInt(),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SpellFxPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientMagicFx.add(m));
        ctx.setPacketHandled(true);
    }
}
