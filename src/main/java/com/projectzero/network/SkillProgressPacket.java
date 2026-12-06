package com.projectzero.network;

import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: a Skills window button. {@link #UPGRADE} spends Skill Points on the next tier;
 * {@link #TOGGLE_KEEP} picks or unpicks a current-job skill to keep on the next reroll. The server
 * runs the same checks as {@code /pz skill upgrade|keep} and answers failures on the action bar.
 */
public record SkillProgressPacket(int action, ResourceLocation skillId) {
    public static final int UPGRADE = 0;
    public static final int TOGGLE_KEEP = 1;

    public static void encode(SkillProgressPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
        buf.writeResourceLocation(msg.skillId);
    }

    public static SkillProgressPacket decode(FriendlyByteBuf buf) {
        return new SkillProgressPacket(buf.readVarInt(), buf.readResourceLocation());
    }

    public static void handle(SkillProgressPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            String error = switch (msg.action) {
                case UPGRADE -> SkillService.upgradeSkill(player, msg.skillId);
                case TOGGLE_KEEP -> SkillService.toggleChosenRerollKeep(player, msg.skillId);
                default -> null;
            };
            if (error != null) {
                player.displayClientMessage(Component.literal(error).withStyle(ChatFormatting.RED), true);
            }
        }
        ctx.setPacketHandled(true);
    }
}
