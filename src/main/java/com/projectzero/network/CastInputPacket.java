package com.projectzero.network;

import com.projectzero.magic.CastService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: a cast input went down or up. Source 0 = Strike (catalyst left-click),
 * 1..4 = skill slot keys Z/X/C/V (their press still goes through {@link CastSkillPacket}; this
 * carries the release so charged spells know when to fire). Validated by {@link CastService}.
 */
public record CastInputPacket(int source, boolean down) {
    public static final int SOURCE_STRIKE = 0;

    public static void encode(CastInputPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.source);
        buf.writeBoolean(m.down);
    }

    public static CastInputPacket decode(FriendlyByteBuf buf) {
        return new CastInputPacket(buf.readByte(), buf.readBoolean());
    }

    public static void handle(CastInputPacket m, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && m.source >= 0 && m.source <= 4) {
            CastService.input(player, m.source, m.down);
        }
        ctx.setPacketHandled(true);
    }
}
