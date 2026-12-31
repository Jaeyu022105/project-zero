package com.projectzero.npc.anim;

import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.ScheduledNpc;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;

/**
 * Hands and heads in a conversation (§49): the hands go on for as long as the line takes to say, then the speaker waits
 * and listens; two neighbours chatting take turns, one talking while the other nods along.
 */
public final class NpcTalk {
    private NpcTalk() {}

    /** One turn in a chat between neighbours. */
    private static final int TURN = 90;
    /** How long two of them keep at it, or keep quiet. */
    private static final int SPELL = 600;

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
        int h = mix(mob, peer, turn);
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

    /** How likely two neighbours fall into talk while both do this: always when out for a chat, now and then at work. */
    private static int talkative(PathfinderMob mob) {
        if (!(mob instanceof ScheduledNpc s) || mob.isSleeping()) return 0;
        NpcActivity doing = s.currentNpcActivity();
        return doing == NpcActivity.CHAT_NEIGHBOR ? 100 : doing == NpcActivity.SIT_TAVERN ? 65
                : doing == NpcActivity.TEND_WORKPLACE || doing == NpcActivity.SWEEP ? 22 : 0;
    }

    /** The nearest neighbour this one is having a word with right now, or null. Both come to the same answer. */
    public static @Nullable PathfinderMob partner(PathfinderMob mob) {
        int mine = talkative(mob);
        if (mine == 0 || DialogueService.isEntityTalking(mob)) return null;
        PathfinderMob best = null;
        double near = 1.0E9;
        for (PathfinderMob peer : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(3.2, 1.0, 3.2),
                m -> m != mob && m instanceof AnimatedNpc && m.isAlive())) {
            double d = peer.distanceToSqr(mob);
            if (d >= near || d < 0.3) continue;
            int chance = Math.min(mine, talkative(peer));
            if (chance == 0 || Math.floorMod(mix(mob, peer, mob.level().getGameTime() / SPELL), 100) >= chance) continue;
            near = d;
            best = peer;
        }
        return best != null && !DialogueService.isEntityTalking(best) ? best : null;
    }

    private static int mix(PathfinderMob a, PathfinderMob b, long time) {
        int pair = Math.min(a.getId(), b.getId()) * 31 + Math.max(a.getId(), b.getId());
        int h = (int) (time * 0x9E3779B9L) ^ pair * 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        return h ^ h >>> 16;
    }
}
