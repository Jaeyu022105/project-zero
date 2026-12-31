package com.projectzero.npc.anim;

import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import com.projectzero.gates.GateBlock;
import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.sect.SectMemberEntity;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingService;
import com.projectzero.story.npc.MentorEntity;
import com.projectzero.worldgen.town.TownJob;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared server-side state &amp; reaction controller for every {@link AnimatedNpc}:
 * drives idle variants, greetings to known players, world reactions (flinch, cower/flee,
 * thunder, breaking-gate light), wake-and-stretch, tavern toasts/laughs, work loops,
 * and dialogue talk gestures keyed by {@link DialogueMood}.
 */
public final class NpcAnimController {
    private NpcAnimController() {}

    /** Per-NPC runtime timer state (never persisted; purely ephemeral server animation bookkeeping). */
    public static final class Tracker {
        public int timedRemaining = 0;
        public int forcedRemaining = 0;
        public @Nullable String pendingForcedMoment = null;
        public int idleQuietTicks = 0;
        public int nextIdleVariantAt = 240;
        public boolean wasSleeping = false;
        /** The line being said: its mood, how much of it is left, and when the speaker next shows they listen. */
        DialogueMood talkMood = DialogueMood.NEUTRAL;
        int talkRemaining, nextListenAt;
        public final Map<UUID, Long> lastGreetedPlayer = new ConcurrentHashMap<>();
    }

    private static final Map<UUID, Tracker> TRACKERS = new ConcurrentHashMap<>();

    public static Tracker trackerOf(UUID id) {
        return TRACKERS.computeIfAbsent(id, k -> new Tracker());
    }

    public static void clearServerCaches() {
        TRACKERS.clear();
    }

    /** Starts the hands moving for a dialogue line; they go on for as long as {@code line} takes to say (§49). */
    public static void onDialogueLine(PathfinderMob mob, DialogueMood mood, @Nullable String line) {
        if (!(mob instanceof AnimatedNpc anim)) return;
        if (anim.isForcedAnim()) return;
        if (anim.syncedAnim().isMomentPhase()) {
            anim.clearSyncedMoment();
        }
        Tracker tr = trackerOf(mob.getUUID());
        tr.talkMood = mood;
        tr.talkRemaining = NpcTalk.sayingTicks(line);
        tr.nextListenAt = tr.talkRemaining + 60 + mob.getRandom().nextInt(80);
        // A gesture that came with the line (a palm up, a stamp, a nod) is played out first.
        NpcAnimId now = anim.syncedAnim();
        if (mob.tickCount - anim.syncedAnimStartTick() <= 2 && tr.timedRemaining > 0
                && (now.isClip() && !now.talking() || now == NpcAnimId.WORK_RECEPTION_STAMP)) return;
        anim.playTimedAnim(NpcTalk.gesture(mood, mob.getRandom(), now), NpcTalk.ticks(mob.getRandom()));
    }

    /** Triggers a hurt flinch reaction on any {@link AnimatedNpc}. */
    public static void onNpcHurt(PathfinderMob mob) {
        if (!(mob instanceof AnimatedNpc anim)) return;
        if (anim.isForcedAnim()) return;
        anim.clearSyncedMoment();
        anim.playTimedAnim(NpcAnimId.REACT_FLINCH, NpcAnimRules.FLINCH_TICKS);
    }

    /** Triggers the Association Quest Clerk / Receptionist stamp pose when stamping a bounty slip. */
    public static void onBountyStamped(PathfinderMob mob) {
        if (mob instanceof AnimatedNpc anim && !anim.isForcedAnim()) {
            anim.playTimedAnim(NpcAnimId.WORK_RECEPTION_STAMP, NpcAnimRules.STAMP_TICKS);
        }
    }

    /** Triggers the Tavernkeep pour pose when a player buys a drink. */
    public static void onTavernDrinkBought(PathfinderMob mob) {
        if (mob instanceof AnimatedNpc anim && !anim.isForcedAnim()) {
            anim.playTimedAnim(NpcAnimId.WORK_TAVERN_POUR, NpcAnimRules.POUR_TICKS);
        }
    }

