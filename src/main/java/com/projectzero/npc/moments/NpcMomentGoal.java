package com.projectzero.npc.moments;

import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcAnimRules;
import com.projectzero.npc.anim.NpcTemperament;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI Goal driving unhurried, characterful Life Moments for every {@link AnimatedNpc}
 * (DESIGN-DOCUMENT.md §16b, §22i):
 * <ol>
 *     <li>Picks a weighted JSON moment fitting time of day, weather, role, and temperament.</li>
 *     <li>Scans ~12 blocks via {@link PerchFinder} for a real world perch.</li>
 *     <li>Walks there naturally, settles in ({@link NpcAnimId#MOMENT_SETTLE_IN}), plays the
 *         keyframed loop ({@link NpcAnimId#MOMENT_ACTIVE}) with particles/sounds, and gets up
 *         smoothly ({@link NpcAnimId#MOMENT_GET_UP}).</li>
 *     <li>Reacts naturally mid-moment to rain starting, a friendly player passing by (waves from
 *         the perch), hostile mobs (jumps down and flees), or a new schedule block starting.</li>
 * </ol>
 */
public final class NpcMomentGoal<T extends PathfinderMob & AnimatedNpc> extends Goal {
    private enum Phase { WALKING, SETTLING, ACTIVE, GETTING_UP }

    private static final Map<UUID, Long> RECENT_RAIN_END = new ConcurrentHashMap<>();

    private final T npc;
    private int cooldown;
    private @Nullable NpcMomentDefinition currentMoment;
    private @Nullable PerchFinder.PerchSpot currentSpot;
    private Phase phase = Phase.WALKING;
    private int phaseTicks = 0;
    private int activeDuration = 260;
    private int walkTicks = 0;
    private boolean forced = false;
    private @Nullable ScheduleBlock startScheduleBlock = null;
    private boolean wavedThisMoment = false;
    private boolean wasRaining = false;

    public NpcMomentGoal(T npc) {
        this.npc = npc;
        this.cooldown = 80 + npc.getRandom().nextInt(200);
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(npc.level() instanceof ServerLevel level)) return false;

        boolean raining = level.isRaining();
        if (wasRaining && !raining) {
            RECENT_RAIN_END.put(npc.getUUID(), level.getGameTime());
        }
        wasRaining = raining;

        // Always honor a /pz npc moment debug command immediately.
        String forcedId = npc.pollForcedMoment();
        if (forcedId != null && !forcedId.isEmpty()) {
            NpcMomentDefinition def = NpcMomentRegistry.get(forcedId);
            if (def != null) {
                PerchFinder.PerchSpot spot = PerchFinder.find(level, npc, def.perch(), false);
                if (spot == null) {
                    spot = new PerchFinder.PerchSpot(npc.blockPosition().immutable(), npc.getYRot(), def.perch(), null);
                }
                this.currentMoment = def;
                this.currentSpot = spot;
                this.forced = true;
                return true;
            }
        }

        if (npc.isForcedAnim() || !npc.canStartLifeMoment()) return false;
        if (npc.isSleeping() || DialogueService.isEntityTalking(npc)) return false;

        if (cooldown > 0) {
            cooldown--;
            return false;
        }

        // Only start moments naturally during LEISURE / WANDER (and rare short breaks during WORK).
        if (npc instanceof ScheduledNpc sched) {
            ScheduleBlock block = sched.currentScheduleBlock();
            if (block == ScheduleBlock.SLEEP) {
                cooldown = 160;
                return false;
            }
            // Work-hour breaks are rare and only taken at the workplace, so people stay at their post
            // (owner playtest 2026-12-13: NPCs weren't at their buildings during work hours).
            if (block == ScheduleBlock.WORK) {
                BlockPos work = sched.npcPlaces().workplace();
                boolean atWork = work != null && npc.blockPosition().distSqr(work) <= 64.0;
                if (!atWork || npc.getRandom().nextFloat() > 0.05F) {
                    cooldown = 240;
                    return false;
                }
            }
            startScheduleBlock = block;
        }

        // Do not start a leisure moment if danger is nearby.
        if (hasNearbyHostile(level)) {
            cooldown = 120;
            return false;
        }

        NpcMomentDefinition chosen = pickWeightedMoment(level);
        if (chosen == null) {
            cooldown = 160;
            return false;
        }
        boolean wantPartner = "paired".equalsIgnoreCase(chosen.social());
        PerchFinder.PerchSpot spot = PerchFinder.find(level, npc, chosen.perch(), wantPartner);
        if (spot == null) {
            cooldown = 100 + npc.getRandom().nextInt(100);
            return false;
        }

        this.currentMoment = chosen;
        this.currentSpot = spot;
        this.forced = false;
        return true;
    }

    @Override
    public void start() {
        phase = Phase.WALKING;
        phaseTicks = 0;
        walkTicks = 0;
        wavedThisMoment = false;
        NpcTemperament temp = npc.temperament();
        int base = currentMoment.minTicks()
                + npc.getRandom().nextInt(Math.max(1, currentMoment.maxTicks() - currentMoment.minTicks() + 1));
        activeDuration = Math.max(80, Math.round(base * temp.durationScale()));
        if (forced) activeDuration = Math.max(activeDuration, 320);

        if (currentSpot != null) {
            double distSq = npc.blockPosition().distSqr(currentSpot.standPos());
            if (distSq <= 2.25) {
                beginSettling();
            } else {
                npc.getNavigation().moveTo(
                        currentSpot.standPos().getX() + 0.5,
                        currentSpot.standPos().getY(),
                        currentSpot.standPos().getZ() + 0.5,
                        0.72);
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (currentMoment == null || currentSpot == null) return false;
        if (npc.isForcedAnim() && !forced) return false;
        if (npc.isSleeping() || DialogueService.isEntityTalking(npc)) return false;
        return phase != Phase.GETTING_UP || phaseTicks < NpcAnimRules.MOMENT_GET_UP_TICKS;
    }

    @Override
    public void tick() {
        if (!(npc.level() instanceof ServerLevel level) || currentMoment == null || currentSpot == null) return;
        phaseTicks++;

        // Mid-moment danger interruption: jump down immediately and flee!
        if (!forced && phase != Phase.GETTING_UP && (npc.hurtTime > 0 || hasNearbyHostile(level))) {
            npc.clearSyncedMoment();
            npc.playTimedAnim(npc.hurtTime > 0 ? NpcAnimId.REACT_FLINCH : NpcAnimId.REACT_COWER, 40);
            currentMoment = null;
            return;
        }

        switch (phase) {
            case WALKING -> {
                walkTicks++;
                double distSq = npc.position().distanceToSqr(
                        currentSpot.standPos().getX() + 0.5,
                        currentSpot.standPos().getY(),
                        currentSpot.standPos().getZ() + 0.5);
                if (distSq <= 2.25) {
                    npc.getNavigation().stop();
                    beginSettling();
                } else if (walkTicks > 180 || (npc.getNavigation().isDone() && walkTicks > 20)) {
                    // Could not reach perch cleanly — abort without teleporting.
                    currentMoment = null;
                }
            }
            case SETTLING -> {
                faceYaw(currentSpot.facingYaw());
                if (phaseTicks >= NpcAnimRules.MOMENT_SETTLE_TICKS) {
                    phase = Phase.ACTIVE;
                    phaseTicks = 0;
                    npc.setSyncedMoment(currentMoment.id(), NpcAnimId.MOMENT_ACTIVE, currentSpot.facingYaw());
                }
            }
            case ACTIVE -> {
                faceYaw(currentSpot.facingYaw());
                tickActiveFX(level);

                if (!forced) {
                    // Rain started on a clear-weather moment -> get up and hurry for cover!
                    if (level.isRaining() && !"rain".equalsIgnoreCase(currentMoment.weather())
                            && !"any".equalsIgnoreCase(currentMoment.weather())
                            && level.canSeeSky(npc.blockPosition())) {
                        beginGettingUp();
                        return;
                    }
                    // Schedule block moved on -> reluctant finish & stretch!
                    if (npc instanceof ScheduledNpc sched && startScheduleBlock != null
                            && sched.currentScheduleBlock() != startScheduleBlock) {
                        beginGettingUp();
                        return;
                    }
                    // Friendly player walks past -> wave from the perch without getting up!
                    if (!wavedThisMoment && phaseTicks % 20 == 0) {
                        ServerPlayer friendly = findFriendlyPasserby(level);
                        if (friendly != null) {
                            wavedThisMoment = true;
                            npc.getLookControl().setLookAt(friendly, 30.0F, 30.0F);
                            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                    npc.getX(), npc.getY() + 1.9, npc.getZ(), 1, 0.15, 0.05, 0.15, 0.0);
                        }
                    }
                }

                if (phaseTicks >= activeDuration) {
                    beginGettingUp();
                }
            }
            case GETTING_UP -> {
                faceYaw(currentSpot.facingYaw());
            }
        }
    }

    @Override
    public void stop() {
        boolean scheduleEnded = !forced && npc instanceof ScheduledNpc sched
                && startScheduleBlock != null && sched.currentScheduleBlock() != startScheduleBlock;
        npc.clearSyncedMoment();
        if (scheduleEnded) {
            npc.playTimedAnim(NpcAnimId.IDLE_STRETCH, 36);
        }
        currentMoment = null;
        currentSpot = null;
        forced = false;
        cooldown = NpcAnimRules.MOMENT_COOLDOWN_MIN_TICKS
                + npc.getRandom().nextInt(NpcAnimRules.MOMENT_COOLDOWN_MAX_TICKS - NpcAnimRules.MOMENT_COOLDOWN_MIN_TICKS);
    }

    private void beginSettling() {
        phase = Phase.SETTLING;
        phaseTicks = 0;
        if (currentMoment != null && currentSpot != null) {
            npc.setSyncedMoment(currentMoment.id(), NpcAnimId.MOMENT_SETTLE_IN, currentSpot.facingYaw());
            faceYaw(currentSpot.facingYaw());
        }
    }

    private void beginGettingUp() {
        phase = Phase.GETTING_UP;
        phaseTicks = 0;
        if (currentMoment != null && currentSpot != null) {
            npc.setSyncedMoment(currentMoment.id(), NpcAnimId.MOMENT_GET_UP, currentSpot.facingYaw());
        }
    }

    private void faceYaw(float yaw) {
        npc.setYRot(yaw);
        npc.setYBodyRot(yaw);
        if (!wavedThisMoment) {
            npc.setYHeadRot(yaw);
        }
    }

    private void tickActiveFX(ServerLevel level) {
        if (currentMoment == null) return;
        double fwdX = -Math.sin(Math.toRadians(currentSpot.facingYaw()));
        double fwdZ = Math.cos(Math.toRadians(currentSpot.facingYaw()));

        if (!currentMoment.particle().isEmpty() && phaseTicks % currentMoment.particleInterval() == 0) {
            switch (currentMoment.particle()) {
                case "splash" -> level.sendParticles(ParticleTypes.SPLASH,
                        npc.getX() + fwdX * 0.75, npc.getY() + 0.15, npc.getZ() + fwdZ * 0.75,
                        4, 0.2, 0.08, 0.2, 0.05);
                case "water_flick" -> level.sendParticles(ParticleTypes.SPLASH,
                        npc.getX() + fwdX * 1.1, npc.getY() + 0.9, npc.getZ() + fwdZ * 1.1,
                        5, 0.25, 0.2, 0.25, 0.08);
                case "wood_chip" -> level.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()),
                        npc.getX() + fwdX * 0.45, npc.getY() + 1.05, npc.getZ() + fwdZ * 0.45,
                        3, 0.12, 0.08, 0.12, 0.04);
                case "note" -> level.sendParticles(ParticleTypes.NOTE,
                        npc.getX(), npc.getY() + 2.05, npc.getZ(),
                        1, 0.18, 0.08, 0.18, 0.0);
                case "crumb" -> {
                    level.sendParticles(
                            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()),
                            npc.getX() + fwdX * 0.85, npc.getY() + 0.4, npc.getZ() + fwdZ * 0.85,
                            4, 0.25, 0.1, 0.25, 0.03);
                    // Vanilla chickens and cats nearby walk over to peck/sniff!
                    AABB lureBox = npc.getBoundingBox().inflate(10.0);
                    for (Chicken c : level.getEntitiesOfClass(Chicken.class, lureBox)) {
                        c.getNavigation().moveTo(npc.getX() + fwdX * 1.2, npc.getY(), npc.getZ() + fwdZ * 1.2, 1.0);
                    }
                    for (Cat cat : level.getEntitiesOfClass(Cat.class, lureBox)) {
                        if (!cat.isInSittingPose()) {
                            cat.getNavigation().moveTo(npc.getX() + fwdX * 1.2, npc.getY(), npc.getZ() + fwdZ * 1.2, 0.9);
                        }
                    }
                }
                case "hearth_warmth" -> level.sendParticles(ParticleTypes.SMOKE,
                        npc.getX() + fwdX * 0.6, npc.getY() + 1.1, npc.getZ() + fwdZ * 0.6,
                        1, 0.1, 0.05, 0.1, 0.01);
                default -> {}
            }
        }

        if (!currentMoment.sound().isEmpty() && phaseTicks % currentMoment.soundInterval() == 0) {
            switch (currentMoment.sound()) {
                case "splash" -> level.playSound(null, npc.blockPosition(), SoundEvents.GENERIC_SPLASH,
                        SoundSource.NEUTRAL, 0.25F, 1.35F);
                case "whittle" -> level.playSound(null, npc.blockPosition(), SoundEvents.WOOD_HIT,
                        SoundSource.NEUTRAL, 0.22F, 1.4F);
                case "cane_tap" -> level.playSound(null, npc.blockPosition(), SoundEvents.WOOD_STEP,
                        SoundSource.NEUTRAL, 0.35F, 0.9F);
                case "stone_skip" -> level.playSound(null, npc.blockPosition(), SoundEvents.FISHING_BOBBER_SPLASH,
                        SoundSource.NEUTRAL, 0.3F, 1.5F);
                default -> {}
            }
        }
    }

    private @Nullable NpcMomentDefinition pickWeightedMoment(ServerLevel level) {
        long dayTime = level.getDayTime();
        boolean raining = level.isRaining();
        long lastRainEnd = RECENT_RAIN_END.getOrDefault(npc.getUUID(), -99999L);
        boolean recentlyRained = !raining && (level.getGameTime() - lastRainEnd) < 2400L;
        String role = npc.npcRoleTag();
        NpcTemperament temp = npc.temperament();

        List<NpcMomentDefinition> pool = new ArrayList<>();
        float totalWeight = 0.0F;
        for (NpcMomentDefinition def : NpcMomentRegistry.all()) {
            if (!def.allowsRole(role)) continue;
            if (!def.allowsTime(dayTime)) continue;
            if (!def.allowsWeather(raining, recentlyRained)) continue;
            float w = def.weightFor(temp);
            // Bonus weight for role-specialized moments (Ysolde specials, Monk specials)
            if (!def.roles().isEmpty()) w *= 2.0F;
            pool.add(def);
            totalWeight += w;
        }
        if (pool.isEmpty() || totalWeight <= 0.0F) return null;

        float roll = npc.getRandom().nextFloat() * totalWeight;
        for (NpcMomentDefinition def : pool) {
            float w = def.weightFor(temp) * (def.roles().isEmpty() ? 1.0F : 2.0F);
            roll -= w;
            if (roll <= 0.0F) return def;
        }
        return pool.get(pool.size() - 1);
    }

    private boolean hasNearbyHostile(ServerLevel level) {
        AABB box = npc.getBoundingBox().inflate(NpcAnimRules.DANGER_RADIUS);
        return !level.getEntitiesOfClass(Monster.class, box, Monster::isAlive).isEmpty();
    }

    private @Nullable ServerPlayer findFriendlyPasserby(ServerLevel level) {
        AABB box = npc.getBoundingBox().inflate(NpcAnimRules.GREET_RADIUS);
        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, box,
                p -> p.isAlive() && !p.isSpectator())) {
            StandingBand band = StandingService.band(sp, StandingService.FACTION_FRONTIER_TOWNS);
            if (band.ordinal() >= StandingBand.FRIENDLY.ordinal()) {
                return sp;
            }
        }
        return null;
    }
}
