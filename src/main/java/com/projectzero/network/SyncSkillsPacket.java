package com.projectzero.network;

import com.projectzero.client.ClientSkillsCache;
import com.projectzero.skills.PlayerSkills;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.HashMap;
import java.util.Map;

/** Server to client: full skill state, mana, max mana, and lightweight metadata for learned skills. */
public record SyncSkillsPacket(PlayerSkills skills, int maxMana, Map<ResourceLocation, SkillMeta> meta) {
    /**
     * @param manaCost  effective cost at the player's current tier
     * @param keepState reroll retention: {@link #KEEP_NONE} (not a current-job skill),
     *                  {@link #KEEP_PICKABLE} or {@link #KEEP_BANKED} (already kept permanently)
     */
    public record SkillMeta(boolean active, int manaCost, int keepState) {}

    public static final int KEEP_NONE = 0;
    public static final int KEEP_PICKABLE = 1;
    public static final int KEEP_BANKED = 2;

    public static void encode(SyncSkillsPacket msg, FriendlyByteBuf buf) {
        msg.skills.write(buf);
        buf.writeVarInt(msg.maxMana);
        buf.writeVarInt(msg.meta.size());
        for (Map.Entry<ResourceLocation, SkillMeta> e : msg.meta.entrySet()) {
            buf.writeResourceLocation(e.getKey());
            buf.writeBoolean(e.getValue().active());
            buf.writeVarInt(e.getValue().manaCost());
            buf.writeByte(e.getValue().keepState());
        }
    }

    public static SyncSkillsPacket decode(FriendlyByteBuf buf) {
        PlayerSkills skills = PlayerSkills.read(buf);
        int maxMana = buf.readVarInt();
        int count = buf.readVarInt();
        Map<ResourceLocation, SkillMeta> meta = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            ResourceLocation id = buf.readResourceLocation();
            meta.put(id, new SkillMeta(buf.readBoolean(), buf.readVarInt(), buf.readByte()));
        }
        return new SyncSkillsPacket(skills, maxMana, meta);
    }

    public static void handle(SyncSkillsPacket msg, CustomPayloadEvent.Context ctx) {
        ClientSkillsCache.set(msg.skills, msg.maxMana, msg.meta);
        ctx.setPacketHandled(true);
    }
}
