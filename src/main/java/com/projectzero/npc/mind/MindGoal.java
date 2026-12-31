package com.projectzero.npc.mind;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateService;
import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcAnimRules;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.NpcFooting;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.worldgen.town.TownJob;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Lightweight NPC mind goal (DESIGN-DOCUMENT.md §26c):
 * <ul>
 *     <li>Thinks every 40–80 ticks (staggered by UUID) and only when a player is within 64 blocks.</li>
 *     <li>Updates needs, checks nearby threats/gate breaks/staring players/passing peers/shop visitors,
 *         scores the small choice list, and executes the winning choice.</li>
 *     <li>Uses {@link NpcFooting} for every movement target so NPCs never step into walls.</li>
 * </ul>
 */
public final class MindGoal<T extends PathfinderMob & NpcMind.Holder> extends Goal {
    private final T npc;
    private final int baseInterval;
    private int thinkCooldown;

    public MindGoal(T npc) {
        this.npc = npc;
        int span = MindRules.THINK_MAX_TICKS - MindRules.THINK_MIN_TICKS + 1;
        this.baseInterval = MindRules.THINK_MIN_TICKS + Math.floorMod(npc.getUUID().hashCode(), span);
        this.thinkCooldown = Math.floorMod(npc.getUUID().hashCode() >>> 8, this.baseInterval);
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (npc.level().isClientSide()) return false;
        if (!npc.isAlive()) return false;
        if (npc instanceof TownsfolkEntity folk && com.projectzero.transport.DutyGoal.onDuty(folk)) return false;
        if (thinkCooldown > 0) {
            thinkCooldown--;
            return false;
        }
        thinkCooldown = baseInterval;
        return hasNearbyPlayer();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        if (!(npc.level() instanceof ServerLevel level)) return;
        NpcMind mind = npc.npcMind();
        long now = level.getGameTime();

        // 1. Advance needs based on current activity.
        boolean sleeping = npc.isSleeping();
        boolean eating = npc instanceof ScheduledNpc s && s.currentScheduleBlock() == ScheduleBlock.MEAL;
        boolean chatting = DialogueService.isEntityTalking(npc)
                || (npc instanceof ScheduledNpc s && (s.currentNpcActivity() == NpcActivity.SIT_TAVERN
                        || s.currentNpcActivity() == NpcActivity.CHAT_NEIGHBOR));
        mind.needs().advance(now, mind.personality(), eating, sleeping, chatting);

        // 2. Periodically scan DungeonSavedData for nearby open gates / gate breaks (cheap: every ~200t).
        if (now - mind.lastGateScanTick() >= 200L) {
            mind.setLastGateScanTick(now);
            scanNearbyGates(level, mind, now);
        }

        if (sleeping || DialogueService.isEntityTalking(npc)) {
            mind.setDecision(NpcMind.Choice.FOLLOW_SCHEDULE, 1.0F);
            return;
        }

        // 3. Sense nearby events (cheap local AABB queries only).
        Monster threat = findNearbyThreat(level);
        boolean danger = threat != null || mind.isGateBreakNearby();
        ServerPlayer closePlayer = findClosestPlayer(level, MindRules.SHOP_ENTER_RADIUS);
        boolean playerStaring = updatePlayerStare(level, mind, now);
        boolean playerInShop = isPlayerInWorkplace(closePlayer);
        PathfinderMob passingPeer = findPassingWarmPeer(level, mind, now);

        // 4. Score small option list and pick the best.
        NpcMind.Choice best = NpcMind.Choice.FOLLOW_SCHEDULE;
        float bestScore = 1.0F;

        if (danger) {
            float fleeScore = scoreThreat(mind, threat != null);
            if (fleeScore > bestScore) {
                best = NpcMind.Choice.FLEE;
                bestScore = fleeScore;
            }
        } else {
            mind.setShelteredFromThreat(false);
            mind.setFleeDoorTarget(null);
        }

        float driveShift = mind.personality().drive() * MindRules.DRIVE_THRESHOLD_SHIFT;
        if (mind.needs().hunger() < MindRules.HUNGER_LOW_THRESHOLD - driveShift) {
            float eatScore = 1.15F + (MindRules.HUNGER_LOW_THRESHOLD - mind.needs().hunger()) * 0.04F;
            if (eatScore > bestScore) {
                best = NpcMind.Choice.EAT;
                bestScore = eatScore;
            }
        }

        if (mind.needs().rest() < MindRules.REST_LOW_THRESHOLD - driveShift * 0.7F) {
            float sleepScore = 1.10F + (MindRules.REST_LOW_THRESHOLD - mind.needs().rest()) * 0.04F;
            if (sleepScore > bestScore) {
                best = NpcMind.Choice.SLEEP_EARLY;
                bestScore = sleepScore;
            }
        }

        if (mind.needs().company() < MindRules.COMPANY_LOW_THRESHOLD - driveShift * 0.7F) {
            float socScore = 1.08F + (MindRules.COMPANY_LOW_THRESHOLD - mind.needs().company()) * 0.03F;
            if (socScore > bestScore) {
                best = NpcMind.Choice.SOCIALISE;
                bestScore = socScore;
            }
        }

        if (playerStaring || playerInShop) {
            float faceScore = playerStaring ? 1.45F : 1.25F;
            if (faceScore > bestScore) {
                best = NpcMind.Choice.FACE_PLAYER;
                bestScore = faceScore;
            }
        }

        if (passingPeer != null) {
            float greetScore = 1.30F;
            if (greetScore > bestScore) {
                best = NpcMind.Choice.GREET;
                bestScore = greetScore;
            }
        }

        mind.setDecision(best, bestScore);

        // 5. Act on reactive choices (schedule-bending EAT/SLEEP_EARLY/SOCIALISE are honoured by NpcScheduleGoal).
        switch (best) {
            case FLEE -> handleThreatReaction(level, mind, threat);
            case FACE_PLAYER -> handlePlayerAttention(level, mind, closePlayer, playerStaring);
            case GREET -> handlePeerGreeting(mind, passingPeer, now);
            default -> {
                if (danger && threat != null && mind.personality().nerve() >= 0.0F) {
                    // Brave NPCs (guards, smiths, high-nerve folk) stand their ground and face the threat.
                    standGroundAgainst(threat);
                }
            }
        }
    }

