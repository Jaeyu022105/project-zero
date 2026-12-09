package com.projectzero.network;

import com.projectzero.client.story.ClientStoryCache;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraftforge.event.network.CustomPayloadEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: syncs the player's main-story state, HUD objective line, map marker, act steps,
 * completed acts, and flags (DESIGN-DOCUMENT.md §24f).
 */
public record SyncStoryPacket(
        boolean enabled,
        String actId,
        String actTitleKey,
        int actOrder,
        boolean testAct,
        String stepId,
        String stepTitleKey,
        Component objectiveLine,
        @Nullable BlockPos marker,
        int progress,
        int count,
        boolean weaverVoice,
        List<StepEntry> actSteps,
        List<String> completedActs,
        List<String> flags
) {
    public record StepEntry(String id, String titleKey, boolean done, boolean current) {}

    public static void encode(SyncStoryPacket msg, RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(msg.enabled);
        buf.writeUtf(msg.actId, 64);
        buf.writeUtf(msg.actTitleKey, 128);
        buf.writeVarInt(msg.actOrder);
        buf.writeBoolean(msg.testAct);
        buf.writeUtf(msg.stepId, 64);
        buf.writeUtf(msg.stepTitleKey, 128);
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, msg.objectiveLine);
        buf.writeBoolean(msg.marker != null);
        if (msg.marker != null) buf.writeBlockPos(msg.marker);
        buf.writeVarInt(msg.progress);
        buf.writeVarInt(msg.count);
        buf.writeBoolean(msg.weaverVoice);

        buf.writeVarInt(msg.actSteps.size());
        for (StepEntry e : msg.actSteps) {
            buf.writeUtf(e.id, 64);
            buf.writeUtf(e.titleKey, 128);
            buf.writeBoolean(e.done);
            buf.writeBoolean(e.current);
        }

        buf.writeVarInt(msg.completedActs.size());
        for (String a : msg.completedActs) buf.writeUtf(a, 128);

        buf.writeVarInt(msg.flags.size());
        for (String f : msg.flags) buf.writeUtf(f, 64);
    }

    public static SyncStoryPacket decode(RegistryFriendlyByteBuf buf) {
        boolean enabled = buf.readBoolean();
        String actId = buf.readUtf(64);
        String actTitleKey = buf.readUtf(128);
        int actOrder = buf.readVarInt();
        boolean testAct = buf.readBoolean();
        String stepId = buf.readUtf(64);
        String stepTitleKey = buf.readUtf(128);
        Component objectiveLine = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
        BlockPos marker = buf.readBoolean() ? buf.readBlockPos() : null;
        int progress = buf.readVarInt();
        int count = buf.readVarInt();
        boolean weaver = buf.readBoolean();

        int stepN = buf.readVarInt();
        List<StepEntry> steps = new ArrayList<>(stepN);
        for (int i = 0; i < stepN; i++) {
            steps.add(new StepEntry(buf.readUtf(64), buf.readUtf(128), buf.readBoolean(), buf.readBoolean()));
        }

        int actN = buf.readVarInt();
        List<String> completed = new ArrayList<>(actN);
        for (int i = 0; i < actN; i++) completed.add(buf.readUtf(128));

        int flagN = buf.readVarInt();
        List<String> flags = new ArrayList<>(flagN);
        for (int i = 0; i < flagN; i++) flags.add(buf.readUtf(64));

        return new SyncStoryPacket(enabled, actId, actTitleKey, actOrder, testAct, stepId, stepTitleKey,
                objectiveLine, marker, progress, count, weaver, steps, completed, flags);
    }

    public static void handle(SyncStoryPacket msg, CustomPayloadEvent.Context ctx) {
        ClientStoryCache.update(msg);
        ctx.setPacketHandled(true);
    }
}
