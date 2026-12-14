package com.projectzero.story.npc;

import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.NpcPlaces;
import com.projectzero.npc.schedule.NpcSchedule;
import com.projectzero.npc.schedule.NpcScheduleGoal;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.npc.schedule.ScheduleRules;
import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.registry.ModEntities;
import com.projectzero.story.StoryRules;
import com.projectzero.story.StoryService;
import com.projectzero.worldgen.town.FrontierTownBuilder;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ysolde Varn: retired C-rank hunter and Frontier Town mentor (DESIGN-DOCUMENT.md §24b, §24c, §24f).
 *
 * <p>Lives in the cottage beside the starter sheds, rests on her porch by day and indoors at night,
 * is never hostile, cannot be killed by players (backs off and complains), and serves as the
 * {@code "mentor"} {@link DialogueSpeaker} for Act I and later acts.
 */
public class MentorEntity extends PathfinderMob implements DialogueSpeaker, ScheduledNpc, com.projectzero.npc.anim.AnimatedNpc, com.projectzero.npc.mind.NpcMind.Holder {
    public static final String STORY_ID = "mentor";

    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_ANIM_ID =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MentorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_ANIM_START =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MentorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<String> DATA_MOMENT_ID =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MentorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_CURED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MentorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

    private static final Map<UUID, Integer> IDLE_INDEX = new ConcurrentHashMap<>();

    private @Nullable BlockPos porchPos;
    private @Nullable BlockPos indoorPos;
    private NpcPlaces places = new NpcPlaces();
    private ScheduleBlock currentBlock = ScheduleBlock.WANDER;
    private NpcActivity currentActivity = NpcActivity.NONE;
    private long lastComplainTick = -1000L;
    private @Nullable com.projectzero.npc.mind.NpcMind mind;

    @Override
    public float mindMinNerve() { return 0.5F; }

