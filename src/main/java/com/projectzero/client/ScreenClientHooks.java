package com.projectzero.client;

import net.minecraft.client.Minecraft;

/**
 * Client-only screen openers called from server-to-client packets through {@code DistExecutor}.
 * Packets must not reference {@code Minecraft} or screen classes directly, or a dedicated server
 * fails its dist check when the packet class loads.
 */
public final class ScreenClientHooks {
    private ScreenClientHooks() {}

    public static void openFoundGuild(long foundingFee) {
        Minecraft.getInstance().setScreen(new FoundGuildScreen(foundingFee));
    }

    public static void openGuildDirectory(com.projectzero.network.OpenGuildDirectoryPacket pkt) {
        com.projectzero.client.menu.FloatingPanel.show(new GuildDirectoryScreen(pkt), GuildDirectoryScreen.W, GuildDirectoryScreen.H);
    }

    public static void openHiddenTrial(int slot, boolean kneelingCourt) {
        Minecraft.getInstance().setScreen(new HiddenTrialScreen(slot, kneelingCourt));
    }

    public static void openTrainTicket(com.projectzero.network.OpenTrainTicketPacket msg) {
        Minecraft.getInstance().setScreen(new TrainTicketScreen(msg));
    }

    public static void startTrainFade(String destName, String rideTimeLabel, int durationTicks) {
        TrainFadeOverlay.start(destName, rideTimeLabel, durationTicks);
    }

    public static void openDuelRequest(java.util.UUID challengerId, String challengerName) {
        Minecraft.getInstance().setScreen(new DuelRequestScreen(challengerId, challengerName));
    }

    public static void openGuideBook() {
        Minecraft.getInstance().setScreen(new com.projectzero.client.guide.GuideBookScreen());
    }

    public static boolean guideHasUnclaimed() {
        return com.projectzero.client.guide.ClientGuideCache.hasUnclaimedRewards();
    }
}
