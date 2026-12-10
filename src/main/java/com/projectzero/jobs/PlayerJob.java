package com.projectzero.jobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * A player's job state. Plain data, no game logic hooks.
 *
 * @param jobId          the base job, or null before the Job Change Quest
 * @param jobLevel       level inside the job
 * @param firstJobLevel  player level when they first got a job; Awakening Stone rerolls reset to it (§6)
 * @param advancedJobId  the advanced form earned via a hidden dungeon or trial, or null if still base (§5)
 */
public record PlayerJob(@Nullable ResourceLocation jobId, int jobLevel, int firstJobLevel,
                        @Nullable ResourceLocation advancedJobId) {
    public static final PlayerJob NONE = new PlayerJob(null, 0, 0, null);

    public PlayerJob(@Nullable ResourceLocation jobId, int jobLevel, int firstJobLevel) {
        this(jobId, jobLevel, firstJobLevel, null);
    }

    public boolean hasJob() {
        return jobId != null;
    }

    public boolean hasAdvancedForm() {
        return jobId != null && advancedJobId != null;
    }

    /** Same history, different base job; drops any prior advanced form (e.g. Awakening Stone reroll). */
    public PlayerJob withJob(ResourceLocation newJob) {
        int first = hasJob() ? firstJobLevel : JobRules.JOB_CHANGE_LEVEL;
        return new PlayerJob(newJob, JobRules.STARTING_JOB_LEVEL, first, null);
    }

    /** Keeps base job, level, and history while adding the advanced form (§5). */
    public PlayerJob withAdvanced(ResourceLocation newAdvancedJob) {
        return new PlayerJob(jobId, jobLevel, firstJobLevel, newAdvancedJob);
    }

    // ---- persistence ----

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (jobId != null) {
            tag.putString("job", jobId.toString());
            tag.putInt("jobLevel", jobLevel);
            tag.putInt("firstJobLevel", firstJobLevel);
            if (advancedJobId != null) {
                tag.putString("advancedJob", advancedJobId.toString());
            }
        }
        return tag;
    }

    public static PlayerJob load(CompoundTag tag) {
        ResourceLocation id = tag.contains("job") ? ResourceLocation.tryParse(tag.getString("job")) : null;
        if (id == null) return NONE;
        ResourceLocation adv = tag.contains("advancedJob") ? ResourceLocation.tryParse(tag.getString("advancedJob")) : null;
        return new PlayerJob(id,
                Math.max(JobRules.STARTING_JOB_LEVEL, tag.getInt("jobLevel")),
                Math.max(1, tag.getInt("firstJobLevel")),
                adv);
    }

    // ---- networking ----

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(jobId != null);
        if (jobId != null) {
            buf.writeResourceLocation(jobId);
            buf.writeVarInt(jobLevel);
            buf.writeVarInt(firstJobLevel);
            buf.writeBoolean(advancedJobId != null);
            if (advancedJobId != null) {
                buf.writeResourceLocation(advancedJobId);
            }
        }
    }

    public static PlayerJob read(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) return NONE;
        ResourceLocation base = buf.readResourceLocation();
        int jl = buf.readVarInt();
        int fjl = buf.readVarInt();
        ResourceLocation adv = buf.readBoolean() ? buf.readResourceLocation() : null;
        return new PlayerJob(base, jl, fjl, adv);
    }
}