    /** Server-side per-tick update called from every {@link AnimatedNpc}'s {@code tick()}/{@code aiStep()}. */
    public static void serverTick(PathfinderMob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (!(mob instanceof AnimatedNpc anim)) return;

        Tracker tr = trackerOf(mob.getUUID());

        // 1. Tick down debug-forced animation lock.
        if (tr.forcedRemaining > 0) {
            tr.forcedRemaining--;
            if (tr.forcedRemaining == 0) {
                anim.setSyncedAnim(NpcAnimId.NONE);
            }
            return;
        }

        // 2. Wake-and-stretch transition when getting out of bed at dawn!
        boolean sleeping = mob.isSleeping();
        if (tr.wasSleeping && !sleeping) {
            tr.wasSleeping = false;
            anim.playTimedAnim(NpcAnimId.WAKE_STRETCH, NpcAnimRules.WAKE_STRETCH_TICKS);
            return;
        }
        tr.wasSleeping = sleeping;
        if (sleeping) {
            if (anim.syncedAnim() != NpcAnimId.SLEEP_BED) {
                anim.setSyncedAnim(NpcAnimId.SLEEP_BED);
            }
            return;
        }

        // 3. Tick down timed one-shot animations (talk gestures, greets, stamp, pour, flinch, toast, laugh).
        if (tr.timedRemaining > 0) {
            tr.timedRemaining--;
            if (tr.talkRemaining > 0) tr.talkRemaining--;
            if (tr.nextListenAt > 0) tr.nextListenAt--;
            if (tr.timedRemaining == 0 && tr.talkRemaining > 12 && !anim.syncedAnim().isMomentPhase() && DialogueService.isEntityTalking(mob)) {
                anim.playTimedAnim(NpcTalk.gesture(tr.talkMood, mob.getRandom(), anim.syncedAnim()), NpcTalk.ticks(mob.getRandom()));
            } else if (tr.timedRemaining == 0 && !anim.syncedAnim().isMomentPhase()) {
                anim.setSyncedAnim(NpcAnimId.NONE);
            }
            return;
        }

        // 4. Do not override active Life Moments or active dialogue!
        if (anim.syncedAnim().isMomentPhase()) return;
        if (DialogueService.isEntityTalking(mob)) {
            tr.talkRemaining = 0;
            if (--tr.nextListenAt <= 0) {
                tr.nextListenAt = 110 + mob.getRandom().nextInt(120);
                if (anim.syncedAnim() == NpcAnimId.NONE) anim.playTimedAnim(NpcTalk.listening(mob.getRandom()), 44);
            }
            return;
        }

        // 5. Run lightweight ambient checks every REACTION_CHECK_INTERVAL ticks (staggered by entity id).
        if ((mob.tickCount + mob.getId()) % NpcAnimRules.REACTION_CHECK_INTERVAL != 0) return;

        boolean moving = mob.getDeltaMovement().horizontalDistanceSqr() > 0.0008;

        // 5a. Hostile mob nearby in town -> civilian cower or flee. Only a threat the NPC can actually see counts
        //     (a zombie behind a wall or in a cave below used to keep whole crowds in a running pose), the flee is
        //     a short timed burst toward home (or away at a personal angle, so a crowd scatters instead of running
        //     as one wall), and the run pose ends with it (owner playtest 2026-12-13).
        if (isCivilian(mob)) {
            boolean braveMind = mob instanceof com.projectzero.npc.mind.NpcMind.Holder mh
                    && mh.npcMind().personality().nerve() >= 0.0F;
            Monster threat = braveMind ? null : findNearbyThreat(level, mob);
            if (threat != null) {
                double d2 = mob.distanceToSqr(threat);
                if (d2 < 36.0) {
                    anim.playTimedAnim(NpcAnimId.REACT_COWER, NpcAnimRules.REACTION_CHECK_INTERVAL * 2);
                } else {
                    fleeFrom(mob, threat);
                    anim.playTimedAnim(NpcAnimId.RUN_FLEE, NpcAnimRules.REACTION_CHECK_INTERVAL * 3);
                }
                return;
            } else if (anim.syncedAnim() == NpcAnimId.REACT_COWER || anim.syncedAnim() == NpcAnimId.RUN_FLEE) {
                anim.setSyncedAnim(NpcAnimId.NONE);
            }
        }

        // 5b. Greet known/friendly players within 6 blocks (once every few minutes per player).
        if (!moving && tryGreetNearbyPlayer(level, mob, anim, tr)) {
            return;
        }

        // 5c. World ambience reactions: thunderstorm sky glance or breaking gate light!
        if (!moving && level.isThundering() && level.canSeeSky(mob.blockPosition()) && mob.getRandom().nextFloat() < 0.04F) {
            anim.playTimedAnim(NpcAnimId.REACT_THUNDER, 44);
            return;
        }
        if (!moving && mob.tickCount % 60 == 0 && hasNearbyBrokenGate(level, mob.blockPosition())) {
            anim.playTimedAnim(NpcAnimId.REACT_GATE_LIGHT, 60);
            return;
        }

        // 5d. Schedule / role-driven activity loops when standing at their station!
        if (!moving && mob instanceof ScheduledNpc sched) {
            PathfinderMob partner = NpcTalk.partner(mob);
            if (partner != null) {
                tr.idleQuietTicks = 0;
                NpcTalk.chat(mob, anim, partner);
                return;
            }
            NpcAnimId desired = resolveActivityAnim(level, mob, sched.currentNpcActivity());
            if (desired != NpcAnimId.NONE) {
                // Tavern social sparkles: occasional toast or laugh with a neighbor!
                if (desired == NpcAnimId.EAT_DRINK && mob.getRandom().nextFloat() < 0.06F) {
                    PathfinderMob peer = findNearbySocialPeer(level, mob, 3.8);
                    if (peer instanceof AnimatedNpc peerAnim && !peerAnim.isForcedAnim()) {
                        NpcAnimId social = mob.getRandom().nextBoolean() ? NpcAnimId.TOAST : NpcAnimId.LAUGH;
                        int dur = social == NpcAnimId.TOAST ? NpcAnimRules.TOAST_TICKS : NpcAnimRules.LAUGH_TICKS;
                        mob.getLookControl().setLookAt(peer, 30.0F, 30.0F);
                        peer.getLookControl().setLookAt(mob, 30.0F, 30.0F);
                        anim.playTimedAnim(social, dur);
                        peerAnim.playTimedAnim(social, dur);
                        return;
                    }
                }
                anim.setSyncedAnim(desired);
                tr.idleQuietTicks = 0;
                return;
            }
        }

        // 5e. Clear work/activity loop (and any leftover run pose) if walking away.
        if (moving) {
            tr.idleQuietTicks = 0;
            if (anim.syncedAnim() != NpcAnimId.NONE) {
                anim.setSyncedAnim(NpcAnimId.NONE);
            }
            return;
        }

        // 5f. Standing idle: pick a random idle posture variant every 10–20 seconds!
        if (anim.syncedAnim() == NpcAnimId.NONE) {
            tr.idleQuietTicks += NpcAnimRules.REACTION_CHECK_INTERVAL;
            if (tr.idleQuietTicks >= tr.nextIdleVariantAt) {
                tr.idleQuietTicks = 0;
                tr.nextIdleVariantAt = NpcAnimRules.IDLE_VARIANT_MIN_TICKS
                        + mob.getRandom().nextInt(NpcAnimRules.IDLE_VARIANT_MAX_TICKS - NpcAnimRules.IDLE_VARIANT_MIN_TICKS);
                NpcAnimId idlePick = pickIdleVariant(level, mob);
                anim.playTimedAnim(idlePick, idlePick == NpcAnimId.IDLE_STRETCH ? 44 : NpcAnimRules.IDLE_VARIANT_DURATION_TICKS);
            }
        }
    }