    @Override
    public com.projectzero.npc.mind.NpcMind npcMind() {
        if (mind == null) {
            mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
        return mind;
    }

    public MentorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setCustomName(Component.translatable("entity.projectzero.mentor"));
        this.setCustomNameVisible(false);
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
        // TODO(claude-art): dedicated wooden walking cane item/model for Ysolde Varn.
        this.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        this.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
        builder.define(DATA_CURED, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    public static void clearServerCaches() {
        IDLE_INDEX.clear();
    }

    public void setCottageSpots(BlockPos porch, BlockPos indoor) {
        this.porchPos = porch.immutable();
        this.indoorPos = indoor.immutable();
        this.places.setWorkplace(this.porchPos);
        this.places.setHome(this.indoorPos);
    }

    public void setSchedulePlaces(NpcPlaces places) {
        this.places = places != null ? places.copy() : new NpcPlaces();
        if (this.places.workplace() != null) this.porchPos = this.places.workplace();
        if (this.places.home() != null) this.indoorPos = this.places.home();
    }

    /** Spawns Ysolde Varn at a newly built Frontier Town's mentor cottage (if none is already nearby). */
    public static void spawnForTown(ServerLevel level, TownSavedData.TownRecord town) {
        if (town.tier() > 1) return;
        BlockPos porch = town.v2() ? town.mentorCottagePos() : FrontierTownBuilder.mentorPorchPos(town.center());
        BlockPos indoor = town.v2() ? town.mentorIndoorPos() : FrontierTownBuilder.mentorIndoorPos(town.center());
        BlockPos yard = town.v2() ? town.mentorYardPos() : FrontierTownBuilder.mentorYardPos(town.center());
        BlockPos tavern = town.v2() ? town.tavernCommonRoomPos() : FrontierTownBuilder.tavernCommonRoomPos(town.center());
        AABB check = new AABB(porch).inflate(20.0);
        if (!level.getEntitiesOfClass(MentorEntity.class, check).isEmpty()) return;

        MentorEntity ysolde = ModEntities.MENTOR.get().create(level);
        if (ysolde == null) return;
        NpcPlaces p = new NpcPlaces(town.id(), indoor, porch, tavern, tavern, yard, 180.0F);
        ysolde.setSchedulePlaces(p);
        ysolde.moveTo(porch.getX() + 0.5, porch.getY(), porch.getZ() + 0.5, 180.0F, 0.0F);
        ysolde.yBodyRot = 180.0F;
        ysolde.yHeadRot = 180.0F;
        TownSavedData.get(level).saveNpcPlaces(ysolde.getUUID(), p);
        level.addFreshEntity(ysolde);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new com.projectzero.npc.mind.MindGoal<>(this));
        this.goalSelector.addGoal(3, new NpcScheduleGoal<>(this));
        this.goalSelector.addGoal(4, new com.projectzero.npc.moments.NpcMomentGoal<>(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- AnimatedNpc ----

    @Override
    public com.projectzero.npc.anim.NpcAnimId syncedAnim() {
        return com.projectzero.npc.anim.NpcAnimId.byOrdinal(this.entityData.get(DATA_ANIM_ID));
    }

    @Override
    public int syncedAnimStartTick() {
        return this.entityData.get(DATA_ANIM_START);
    }

    @Override
    public String syncedMomentId() {
        return this.entityData.get(DATA_MOMENT_ID);
    }

    @Override
    public void setSyncedAnim(com.projectzero.npc.anim.NpcAnimId anim) {
        int ord = anim != null ? anim.ordinal() : 0;
        if (this.entityData.get(DATA_ANIM_ID) != ord) {
            this.entityData.set(DATA_ANIM_ID, ord);
            this.entityData.set(DATA_ANIM_START, this.tickCount);
        }
    }

    @Override
    public void playTimedAnim(com.projectzero.npc.anim.NpcAnimId anim, int durationTicks) {
        this.entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
        com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).timedRemaining = Math.max(1, durationTicks);
    }

    @Override
    public void setSyncedMoment(String momentId, com.projectzero.npc.anim.NpcAnimId phase, float facingYaw) {
        this.entityData.set(DATA_MOMENT_ID, momentId != null ? momentId : "");
        this.entityData.set(DATA_ANIM_ID, phase != null ? phase.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
    }

    @Override
    public com.projectzero.npc.anim.NpcWalkStyle walkStyle() {
        return this.entityData.get(DATA_CURED)
                ? com.projectzero.npc.anim.NpcWalkStyle.YSOLDE_CURED
                : com.projectzero.npc.anim.NpcWalkStyle.YSOLDE_LIMP;
    }

    @Override
    public String npcRoleTag() {
        return "ysolde";
    }

    @Override
    public boolean canStartLifeMoment() {
        if (this.level() instanceof ServerLevel sl && isAnyNearbyPlayerInSickState(sl)) return false;
        return true;
    }

    @Override
    public boolean isForcedAnim() {
        return com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).forcedRemaining > 0;
    }

    @Override
    public void forceDebugAnim(com.projectzero.npc.anim.NpcAnimId anim, int ticks) {
        var tr = com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID());
        tr.forcedRemaining = Math.max(0, ticks);
        this.entityData.set(DATA_MOMENT_ID, "");
        this.entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
    }

    @Override
    public void queueForcedMoment(@Nullable String momentId) {
        com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).pendingForcedMoment = momentId;
    }

    @Override
    public @Nullable String pollForcedMoment() {
        var tr = com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID());
        String m = tr.pendingForcedMoment;
        tr.pendingForcedMoment = null;
        return m;
    }

    // ---- ScheduledNpc ----

    @Override
    public NpcPlaces npcPlaces() {
        if (!places.hasAny() && (porchPos != null || indoorPos != null)) {
            places.setWorkplace(porchPos);
            places.setHome(indoorPos);
        }
        return places;
    }

    @Override
    public NpcSchedule npcSchedule() {
        return NpcSchedule.YSOLDE;
    }

    @Override
    public String scheduleRoleLabel() {
        return "Mentor (Ysolde Varn)";
    }

    @Override
    public ScheduleBlock currentScheduleBlock() {
        return currentBlock;
    }

