package com.projectzero.network;

import com.projectzero.guide.GuideService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * C2S request to claim a completed guide entry reward, or (when {@code entryId} is empty)
 * a chapter's seal reward (DESIGN-DOCUMENT.md §27).
 */
public record ClaimGuideRewardPacket(String chapterId, String entryId) {
    public static ClaimGuideRewardPacket forEntry(String chapterId, String entryId) {
        return new ClaimGuideRewardPacket(chapterId == null ? "" : chapterId, entryId == null ? "" : entryId);
    }

    public static ClaimGuideRewardPacket forSeal(String chapterId) {
        return new ClaimGuideRewardPacket(chapterId == null ? "" : chapterId, "");
    }

    public static void encode(ClaimGuideRewardPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.chapterId, 64);
        buf.writeUtf(msg.entryId, 64);
    }

    public static ClaimGuideRewardPacket decode(FriendlyByteBuf buf) {
        return new ClaimGuideRewardPacket(buf.readUtf(64), buf.readUtf(64));
    }

    public static void handle(ClaimGuideRewardPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            ctx.enqueueWork(() -> GuideService.claim(player, msg.chapterId, msg.entryId));
        }
        ctx.setPacketHandled(true);
    }
}
