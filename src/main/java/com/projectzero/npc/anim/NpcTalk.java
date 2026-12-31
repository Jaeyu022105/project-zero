package com.projectzero.npc.anim;

import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.ScheduledNpc;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;

/**
 * Hands and heads in a conversation (§47): the hands go on for as long as the line takes to say, then the speaker waits
 * and listens; two neighbours chatting take turns, one talking while the other nods along.
 */
final class NpcTalk {
    private NpcTalk() {}

    /** One turn in a chat between neighbours. */
    private static final int TURN = 90;

    static NpcAnimId gesture(DialogueMood mood, RandomSource random, NpcAnimId last) {
        NpcAnimId pick = last;
        for (int i = 0; i < 4 && pick == last; i++) pick = pick(mood, random);
        return pick;
    }

    private static NpcAnimId pick(DialogueMood mood, RandomSource random) {
        NpcAnimId[] from = switch (mood) {
            case HAPPY -> new NpcAnimId[]{NpcAnimId.TALK_HAPPY, NpcAnimId.TALK_NOD, NpcAnimId.TALK_HEART, NpcAnimId.TALK_OPEN_HAND,
                    NpcAnimId.TALK_COUNT};
            case WORRIED -> new NpcAnimId[]{NpcAnimId.TALK_WORRIED, NpcAnimId.TALK_HEAD_SHAKE, NpcAnimId.TALK_HEART, NpcAnimId.TALK_WEIGH,
                    NpcAnimId.TALK_SHRUG};
            case ANGRY -> new NpcAnimId[]{NpcAnimId.TALK_ANGRY, NpcAnimId.TALK_POINT, NpcAnimId.TALK_CHOP, NpcAnimId.TALK_WAVE_OFF,
                    NpcAnimId.TALK_HEAD_SHAKE};
            case NEUTRAL -> new NpcAnimId[]{NpcAnimId.TALK_OPEN_HAND, NpcAnimId.TALK_POINT, NpcAnimId.TALK_SHRUG, NpcAnimId.TALK_NOD,
                    NpcAnimId.TALK_CHOP, NpcAnimId.TALK_WEIGH, NpcAnimId.TALK_COUNT, NpcAnimId.TALK_WAVE_OFF, NpcAnimId.TALK_HEART};
        };
        return from[random.nextInt(from.length)];
    }

    static int ticks(RandomSource random) { return 42 + random.nextInt(14); }

    /** How long somebody takes to say this. */
    static int sayingTicks(@Nullable String line) {
        return line == null ? NpcAnimRules.TALK_GESTURE_TICKS : Math.max(40, Math.min(260, (int) (line.length() * 1.3F)));
    }

    static NpcAnimId listening(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> NpcAnimId.LISTEN_TILT;
            case 1 -> NpcAnimId.LISTEN_THINK;
            default -> NpcAnimId.LISTEN_NOD;
        };
    }

    /** One neighbour's part in a chat with {@code peer}; the same clock decides for both whose turn it is. */
    static void chat(PathfinderMob mob, AnimatedNpc anim, PathfinderMob peer) {
        mob.getLookControl().setLookAt(peer, 30F, 30F);
        long turn = mob.level().getGameTime() / TURN;
        int pair = Math.min(mob.getId(), peer.getId()) * 31 + Math.max(mob.getId(), peer.getId());
        int h = (int) (turn * 0x9E3779B9L) ^ pair * 0x85EBCA6B;
        h ^= h >>> 13;
        boolean lowSpeaks = (h & 1) == 0;
        boolean speaks = lowSpeaks == mob.getId() < peer.getId();
        RandomSource random = mob.getRandom();
        if ((h >>> 4 & 15) == 0) {                                      // now and then something is funny
            anim.playTimedAnim(NpcAnimId.GESTURE_LAUGH, 46);
        } else if (speaks) {
            DialogueMood mood = switch (h >>> 8 & 7) {
                case 0, 1 -> DialogueMood.HAPPY;
                case 2 -> DialogueMood.WORRIED;
                case 3 -> DialogueMood.ANGRY;
                default -> DialogueMood.NEUTRAL;
            };
            anim.playTimedAnim(gesture(mood, random, anim.syncedAnim()), ticks(random));
        } else if (random.nextInt(3) > 0) {
            anim.playTimedAnim(listening(random), 40);
        }
    }

    static boolean chatting(PathfinderMob mob) {
        return mob instanceof ScheduledNpc s && s.currentNpcActivity() == NpcActivity.CHAT_NEIGHBOR;
    }
}
