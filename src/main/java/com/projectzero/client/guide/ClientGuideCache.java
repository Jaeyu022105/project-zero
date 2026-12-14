package com.projectzero.client.guide;

import com.projectzero.network.SyncGuidePacket;

import java.util.List;

/**
 * Client-side cache of the player's latest {@link SyncGuidePacket} snapshot.
 * Used by {@link GuideBookScreen} and by {@link com.projectzero.guide.HuntersRoadItem#isFoil}
 * (via client-safe lookup) to glint the book when any reward is ready to claim.
 */
public final class ClientGuideCache {
    private ClientGuideCache() {}

    private static volatile List<SyncGuidePacket.ChapterView> chapters = List.of();
    private static volatile boolean hasUnclaimedRewards = false;
    private static volatile int revision = 0;

    public static void update(SyncGuidePacket pkt) {
        chapters = pkt.chapters();
        hasUnclaimedRewards = pkt.hasUnclaimedRewards();
        revision++;
    }

    public static void clear() {
        chapters = List.of();
        hasUnclaimedRewards = false;
        revision++;
    }

    public static List<SyncGuidePacket.ChapterView> chapters() {
        return chapters;
    }

    public static boolean hasUnclaimedRewards() {
        return hasUnclaimedRewards;
    }

    public static int revision() {
        return revision;
    }
}
