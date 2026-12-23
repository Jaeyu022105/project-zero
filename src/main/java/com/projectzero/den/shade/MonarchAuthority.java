package com.projectzero.den.shade;

import com.projectzero.ProjectZero;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRegistry;
import com.projectzero.jobs.JobService;
import com.projectzero.jobs.PlayerJob;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Who holds the shadow's authority on this server: one player or nobody (DESIGN-DOCUMENT §24c). It comes free when the
 * holder changes job or stays away for thirty real days. Passing it down and taking it by force belong to the Crown story.
 */
public final class MonarchAuthority extends SavedData {
    public static final ResourceLocation UMBRAL_MONARCH = ProjectZero.id("umbral_monarch");
    private static final String NAME = "projectzero_monarch_umbral";

    private @Nullable UUID holder;
    private String holderName = "";
    private long lastSeen;

    public static MonarchAuthority get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MonarchAuthority::new, MonarchAuthority::load, null), NAME);
    }

    public @Nullable UUID holder() { return holder; }
    public String holderName() { return holderName; }

    public static boolean isMonarch(ServerPlayer player) {
        return player.getUUID().equals(get(player.server).holder);
    }

    /** The Monarch, when alive and within {@code range} of a place. */
    static @Nullable ServerPlayer holderNear(ServerLevel level, Vec3 at, double range) {
        UUID id = get(level.getServer()).holder;
        return id != null && level.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive() && p.distanceToSqr(at) <= range * range ? p : null;
    }

    public boolean freeFor(ServerPlayer player) {
        return holder == null || holder.equals(player.getUUID())
                || player.server.getPlayerList().getPlayer(holder) == null && System.currentTimeMillis() - lastSeen > TimeUnit.DAYS.toMillis(ShadeRules.OFFLINE_DAYS);
    }

    /** Called for every change of job: takes the authority with the job and gives it back with it. */
    public static void onJobSet(ServerPlayer player, PlayerJob job) {
        MonarchAuthority a = get(player.server);
        boolean mine = player.getUUID().equals(a.holder);
        if (UMBRAL_MONARCH.equals(job.advancedJobId())) {
            if (mine) return;
            a.holder = player.getUUID();
            a.holderName = player.getGameProfile().getName();
            a.lastSeen = System.currentTimeMillis();
            a.setDirty();
            tellAll(player.server, "message.projectzero.monarch.taken", a.holderName);
        } else if (mine) {
            ShadeService.dismissAll(player);
            tellAll(player.server, "message.projectzero.monarch.free", a.holderName);
            a.holder = null;
            a.holderName = "";
            a.setDirty();
        }
    }

    static void onSeen(ServerPlayer player) {
        MonarchAuthority a = get(player.server);
        if (player.getUUID().equals(a.holder)) {
            a.lastSeen = System.currentTimeMillis();
            a.setDirty();
            return;
        }
        PlayerJob job = JobService.get(player);
        if (!UMBRAL_MONARCH.equals(job.advancedJobId())) return;
        if (a.holder == null) {
            onJobSet(player, job);
            return;
        }
        // Somebody else was chosen while this player was away: back to what a Gravewarden becomes without a crown.
        Job plain = JobRegistry.advancedFormOf(job.jobId());
        if (plain != null) JobService.set(player, job.withAdvanced(plain.id()));
        SystemNotices.system(player, NoticeType.WARNING, Component.translatable("message.projectzero.monarch.lost", a.holderName).withStyle(ChatFormatting.RED));
    }

    private static void tellAll(MinecraftServer server, String key, String name) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            SystemNotices.system(p, NoticeType.STORY, Component.translatable(key, name).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        if (holder != null) tag.putUUID("Holder", holder);
        tag.putString("Name", holderName);
        tag.putLong("LastSeen", lastSeen);
        return tag;
    }

    private static MonarchAuthority load(CompoundTag tag, HolderLookup.Provider provider) {
        MonarchAuthority a = new MonarchAuthority();
        if (tag.hasUUID("Holder")) a.holder = tag.getUUID("Holder");
        a.holderName = tag.getString("Name");
        a.lastSeen = tag.getLong("LastSeen");
        return a;
    }
}
