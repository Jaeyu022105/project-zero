package com.projectzero.association.npc;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.association.PlayerQuests;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.association.board.BountyEvents;
import com.projectzero.association.board.BountyRules;
import com.projectzero.association.board.BountySlipItem;
import com.projectzero.association.shop.AssociationShopRegistry;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTradePacket;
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
import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.npc.schedule.TavernGossipService;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hunter Association staff NPC (Receptionist, Quest Clerk, Appraiser, Lounge Hunter).
 * Stands at its saved home post, cannot be pushed or harmed in survival, never despawns,
 * and talks to players through the server-driven {@link DialogueSpeaker} framework.
 */
public class AssociationStaffEntity extends PathfinderMob implements DialogueSpeaker, ScheduledNpc, com.projectzero.npc.anim.AnimatedNpc, com.projectzero.npc.mind.NpcMind.Holder {
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(AssociationStaffEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_NIGHT_CLERK =
            SynchedEntityData.defineId(AssociationStaffEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(AssociationStaffEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(AssociationStaffEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(AssociationStaffEntity.class, EntityDataSerializers.STRING);

    private static final Map<UUID, Integer> LAST_RUMOR = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_ADVICE = new ConcurrentHashMap<>();

    private final StaffRole role;
    /** Size of the hall this person works in (2 to 4 for the bigger ones); sets their stock, range and pay. */
    private int hallTier = 1;
    private @Nullable BlockPos homePos;
    private float homeYaw;
    private String staffName = "";
    private NpcPlaces schedulePlaces = new NpcPlaces();
    private ScheduleBlock currentBlock = ScheduleBlock.WORK;
    private NpcActivity currentActivity = NpcActivity.STAND_COUNTER;
    private @Nullable com.projectzero.npc.mind.NpcMind mind;

    @Override
    public com.projectzero.npc.mind.NpcMind npcMind() {
        if (mind == null) {
            mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
        return mind;
    }

    public AssociationStaffEntity(EntityType<? extends PathfinderMob> type, Level level, StaffRole role) {
        super(type, level);
        this.role = role;
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                // Towns are ~200 blocks across: with the default 16 a walk home was a string of short partial paths
                // that ended against walls (owner playtest 2026-12-13).
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public static void clearServerCaches() {
        LAST_RUMOR.clear();
        LAST_ADVICE.clear();
    }

    public StaffRole role() {
        return role;
    }

    public int hallTier() {
        return role.bigHall() ? Math.max(2, hallTier) : hallTier;
    }

    public void setHallTier(int tier) {
        hallTier = Math.max(1, Math.min(4, tier));
    }

    /** The shop list this person trades from, or null when they don't trade. */
    public @Nullable String shopId() {
        return switch (role) {
            case APPRAISER -> AssociationShopRegistry.FRONTIER_SUPPLIES;
            case STOREKEEPER -> com.projectzero.association.hall.MaterialExchange.STORE + hallTier();
            case EXCHANGE_CLERK -> com.projectzero.association.hall.MaterialExchange.SHOP + hallTier();
            default -> null;
        };
    }

    public int variant() {
        return entityData.get(DATA_VARIANT);
    }

    public void setVariant(int variant) {
        entityData.set(DATA_VARIANT, Math.floorMod(variant, 3));
    }

    public boolean isNightClerk() {
        return entityData.get(DATA_NIGHT_CLERK);
    }

    public void setNightClerk(boolean nightClerk) {
        entityData.set(DATA_NIGHT_CLERK, nightClerk);
    }

    public void assignSchedulePlaces(NpcPlaces places) {
        this.schedulePlaces = places != null ? places.copy() : new NpcPlaces();
        if (this.schedulePlaces.workplace() != null) {
            this.homePos = this.schedulePlaces.workplace();
            this.homeYaw = this.schedulePlaces.workYaw();
        }
    }

    @Override
    public NpcPlaces npcPlaces() {
        if (!schedulePlaces.hasAny() && homePos != null) {
            schedulePlaces.setWorkplace(homePos);
            schedulePlaces.setHome(homePos);
            schedulePlaces.setLeisureSpot(homePos);
            schedulePlaces.setWorkYaw(homeYaw);
        }
        return schedulePlaces;
    }

    @Override
    public NpcSchedule npcSchedule() {
        return isNightClerk() ? NpcSchedule.ASSOCIATION_NIGHT_CLERK : NpcSchedule.ASSOCIATION_DAY_STAFF;
    }

    @Override
    public String scheduleRoleLabel() {
        return isNightClerk() ? "Night Clerk" : role.displayName;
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

    /** True when the staff member is on-duty behind their Association desk (or has no town schedule). */
    public boolean isOnDuty() {
        if (!schedulePlaces.hasAny() || schedulePlaces.townId().isEmpty()) return true;
        return npcSchedule().blockAt(level().getDayTime()) == ScheduleBlock.WORK;
    }

    public void setHomePost(BlockPos pos, float yaw) {
        this.homePos = pos.immutable();
        this.homeYaw = yaw;
        this.schedulePlaces.setWorkplace(pos);
        this.schedulePlaces.setWorkYaw(yaw);
    }

    public @Nullable BlockPos homePos() {
        return homePos;
    }

    public String staffName() {
        if (staffName.isEmpty()) {
            staffName = AssociationNpcNames.pick(role, random);
            setCustomName(Component.literal(staffName));
            setCustomNameVisible(false);
        }
        return staffName;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_NIGHT_CLERK, false);
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new com.projectzero.npc.mind.MindGoal<>(this));
        this.goalSelector.addGoal(3, new NpcScheduleGoal<>(this));
        this.goalSelector.addGoal(4, new com.projectzero.npc.moments.NpcMomentGoal<>(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            com.projectzero.npc.anim.NpcAnimController.serverTick(this);
            if ((this.tickCount + this.getId()) % 20 == 0) {
                com.projectzero.npc.schedule.NpcFooting.unstickIfInWall(this);
            }
        }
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
        return com.projectzero.npc.anim.NpcWalkStyle.BRISK;
    }

    @Override
    public String npcRoleTag() {
        return role.name().toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public boolean canStartLifeMoment() {
        return role == StaffRole.LOUNGE_HUNTER || currentBlock == ScheduleBlock.LEISURE || currentBlock == ScheduleBlock.WANDER;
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

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        setPersistenceRequired();
        if (homePos == null) {
            homePos = blockPosition().immutable();
            homeYaw = getYRot();
        }
        if (role == StaffRole.LOUNGE_HUNTER && reason == MobSpawnType.SPAWN_EGG) {
            setVariant(random.nextInt(3));
        }
        staffName();
        return out;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
        // Staff stand firmly at their posts.
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() instanceof Player p && p.getAbilities().instabuild) {
            return super.hurt(source, amount);
        }
        if (!level().isClientSide() && source.getEntity() instanceof ServerPlayer attacker) {
            com.projectzero.standing.StandingService.onHostileAttempt(
                    attacker, com.projectzero.standing.StandingService.FACTION_ASSOCIATION);
            com.projectzero.npc.mind.NpcMind.recordHurt(this, attacker);
            com.projectzero.npc.anim.NpcAnimController.onNpcHurt(this);
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

        if (!DialogueService.open(this, sp)) {
            // Fallback only if the dialogue screen cannot open (e.g. out of range).
            DialogueView fallback = open(sp);
            if (fallback != null) {
                say(sp, fallback.line());
            }
        }
        return InteractionResult.CONSUME;
    }

    /** Chat fallback used only when a dialogue screen is not open. */
    public void say(ServerPlayer player, Component line) {
        Component prefix = Component.literal("<" + role.displayName + " · " + staffName() + "> ")
                .withStyle(ChatFormatting.AQUA);
        player.sendSystemMessage(prefix.copy().append(line.copy().withStyle(ChatFormatting.WHITE)));
    }

    // ---- DialogueSpeaker implementation ----

    @Override
    public String factionId() {
        return com.projectzero.standing.StandingService.FACTION_ASSOCIATION;
    }

    @Override
    public @Nullable String storyId() {
        return "association_" + role.name().toLowerCase(java.util.Locale.ROOT);
    }

    public DialogueView view(Component line, List<DialogueOption> options) {
        return new DialogueView(
                getId(),
                Component.literal(staffName()),
                Component.literal(isNightClerk() ? "Night Clerk" : role.displayName),
                line,
                options
        );
    }

    public static DialogueOption opt(String id, String langKey, OptionKind kind, Object... args) {
        return new DialogueOption(id, Component.translatable(langKey, args), kind);
    }

    public List<DialogueOption> backAndBye() {
        return List.of(
                opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK),
                opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)
        );
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        if (isNightClerk()) {
            return openNightClerk(player);
        }
        if (role != StaffRole.LOUNGE_HUNTER && !isOnDuty()) {
            return openOffDuty(player);
        }
        return switch (role) {
            case RECEPTIONIST -> openReceptionist(player);
            case QUEST_CLERK -> openQuestClerk(player);
            case APPRAISER -> openAppraiser(player);
            case LOUNGE_HUNTER -> openLoungeHunter(player);
            default -> com.projectzero.association.hall.HallServices.open(player, this);
        };
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        if ("bye".equals(optionId)) return null;
        if ("back".equals(optionId)) return open(player);
        if ("offduty_gossip".equals(optionId)) {
            return view(TavernGossipService.pickGossip(player, this), List.of(
                    opt("offduty_gossip", "dialogue.projectzero.townsfolk.choice.gossip", OptionKind.TALK),
                    opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)
            ));
        }
        if (isNightClerk()) {
            return chooseNightClerk(player, optionId);
        }
        if (role != StaffRole.LOUNGE_HUNTER && !isOnDuty()) {
            return null;
        }
        return switch (role) {
            case RECEPTIONIST -> chooseReceptionist(player, optionId);
            case QUEST_CLERK -> chooseQuestClerk(player, optionId);
            case APPRAISER -> chooseAppraiser(player, optionId);
            case LOUNGE_HUNTER -> chooseLoungeHunter(player, optionId);
            default -> com.projectzero.association.hall.HallServices.choose(player, this, optionId);
        };
    }

    private DialogueView openOffDuty(ServerPlayer player) {
        return view(
                Component.translatable("dialogue.projectzero.association.off_duty", role.displayName),
                List.of(
                        opt("offduty_gossip", "dialogue.projectzero.townsfolk.choice.gossip", OptionKind.TALK),
                        opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)
                )
        );
    }

    /** Night Clerk keeps the reception counter outside business hours: registration & bounty hand-in only, no shop. */
    private DialogueView openNightClerk(ServerPlayer player) {
        if (!isOnDuty()) {
            return view(
                    Component.translatable("dialogue.projectzero.association.night_clerk.day_rest"),
                    List.of(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE))
            );
        }
        List<DialogueOption> opts = new ArrayList<>();
        if (!AssociationService.registered(player)) {
            opts.add(opt("register", "dialogue.projectzero.association.receptionist.choice.register", OptionKind.ACTION));
        } else {
            opts.add(opt("night_bounty_turnin", "dialogue.projectzero.association.night_clerk.choice.turnin", OptionKind.ACTION));
        }
        opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
        return view(Component.translatable("dialogue.projectzero.association.night_clerk.greeting"), opts);
    }

    private @Nullable DialogueView chooseNightClerk(ServerPlayer player, String optionId) {
        if ("register".equals(optionId)) {
            return chooseReceptionist(player, "register");
        }
        if ("night_bounty_turnin".equals(optionId)) {
            String activeId = PlayerQuests.active(player);
            QuestTemplate activeQ = activeId.isEmpty() ? null : QuestService.byId(activeId);
            boolean activeComplete = activeQ != null && PlayerQuests.complete(player);
            boolean legacyComplete = activeComplete && !PlayerQuests.fromSlip(player);
            ItemStack activeStamped = activeQ == null ? ItemStack.EMPTY : findOwnedStampedSlip(player, activeQ.id());
            if (legacyComplete || (activeComplete && !activeStamped.isEmpty())) {
                return chooseQuestClerk(player, "turn_in");
            }
            return view(Component.translatable("dialogue.projectzero.association.night_clerk.no_bounties"), backAndBye());
        }
        return null;
    }

    // ---- Receptionist ----

    private DialogueView openReceptionist(ServerPlayer player) {
        boolean needsGuide = !com.projectzero.guide.GuideService.hasBook(player);
        if (!AssociationService.registered(player)) {
            List<DialogueOption> opts = new ArrayList<>();
            opts.add(opt("register", "dialogue.projectzero.association.receptionist.choice.register", OptionKind.ACTION));
            opts.add(opt("about", "dialogue.projectzero.association.receptionist.choice.about", OptionKind.TALK));
            if (needsGuide) {
                opts.add(opt("reissue_guide", "dialogue.projectzero.association.receptionist.choice.reissue_guide", OptionKind.ACTION));
            }
            opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
            return view(
                    Component.translatable("dialogue.projectzero.association.receptionist.greet_unregistered"),
                    opts
            );
        }
        if (!AssociationService.hasLicense(player)) {
            List<DialogueOption> opts = new ArrayList<>();
            opts.add(opt("lost_license", "dialogue.projectzero.association.receptionist.choice.lost_license",
                    OptionKind.ACTION, AssociationRules.LICENSE_REISSUE_FEE));
            if (needsGuide) {
                opts.add(opt("reissue_guide", "dialogue.projectzero.association.receptionist.choice.reissue_guide", OptionKind.ACTION));
            }
            opts.add(opt("rank", "dialogue.projectzero.association.receptionist.choice.rank", OptionKind.TALK));
            opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
            return view(
                    Component.translatable("dialogue.projectzero.association.receptionist.greet_no_license"),
                    opts
            );
        }
        HunterRank rank = AssociationService.rank(player);
        List<DialogueOption> opts = new ArrayList<>();
        opts.add(opt("proving_gate", "dialogue.projectzero.association.receptionist.choice.proving_gate", OptionKind.ACTION));
        opts.add(opt("guild", "dialogue.projectzero.association.receptionist.choice.guild", OptionKind.ACTION));
        if (needsGuide) {
            opts.add(opt("reissue_guide", "dialogue.projectzero.association.receptionist.choice.reissue_guide", OptionKind.ACTION));
        }
        opts.add(opt("rank", "dialogue.projectzero.association.receptionist.choice.rank", OptionKind.TALK));
        opts.add(opt("bounties", "dialogue.projectzero.association.receptionist.choice.bounties", OptionKind.TALK));
        opts.add(opt("appraiser", "dialogue.projectzero.association.receptionist.choice.appraiser", OptionKind.TALK));
        opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
        return view(
                Component.translatable("dialogue.projectzero.association.receptionist.greet_registered", rank.name()),
                opts
        );
    }

    private @Nullable DialogueView chooseReceptionist(ServerPlayer player, String optionId) {
        return switch (optionId) {
            case "register" -> {
                if (!AssociationService.registered(player)) {
                    AssociationService.register(player);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                            SoundSource.PLAYERS, 0.7F, 1.15F);
                }
                yield view(
                        Component.translatable("dialogue.projectzero.association.receptionist.register",
                                player.getGameProfile().getName(), AssociationService.rank(player).name()),
                        backAndBye()
                );
            }
            case "about" -> view(
                    Component.translatable("dialogue.projectzero.association.receptionist.about"),
                    backAndBye()
            );
            case "reissue_guide" -> {
                com.projectzero.guide.GuideService.giveBookIfMissing(player, true);
                yield view(
                        Component.translatable("guide.projectzero.notice.reissued"),
                        backAndBye()
                );
            }
            case "lost_license" -> view(
                    Component.translatable("dialogue.projectzero.association.receptionist.confirm_reissue",
                            AssociationRules.LICENSE_REISSUE_FEE),
                    List.of(
                            opt("confirm_reissue", "dialogue.projectzero.association.receptionist.choice.pay_reissue",
                                    OptionKind.ACTION, AssociationRules.LICENSE_REISSUE_FEE),
                            opt("back", "dialogue.projectzero.choice.never_mind", OptionKind.TALK)
                    )
            );
            case "confirm_reissue" -> {
                if (AssociationService.reissue(player)) {
                    AssociationService.sync(player);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                            SoundSource.PLAYERS, 0.8F, 1.0F);
                    yield view(
                            Component.translatable("dialogue.projectzero.association.receptionist.reissued",
                                    AssociationRules.LICENSE_REISSUE_FEE),
                            backAndBye()
                    );
                }
                yield view(
                        Component.translatable("dialogue.projectzero.association.receptionist.no_funds",
                                AssociationRules.LICENSE_REISSUE_FEE),
                        backAndBye()
                );
            }
            case "rank" -> {
                HunterRank rank = AssociationService.rank(player);
                int nextLv = rank.nextRankLevel();
                Component line = nextLv < 0
                        ? Component.translatable("dialogue.projectzero.association.receptionist.rank_max", rank.name())
                        : Component.translatable("dialogue.projectzero.association.receptionist.rank_info",
                                rank.name(), rank.nextRank().name(), nextLv);
                yield view(line, backAndBye());
            }
            case "bounties" -> view(
                    Component.translatable("dialogue.projectzero.association.receptionist.bounties"),
                    backAndBye()
            );
            case "appraiser" -> view(
                    Component.translatable("dialogue.projectzero.association.receptionist.appraiser"),
                    backAndBye()
            );
            case "proving_gate" -> handleReceptionistProving(player);
            case "confirm_proving_gate" -> {
                String err = com.projectzero.gates.proving.ProvingGateService.openProvingGate(player, false);
                if (err != null) {
                    yield view(Component.literal(err), backAndBye());
                }
                yield view(
                        Component.translatable("dialogue.projectzero.association.receptionist.proving_opened",
                                com.projectzero.gates.proving.ProvingRules.FEE),
                        backAndBye()
                );
            }
            case "guild" -> handleReceptionistGuild(player);
            case "guild_directory" -> {
                com.projectzero.guilds.GuildService.openDirectory(player);
                yield null;
            }
            case "found_guild_open" -> {
                String err = com.projectzero.guilds.GuildService.validateFoundingPrerequisites(player);
                if (err != null) {
                    yield view(Component.literal(err), backAndBye());
                }
                ModNetwork.sendToPlayer(player, new com.projectzero.network.OpenFoundGuildPacket(
                        com.projectzero.guilds.GuildRules.FOUNDING_FEE));
                yield null;
            }
            case "buy_charter" -> {
                var g = com.projectzero.guilds.GuildService.guildOf(player);
                if (g == null) yield view(Component.literal("You need a guild first."), backAndBye());
                var mem = g.member(player.getUUID());
                if (mem == null || (mem.rank() != com.projectzero.guilds.GuildRank.GUILD_MASTER
                        && mem.rank() != com.projectzero.guilds.GuildRank.VICE_MASTER)) {
                    yield view(Component.literal("Only the Guild Master or Vice-Master can buy a Guild Hall Charter."), backAndBye());
                }
                if (!com.projectzero.economy.WalletService.charge(player, com.projectzero.guilds.GuildRules.CHARTER_FEE)) {
                    yield view(Component.literal("A Guild Hall Charter costs "
                            + com.projectzero.guilds.GuildRules.CHARTER_FEE + " Marks."), backAndBye());
                }
                ItemStack charter = new ItemStack(ModItems.GUILD_HALL_CHARTER.get());
                if (!player.getInventory().add(charter)) player.drop(charter, false);
                yield view(Component.literal("Issued a Guild Hall Charter. Use it on open ground outside town to claim your hall."), backAndBye());
            }
            case "buy_guild_chest" -> {
                var g = com.projectzero.guilds.GuildService.guildOf(player);
                if (g == null) yield view(Component.literal("You need a guild first."), backAndBye());
                if (!com.projectzero.economy.WalletService.charge(player, com.projectzero.guilds.GuildRules.GUILD_CHEST_FEE)) {
                    yield view(Component.literal("A Guild Chest costs "
                            + com.projectzero.guilds.GuildRules.GUILD_CHEST_FEE + " Marks."), backAndBye());
                }
                ItemStack chest = new ItemStack(ModItems.GUILD_CHEST.get());
                if (!player.getInventory().add(chest)) player.drop(chest, false);
                yield view(Component.literal("Issued a Guild Chest linked to [" + g.tag() + "] " + g.name() + "."), backAndBye());
            }
            default -> null;
        };
    }

