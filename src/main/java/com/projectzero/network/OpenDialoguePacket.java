package com.projectzero.network;

import com.projectzero.client.DialogueClientHooks;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueRules;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Server to client: opens or advances the NPC dialogue screen with a validated view. */
public record OpenDialoguePacket(DialogueView view) {
    public static void encode(OpenDialoguePacket msg, FriendlyByteBuf buf) {
        DialogueView v = msg.view;
        buf.writeVarInt(v.entityId());
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, v.speakerName());
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, v.speakerTitle());
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, v.line());
        List<DialogueOption> opts = v.options();
        buf.writeVarInt(opts.size());
        for (DialogueOption opt : opts) {
            buf.writeUtf(opt.id(), 64);
            ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, opt.label());
            buf.writeVarInt(opt.kind().ordinal());
        }
    }

    public static OpenDialoguePacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        Component name = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
        Component title = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
        Component line = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
        int count = Math.min(buf.readVarInt(), DialogueRules.MAX_OPTIONS);
        List<DialogueOption> opts = new ArrayList<>(Math.max(0, count));
        DialogueOption.OptionKind[] kinds = DialogueOption.OptionKind.values();
        for (int i = 0; i < count; i++) {
            String id = buf.readUtf(64);
            Component label = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
            int ord = buf.readVarInt();
            DialogueOption.OptionKind kind = ord >= 0 && ord < kinds.length
                    ? kinds[ord] : DialogueOption.OptionKind.TALK;
            opts.add(new DialogueOption(id, label, kind));
        }
        return new OpenDialoguePacket(new DialogueView(entityId, name, title, line, opts));
    }

    public static void handle(OpenDialoguePacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DialogueClientHooks.openOrUpdate(msg.view));
        ctx.setPacketHandled(true);
    }
}
