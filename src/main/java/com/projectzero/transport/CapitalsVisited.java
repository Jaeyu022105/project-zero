package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The continents whose capital a player has reached on their own way. Only then do planes land there for them; until then
 * a flight comes down at the small strip by a hamlet (DESIGN-DOCUMENT §36f, owner 2026-12-26).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CapitalsVisited {
    private CapitalsVisited() {}

    private static final String TAG = "pz_capitals_visited";
    private static final int EVERY = 60;

    /** Kept through death with the rest of what a player holds on to. */
    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(ServerPlayer.PERSISTED_NBT_TAG)) data.put(ServerPlayer.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(ServerPlayer.PERSISTED_NBT_TAG);
    }

    public static boolean has(ServerPlayer p, int continent) {
        return (kept(p).getInt(TAG) & 1 << continent) != 0;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p) || p.tickCount % EVERY != 0 || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();
        Continent here = Continent.of(level);
        if (here == null || has(p, here.number())) return;
        TownSavedData.TownRecord town = TownSavedData.get(level).findNearest(p.blockPosition());
        if (town == null || town.tier() < 4) return;
        double dx = town.center().getX() - p.getX(), dz = town.center().getZ() - p.getZ();
        if (dx * dx + dz * dz > (double) town.radius() * town.radius()) return;
        CompoundTag kept = kept(p);
        kept.putInt(TAG, kept.getInt(TAG) | 1 << here.number());
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.flight.capital_open", town.name()));
    }
}