    private DialogueView handleReceptionistProving(ServerPlayer player) {
        String err = com.projectzero.gates.proving.ProvingGateService.validateRequest(player);
        if (err != null) {
            return view(Component.translatable("dialogue.projectzero.association.receptionist.proving_blocked",
                    com.projectzero.gates.proving.ProvingRules.FEE, err), backAndBye());
        }
        return view(
                Component.translatable("story.projectzero.step.the_proving.receptionist"),
                List.of(
                        opt("confirm_proving_gate", "dialogue.projectzero.association.receptionist.choice.confirm_proving",
                                OptionKind.ACTION, com.projectzero.gates.proving.ProvingRules.FEE),
                        opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK),
                        opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)
                )
        );
    }

    private DialogueView handleReceptionistGuild(ServerPlayer player) {
        var guild = com.projectzero.guilds.GuildService.guildOf(player);
        if (guild == null) {
            String err = com.projectzero.guilds.GuildService.validateFoundingPrerequisites(player);
            List<DialogueOption> opts = new ArrayList<>();
            opts.add(opt("guild_directory", "dialogue.projectzero.association.receptionist.choice.guild_directory", OptionKind.ACTION));
            if (err == null) {
                opts.add(opt("found_guild_open", "dialogue.projectzero.association.receptionist.choice.found_guild", OptionKind.ACTION));
            }
            opts.add(opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK));
            opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
            Component line = err != null
                    ? Component.translatable("dialogue.projectzero.association.receptionist.guild_requirements",
                            com.projectzero.guilds.GuildRules.FOUNDING_FEE, err)
                    : Component.translatable("dialogue.projectzero.association.receptionist.guild_ready",
                            com.projectzero.guilds.GuildRules.FOUNDING_FEE);
            return view(line, opts);
        }
        List<DialogueOption> opts = new ArrayList<>();
        opts.add(opt("guild_directory", "dialogue.projectzero.association.receptionist.choice.guild_directory", OptionKind.ACTION));
        if (!guild.isNpcGuild()) {
            opts.add(opt("buy_charter", "dialogue.projectzero.association.receptionist.choice.buy_charter",
                    OptionKind.ACTION, com.projectzero.guilds.GuildRules.CHARTER_FEE));
            opts.add(opt("buy_guild_chest", "dialogue.projectzero.association.receptionist.choice.buy_guild_chest",
                    OptionKind.ACTION, com.projectzero.guilds.GuildRules.GUILD_CHEST_FEE));
        }
        opts.add(opt("back", "dialogue.projectzero.choice.back", OptionKind.TALK));
        opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));
        return view(Component.translatable("dialogue.projectzero.association.receptionist.guild_member",
                        guild.tag(), guild.name(), guild.level()), opts);
    }

    // ---- Quest Clerk ----

    private DialogueView openQuestClerk(ServerPlayer player) {
        String activeId = PlayerQuests.active(player);
        QuestTemplate activeQ = activeId.isEmpty() ? null : QuestService.byId(activeId);
        boolean activeComplete = activeQ != null && PlayerQuests.complete(player);
        boolean legacyComplete = activeComplete && !PlayerQuests.fromSlip(player);

        ItemStack unstamped = findUnstampedSlip(player);
        ItemStack activeStamped = activeQ == null ? ItemStack.EMPTY : findOwnedStampedSlip(player, activeQ.id());

        boolean canTurnIn = legacyComplete || (activeComplete && !activeStamped.isEmpty());
        boolean canDeliver = !activeComplete && activeQ != null
                && activeQ.type() == QuestTemplate.Type.DELIVER
                && !activeStamped.isEmpty();
        boolean hasUnstamped = !unstamped.isEmpty();

        List<DialogueOption> opts = new ArrayList<>();
        if (canTurnIn) {
            opts.add(opt("turn_in", "dialogue.projectzero.association.clerk.choice.turn_in", OptionKind.ACTION));
        }
        if (canDeliver) {
            opts.add(opt("deliver", "dialogue.projectzero.association.clerk.choice.deliver", OptionKind.ACTION));
        }
        if (hasUnstamped) {
            opts.add(opt("stamp", "dialogue.projectzero.association.clerk.choice.stamp", OptionKind.ACTION));
        }
        if (activeQ != null) {
            opts.add(opt("progress", "dialogue.projectzero.association.clerk.choice.progress", OptionKind.TALK));
            opts.add(opt("abandon", "dialogue.projectzero.association.clerk.choice.abandon", OptionKind.ACTION));
        }
        if (opts.size() < 5) {
            opts.add(opt("how_bounties", "dialogue.projectzero.association.clerk.choice.how_bounties", OptionKind.TALK));
        }
        opts.add(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE));

        Component greeting;
        if (canTurnIn) {
            greeting = Component.translatable("dialogue.projectzero.association.clerk.greet_complete");
        } else if (hasUnstamped && activeQ == null) {
            greeting = Component.translatable("dialogue.projectzero.association.clerk.greet_unstamped");
        } else if (activeQ != null) {
            greeting = Component.translatable("dialogue.projectzero.association.clerk.greet_active");
        } else {
            greeting = Component.translatable("dialogue.projectzero.association.clerk.greet_idle");
        }
        return view(greeting, opts);
    }

    private @Nullable DialogueView chooseQuestClerk(ServerPlayer player, String optionId) {
        return switch (optionId) {
            case "stamp" -> handleClerkStamp(player);
            case "turn_in" -> handleClerkTurnIn(player);
            case "deliver" -> handleClerkDeliver(player);
            case "progress" -> {
                String activeId = PlayerQuests.active(player);
                QuestTemplate q = activeId.isEmpty() ? null : QuestService.byId(activeId);
                if (q == null) {
                    yield view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
                }
                yield view(
                        Component.translatable("dialogue.projectzero.association.clerk.progress",
                                PlayerQuests.progress(player), q.count(), BountyRules.formatSummary(q)),
                        backAndBye()
                );
            }
            case "abandon" -> view(
                    Component.translatable("dialogue.projectzero.association.clerk.confirm_abandon"),
                    List.of(
                            opt("confirm_abandon", "dialogue.projectzero.association.clerk.choice.confirm_abandon", OptionKind.ACTION),
                            opt("back", "dialogue.projectzero.choice.never_mind", OptionKind.TALK)
                    )
            );
            case "confirm_abandon" -> {
                String activeId = PlayerQuests.active(player);
                if (!activeId.isEmpty()) {
                    PlayerQuests.clear(player);
                    BountyEvents.removeStampedSlips(player, activeId);
                    QuestService.syncObjective(player);
                }
                yield view(Component.translatable("dialogue.projectzero.association.clerk.abandoned"), backAndBye());
            }
            case "how_bounties" -> view(
                    Component.translatable("dialogue.projectzero.association.clerk.how_bounties"),
                    backAndBye()
            );
            default -> null;
        };
    }

    private DialogueView handleClerkStamp(ServerPlayer player) {
        ItemStack slip = findUnstampedSlip(player);
        if (slip.isEmpty()) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
        }
        String questId = BountySlipItem.questId(slip);
        QuestTemplate q = questId == null ? null : QuestService.byId(questId);
        if (q == null) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
        }
        if (!AssociationService.registered(player) || !AssociationService.hasLicense(player)) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.need_license"), backAndBye());
        }
        if (!PlayerQuests.active(player).isEmpty()) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.already_active"), backAndBye());
        }
        if (AssociationService.rank(player).ordinal() < q.minimumRank().ordinal()) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.rank_too_low",
                    q.minimumRank().name()), backAndBye());
        }
        if (q.minStanding() != null && !q.minStanding().isMet(player)) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.standing_too_low",
                    q.minStanding().minBand().displayName()), backAndBye());
        }
        if (q.requiredFlag() != null && !com.projectzero.story.PlayerStory.get(player).hasFlag(q.requiredFlag())) {
            return view(Component.literal("That contract isn't open to you yet."), backAndBye());
        }
        // TODO: party sharing of stamped bounties once a party system exists (§16c).
        BountySlipItem.stamp(slip, player);
        PlayerQuests.startFromSlip(player, q.id());
        QuestService.begin(player, q, this);
        com.projectzero.npc.anim.NpcAnimController.onBountyStamped(this);
        // TODO(claude-art): dedicated wax-stamp sound effect.
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER,
                SoundSource.PLAYERS, 0.9F, 1.1F);
        return view(Component.translatable("dialogue.projectzero.association.clerk.stamped",
                BountyRules.formatSummary(q)), backAndBye());
    }

    private DialogueView handleClerkTurnIn(ServerPlayer player) {
        String activeId = PlayerQuests.active(player);
        QuestTemplate q = activeId.isEmpty() ? null : QuestService.byId(activeId);
        if (q == null || !PlayerQuests.complete(player)) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
        }
        boolean legacy = !PlayerQuests.fromSlip(player);
        ItemStack slip = legacy ? ItemStack.EMPTY : findOwnedStampedSlip(player, q.id());
        if (!legacy && slip.isEmpty()) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
        }
        if (QuestService.turnIn(player)) {
            if (!slip.isEmpty()) slip.shrink(1);
            BountyEvents.removeStampedSlips(player, q.id());
            com.projectzero.npc.mind.NpcMind.recordHelped(this, player, 1.3F);
            // Word of a completed bounty reaches colleagues in the same hall / town square.
            for (AssociationStaffEntity colleague : level().getEntitiesOfClass(AssociationStaffEntity.class,
                    getBoundingBox().inflate(32.0), e -> e != this && e.isAlive())) {
                com.projectzero.npc.mind.NpcMind.recordHelped(colleague, player, 1.0F);
            }
            for (com.projectzero.worldgen.town.TownsfolkEntity folk : level().getEntitiesOfClass(
                    com.projectzero.worldgen.town.TownsfolkEntity.class, getBoundingBox().inflate(32.0),
                    e -> e.isAlive())) {
                com.projectzero.npc.mind.NpcMind.recordHelped(folk, player, 0.8F);
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.85F, 1.1F);
            return view(Component.translatable("dialogue.projectzero.association.clerk.turn_in",
                    q.rewardMarks(), q.rewardXp()), backAndBye());
        }
        return view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
    }

    private DialogueView handleClerkDeliver(ServerPlayer player) {
        String activeId = PlayerQuests.active(player);
        QuestTemplate q = activeId.isEmpty() ? null : QuestService.byId(activeId);
        if (q == null || q.type() != QuestTemplate.Type.DELIVER) {
            return view(Component.translatable("dialogue.projectzero.association.clerk.no_slip"), backAndBye());
        }
        if (QuestService.deliver(player)) {
            return view(
                    Component.translatable("dialogue.projectzero.association.clerk.delivered"),
                    List.of(
                            opt("turn_in", "dialogue.projectzero.association.clerk.choice.turn_in", OptionKind.ACTION),
                            opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)
                    )
            );
        }
        return view(Component.translatable("dialogue.projectzero.association.clerk.deliver_missing",
                BountyRules.formatSummary(q)), backAndBye());
    }

    private static ItemStack findUnstampedSlip(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.is(ModItems.BOUNTY_SLIP.get()) && !BountySlipItem.isStamped(main)) return main;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.BOUNTY_SLIP.get()) && !BountySlipItem.isStamped(s)) return s;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack findOwnedStampedSlip(ServerPlayer player, String questId) {
        String uuid = player.getUUID().toString();
        ItemStack main = player.getMainHandItem();
        if (isMatchingStampedSlip(main, questId, uuid)) return main;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (isMatchingStampedSlip(s, questId, uuid)) return s;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isMatchingStampedSlip(ItemStack stack, String questId, String ownerUuid) {
        return stack.is(ModItems.BOUNTY_SLIP.get())
                && BountySlipItem.isStamped(stack)
                && questId.equals(BountySlipItem.questId(stack))
                && ownerUuid.equals(BountySlipItem.ownerUuid(stack));
    }

    // ---- Appraiser ----

    private DialogueView openAppraiser(ServerPlayer player) {
        if (!AssociationService.hasLicense(player)) {
            return view(
                    Component.translatable("dialogue.projectzero.association.appraiser.no_license"),
                    List.of(opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE))
            );
        }
        return view(
                Component.translatable("dialogue.projectzero.association.appraiser.greeting"),
                List.of(
                        opt("trade", "dialogue.projectzero.association.appraiser.choice.trade", OptionKind.TRADE),
                        opt("what_buy", "dialogue.projectzero.association.appraiser.choice.what_buy", OptionKind.TALK),
                        opt("bye", "dialogue.projectzero.choice.goodbye", OptionKind.LEAVE)
                )
        );
    }

    private @Nullable DialogueView chooseAppraiser(ServerPlayer player, String optionId) {
        return switch (optionId) {
            case "trade" -> {
                if (!AssociationService.hasLicense(player)) {
                    yield openAppraiser(player);
                }
                AssociationService.sync(player);
                String shopId = AssociationShopRegistry.FRONTIER_SUPPLIES;
                List<ShopOffer> offers = AssociationShopRegistry.offers(shopId);
                List<ShopOffer> adjusted = com.projectzero.economy.EconomyRules.adjustShopOffersForNpc(player, this,
                        com.projectzero.standing.StandingService.adjustShopOffers(
                                player, com.projectzero.standing.StandingService.FACTION_ASSOCIATION, offers));
                int[] stock = ShopStockData.remaining(player, shopId, offers);
                ModNetwork.sendToPlayer(player, new OpenTradePacket(getId(), shopId, adjusted, stock));
                yield null;
            }
            case "what_buy" -> view(
                    Component.translatable("dialogue.projectzero.association.appraiser.what_buy"),
                    backAndBye()
            );
            default -> null;
        };
    }

    // ---- Lounge Hunter ----

    private DialogueView openLoungeHunter(ServerPlayer player) {
        return loungeView(nextRumor(player));
    }

    private @Nullable DialogueView chooseLoungeHunter(ServerPlayer player, String optionId) {
        return switch (optionId) {
            case "more_news" -> loungeView(nextRumor(player));
            case "advice" -> loungeView(nextAdvice(player));
            default -> null;
        };
    }

    private DialogueView loungeView(Component line) {
        return view(
                line,
                List.of(
                        opt("more_news", "dialogue.projectzero.association.lounge.choice.more_news", OptionKind.TALK),
                        opt("advice", "dialogue.projectzero.association.lounge.choice.advice", OptionKind.TALK),
                        opt("bye", "dialogue.projectzero.association.lounge.choice.bye", OptionKind.LEAVE)
                )
        );
    }

    private Component nextRumor(ServerPlayer player) {
        int last = LAST_RUMOR.getOrDefault(player.getUUID(), -1);
        int pick = random.nextInt(AssociationNpcNames.LOUNGE_RUMOR_COUNT);
        if (pick == last) {
            pick = (pick + 1) % AssociationNpcNames.LOUNGE_RUMOR_COUNT;
        }
        LAST_RUMOR.put(player.getUUID(), pick);
        return Component.translatable("dialogue.projectzero.association.lounge.rumor_" + pick);
    }

    private Component nextAdvice(ServerPlayer player) {
        int v = Math.floorMod(variant(), 3);
        int count = AssociationNpcNames.LOUNGE_ADVICE_PER_VARIANT;
        int last = LAST_ADVICE.getOrDefault(player.getUUID(), -1);
        int pick = random.nextInt(count);
        if (pick == last) {
            pick = (pick + 1) % count;
        }
        LAST_ADVICE.put(player.getUUID(), pick);
        return Component.translatable("dialogue.projectzero.association.lounge.advice_" + v + "_" + pick);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
        tag.putInt("HallTier", hallTier);
        tag.putString("StaffName", staffName());
        tag.putBoolean("NightClerk", isNightClerk());
        tag.put("NpcMind", npcMind().save());
        if (schedulePlaces.hasAny()) {
            tag.put("Places", schedulePlaces.save());
        }
        if (homePos != null) {
            tag.putInt("HomeX", homePos.getX());
            tag.putInt("HomeY", homePos.getY());
            tag.putInt("HomeZ", homePos.getZ());
            tag.putFloat("HomeYaw", homeYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) setVariant(tag.getInt("Variant"));
        if (tag.contains("HallTier")) setHallTier(tag.getInt("HallTier"));
        if (tag.contains("NightClerk")) setNightClerk(tag.getBoolean("NightClerk"));
        if (tag.contains("Places")) schedulePlaces = NpcPlaces.load(tag.getCompound("Places"));
        if (tag.contains("StaffName")) {
            staffName = tag.getString("StaffName");
            if (!staffName.isEmpty()) {
                setCustomName(Component.literal(staffName));
                setCustomNameVisible(false);
            }
        }
        if (tag.contains("HomeX")) {
            homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
            homeYaw = tag.getFloat("HomeYaw");
        }
        if (tag.contains("NpcMind")) {
            this.mind = com.projectzero.npc.mind.NpcMind.load(
                    tag.getCompound("NpcMind"), getUUID(), level().getGameTime(), mindMinNerve());
        } else {
            this.mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
    }

    /** Walks the NPC back to its saved post if moved away. */
    private static final class ReturnToHomeGoal extends Goal {
        private final AssociationStaffEntity staff;

        ReturnToHomeGoal(AssociationStaffEntity staff) {
            this.staff = staff;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (DialogueService.isEntityTalking(staff)) return false;
            BlockPos home = staff.homePos;
            return home != null && staff.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 2.25;
        }

        @Override
        public void start() {
            BlockPos home = staff.homePos;
            if (home != null) {
                staff.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            if (DialogueService.isEntityTalking(staff)) return false;
            BlockPos home = staff.homePos;
            return home != null && !staff.getNavigation().isDone()
                    && staff.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 1.0;
        }
    }
}