    private float scoreThreat(NpcMind mind, boolean directMonster) {
        if (mind.personality().nerve() < 0.0F) {
            return directMonster ? 4.0F - mind.personality().nerve() : 3.2F - mind.personality().nerve();
        }
        // Brave NPCs don't flee (score below FOLLOW_SCHEDULE so they stay & face it).
        return 0.4F;
    }

    private void handleThreatReaction(ServerLevel level, NpcMind mind, @Nullable Monster threat) {
        if (mind.personality().nerve() >= 0.0F) {
            if (threat != null) standGroundAgainst(threat);
            return;
        }
        // Timid NPCs (nerve < 0) run at flee speed to the nearest building door and stay inside until clear.
        BlockPos shelter = mind.fleeDoorTarget();
        if (shelter == null || !level.isLoaded(shelter)) {
            shelter = findNearestIndoorSpot(level);
            mind.setFleeDoorTarget(shelter);
        }
        if (shelter != null) {
            if (npc.blockPosition().distSqr(shelter) > 3.0) {
                npc.getNavigation().moveTo(shelter.getX() + 0.5, shelter.getY(), shelter.getZ() + 0.5,
                        NpcAnimRules.FLEE_SPEED);
                if (npc instanceof AnimatedNpc anim && !anim.isForcedAnim()) {
                    anim.playTimedAnim(NpcAnimId.RUN_FLEE, baseInterval + 10);
                }
            } else {
                mind.setShelteredFromThreat(true);
                npc.getNavigation().stop();
                if (npc instanceof AnimatedNpc anim && !anim.isForcedAnim()) {
                    anim.playTimedAnim(NpcAnimId.REACT_COWER, baseInterval + 10);
                }
            }
        }
    }

    private void standGroundAgainst(Monster threat) {
        npc.getNavigation().stop();
        npc.getLookControl().setLookAt(threat, 45.0F, 45.0F);
        double dx = threat.getX() - npc.getX();
        double dz = threat.getZ() - npc.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        npc.setYRot(yaw);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
        // Town/station guards keep defending if they have a combat target hook.
        if (npc instanceof TownsfolkEntity folk && (folk.job() == TownJob.GUARD || folk.job() == TownJob.STATION_GUARD)) {
            if (npc instanceof AnimatedNpc anim && !anim.isForcedAnim()) {
                anim.playTimedAnim(NpcAnimId.COMBAT_READY, baseInterval);
            }
        }
    }

