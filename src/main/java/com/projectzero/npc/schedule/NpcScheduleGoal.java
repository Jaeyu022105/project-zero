package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Shared clock-driven routine goal (DESIGN-DOCUMENT.md §22i).
 * Walks an NPC naturally to the right place for the current {@link ScheduleBlock} (never leashed,
 * never teleported) and performs a small physical activity once there: sleeping in a bed, standing
 * behind a counter, sweeping/tending a workplace, sitting/drinking/gossiping at the tavern, or running drills.
 */
public final class NpcScheduleGoal<T extends PathfinderMob & ScheduledNpc> extends Goal {
    private final T npc;
    private int recheckCooldown = 0;
    private int activityAnimTimer = 0;
    private @Nullable ScheduleBlock lastBlock = null;
    /** Cached personal spot near a shared anchor, so NPCs that share a place don't stack on one block. */
    private @Nullable BlockPos spreadAnchor = null;
    private @Nullable BlockPos spreadSpot = null;
    /** Visible work-loop state (§26c): changes step every 8–20 s so jobs don't look frozen or looping tightly. */
    private int workStep = 0;
    private int workStepTicksLeft = 0;

    public NpcScheduleGoal(T npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.level().isClientSide()) return false;
        if (npc.pauseSchedule()) return false;
        if (!npc.npcPlaces().hasAny()) return false;
        if (recheckCooldown > 0) {
            recheckCooldown--;
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.pauseSchedule()) return false;
        return !npc.getNavigation().isDone();
    }

    @Override
    public void start() {
        recheckCooldown = ScheduleRules.RECHECK_INTERVAL_TICKS + npc.getRandom().nextInt(30);
        // If the NPC's mind is actively fleeing or sheltering from a nearby threat, let MindGoal drive movement.
        if (npc instanceof com.projectzero.npc.mind.NpcMind.Holder mh
                && mh.npcMind().currentChoice() == com.projectzero.npc.mind.NpcMind.Choice.FLEE) {
            return;
        }
        long dayTime = npc.level().getDayTime();
        ScheduleBlock block = (npc instanceof com.projectzero.npc.mind.NpcMind.Holder mh)
                ? mh.npcMind().effectiveScheduleBlock(npc.npcSchedule(), dayTime)
                : npc.npcSchedule().blockAt(dayTime);
        NpcActivity activity = npc.resolveActivity(block, dayTime);
        npc.updateScheduleState(block, activity);

        if (lastBlock != block) {
            if (npc.isSleeping() && block != ScheduleBlock.SLEEP) {
                npc.stopSleeping();
            }
            lastBlock = block;
        }

        BlockPos target = npc.resolveDestination(block, dayTime);
        if (target == null) return;
        // Places like the tavern room are shared by many NPCs: each one takes its own free spot
        // around the anchor instead of everyone walking onto the same block (owner playtest 2026-12-11).
        // Workplaces are shared too (two guards on one tower, several shopkeeps in one market), and a marker can sit
        // in a wall or counter: everyone at work also takes their own standable spot, the exact one when it is free.
        if (!(block == ScheduleBlock.SLEEP && findNearestBed(target) != null)) {
            target = personalSpot(target);
        }

        double distSqr = npc.blockPosition().distSqr(target);
        if (distSqr > ScheduleRules.ARRIVAL_DISTANCE_SQR) {
            if (npc.isSleeping()) {
                npc.stopSleeping();
            }
            double speed = switch (block) {
                case SLEEP -> ScheduleRules.WALK_SPEED_SLEEP;
                case WORK -> ScheduleRules.WALK_SPEED_WORK;
                default -> ScheduleRules.WALK_SPEED_LEISURE;
            };
            npc.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, speed);
            return;
        }

        // Arrived at the scheduled place — perform the small activity.
        performActivity(block, activity, target);
    }

    private void performActivity(ScheduleBlock block, NpcActivity activity, BlockPos anchor) {
        // Having a word with a neighbour: stand still and turn to them (§49).
        net.minecraft.world.entity.PathfinderMob partner = com.projectzero.npc.anim.NpcTalk.partner(npc);
        if (partner != null) {
            npc.getNavigation().stop();
            npc.getLookControl().setLookAt(partner, 30.0F, 30.0F);
            float yaw = (float) (net.minecraft.util.Mth.atan2(partner.getZ() - npc.getZ(), partner.getX() - npc.getX()) * 57.29578) - 90.0F;
            npc.setYRot(yaw);
            npc.setYBodyRot(yaw);
            return;
        }
        switch (activity) {
            case SLEEP_BED -> {
                if (!npc.isSleeping()) {
                    BlockPos bed = findNearestBed(anchor);
                    if (bed != null) {
                        npc.startSleeping(bed);
                    }
                }
            }
            case STAND_COUNTER -> {
                float yaw = npc.npcPlaces().workYaw();
                npc.setYRot(yaw);
                npc.setYHeadRot(yaw);
                npc.setYBodyRot(yaw);
                performCounterWorkLoop(anchor);
            }
            case SWEEP, TEND_WORKPLACE -> {
                BlockPos anvil = activity == NpcActivity.TEND_WORKPLACE ? findNearby(anchor, 2, Blocks.ANVIL) : null;
                if (anvil != null) {
                    performSmithWorkLoop(anvil);
                    return;
                }
                if (performJobWorkLoop(anchor)) {
                    return;
                }
                if (npc.getRandom().nextFloat() < 0.45F) {
                    strollNear(anchor, ScheduleRules.WORK_STROLL_RADIUS, ScheduleRules.WALK_SPEED_WORK * 0.85);
                }
                if (activityAnimTimer <= 0) {
                    npc.swing(InteractionHand.MAIN_HAND);
                    activityAnimTimer = ScheduleRules.ACTIVITY_ANIM_INTERVAL_TICKS;
                } else {
                    activityAnimTimer -= ScheduleRules.RECHECK_INTERVAL_TICKS;
                }
            }
            case DRILL_YARD -> {
                if (npc.getRandom().nextFloat() < 0.35F) {
                    strollNear(anchor, 2.5, ScheduleRules.WALK_SPEED_WORK * 0.85);
                }
                npc.swing(InteractionHand.MAIN_HAND);
            }
            case PATROL -> {
                // on the post: a few steps now and then, and a look round the street in between
                if (npc.getRandom().nextFloat() < 0.35F) {
                    strollNear(anchor, ScheduleRules.WORK_STROLL_RADIUS, ScheduleRules.WALK_SPEED_WORK * 0.85);
                } else {
                    double a = npc.getRandom().nextDouble() * Math.PI * 2.0;
                    npc.getLookControl().setLookAt(npc.getX() + Math.cos(a) * 8, npc.getEyeY(), npc.getZ() + Math.sin(a) * 8, 12.0F, 20.0F);
                }
            }
            case SIT_TAVERN -> {
                if (npc.getRandom().nextFloat() < 0.25F) {
                    strollNear(anchor, ScheduleRules.LEISURE_STROLL_RADIUS, ScheduleRules.WALK_SPEED_LEISURE * 0.8);
                } else {
                    faceNearbyNpc();
                    if (npc.getRandom().nextFloat() < 0.30F) {
                        npc.swing(InteractionHand.MAIN_HAND);
                        if (npc.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                    npc.getX(), npc.getY() + 1.85, npc.getZ(), 1, 0.15, 0.05, 0.15, 0.0);
                        }
                    }
                }
            }
            case CHAT_NEIGHBOR -> {
                if (!faceNearbyNpc() && npc.getRandom().nextFloat() < 0.30F) {
                    strollNear(anchor, 2.5, ScheduleRules.WALK_SPEED_LEISURE * 0.8);
                }
            }
            case NONE -> {
                // Rest calmly at anchor
            }
        }
    }

    /** Advances the 8–20 s visible work-loop step timer (§26c). */
    private void tickWorkStep(int stepCount) {
        workStepTicksLeft -= ScheduleRules.RECHECK_INTERVAL_TICKS;
        if (workStepTicksLeft <= 0) {
            workStep = (workStep + 1) % Math.max(1, stepCount);
            int span = com.projectzero.npc.mind.MindRules.WORK_STEP_MAX_TICKS
                    - com.projectzero.npc.mind.MindRules.WORK_STEP_MIN_TICKS;
            workStepTicksLeft = com.projectzero.npc.mind.MindRules.WORK_STEP_MIN_TICKS
                    + npc.getRandom().nextInt(Math.max(1, span));
        }
    }

    /**
     * Extends Claude's {@link #hammerAtAnvil} with quench (cauldron/barrel) and rack (item frame / armor stand) steps
     * cycling every 8–20 s (§26c).
     */
    private void performSmithWorkLoop(BlockPos anvil) {
        tickWorkStep(3);
        if (npc.getMainHandItem().isEmpty()) {
            npc.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            npc.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
        }
        if (workStep == 1) {
            BlockPos quench = findNearby(anvil, 4, Blocks.WATER_CAULDRON);
            if (quench == null) quench = findNearby(anvil, 4, Blocks.CAULDRON);
            if (quench == null) quench = findNearby(anvil, 4, Blocks.BARREL);
            if (quench != null) {
                if (npc.blockPosition().distSqr(quench) > 4.5) {
                    BlockPos stand = NpcFooting.nearestStandable(npc.level(), quench, 2);
                    if (stand != null) {
                        npc.getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                                ScheduleRules.WALK_SPEED_WORK * 0.85);
                        return;
                    }
                }
                npc.getNavigation().stop();
                faceBlock(quench);
                if (npc instanceof com.projectzero.npc.anim.AnimatedNpc anim && !anim.isForcedAnim()) {
                    anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_SMITH_QUENCH, 44);
                }
                npc.swing(InteractionHand.MAIN_HAND);
                if (npc.level() instanceof ServerLevel sl) {
                    sl.playSound(null, quench, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL,
                            0.35F, 1.3F + npc.getRandom().nextFloat() * 0.25F);
                    sl.sendParticles(ParticleTypes.SMOKE, quench.getX() + 0.5, quench.getY() + 1.0, quench.getZ() + 0.5,
                            6, 0.15, 0.12, 0.15, 0.02);
                }
                return;
            }
        } else if (workStep == 2) {
            AABB rackBox = new AABB(anvil).inflate(5.0, 2.0, 5.0);
            List<net.minecraft.world.entity.Entity> racks = npc.level().getEntitiesOfClass(
                    net.minecraft.world.entity.Entity.class, rackBox,
                    e -> e instanceof net.minecraft.world.entity.decoration.ItemFrame
                            || e instanceof net.minecraft.world.entity.decoration.ArmorStand);
            if (!racks.isEmpty()) {
                net.minecraft.world.entity.Entity rack = racks.get(0);
                BlockPos rp = rack.blockPosition();
                if (npc.blockPosition().distSqr(rp) > 4.5) {
                    BlockPos stand = NpcFooting.nearestStandable(npc.level(), rp, 2);
                    if (stand != null) {
                        npc.getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                                ScheduleRules.WALK_SPEED_WORK * 0.85);
                        return;
                    }
                }
                npc.getNavigation().stop();
                faceBlock(rp);
                if (npc instanceof com.projectzero.npc.anim.AnimatedNpc anim && !anim.isForcedAnim()) {
                    anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_SHOPKEEP_ARRANGE, 44);
                }
                npc.swing(InteractionHand.MAIN_HAND);
                if (npc.level() instanceof ServerLevel sl) {
                    sl.playSound(null, rp, SoundEvents.ITEM_FRAME_PLACE, SoundSource.NEUTRAL, 0.35F, 1.0F);
                }
                return;
            }
        }
        // Step 0 (or fallback when forge lacks cauldron/rack): step back to the anvil and hammer.
        if (npc.blockPosition().distSqr(anvil) > 4.5) {
            BlockPos stand = NpcFooting.nearestStandable(npc.level(), anvil, 2);
            if (stand != null) {
                npc.getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                        ScheduleRules.WALK_SPEED_WORK * 0.85);
                return;
            }
        }
        if (npc instanceof com.projectzero.npc.anim.AnimatedNpc anim && !anim.isForcedAnim()) {
            anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_SMITH_HAMMER);
        }
        hammerAtAnvil(anvil);
    }

    /** Visible work loops for counter jobs (Clerk/Receptionist, Tavernkeeper, Shopkeeper, Appraiser). */
    private void performCounterWorkLoop(BlockPos anchor) {
        if (!(npc instanceof com.projectzero.npc.anim.AnimatedNpc anim) || anim.isForcedAnim()) return;
        tickWorkStep(2);
        ServerLevel sl = npc.level() instanceof ServerLevel s ? s : null;
        if (npc instanceof com.projectzero.association.npc.AssociationStaffEntity staff) {
            switch (staff.role()) {
                case RECEPTIONIST, QUEST_CLERK -> {
                    if (workStep == 1) {
                        anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_RECEPTION_STAMP, 34);
                        if (sl != null && npc.getRandom().nextFloat() < 0.5F) {
                            sl.playSound(null, anchor, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.NEUTRAL, 0.25F, 1.1F);
                        }
                    } else {
                        anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_RECEPTION_WRITE);
                        if (sl != null && npc.getRandom().nextFloat() < 0.3F) {
                            sl.playSound(null, anchor, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.25F, 1.0F);
                        }
                    }
                }
                case APPRAISER -> {
                    anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_APPRAISER_WEIGH);
                    if (sl != null && npc.getRandom().nextFloat() < 0.3F) {
                        sl.playSound(null, anchor, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.2F, 1.25F);
                    }
                }
                case STOREKEEPER -> anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_SHOPKEEP_ARRANGE);
                case EXCHANGE_CLERK -> anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_APPRAISER_WEIGH);
                case BUTCHER -> {
                    anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_TANNER_SCRAPE);
                    if (sl != null && npc.getRandom().nextFloat() < 0.25F) {
                        sl.playSound(null, anchor, SoundEvents.AXE_STRIP, SoundSource.NEUTRAL, 0.25F, 0.7F);
                    }
                }
                case TRAINER -> {
                    // shows the swing, then watches the dummies
                    if (workStep == 1) anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.COMBAT_ATTACK_SWORD, 16);
                    else anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.COMBAT_READY);
                }
                case BRIEFING_OFFICER, ARCHIVIST, MASTER -> {
                    if (workStep == 1) anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_RECEPTION_STAMP, 34);
                    else anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_RECEPTION_WRITE);
                }
                default -> {}
            }
            return;
        }
        if (npc instanceof com.projectzero.worldgen.town.TownsfolkEntity folk) {
            if (folk.job() == com.projectzero.worldgen.town.TownJob.TAVERNKEEP) {
                if (workStep == 1) {
                    anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_TAVERN_POUR, 42);
                    if (sl != null && npc.getRandom().nextFloat() < 0.5F) {
                        sl.playSound(null, anchor, SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 0.25F, 1.05F);
                        sl.sendParticles(ParticleTypes.SPLASH, npc.getX(), npc.getY() + 1.1, npc.getZ(), 2, 0.15, 0.05, 0.15, 0.0);
                    }
                } else {
                    anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_TAVERN_WIPE);
                }
            } else if (folk.job() == com.projectzero.worldgen.town.TownJob.CLERK) {
                if (workStep == 1) anim.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_RECEPTION_STAMP, 34);
                else anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_RECEPTION_WRITE);
            } else if (folk.job() == com.projectzero.worldgen.town.TownJob.FISHMONGER
                    || folk.job() == com.projectzero.worldgen.town.TownJob.SHOPKEEP
                    || folk.job() == com.projectzero.worldgen.town.TownJob.TICKET_MASTER
                    || folk.job() == com.projectzero.worldgen.town.TownJob.CHECK_IN_CLERK) {
                anim.setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_SHOPKEEP_ARRANGE);
                if (sl != null && npc.getRandom().nextFloat() < 0.25F) {
                    sl.playSound(null, anchor, SoundEvents.WOOD_STEP, SoundSource.NEUTRAL, 0.2F, 1.1F);
                }
            }
        }
    }

    /** Visible work loops for outdoor/field jobs (Farmer on farmland, etc.). Returns true if handled. */
    private boolean performJobWorkLoop(BlockPos anchor) {
        if (!(npc instanceof com.projectzero.worldgen.town.TownsfolkEntity folk)) return false;
        if (!(npc instanceof com.projectzero.npc.anim.AnimatedNpc anim) || anim.isForcedAnim()) return false;
        if (folk.job() == com.projectzero.worldgen.town.TownJob.FARMER) {
            BlockPos farm = findNearby(anchor, 4, Blocks.FARMLAND);
            if (farm != null) {
                tickWorkStep(2);
                faceBlock(farm);
                boolean kneel = workStep == 1;
                anim.setSyncedAnim(kneel
                        ? com.projectzero.npc.anim.NpcAnimId.WORK_FARMER_KNEEL
                        : com.projectzero.npc.anim.NpcAnimId.WORK_FARMER_HOE);
                if (npc.level() instanceof ServerLevel sl && npc.getRandom().nextFloat() < 0.45F) {
                    sl.playSound(null, farm, kneel ? SoundEvents.CROP_PLANTED : SoundEvents.HOE_TILL,
                            SoundSource.NEUTRAL, 0.25F, 1.0F + npc.getRandom().nextFloat() * 0.15F);
                    sl.sendParticles(ParticleTypes.COMPOSTER, farm.getX() + 0.5, farm.getY() + 1.05, farm.getZ() + 0.5,
                            2, 0.2, 0.05, 0.2, 0.0);
                }
                return true;
            }
        }
        // Baker, carpenter, tanner, stablehand and priest loops play from NpcAnimController (TEND_WORKPLACE).
        return false;
    }

    private void faceBlock(BlockPos pos) {
        double dx = pos.getX() + 0.5 - npc.getX();
        double dz = pos.getZ() + 0.5 - npc.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        npc.setYRot(yaw);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
        npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5);
    }

    /**
     * A smith at the forge stays put at the anvil: faces it, swings the hammer, and the anvil rings with a few
     * sparks now and then (owner playtest 2026-12-13: smiths should hammer a blade during work hours).
     */
    private void hammerAtAnvil(BlockPos anvil) {
        npc.getNavigation().stop();
        double dx = anvil.getX() + 0.5 - npc.getX();
        double dz = anvil.getZ() + 0.5 - npc.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        npc.setYRot(yaw);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
        npc.getLookControl().setLookAt(anvil.getX() + 0.5, anvil.getY() + 1.0, anvil.getZ() + 0.5);
        npc.swing(InteractionHand.MAIN_HAND);
        if (npc.level() instanceof ServerLevel sl && npc.getRandom().nextFloat() < 0.7F) {
            sl.playSound(null, anvil, SoundEvents.ANVIL_USE, SoundSource.NEUTRAL,
                    0.25F, 0.9F + npc.getRandom().nextFloat() * 0.25F);
            sl.sendParticles(ParticleTypes.SMALL_FLAME, anvil.getX() + 0.5, anvil.getY() + 1.05, anvil.getZ() + 0.5,
                    3, 0.12, 0.04, 0.12, 0.02);
            sl.sendParticles(ParticleTypes.CRIT, anvil.getX() + 0.5, anvil.getY() + 1.05, anvil.getZ() + 0.5,
                    4, 0.1, 0.05, 0.1, 0.15);
        }
    }

    private @Nullable BlockPos findNearby(BlockPos around, int r, net.minecraft.world.level.block.Block block) {
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -1, -r), around.offset(r, 1, r))) {
            if (npc.level().getBlockState(p).is(block)) return p.immutable();
        }
        return null;
    }

    private void strollNear(BlockPos anchor, double radius, double speed) {
        double angle = npc.getRandom().nextDouble() * Math.PI * 2.0;
        double r = 1.0 + npc.getRandom().nextDouble() * radius;
        double tx = anchor.getX() + 0.5 + Math.cos(angle) * r;
        double tz = anchor.getZ() + 0.5 + Math.sin(angle) * r;
        npc.getNavigation().moveTo(tx, anchor.getY(), tz, speed);
    }

    private BlockPos personalSpot(BlockPos anchor) {
        if (anchor.equals(spreadAnchor) && spreadSpot != null && !crowded(spreadSpot)) return spreadSpot;
        spreadAnchor = anchor.immutable();
        spreadSpot = anchor.immutable();
        if (standable(anchor) && !crowded(anchor)) return spreadSpot;
        int seed = npc.getUUID().hashCode();
        int r = ScheduleRules.SPREAD_RADIUS;
        // Walk outward in rings, starting at a per-NPC angle so the same NPC tends to keep the same spot.
        for (int ring = 1; ring <= r; ring++) {
            int steps = ring * 8;
            int start = Math.floorMod(seed, steps);
            for (int i = 0; i < steps; i++) {
                double a = (start + i) * (Math.PI * 2.0 / steps);
                int dx = (int) Math.round(Math.cos(a) * ring);
                int dz = (int) Math.round(Math.sin(a) * ring);
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos c = anchor.offset(dx, dy, dz);
                    if (standable(c) && !crowded(c)) {
                        spreadSpot = c.immutable();
                        return spreadSpot;
                    }
                }
            }
        }
        return spreadSpot;
    }

    private boolean standable(BlockPos feet) {
        var level = npc.level();
        // an anchor across an unloaded chunk edge must not load it from the AI tick (it hung a headless server)
        if (!level.isLoaded(feet.below()) || !level.isLoaded(feet.above())) return false;
        return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    private boolean crowded(BlockPos spot) {
        AABB box = new AABB(spot).inflate(ScheduleRules.SPREAD_MIN_GAP, 0.5, ScheduleRules.SPREAD_MIN_GAP);
        return !npc.level().getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != npc && m.isAlive() && m instanceof ScheduledNpc).isEmpty();
    }

    private boolean faceNearbyNpc() {
        AABB box = npc.getBoundingBox().inflate(ScheduleRules.GOSSIP_NEIGHBOR_RADIUS);
        List<PathfinderMob> peers = npc.level().getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != npc && m.isAlive() && m instanceof ScheduledNpc);
        if (peers.isEmpty()) return false;
        PathfinderMob peer = peers.get(npc.getRandom().nextInt(peers.size()));
        npc.getLookControl().setLookAt(peer, 25.0F, 25.0F);
        return true;
    }

    private @Nullable BlockPos findNearestBed(BlockPos around) {
        int r = ScheduleRules.BED_SEARCH_RADIUS;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -1, -r), around.offset(r, 2, r))) {
            BlockState st = npc.level().getBlockState(p);
            if (st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD
                    && !st.getValue(BedBlock.OCCUPIED)) {
                double d = p.distSqr(around);
                if (d < bestDist) {
                    bestDist = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }
}
