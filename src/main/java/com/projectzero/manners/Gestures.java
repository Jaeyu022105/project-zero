package com.projectzero.manners;

import com.projectzero.network.GesturePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimId;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * The one place to make a person gesture (§47), called on the server. Works for every {@link AnimatedNpc} and for
 * players. Gestures play over the walk: legs, and any arm the gesture doesn't need, keep moving.
 */
public final class Gestures {
    private Gestures() {}

    public static void play(LivingEntity who, Gesture gesture) {
        play(who, gesture, gesture.ticks);
    }

    /** Longer than the gesture's own time holds it (a palm stays up, a hand stays out). */
    public static void play(LivingEntity who, Gesture gesture, int ticks) {
        if (who.level().isClientSide()) return;
        if (who instanceof AnimatedNpc npc) {
            if (npc.isForcedAnim()) return;
            if (npc.syncedAnim().isMomentPhase()) npc.clearSyncedMoment();
            npc.playTimedAnim(gesture.anim, ticks);
        } else if (who instanceof ServerPlayer player) {
            ModNetwork.sendToTrackingAndSelf(player, new GesturePacket(player.getId(), gesture.ordinal(), ticks));
        }
    }

    /** Drops whatever gesture is running. */
    public static void stop(LivingEntity who) {
        if (who.level().isClientSide()) return;
        if (who instanceof AnimatedNpc npc) npc.playTimedAnim(NpcAnimId.NONE, 1);
        else if (who instanceof ServerPlayer player) {
            ModNetwork.sendToTrackingAndSelf(player, new GesturePacket(player.getId(), 0, 0));
        }
    }

    /** Turns the head to somebody; the eyes lock on by themselves once the head points their way. Call every few ticks. */
    public static void lookAt(Mob who, LivingEntity target) {
        who.getLookControl().setLookAt(target, 35F, 35F);
    }

    /** A purposeful, brisk walk for the next while (someone coming over to have a word). */
    public static void march(LivingEntity who, int ticks) {
        if (who instanceof AnimatedNpc npc && !npc.isForcedAnim() && !who.level().isClientSide()) {
            npc.playTimedAnim(NpcAnimId.WALK_BRISK, ticks);
        }
    }
}