    private void handlePlayerAttention(ServerLevel level, NpcMind mind, @Nullable ServerPlayer player, boolean staring) {
        if (player == null) return;
        Personality p = mind.personality();
        if (staring) {
            if (p.curiosity() > 0.20F) {
                // Curious NPC looks back and walks one standable step closer.
                npc.getLookControl().setLookAt(player, 35.0F, 35.0F);
                double distSq = npc.distanceToSqr(player);
                if (distSq > 4.0) {
                    Vec3 dir = player.position().subtract(npc.position()).normalize();
                    BlockPos step = BlockPos.containing(npc.getX() + dir.x, npc.getY(), npc.getZ() + dir.z);
                    BlockPos safe = NpcFooting.standable(level, step) ? step : NpcFooting.nearestStandable(level, step, 1);
                    if (safe != null) {
                        npc.getNavigation().moveTo(safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, 0.65);
                    }
                }
            } else if (p.warmth() < -0.20F || p.curiosity() < -0.20F) {
                // Shy / aloof NPC looks away.
                double dx = npc.getX() - player.getX();
                double dz = npc.getZ() - player.getZ();
                npc.getLookControl().setLookAt(npc.getX() + dx, npc.getEyeY(), npc.getZ() + dz, 30.0F, 20.0F);
            } else {
                npc.getLookControl().setLookAt(player, 35.0F, 35.0F);
            }
            return;
        }
        // Player walked into this NPC's workplace/shop during work hours -> turn to face them.
        npc.getLookControl().setLookAt(player, 35.0F, 35.0F);
        double dx = player.getX() - npc.getX();
        double dz = player.getZ() - npc.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        npc.setYHeadRot(yaw);
    }

    private void handlePeerGreeting(NpcMind mind, @Nullable PathfinderMob peer, long now) {
        if (peer == null) return;
        mind.setLastPeerGreetTick(now);
        mind.needs().addCompany(MindRules.PEER_GREET_COMPANY_GAIN);
        npc.getLookControl().setLookAt(peer, 30.0F, 30.0F);
        peer.getLookControl().setLookAt(npc, 30.0F, 30.0F);
        NpcAnimId gesture = npc.getRandom().nextBoolean() ? NpcAnimId.TALK_NOD : NpcAnimId.TALK_OPEN_HAND;
        if (npc instanceof AnimatedNpc a && !a.isForcedAnim()) {
            a.playTimedAnim(gesture, NpcAnimRules.GREET_DURATION_TICKS);
        }
        if (peer instanceof AnimatedNpc pa && !pa.isForcedAnim()) {
            pa.playTimedAnim(gesture, NpcAnimRules.GREET_DURATION_TICKS);
        }
        if (peer instanceof NpcMind.Holder ph) {
            ph.npcMind().setLastPeerGreetTick(now);
            ph.npcMind().needs().addCompany(MindRules.PEER_GREET_COMPANY_GAIN);
        }
    }