    @Override
    public NpcActivity currentNpcActivity() {
        return currentActivity;
    }

    @Override
    public void updateScheduleState(ScheduleBlock block, NpcActivity activity) {
        this.currentBlock = block;
        this.currentActivity = activity;
    }

    @Override
    public @Nullable BlockPos resolveDestination(ScheduleBlock block, long dayTime) {
        // Act II mana-sickness: Ysolde rests indoors until cured.
        if (this.level() instanceof ServerLevel sLevel && isAnyNearbyPlayerInSickState(sLevel)) {
            return indoorPos != null ? indoorPos : porchPos;
        }
        long t = Math.floorMod(dayTime, 24000L);
        if (block == ScheduleBlock.WORK && t < ScheduleRules.DAWN_END) {
            if (this.level() instanceof ServerLevel sLevel && isAnyNearbyPlayerCured(sLevel) && places.dawnSpot() != null) {
                return places.dawnSpot();
            }
            return porchPos != null ? porchPos : indoorPos;
        }
        if (block == ScheduleBlock.LEISURE && places.leisureSpot() != null) {
            return places.leisureSpot();
        }
        if (block == ScheduleBlock.SLEEP) {
            return indoorPos != null ? indoorPos : porchPos;
        }
        return porchPos != null ? porchPos : indoorPos;
    }

    @Override
    public NpcActivity resolveActivity(ScheduleBlock block, long dayTime) {
        if (this.level() instanceof ServerLevel sLevel && isAnyNearbyPlayerInSickState(sLevel)) {
            return NpcActivity.SLEEP_BED;
        }
        long t = Math.floorMod(dayTime, 24000L);
        if (block == ScheduleBlock.WORK && t < ScheduleRules.DAWN_END) {
            if (this.level() instanceof ServerLevel sLevel && isAnyNearbyPlayerCured(sLevel)) {
                return NpcActivity.DRILL_YARD;
            }
            return NpcActivity.NONE;
        }
        return npcSchedule().defaultActivityFor(block, dayTime);
    }

