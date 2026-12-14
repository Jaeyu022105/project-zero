package com.projectzero.network;

import com.projectzero.client.ScreenClientHooks;
import com.projectzero.client.guide.ClientGuideCache;
import com.projectzero.guide.GuideReward;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/**
 * S2C snapshot of The Hunter's Road chapters, entry progress/goals, claim states, and glint flag
 * (DESIGN-DOCUMENT.md §27). The client never evaluates criteria itself.
 */
public record SyncGuidePacket(
        List<ChapterView> chapters,
        boolean hasUnclaimedRewards,
        boolean openScreen
) {
    public record EntryView(
            String id,
            boolean secret,
            boolean planned,
            boolean completed,
            boolean claimed,
            int progress,
            int goal,
            GuideReward reward
    ) {
        public boolean isReady() {
            return !planned && completed && !claimed;
        }
    }

    public record ChapterView(
            String id,
            String numeral,
            int icon,
            boolean planned,
            boolean open,
            String titleKey,
            String bandKey,
            String introKey,
            int doneCount,
            int totalCount,
            boolean sealClaimed,
            boolean sealReady,
            GuideReward sealReward,
            List<EntryView> entries
    ) {}

    public static void encode(SyncGuidePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.hasUnclaimedRewards);
        buf.writeBoolean(msg.openScreen);
        buf.writeVarInt(msg.chapters.size());
        for (ChapterView ch : msg.chapters) {
            buf.writeUtf(ch.id);
            buf.writeUtf(ch.numeral);
            buf.writeVarInt(ch.icon);
            buf.writeBoolean(ch.planned);
            buf.writeBoolean(ch.open);
            buf.writeUtf(ch.titleKey);
            buf.writeUtf(ch.bandKey);
            buf.writeUtf(ch.introKey);
            buf.writeVarInt(ch.doneCount);
            buf.writeVarInt(ch.totalCount);
            buf.writeBoolean(ch.sealClaimed);
            buf.writeBoolean(ch.sealReady);
            writeReward(buf, ch.sealReward);
            buf.writeVarInt(ch.entries.size());
            for (EntryView e : ch.entries) {
                buf.writeUtf(e.id);
                buf.writeBoolean(e.secret);
                buf.writeBoolean(e.planned);
                buf.writeBoolean(e.completed);
                buf.writeBoolean(e.claimed);
                buf.writeVarInt(e.progress);
                buf.writeVarInt(e.goal);
                writeReward(buf, e.reward);
            }
        }
    }

    public static SyncGuidePacket decode(FriendlyByteBuf buf) {
        boolean hasUnclaimed = buf.readBoolean();
        boolean openScreen = buf.readBoolean();
        int chCount = buf.readVarInt();
        List<ChapterView> chapters = new ArrayList<>(chCount);
        for (int i = 0; i < chCount; i++) {
            String id = buf.readUtf();
            String numeral = buf.readUtf();
            int icon = buf.readVarInt();
            boolean planned = buf.readBoolean();
            boolean open = buf.readBoolean();
            String titleKey = buf.readUtf();
            String bandKey = buf.readUtf();
            String introKey = buf.readUtf();
            int doneCount = buf.readVarInt();
            int totalCount = buf.readVarInt();
            boolean sealClaimed = buf.readBoolean();
            boolean sealReady = buf.readBoolean();
            GuideReward sealReward = readReward(buf);
            int eCount = buf.readVarInt();
            List<EntryView> entries = new ArrayList<>(eCount);
            for (int j = 0; j < eCount; j++) {
                String eid = buf.readUtf();
                boolean secret = buf.readBoolean();
                boolean ePlanned = buf.readBoolean();
                boolean completed = buf.readBoolean();
                boolean claimed = buf.readBoolean();
                int progress = buf.readVarInt();
                int goal = buf.readVarInt();
                GuideReward reward = readReward(buf);
                entries.add(new EntryView(eid, secret, ePlanned, completed, claimed, progress, goal, reward));
            }
            chapters.add(new ChapterView(id, numeral, icon, planned, open, titleKey, bandKey, introKey,
                    doneCount, totalCount, sealClaimed, sealReady, sealReward, List.copyOf(entries)));
        }
        return new SyncGuidePacket(List.copyOf(chapters), hasUnclaimed, openScreen);
    }

    private static void writeReward(FriendlyByteBuf buf, GuideReward reward) {
        GuideReward r = reward == null ? GuideReward.EMPTY : reward;
        buf.writeVarInt(r.marks());
        buf.writeVarInt(r.statPoints());
        buf.writeVarInt(r.items().size());
        for (GuideReward.ItemGrant item : r.items()) {
            buf.writeResourceLocation(item.itemId());
            buf.writeVarInt(item.count());
        }
    }

    private static GuideReward readReward(FriendlyByteBuf buf) {
        int marks = buf.readVarInt();
        int statPoints = buf.readVarInt();
        int count = buf.readVarInt();
        List<GuideReward.ItemGrant> items = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ResourceLocation id = buf.readResourceLocation();
            int qty = buf.readVarInt();
            items.add(new GuideReward.ItemGrant(id, qty));
        }
        return new GuideReward(marks, items, statPoints);
    }

    public static void handle(SyncGuidePacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientGuideCache.update(msg);
            if (msg.openScreen) {
                ScreenClientHooks.openGuideBook();
            }
        }));
        ctx.setPacketHandled(true);
    }
}
