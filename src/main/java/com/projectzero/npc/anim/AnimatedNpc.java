package com.projectzero.npc.anim;

import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;

/**
 * Shared server-synced animation contract implemented by every Project Zero humanoid NPC
 * ({@code TownsfolkEntity}, {@code MentorEntity}, {@code AssociationStaffEntity},
 * {@code StoryHunterEntity}, {@code NpcGuildMemberEntity}, {@code AshenRogueEntity},
 * {@code SectMemberEntity}).
 *
 * <p>Syncs cheaply via entity data: one animation enum ordinal, one start tick, and (only while
 * performing a Life Moment) a moment id string + perch yaw.
 */
public interface AnimatedNpc {
    /** Current server-authoritative animation state. */
    NpcAnimId syncedAnim();

    /** Entity {@code tickCount} when the current animation began. */
    int syncedAnimStartTick();

    /** Active data-driven Life Moment id (empty when not in a moment). */
    String syncedMomentId();

    /** Perch/seat facing yaw in degrees while in a moment or seated pose (NaN if unset). */
    default float syncedAnimYaw() { return Float.NaN; }

    /** Sets the current animation on the server (updates entity data only when changed). */
    void setSyncedAnim(NpcAnimId anim);

    /** Plays a one-shot or timed animation on the server for {@code durationTicks} ticks. */
    void playTimedAnim(NpcAnimId anim, int durationTicks);

    /** Sets the active Life Moment id and phase on the server. */
    void setSyncedMoment(String momentId, NpcAnimId phase, float facingYaw);

    /** Clears any active Life Moment state. */
    default void clearSyncedMoment() {
        setSyncedMoment("", NpcAnimId.NONE, Float.NaN);
    }

    /** Role-driven locomotion style (brisk staff, slow elders, Ysolde cane limp/cured, normal). */
    default NpcWalkStyle walkStyle() { return NpcWalkStyle.NORMAL; }

    /** Deterministic personality temperament shaping moment choice, duration, and animation tempo. */
    default NpcTemperament temperament() {
        if (this instanceof com.projectzero.npc.mind.NpcMind.Holder holder) {
            return holder.npcMind().derivedTemperament();
        }
        if (this instanceof PathfinderMob mob) {
            return NpcTemperament.fromUuid(mob.getUUID());
        }
        return NpcTemperament.CALM;
    }

    /** Short lowercase role tag for Life Moment filtering (e.g. {@code "farmer"}, {@code "ysolde"}, {@code "monk"}). */
    default String npcRoleTag() { return "civilian"; }

    /** True if this NPC is currently locked to a {@code /pz npc anim} debug override. */
    boolean isForcedAnim();

    /** Forces a specific animation for {@code ticks} ticks via {@code /pz npc anim}. */
    void forceDebugAnim(NpcAnimId anim, int ticks);

    /** Queues a forced Life Moment via {@code /pz npc moment} so the NPC finds a perch and plays it. */
    void queueForcedMoment(@Nullable String momentId);

    /** Consumes and returns any queued forced moment id (null if none). */
    @Nullable String pollForcedMoment();

    /** Whether this NPC can naturally perform Life Moments right now (false in combat, sleep, dialogue, sick). */
    default boolean canStartLifeMoment() { return true; }
}
