package com.projectzero.client.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.util.Mth;

/** Vanilla's world loading screen (narration included) drawn with {@link LoadingArt} instead of the chunk map. */
final class SystemLevelLoadingScreen extends LevelLoadingScreen {
    private final StoringChunkProgressListener progress;
    private long narrated = net.minecraft.Util.getMillis(), terrainDone;

    SystemLevelLoadingScreen(StoringChunkProgressListener progress) {
        super(progress);
        this.progress = progress;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        int percent = Mth.clamp(progress.getProgress(), 0, 100);
        long now = net.minecraft.Util.getMillis();
        if (percent < 100) terrainDone = 0L;
        else if (terrainDone == 0L) terrainDone = now;
        // A new world builds its first town after the terrain, which can take a while: say so instead of "100%".
        boolean town = terrainDone != 0L && now - terrainDone > 2500L;
        LoadingArt.draw(g, width, height, Math.min(percent, 99) / 100F,
                town ? net.minecraft.network.chat.Component.translatable("screen.projectzero.loading.town") : LoadingArt.stage(percent));
        if (now - narrated > 2000L) {
            narrated = now;
            triggerImmediateNarration(true);
        }
    }
}