    private boolean isAnyNearbyPlayerCured(ServerLevel level) {
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(this) <= 96.0 * 96.0
                    && (StoryService.hasFlag(sp, "mentor_cured") || StoryService.hasFlag(sp, "act3_done"))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sLevel) {
            com.projectzero.npc.anim.NpcAnimController.serverTick(this);
            if (this.tickCount % 40 == 0) {
                boolean cured = isAnyNearbyPlayerCured(sLevel);
                if (this.entityData.get(DATA_CURED) != cured) {
                    this.entityData.set(DATA_CURED, cured);
                }
            }
            if (this.tickCount % 12 == 0 && isAnyNearbyPlayerInSickState(sLevel)) {
                // Brighter pale-blue mana-sickness glow on Ysolde's hands during Act II (§24b).
                sLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX(), this.getY() + 1.05, this.getZ(), 2, 0.25, 0.15, 0.25, 0.005);
                sLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                        this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.22, 0.12, 0.22, 0.004);
            }
        }
    }

    private boolean isAnyNearbyPlayerInSickState(ServerLevel level) {
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(this) > 48.0 * 48.0) continue;
            if (StoryService.hasFlag(sp, "mentor_cured")) continue;
            if (StoryService.hasFlag(sp, "mentor_sick")) return true;
            var step = StoryService.activeStep(sp);
            if (step != null && ("mentor_falls".equals(step.id()) || "aftermath".equals(step.id()))) return true;
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
            DialogueService.open(this, sp);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!this.level().isClientSide() && source.getEntity() instanceof ServerPlayer attacker) {
            // Unkillable by players: backs away and complains.
            Vec3 away = this.position().subtract(attacker.position());
            Vec3 horiz = new Vec3(away.x, 0.0, away.z);
            if (horiz.lengthSqr() > 1.0E-4) {
                Vec3 push = horiz.normalize().scale(0.45);
                this.setDeltaMovement(push.x, 0.15, push.z);
                this.hasImpulse = true;
            }
            long now = this.level().getGameTime();
            if (now - lastComplainTick >= StoryRules.MENTOR_COMPLAIN_COOLDOWN_TICKS) {
                lastComplainTick = now;
                this.level().playSound(null, this.getX(), this.getY() + 1.5, this.getZ(),
                        SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.9F, 0.85F);
                // TODO(claude-text): polish Ysolde's player-attack complaint line.
                attacker.sendSystemMessage(Component.literal("Ysolde Varn: ").withStyle(ChatFormatting.GOLD)
                        .append(Component.translatable("dialogue.projectzero.mentor.complain").withStyle(ChatFormatting.WHITE)));
                com.projectzero.standing.StandingService.onHostileAttempt(
                        attacker, com.projectzero.standing.StandingService.FACTION_FRONTIER_TOWNS);
            }
            com.projectzero.npc.mind.NpcMind.recordHurt(this, attacker);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (porchPos != null) tag.putLong("PorchPos", porchPos.asLong());
        if (indoorPos != null) tag.putLong("IndoorPos", indoorPos.asLong());
        if (places.hasAny()) tag.put("Places", places.save());
        tag.put("NpcMind", npcMind().save());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("PorchPos")) porchPos = BlockPos.of(tag.getLong("PorchPos"));
        if (tag.contains("IndoorPos")) indoorPos = BlockPos.of(tag.getLong("IndoorPos"));
        if (tag.contains("Places")) {
            places = NpcPlaces.load(tag.getCompound("Places"));
        } else {
            if (porchPos != null) places.setWorkplace(porchPos);
            if (indoorPos != null) places.setHome(indoorPos);
        }
        if (tag.contains("NpcMind")) {
            this.mind = com.projectzero.npc.mind.NpcMind.load(
                    tag.getCompound("NpcMind"), getUUID(), level().getGameTime(), mindMinNerve());
        } else {
            this.mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
    }

    // ---------------------------------------------------------------- DialogueSpeaker

    @Override
    public String storyId() {
        return STORY_ID;
    }

    @Override
    public String factionId() {
        return com.projectzero.standing.StandingService.FACTION_FRONTIER_TOWNS;
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        // TODO(claude-text): polish Ysolde Varn's post-act idle greetings, hunter advice, Association gossip, and cured trainer greeting in en_us.json (dialogue.projectzero.mentor.*).
        boolean cured = StoryService.hasFlag(player, "mentor_cured");
        boolean sick = !cured && StoryService.hasFlag(player, "mentor_sick");
        var activeStep = StoryService.activeStep(player);
        boolean asleep = !cured && activeStep != null && "aftermath".equals(activeStep.id());
        boolean coughSeed = !cured && StoryService.hasFlag(player, "mentor_cough_seen");
        Component greeting = Component.translatable(
                cured ? "dialogue.projectzero.mentor.greeting_cured"
                        : (asleep ? "dialogue.projectzero.mentor.greeting_asleep"
                        : (sick ? "dialogue.projectzero.mentor.greeting_sick"
                        : (coughSeed ? "dialogue.projectzero.mentor.greeting_post_act1"
                        : "dialogue.projectzero.mentor.greeting"))));
        List<DialogueOption> options = new java.util.ArrayList<>();
        if (cured) {
            options.add(new DialogueOption("start_drill",
                    Component.translatable("dialogue.projectzero.mentor.opt.drill"), OptionKind.ACTION));
        }
        options.add(new DialogueOption("advice", Component.translatable("dialogue.projectzero.mentor.opt.advice"), OptionKind.TALK));
        options.add(new DialogueOption("gossip", Component.translatable("dialogue.projectzero.mentor.opt.gossip"), OptionKind.TALK));
        options.add(new DialogueOption("leave", Component.translatable("dialogue.projectzero.mentor.opt.leave"), OptionKind.LEAVE));
        return new DialogueView(
                this.getId(),
                Component.translatable("entity.projectzero.mentor"),
                Component.translatable(cured ? "dialogue.projectzero.mentor.title_trainer" : "dialogue.projectzero.mentor.title"),
                greeting,
                List.copyOf(options));
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        if ("leave".equals(optionId)) return null;
        if ("start_drill".equals(optionId) && MentorDrillService.isUnlocked(player)) {
            if (MentorDrillService.isInDrill(player)) {
                return simpleReply(player, Component.translatable("dialogue.projectzero.mentor.drill_already_active"));
            }
            if (!MentorDrillService.canDrillToday(player)) {
                return simpleReply(player, Component.translatable("dialogue.projectzero.mentor.drill_done_today"));
            }
            MentorDrillService.startDrill(player, this);
            return null;
        }

        // TODO(claude-text): polish Ysolde Varn's post-act idle greetings, hunter advice, Association gossip, and cough-seed lines in en_us.json (dialogue.projectzero.mentor.*).
        boolean coughSeed = StoryService.hasFlag(player, "mentor_cough_seen");
        int idx = IDLE_INDEX.merge(player.getUUID(), 1, Integer::sum);

        String key;
        if ("gossip".equals(optionId)) {
            int count = coughSeed ? 3 : 2;
            int pick = Math.floorMod(idx, count);
            key = pick == 2
                    ? "dialogue.projectzero.mentor.gossip_cough"
                    : "dialogue.projectzero.mentor.gossip_" + pick;
        } else {
            int count = coughSeed ? 3 : 2;
            int pick = Math.floorMod(idx, count);
            key = pick == 2
                    ? "dialogue.projectzero.mentor.advice_cough"
                    : "dialogue.projectzero.mentor.advice_" + pick;
        }

        List<DialogueOption> back = List.of(
                new DialogueOption("advice", Component.translatable("dialogue.projectzero.mentor.opt.advice"), OptionKind.TALK),
                new DialogueOption("gossip", Component.translatable("dialogue.projectzero.mentor.opt.gossip"), OptionKind.TALK),
                new DialogueOption("leave", Component.translatable("dialogue.projectzero.mentor.opt.leave"), OptionKind.LEAVE)
        );
        return new DialogueView(
                this.getId(),
                Component.translatable("entity.projectzero.mentor"),
                Component.translatable("dialogue.projectzero.mentor.title"),
                Component.translatable(key),
                back);
    }

    private DialogueView simpleReply(ServerPlayer player, Component body) {
        return new DialogueView(
                this.getId(),
                Component.translatable("entity.projectzero.mentor"),
                Component.translatable("dialogue.projectzero.mentor.title_trainer"),
                body,
                List.of(new DialogueOption("leave", Component.translatable("dialogue.projectzero.mentor.opt.leave"), OptionKind.LEAVE)));
    }

    /** Day: rest on the cottage porch watching the sheds. Night: stay indoors. */
    private static final class MentorPorchGoal extends Goal {
        private final MentorEntity mentor;
        private int recheck = 0;

        MentorPorchGoal(MentorEntity mentor) {
            this.mentor = mentor;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mentor.porchPos == null && mentor.indoorPos == null) return false;
            if (recheck > 0) {
                recheck--;
                return false;
            }
            BlockPos desired = desiredSpot();
            return desired != null && mentor.blockPosition().distSqr(desired) > 4.0;
        }

        @Override
        public void start() {
            BlockPos desired = desiredSpot();
            if (desired != null) {
                mentor.getNavigation().moveTo(desired.getX() + 0.5, desired.getY(), desired.getZ() + 0.5, 0.72);
            }
            recheck = 60;
        }

        @Override
        public boolean canContinueToUse() {
            return !mentor.getNavigation().isDone();
        }

        private @Nullable BlockPos desiredSpot() {
            if (mentor.level() instanceof ServerLevel sLevel && mentor.isAnyNearbyPlayerInSickState(sLevel)) {
                return mentor.indoorPos != null ? mentor.indoorPos : mentor.porchPos;
            }
            return mentor.level().isDay()
                    ? (mentor.porchPos != null ? mentor.porchPos : mentor.indoorPos)
                    : (mentor.indoorPos != null ? mentor.indoorPos : mentor.porchPos);
        }
    }
}
