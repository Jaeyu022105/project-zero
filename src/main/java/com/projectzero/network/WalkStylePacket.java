package com.projectzero.network;

import com.projectzero.manners.MannersService;
import com.projectzero.manners.WalkStyle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Both ways: a player picks their walk (entity id ignored), and the server tells everyone how a player walks. */
public record WalkStylePacket(int entityId, int style) {
    public static void encode(WalkStylePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.style);
    }

    public static WalkStylePacket decode(FriendlyByteBuf buf) {
        return new WalkStylePacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(WalkStylePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        WalkStyle style = WalkStyle.byId(msg.style);
        if (sender != null) MannersService.setWalk(sender, style);
        else DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.projectzero.client.manners.PlayerManners.walk(msg.entityId, style));
        ctx.setPacketHandled(true);
    }
}