    private boolean updatePlayerStare(ServerLevel level, NpcMind mind, long now) {
        ServerPlayer starer = null;
        double bestDist = MindRules.STARE_RADIUS * MindRules.STARE_RADIUS;
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            double d2 = sp.distanceToSqr(npc);
            if (d2 > bestDist) continue;
            Vec3 toNpc = npc.getEyePosition().subtract(sp.getEyePosition()).normalize();
            if (sp.getLookAngle().normalize().dot(toNpc) > 0.85) {
                bestDist = d2;
                starer = sp;
            }
        }
        if (starer == null) {
            mind.setStareState(null, 0);
            return false;
        }
        int nextTicks = starer.getUUID().equals(mind.staringPlayerId())
                ? mind.stareTicks() + baseInterval
                : baseInterval;
        mind.setStareState(starer.getUUID(), nextTicks);
        if (nextTicks >= MindRules.STARE_MEMORY_TICKS) {
            mind.memory().remember(NpcMemory.MemoryType.PLAYER_STARED, starer.getUUID(), now, 0.7F);
        }
        return nextTicks >= MindRules.STARE_REACT_TICKS;
    }

    private boolean isPlayerInWorkplace(@Nullable ServerPlayer player) {
        if (player == null) return false;
        if (!(npc instanceof ScheduledNpc sched)) return false;
        if (sched.currentScheduleBlock() != ScheduleBlock.WORK) return false;
        BlockPos work = sched.npcPlaces().workplace();
        if (work == null) return false;
        return player.blockPosition().distSqr(work) <= MindRules.SHOP_ENTER_RADIUS * MindRules.SHOP_ENTER_RADIUS;
    }

    private @Nullable PathfinderMob findPassingWarmPeer(ServerLevel level, NpcMind mind, long now) {
        if (mind.personality().warmth() <= 0.0F) return null;
        if (now - mind.lastPeerGreetTick() < MindRules.PEER_GREET_COOLDOWN_TICKS) return null;
        AABB box = npc.getBoundingBox().inflate(MindRules.PEER_GREET_RADIUS);
        List<PathfinderMob> peers = level.getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != npc && m.isAlive() && m instanceof NpcMind.Holder);
        for (PathfinderMob peer : peers) {
            NpcMind pm = ((NpcMind.Holder) peer).npcMind();
            if (pm.personality().warmth() <= 0.0F) continue;
            if (now - pm.lastPeerGreetTick() < MindRules.PEER_GREET_COOLDOWN_TICKS) continue;
            if (npc.getRandom().nextFloat() < MindRules.PEER_GREET_CHANCE) {
                return peer;
            }
        }
        return null;
    }

    private @Nullable Monster findNearbyThreat(ServerLevel level) {
        AABB box = npc.getBoundingBox().inflate(MindRules.THREAT_RADIUS, 4.0, MindRules.THREAT_RADIUS);
        Monster closest = null;
        double best = Double.MAX_VALUE;
        for (Monster m : level.getEntitiesOfClass(Monster.class, box,
                x -> x.isAlive() && !x.isSpectator() && npc.hasLineOfSight(x))) {
            double d = npc.distanceToSqr(m);
            if (d < best) {
                best = d;
                closest = m;
            }
        }
        return closest;
    }

    private @Nullable BlockPos findNearestIndoorSpot(ServerLevel level) {
        // Prefer the NPC's own home first if reachable; otherwise look for the nearest building door.
        if (npc instanceof ScheduledNpc sched && sched.npcPlaces().home() != null) {
            BlockPos home = sched.npcPlaces().home();
            if (level.isLoaded(home) && npc.blockPosition().distSqr(home) <= 42.0 * 42.0) {
                BlockPos safe = NpcFooting.nearestStandable(level, home, 3);
                if (safe != null) return safe;
            }
        }
        int r = (int) MindRules.FLEE_DOOR_SEARCH_RADIUS;
        BlockPos origin = npc.blockPosition();
        BlockPos bestDoor = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx += 2) {
            for (int dz = -r; dz <= r; dz += 2) {
                for (int dy = -2; dy <= 2; dy++) {
                    m.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(m)) continue;
                    BlockState st = level.getBlockState(m);
                    if (st.getBlock() instanceof DoorBlock) {
                        double d = m.distSqr(origin);
                        if (d < bestDist) {
                            bestDist = d;
                            bestDoor = m.immutable();
                        }
                    }
                }
            }
        }
        if (bestDoor == null) return null;
        // Step just inside the door (away from open sky if possible).
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos inside = bestDoor.relative(dir);
            if (NpcFooting.standable(level, inside) && !level.canSeeSky(inside.above())) {
                return inside;
            }
        }
        return NpcFooting.nearestStandable(level, bestDoor, 2);
    }

    private void scanNearbyGates(ServerLevel level, NpcMind mind, long now) {
        MinecraftServer server = level.getServer();
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        boolean breakHit = false;
        if (dungeonLevel != null) {
            DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
            double rSq = MindRules.GATE_MEMORY_RADIUS * MindRules.GATE_MEMORY_RADIUS;
            BlockPos pos = npc.blockPosition();
            for (DungeonSavedData.DungeonRecord rec : data.records()) {
                if (rec.cleared || rec.hidden || rec.proving || rec.keyOwner != null) continue;
                if (!rec.originDim.equals(level.dimension().location())) continue;
                if (rec.gateAnchor.distSqr(pos) <= rSq) {
                    mind.memory().remember(NpcMemory.MemoryType.GATE_NEAR, null, now, 0.9F);
                    if (level.isLoaded(rec.gateAnchor)) {
                        BlockState st = level.getBlockState(rec.gateAnchor);
                        if (st.getBlock() instanceof GateBlock && st.getValue(GateBlock.BROKEN)) {
                            breakHit = true;
                            mind.memory().remember(NpcMemory.MemoryType.GATE_BREAK, null, now, 1.8F);
                        }
                    }
                }
            }
        }
        mind.setGateBreakNearby(breakHit);
    }

    private @Nullable ServerPlayer findClosestPlayer(ServerLevel level, double radius) {
        double best = radius * radius;
        ServerPlayer found = null;
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            double d2 = sp.distanceToSqr(npc);
            if (d2 < best) {
                best = d2;
                found = sp;
            }
        }
        return found;
    }

    private boolean hasNearbyPlayer() {
        if (!(npc.level() instanceof ServerLevel level)) return false;
        for (ServerPlayer sp : level.players()) {
            if (sp.isAlive() && !sp.isSpectator() && sp.distanceToSqr(npc) <= MindRules.ACTIVE_PLAYER_RANGE_SQR) {
                return true;
            }
        }
        return false;
    }
}