    private static NpcAnimId resolveActivityAnim(ServerLevel level, PathfinderMob mob, NpcActivity activity) {
        if (activity == null || activity == NpcActivity.NONE) return NpcAnimId.NONE;
        return switch (activity) {
            case NONE -> NpcAnimId.NONE;
            case SLEEP_BED -> NpcAnimId.SLEEP_BED;
            case SWEEP -> NpcAnimId.SECT_SWEEP_BROOM;
            case DRILL_YARD -> NpcAnimId.COMBAT_READY;
            case PATROL -> NpcAnimId.IDLE_HANDS_BEHIND_BACK;
            case SIT_TAVERN -> NpcAnimId.EAT_DRINK;
            case CHAT_NEIGHBOR -> NpcAnimId.NONE;     // nobody to talk to yet
            case STAND_COUNTER -> {
                if (mob instanceof AssociationStaffEntity staff) {
                    yield switch (staff.role()) {
                        case RECEPTIONIST, QUEST_CLERK -> NpcAnimId.WORK_RECEPTION_WRITE;
                        case APPRAISER -> NpcAnimId.WORK_APPRAISER_WEIGH;
                        case LOUNGE_HUNTER -> NpcAnimId.IDLE_ARMS_CROSSED;
                        case STOREKEEPER -> NpcAnimId.WORK_SHOPKEEP_ARRANGE;
                        case EXCHANGE_CLERK -> NpcAnimId.WORK_APPRAISER_WEIGH;
                        case BUTCHER -> NpcAnimId.WORK_TANNER_SCRAPE;
                        case TRAINER -> NpcAnimId.COMBAT_READY;
                        case BRIEFING_OFFICER, ARCHIVIST, MASTER -> NpcAnimId.WORK_RECEPTION_WRITE;
                    };
                }
                if (mob instanceof TownsfolkEntity folk && folk.job() == TownJob.TAVERNKEEP) {
                    yield NpcAnimId.WORK_TAVERN_WIPE;
                }
                if (mob instanceof TownsfolkEntity folk && (folk.job() == TownJob.STATION_GUARD || folk.job() == TownJob.BORDER_OFFICER)) {
                    yield NpcAnimId.IDLE_HANDS_BEHIND_BACK;
                }
                yield NpcAnimId.WORK_SHOPKEEP_ARRANGE;
            }
            case TEND_WORKPLACE -> {
                if (mob instanceof TownsfolkEntity folk) {
                    yield switch (folk.job()) {
                        case FARMER -> (mob.tickCount / 160) % 2 == 0 ? NpcAnimId.WORK_FARMER_HOE : NpcAnimId.WORK_FARMER_KNEEL;
                        case STABLEHAND -> (mob.tickCount / 200) % 3 == 0 ? NpcAnimId.WORK_FARMER_HOE : NpcAnimId.WORK_STABLE_BRUSH;
                        case WELL_KEEPER -> NpcAnimId.WORK_WELL_HAUL;
                        case CARTER -> NpcAnimId.WORK_CARTER_CRATE;
                        case SMITH_HELPER -> NpcAnimId.WORK_SMITH_HAMMER;
                        case CARPENTER -> (mob.tickCount / 180) % 3 == 0 ? NpcAnimId.WORK_SMITH_HAMMER : NpcAnimId.WORK_CARPENTER_SAW;
                        case BAKER -> (mob.tickCount / 160) % 3 == 0 ? NpcAnimId.WORK_SHOPKEEP_ARRANGE : NpcAnimId.WORK_BAKER_KNEAD;
                        case TANNER -> NpcAnimId.WORK_TANNER_SCRAPE;
                        case SHOPKEEP -> NpcAnimId.WORK_SHOPKEEP_ARRANGE;
                        case TAVERNKEEP -> NpcAnimId.WORK_TAVERN_WIPE;
                        case GUARD, STATION_GUARD, BORDER_OFFICER -> NpcAnimId.IDLE_HANDS_BEHIND_BACK;
                        case TICKET_MASTER, CHECK_IN_CLERK -> NpcAnimId.WORK_SHOPKEEP_ARRANGE;
                        case PRIEST -> NpcAnimId.WORK_PRIEST_PRAY;
                        case ALCHEMIST -> (mob.tickCount / 160) % 2 == 0 ? NpcAnimId.WORK_TAVERN_POUR : NpcAnimId.WORK_APPRAISER_WEIGH;
                        case HEALER -> (mob.tickCount / 200) % 2 == 0 ? NpcAnimId.WORK_RECEPTION_WRITE : NpcAnimId.WORK_APPRAISER_WEIGH;
                        case SCHOLAR, CLERK -> NpcAnimId.WORK_RECEPTION_WRITE;
                        case FISHMONGER -> NpcAnimId.WORK_BAKER_KNEAD;
                        case ARTISAN -> (mob.tickCount / 180) % 3 == 0 ? NpcAnimId.WORK_SMITH_HAMMER : NpcAnimId.WORK_APPRAISER_WEIGH;
                        case CONDUCTOR, TRAIN_DRIVER, TRAVELLER, COMMUTER -> NpcAnimId.NONE;
                    };
                }
                if (mob instanceof MentorEntity) {
                    yield NpcAnimId.IDLE_LEAN_WALL;
                }
                yield NpcAnimId.NONE;
            }
        };
    }

