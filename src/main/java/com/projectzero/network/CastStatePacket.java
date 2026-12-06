package com.projectzero.network;

import com.projectzero.client.magic.ClientCastCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: a caster's cast phase changed (MAGIC-COMBAT-PLAN §3b). Sent to the caster and
 * everyone tracking them; clients draw the circle, the pose and the charge rings from it.
 *
 * @param entityId   the caster
 * @param phase      one of the {@code PHASE_*} constants
 * @param element    {@link com.projectzero.magic.MagicElement} ordinal
 * @param castType   {@link com.projectzero.magic.CastType} ordinal
 * @param tier       charge tier reached (0 = quick-cast)
 * @param maxTier    charge tiers of the spell (0 for snap spells)
 * @param windup     Opening length in ticks
 * @param circle     circle radius in blocks, catalyst scale applied
 * @param rank       Mage Circle (halo rings)
 * @param flags      bit 0 = staff placement, bit 1 = strike (left-click), bit 2 = enemy caster, bits 4-7 = bolt chain step / variant, bits 8-15 = pose, bits 16-18 = upgrade tier
 */
public record CastStatePacket(int entityId, int phase, int element, int castType, int tier, int maxTier,
                              int windup, float circle, int rank, int flags) {
    public static final int PHASE_IDLE = 0, PHASE_OPENING = 1, PHASE_CHARGING = 2, PHASE_RELEASE = 3,
            PHASE_BACKLASH = 4, PHASE_CANCEL = 5, PHASE_CHANNEL = 6;
    public static final int FLAG_STAFF = 1, FLAG_STRIKE = 2;
    /** An enemy caster's circle (§8a): no player pose. */
    public static final int FLAG_ENEMY = 4;
    /** Bits 16-18 of the flags: the spell's upgrade tier (1..5), drawn as extra rune rings (§10f). */
    public static final int UPGRADE_SHIFT = 16;

    public static void encode(CastStatePacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeByte(m.phase);
        buf.writeByte(m.element);
        buf.writeByte(m.castType);
        buf.writeByte(m.tier);
        buf.writeByte(m.maxTier);
        buf.writeVarInt(m.windup);
        buf.writeFloat(m.circle);
        buf.writeByte(m.rank);
        buf.writeVarInt(m.flags);
    }

    public static CastStatePacket decode(FriendlyByteBuf buf) {
        return new CastStatePacket(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(),
                buf.readByte(), buf.readVarInt(), buf.readFloat(), buf.readByte(), buf.readVarInt());
    }

    public static void handle(CastStatePacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientCastCache.apply(m));
        ctx.setPacketHandled(true);
    }
}
