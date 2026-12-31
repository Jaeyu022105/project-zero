package com.projectzero.den.shade;

import com.projectzero.ProjectZero;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRegistry;
import com.projectzero.jobs.JobService;
import com.projectzero.jobs.PlayerJob;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.StatEffects;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Who holds the authority of each Monarch class on this server: one player or nobody (DESIGN-DOCUMENT §24c). An authority
 * comes free when its holder changes job or stays away for thirty real days. It is passed down to an heir, or taken by a
 * Monarch who kills its holder or wins a formal challenge. Nobody holds more than two: their own class, which is their
 * job, and one they took or were given, which lends them its skills and nothing else.
 */
public final class MonarchAuthority extends SavedData {
    public static final ResourceLocation UMBRAL_MONARCH = ProjectZero.id("umbral_monarch");
    /** From the time there was only one class; the file still carries every seat. */
    private static final String NAME = "projectzero_monarch_umbral";

    private static final class Seat {
        UUID holder;
        String name = "";
        long lastSeen;
        /** True when it is the holder's second authority and not their job. */
        boolean second;
    }

    private final Map<ResourceLocation, Seat> seats = new LinkedHashMap<>();
    /** While authorities change hands, jobs are set without giving anything back. */
    private boolean moving;

    public static MonarchAuthority get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MonarchAuthority::new, MonarchAuthority::load, null), NAME);
    }

    // ---------------------------------------------------------------- who holds what

    public @Nullable UUID holder(ResourceLocation crown) {
        Seat s = seats.get(crown);
        return s == null ? null : s.holder;
    }

    public String holderName(ResourceLocation crown) {
        Seat s = seats.get(crown);
        return s == null ? "" : s.name;
    }

    /** Any Monarch class at all. */
    public static boolean isMonarch(ServerPlayer player) { return !get(player.server).heldBy(player.getUUID()).isEmpty(); }

    public static boolean holds(ServerPlayer player, ResourceLocation crown) { return player.getUUID().equals(get(player.server).holder(crown)); }

    /** What a player holds, their own class first. */
    public List<ResourceLocation> heldBy(UUID player) {
        List<ResourceLocation> out = new ArrayList<>();
        seats.forEach((id, s) -> { if (s.holder.equals(player)) out.add(s.second ? out.size() : 0, id); });
        return out;
    }

    public boolean isSecond(ResourceLocation crown) {
        Seat s = seats.get(crown);
        return s != null && s.second;
    }

    /** The Umbral Monarch, when alive and within {@code range} of a place. */
    static @Nullable ServerPlayer holderNear(ServerLevel level, Vec3 at, double range) {
        UUID id = get(level.getServer()).holder(UMBRAL_MONARCH);
        return id != null && level.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive() && p.distanceToSqr(at) <= range * range ? p : null;
    }

    public boolean freeFor(ServerPlayer player, ResourceLocation crown) {
        Seat s = seats.get(crown);
        return s == null || s.holder.equals(player.getUUID())
                || player.server.getPlayerList().getPlayer(s.holder) == null && System.currentTimeMillis() - s.lastSeen > TimeUnit.DAYS.toMillis(ShadeRules.OFFLINE_DAYS);
    }

    /** The Monarch class above a player's own job, or null when the job has none. */
    public static @Nullable Job crownOver(@Nullable Job base) {
        if (base == null) return null;
        for (Job j : JobRegistry.all()) if (j.monarch() && j.advancedFrom().filter(base.id()::equals).isPresent()) return j;
        return null;
    }

    // ---------------------------------------------------------------- changes of hands

    /** Called for every change of job: takes the authority with the job and gives it back with it. */
    public static void onJobSet(ServerPlayer player, PlayerJob job) {
        MonarchAuthority a = get(player.server);
        if (a.moving) return;
        ResourceLocation now = job.advancedJobId();
        Job def = now == null ? null : JobRegistry.get(now);
        boolean monarch = def != null && def.monarch();
        for (ResourceLocation id : a.heldBy(player.getUUID())) {
            if (monarch && (id.equals(now) || a.isSecond(id))) continue;
            // Without a class of one's own there is nobody left to carry a second authority either.
            a.release(player, id);
            tellAll(player.server, "message.projectzero.monarch.free", player.getGameProfile().getName(), Job.displayName(id));
        }
        if (monarch && !player.getUUID().equals(a.holder(now))) {
            a.seat(now, player, false);
            tellAll(player.server, "message.projectzero.monarch.taken", player.getGameProfile().getName(), def.displayName());
        }
    }

    private void seat(ResourceLocation crown, ServerPlayer player, boolean second) {
        Seat s = new Seat();
        s.holder = player.getUUID();
        s.name = player.getGameProfile().getName();
        s.lastSeen = System.currentTimeMillis();
        s.second = second;
        seats.put(crown, s);
        setDirty();
    }

    /** Takes an authority's powers away from the one who had it. The seat is empty afterwards. */
    private void release(ServerPlayer player, ResourceLocation crown) {
        if (UMBRAL_MONARCH.equals(crown)) ShadeService.dismissAll(player);
        CrownPowers.end(player, crown);
        forgetSkills(player, crown);
        seats.remove(crown);
        setDirty();
    }

    private static void forgetSkills(ServerPlayer player, ResourceLocation crown) {
        for (Skill s : SkillRegistry.jobSkillsFor(crown, Integer.MAX_VALUE)) SkillService.forget(player, s.id());
    }

    /**
     * Moves an authority from one player to another. It becomes the new holder's own class when they have no crown and it
     * grows out of their job, and their second one when they are a Monarch already.
     */
    private boolean move(ServerPlayer from, ServerPlayer to, ResourceLocation crown) {
        Job def = JobRegistry.get(crown);
        List<ResourceLocation> theirs = heldBy(to.getUUID());
        if (def == null || !holds(from, crown) || theirs.contains(crown) || theirs.size() >= ShadeRules.MOST_AUTHORITIES) return false;
        boolean second = !theirs.isEmpty();
        if (!second && def.advancedFrom().filter(id -> id.equals(JobService.get(to).jobId())).isEmpty()) return false;
        moving = true;
        try {
            boolean own = !isSecond(crown);
            release(from, crown);
            if (own) stepDown(from);
            if (UMBRAL_MONARCH.equals(crown)) ShadeService.handOver(from, to);              // the army belongs to the crown
            seat(crown, to, second);
            if (second) {
                SkillService.grantJobSkills(to, crown, JobService.get(to).jobLevel(), true);
            } else {
                JobService.assign(to, def);
            }
        } finally {
            moving = false;
        }
        return true;
    }

    /** One who gave their own class away: a second authority takes its place when it grows out of the same job, otherwise the plain advanced form does. */
    private void stepDown(ServerPlayer player) {
        PlayerJob job = JobService.get(player);
        if (!job.hasJob()) return;
        for (ResourceLocation left : heldBy(player.getUUID())) {
            Job def = JobRegistry.get(left);
            if (def != null && def.advancedFrom().filter(job.jobId()::equals).isPresent()) {
                JobService.set(player, job.withAdvanced(left));
                seats.get(left).second = false;
                StatEffects.apply(player, LevelingService.get(player));
                return;
            }
            release(player, left);
            tellAll(player.server, "message.projectzero.monarch.free", player.getGameProfile().getName(), Job.displayName(left));
        }
        Job plain = JobRegistry.advancedFormOf(job.jobId());
        JobService.set(player, plain == null ? new PlayerJob(job.jobId(), job.jobLevel(), job.firstJobLevel(), null) : job.withAdvanced(plain.id()));
        if (plain != null) SkillService.grantJobSkills(player, plain.id(), job.jobLevel(), true);
        StatEffects.apply(player, LevelingService.get(player));
    }

    /** Why {@code heir} cannot be given {@code crown}, as a translation key; null when they can. */
    public static @Nullable String refusal(ServerPlayer from, ServerPlayer heir, ResourceLocation crown) {
        MonarchAuthority a = get(from.server);
        Job def = JobRegistry.get(crown);
        if (def == null || !holds(from, crown)) return "screen.projectzero.crown.no.not_yours";
        if (heir == from || !heir.isAlive() || heir.level() != from.level() || heir.distanceToSqr(from) > ShadeRules.HEIR_RANGE * ShadeRules.HEIR_RANGE) return "screen.projectzero.crown.no.far";
        List<ResourceLocation> theirs = a.heldBy(heir.getUUID());
        if (theirs.size() >= ShadeRules.MOST_AUTHORITIES) return "screen.projectzero.crown.no.full";
        if (LevelingService.get(heir).level() < ShadeRules.HEIR_LEVEL) return "screen.projectzero.crown.no.level";
        if (!theirs.isEmpty()) return null;                                                  // a Monarch has passed every test there is
        PlayerJob job = JobService.get(heir);
        if (def.advancedFrom().filter(id -> id.equals(job.jobId())).isEmpty()) return "screen.projectzero.crown.no.job";
        return job.hasAdvancedForm() ? null : "screen.projectzero.crown.no.trial";
    }

    /** The heir said yes. */
    public static boolean passDown(ServerPlayer from, ServerPlayer heir, ResourceLocation crown) {
        if (refusal(from, heir, crown) != null || !get(from.server).move(from, heir, crown)) return false;
        tellAll(from.server, "message.projectzero.monarch.passed", from.getGameProfile().getName(), Job.displayName(crown), heir.getGameProfile().getName());
        return true;
    }

    /** A Monarch beat a Monarch, to the death or in a formal challenge: the winner takes the loser's own class. */
    static void takenByForce(ServerPlayer winner, ServerPlayer loser) {
        MonarchAuthority a = get(winner.server);
        List<ResourceLocation> lost = a.heldBy(loser.getUUID());
        if (winner == loser || lost.isEmpty() || !isMonarch(winner)) return;
        ResourceLocation crown = lost.get(0);
        if (a.move(loser, winner, crown)) {
            tellAll(winner.server, "message.projectzero.monarch.seized", winner.getGameProfile().getName(), Job.displayName(crown), loser.getGameProfile().getName());
            return;
        }
        // Two is the most anybody can carry, so the fallen one's authority belongs to nobody.
        a.moving = true;
        try {
            a.release(loser, crown);
            a.stepDown(loser);
        } finally {
            a.moving = false;
        }
        tellAll(winner.server, "message.projectzero.monarch.broken", loser.getGameProfile().getName(), Job.displayName(crown), winner.getGameProfile().getName());
    }

    /** At login and logout: keeps the seats warm, and takes back what was given to somebody else in the meantime. */
    static void onSeen(ServerPlayer player) {
        MonarchAuthority a = get(player.server);
        List<ResourceLocation> held = a.heldBy(player.getUUID());
        for (ResourceLocation id : held) a.seats.get(id).lastSeen = System.currentTimeMillis();
        if (!held.isEmpty()) a.setDirty();
        for (Job j : JobRegistry.all()) {
            if (!j.monarch() || held.contains(j.id()) || j.id().equals(JobService.get(player).advancedJobId())) continue;
            if (SkillRegistry.jobSkillsFor(j.id(), Integer.MAX_VALUE).stream().anyMatch(s -> SkillService.get(player).hasLearned(s.id()))) forgetSkills(player, j.id());
        }
        PlayerJob job = JobService.get(player);
        Job def = job.hasAdvancedForm() ? JobRegistry.get(job.advancedJobId()) : null;
        if (def == null || !def.monarch() || held.contains(def.id())) return;
        if (a.holder(def.id()) == null) {
            onJobSet(player, job);
            return;
        }
        // Somebody else was chosen while this player was away: back to what the job becomes without a crown.
        forgetSkills(player, def.id());
        a.moving = true;
        try {
            a.stepDown(player);
        } finally {
            a.moving = false;
        }
        SystemNotices.system(player, NoticeType.WARNING, Component.translatable("message.projectzero.monarch.lost", a.holderName(def.id()), def.displayName()).withStyle(ChatFormatting.RED));
    }

    private static void tellAll(MinecraftServer server, String key, Object... args) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            SystemNotices.system(p, NoticeType.STORY, Component.translatable(key, args).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ---------------------------------------------------------------- saving

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        seats.forEach((id, s) -> {
            CompoundTag t = new CompoundTag();
            t.putString("Crown", id.toString());
            t.putUUID("Holder", s.holder);
            t.putString("Name", s.name);
            t.putLong("LastSeen", s.lastSeen);
            t.putBoolean("Second", s.second);
            list.add(t);
        });
        tag.put("Seats", list);
        return tag;
    }

    private static MonarchAuthority load(CompoundTag tag, HolderLookup.Provider provider) {
        MonarchAuthority a = new MonarchAuthority();
        if (tag.hasUUID("Holder")) a.read(UMBRAL_MONARCH, tag);                               // written when there was one class
        for (Tag t : tag.getList("Seats", Tag.TAG_COMPOUND)) {
            ResourceLocation id = ResourceLocation.tryParse(((CompoundTag) t).getString("Crown"));
            if (id != null) a.read(id, (CompoundTag) t);
        }
        return a;
    }

    private void read(ResourceLocation crown, CompoundTag t) {
        Seat s = new Seat();
        s.holder = t.getUUID("Holder");
        s.name = t.getString("Name");
        s.lastSeen = t.getLong("LastSeen");
        s.second = t.getBoolean("Second");
        seats.put(crown, s);
    }
}