    private static NpcAnimId pickIdleVariant(ServerLevel level, PathfinderMob mob) {
        // Check if there's a solid wall or counter immediately behind the NPC -> lean on it!
        Direction back = mob.getDirection().getOpposite();
        BlockPos behind = mob.blockPosition().relative(back);
        if (level.getBlockState(behind).isSolidRender(level, behind)) {
            if (mob.getRandom().nextFloat() < 0.55F) {
                return NpcAnimId.IDLE_LEAN_WALL;
            }
        }
        return switch (mob.getRandom().nextInt(3)) {
            case 0 -> NpcAnimId.IDLE_ARMS_CROSSED;
            case 1 -> NpcAnimId.IDLE_HANDS_BEHIND_BACK;
            default -> NpcAnimId.IDLE_STRETCH;
        };
    }

    private static boolean tryGreetNearbyPlayer(ServerLevel level, PathfinderMob mob, AnimatedNpc anim, Tracker tr) {
        AABB box = mob.getBoundingBox().inflate(NpcAnimRules.GREET_RADIUS);
        long now = level.getGameTime();
        String faction = mob instanceof DialogueSpeaker ds && ds.factionId() != null
                ? ds.factionId()
                : StandingService.FACTION_FRONTIER_TOWNS;
        boolean storyNpc = mob instanceof MentorEntity || mob instanceof com.projectzero.story.npc.StoryHunterEntity;

        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, box,
                p -> p.isAlive() && !p.isSpectator())) {
            long last = tr.lastGreetedPlayer.getOrDefault(sp.getUUID(), -999999L);
            if (now - last < NpcAnimRules.GREET_COOLDOWN_TICKS) continue;
            StandingBand band = StandingService.band(sp, faction);
            if (!storyNpc && band.ordinal() < StandingBand.FRIENDLY.ordinal()) continue;

            tr.lastGreetedPlayer.put(sp.getUUID(), now);
            mob.getLookControl().setLookAt(sp, 35.0F, 35.0F);
            NpcAnimId greet = (anim.temperament() == NpcTemperament.GRUMPY || anim.temperament() == NpcTemperament.CALM)
                    ? NpcAnimId.GREET_NOD : NpcAnimId.GREET_WAVE;
            anim.playTimedAnim(greet, NpcAnimRules.GREET_DURATION_TICKS);
            return true;
        }
        return false;
    }

    private static boolean isCivilian(PathfinderMob mob) {
        return mob instanceof TownsfolkEntity || mob instanceof AssociationStaffEntity;
    }

    /** Runs toward home if that is away from the threat, else away from it at this NPC's own angle. */
    private static void fleeFrom(PathfinderMob mob, Monster threat) {
        double dx = mob.getX() - threat.getX();
        double dz = mob.getZ() - threat.getZ();
        if (mob instanceof ScheduledNpc sched && sched.npcPlaces().home() != null) {
            BlockPos home = sched.npcPlaces().home();
            double hx = home.getX() + 0.5 - mob.getX();
            double hz = home.getZ() + 0.5 - mob.getZ();
            if (hx * dx + hz * dz > 0 && hx * hx + hz * hz > 4.0) {
                mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, NpcAnimRules.FLEE_SPEED);
                return;
            }
        }
        double spread = ((mob.getUUID().hashCode() & 0xFF) / 255.0 - 0.5) * 1.6; // about +-45 degrees, per NPC
        double a = Math.atan2(dz, dx) + spread;
        mob.getNavigation().moveTo(mob.getX() + Math.cos(a) * 9.0, mob.getY(), mob.getZ() + Math.sin(a) * 9.0,
                NpcAnimRules.FLEE_SPEED);
    }

    private static @Nullable Monster findNearbyThreat(ServerLevel level, PathfinderMob mob) {
        AABB box = mob.getBoundingBox().inflate(NpcAnimRules.DANGER_RADIUS, 4.0, NpcAnimRules.DANGER_RADIUS);
        Monster closest = null;
        double best = Double.MAX_VALUE;
        for (Monster m : level.getEntitiesOfClass(Monster.class, box,
                x -> x.isAlive() && !x.isSpectator() && mob.hasLineOfSight(x))) {
            double d = mob.distanceToSqr(m);
            if (d < best) {
                best = d;
                closest = m;
            }
        }
        return closest;
    }

    private static @Nullable PathfinderMob findNearbySocialPeer(ServerLevel level, PathfinderMob self, double radius) {
        AABB box = self.getBoundingBox().inflate(radius);
        for (PathfinderMob peer : level.getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != self && m.isAlive() && m instanceof AnimatedNpc && !(m instanceof SectMemberEntity))) {
            return peer;
        }
        return null;
    }

    /** Lightweight sample check for a breaking gate rift overhead/nearby (checks small grid around NPC). */
    private static boolean hasNearbyBrokenGate(ServerLevel level, BlockPos center) {
        int step = 8;
        int r = (int) NpcAnimRules.GATE_LIGHT_RADIUS;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx += step) {
            for (int dz = -r; dz <= r; dz += step) {
                for (int dy = 0; dy <= 16; dy += 4) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(m)) continue;
                    BlockState st = level.getBlockState(m);
                    if (st.getBlock() instanceof GateBlock && st.getValue(GateBlock.BROKEN)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
