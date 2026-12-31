package com.projectzero.worldgen.town;

import com.projectzero.association.AssociationService;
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
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Frontier Town civilian NPC (DESIGN-DOCUMENT.md §16a, §22i).
 * Lives by {@link NpcSchedule} (home bed, job workplace, midday meal, evening tavern leisure/gossip)
 * and talks to players via {@link DialogueSpeaker}. Tavernkeeps open {@code TradeScreen} with food & drink.
 */
public class TownsfolkEntity extends PathfinderMob implements ScheduledNpc, DialogueSpeaker, com.projectzero.npc.anim.AnimatedNpc, com.projectzero.npc.mind.NpcMind.Holder {
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(TownsfolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_JOB =
            SynchedEntityData.defineId(TownsfolkEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(TownsfolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(TownsfolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(TownsfolkEntity.class, EntityDataSerializers.STRING);

    private static final String[] FRONTIER_NAMES = {
            "Bram", "Tilda", "Orrin", "Maren", "Hal", "Sera", "Wren", "Dolan", "Cora", "Fenn", "Garrick", "Nessa",
            "Alden", "Bryn", "Corin", "Daria", "Elowen", "Gideon", "Hilda", "Ivor", "Jora", "Kael", "Lina", "Milo",
            "Nora", "Oswin", "Petra", "Quin", "Rowan", "Soren", "Tamsen", "Ulric", "Vera", "Willa", "Yorick", "Zella"
    };
    private static final Map<UUID, Integer> AMBIENT_CURSOR = new ConcurrentHashMap<>();

    protected NpcPlaces places = new NpcPlaces();
    protected ScheduleBlock currentBlock = ScheduleBlock.WANDER;
    protected NpcActivity currentActivity = NpcActivity.NONE;
    private String folkName = "";
    private @Nullable com.projectzero.npc.mind.NpcMind mind;

    public TownsfolkEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                // Towns are ~200 blocks across: with the default 16 a walk home was a string of short partial paths
                // that ended against walls (owner playtest 2026-12-13).
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    public static void clearServerCaches() {
        AMBIENT_CURSOR.clear();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_JOB, TownJob.FARMER.id());
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
    }

    public int variant() {
        return this.entityData.get(DATA_VARIANT);
    }

    /** Variant flag for station staff of Tier 3+ towns: they wear the modern uniform (TownsfolkRenderer). */
    public static final int MODERN_UNIFORM = 4;

    public void setVariant(int variant) {
        // 0..2 pick the person; +MODERN_UNIFORM marks modern station staff
        this.entityData.set(DATA_VARIANT, Math.floorMod(variant, 3) + (Math.floorMod(variant, 8) >= MODERN_UNIFORM ? MODERN_UNIFORM : 0));
    }

    public boolean modernUniform() {
        return variant() >= MODERN_UNIFORM;
    }

    public TownJob job() {
        return TownJob.byId(this.entityData.get(DATA_JOB));
    }

    public void setJob(TownJob job) {
        TownJob safe = job != null ? job : TownJob.FARMER;
        this.entityData.set(DATA_JOB, safe.id());
        if (this.mind != null) {
            this.mind.enforceMinNerve(mindMinNerve());
        }
    }

    @Override
    public float mindMinNerve() {
        TownJob j = job();
        if (j == TownJob.GUARD || j == TownJob.STATION_GUARD || j == TownJob.BORDER_OFFICER) return com.projectzero.npc.mind.MindRules.GUARD_MIN_NERVE;
        if (j == TownJob.SMITH_HELPER) return com.projectzero.npc.mind.MindRules.SMITH_MIN_NERVE;
        return -1.0F;
    }

    @Override
    public com.projectzero.npc.mind.NpcMind npcMind() {
        if (mind == null) {
            mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
        return mind;
    }

    /** Picks this person out of their job's skins (TownsfolkRenderer). */
    public long skinHash() {
        return getUUID().getMostSignificantBits() ^ (getUUID().getLeastSignificantBits() >>> 7) ^ variant();
    }

    protected void nameFolk(String name) {
        folkName = name;
        setCustomName(Component.literal(name));
        setCustomNameVisible(false);
    }

    public String folkName() {
        if (folkName.isEmpty()) {
            folkName = FRONTIER_NAMES[Math.floorMod(getUUID().hashCode(), FRONTIER_NAMES.length)];
            setCustomName(Component.literal(folkName));
            setCustomNameVisible(false);
        }
        return folkName;
    }

    public void assignJobAndPlaces(TownJob job, NpcPlaces places) {
        setJob(job);
        this.places = places != null ? places.copy() : new NpcPlaces();
        folkName();
        syncWorkProp(ScheduleBlock.WORK);
    }

    /** Legacy helper kept for backward compatibility with older callers. */
    public void assignTownSpots(BlockPos plaza, BlockPos home) {
        this.places.setHome(home);
        this.places.setWorkplace(plaza);
        this.places.setLeisureSpot(plaza);
        folkName();
    }

    /** What this person holds during a part of the day. */
    protected ItemStack propFor(ScheduleBlock block) {
        return block == ScheduleBlock.WORK ? job().workProp() : ItemStack.EMPTY;
    }

    /** The shop list this person sells from, or null. */
    public @Nullable String shopId() {
        return TownServices.shopFor(job());
    }

    private void syncWorkProp(ScheduleBlock block) {
        ItemStack desired = propFor(block);
        if (!ItemStack.isSameItem(desired, getMainHandItem())) {
            setItemSlot(EquipmentSlot.MAINHAND, desired);
        }
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new com.projectzero.transport.DutyGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new com.projectzero.npc.mind.MindGoal<>(this));
        this.goalSelector.addGoal(3, new NpcScheduleGoal<>(this));
        this.goalSelector.addGoal(4, new com.projectzero.npc.moments.NpcMomentGoal<>(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            com.projectzero.npc.anim.NpcAnimController.serverTick(this);
            if ((this.tickCount + this.getId()) % 20 == 0 && !com.projectzero.transport.DutyGoal.onDuty(this)) {
                com.projectzero.npc.schedule.NpcFooting.unstickIfInWall(this);
                com.projectzero.npc.schedule.NpcFooting.watchdog(this,
                        this.resolveDestination(this.currentBlock, this.level().getDayTime()));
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
    public String npcRoleTag() {
        return job().id();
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
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
            TownJob j = job();
            if (j == TownJob.TICKET_MASTER) {
                com.projectzero.transport.TrainService.onInteractTicketMaster(sp, this);
            } else if (j == TownJob.STATION_GUARD) {
                com.projectzero.transport.TrainService.onInteractStationGuard(sp, this);
            } else if (j == TownJob.BORDER_OFFICER || j == TownJob.CHECK_IN_CLERK) {
                com.projectzero.transport.BorderControl.onInteract(sp, this);
            } else {
                DialogueService.open(this, sp);
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!this.level().isClientSide() && source.getEntity() instanceof ServerPlayer attacker) {
            com.projectzero.standing.StandingService.onHostileAttempt(
                    attacker, factionId());
            com.projectzero.npc.mind.NpcMind.recordHurt(this, attacker);
            com.projectzero.npc.anim.NpcAnimController.onNpcHurt(this);
        }
        return false;
    }

    /** Past the rule that nobody can hurt townsfolk: for the masters of the Grandmaster duels. */
    protected final boolean hurtForReal(DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ---- ScheduledNpc ----

    @Override
    public NpcPlaces npcPlaces() {
        return places;
    }

    @Override
    public NpcSchedule npcSchedule() {
        return job().schedule();
    }

    @Override
    public String scheduleRoleLabel() {
        return job().displayName();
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
        syncWorkProp(block);
    }

    @Override
    public NpcActivity resolveActivity(ScheduleBlock block, long dayTime) {
        if (block == ScheduleBlock.WORK) {
            return job().workActivity();
        }
        return npcSchedule().defaultActivityFor(block, dayTime);
    }

    // ---- DialogueSpeaker ----

    @Override
    public String factionId() {
        return com.projectzero.standing.StandingService.FACTION_FRONTIER_TOWNS;
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        TownJob j = job();
        List<DialogueOption> opts = new ArrayList<>();
        if (j == TownJob.TAVERNKEEP) {
            opts.addAll(TownServices.options(player, this));
            opts.add(new DialogueOption("gossip",
                    Component.translatable("dialogue.projectzero.townsfolk.choice.gossip"), OptionKind.TALK));
            opts.add(new DialogueOption("work",
                    Component.translatable("dialogue.projectzero.townsfolk.choice.work"), OptionKind.TALK));
            opts.add(new DialogueOption("bye",
                    Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE));
            Component greet = currentBlock == ScheduleBlock.SLEEP
                    ? Component.translatable("dialogue.projectzero.tavernkeep.closed")
                    : Component.translatable("dialogue.projectzero.tavernkeep.greeting");
            return makeView(greet, opts);
        }

        // Regular townsfolk: gossip when relaxing at the tavern, job ambient line during work.
        boolean inTavernMood = currentBlock == ScheduleBlock.LEISURE || currentBlock == ScheduleBlock.MEAL;
        Component line = inTavernMood
                ? TavernGossipService.pickGossip(player, this)
                : nextAmbientLine(player, j);
        if (currentBlock != ScheduleBlock.SLEEP) opts.addAll(TownServices.options(player, this));
        opts.add(new DialogueOption("gossip",
                Component.translatable("dialogue.projectzero.townsfolk.choice.gossip"), OptionKind.TALK));
        opts.add(new DialogueOption("work",
                Component.translatable("dialogue.projectzero.townsfolk.choice.work"), OptionKind.TALK));
        opts.add(new DialogueOption("bye",
                Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE));
        return makeView(line, opts);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        if ("bye".equals(optionId)) return null;
        if (currentBlock != ScheduleBlock.SLEEP || job() == TownJob.TAVERNKEEP) {
            if ("trade".equals(optionId) && shopId() != null) {
                TownServices.openShop(player, this);
                return null;
            }
            Component said = TownServices.perform(player, this, optionId);
            if (said != null) return makeView(said, followUpOptions(player));
        }
        if ("gossip".equals(optionId)) {
            return makeView(TavernGossipService.pickGossip(player, this), followUpOptions(player));
        }
        if ("work".equals(optionId)) {
            return makeView(nextAmbientLine(player, job()), followUpOptions(player));
        }
        return null;
    }

    private List<DialogueOption> followUpOptions(ServerPlayer player) {
        List<DialogueOption> opts = new ArrayList<>();
        opts.addAll(TownServices.options(player, this));
        opts.add(new DialogueOption("gossip",
                Component.translatable("dialogue.projectzero.townsfolk.choice.gossip"), OptionKind.TALK));
        opts.add(new DialogueOption("work",
                Component.translatable("dialogue.projectzero.townsfolk.choice.work"), OptionKind.TALK));
        opts.add(new DialogueOption("bye",
                Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE));
        return opts;
    }

    private Component nextAmbientLine(ServerPlayer player, TownJob j) {
        int idx = AMBIENT_CURSOR.merge(player.getUUID(), 1, Integer::sum);
        return Component.translatable(j.ambientLineKey(idx));
    }

    private DialogueView makeView(Component body, List<DialogueOption> options) {
        return new DialogueView(
                getId(),
                Component.literal(folkName()),
                Component.literal(job().displayName()),
                body,
                options
        );
    }

    // ---- NBT persistence ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
        tag.putString("TownJob", job().id());
        tag.putString("FolkName", folkName());
        tag.put("Places", places.save());
        tag.put("NpcMind", npcMind().save());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("TownJob")) setJob(TownJob.byId(tag.getString("TownJob")));
        if (tag.contains("NpcMind")) {
            this.mind = com.projectzero.npc.mind.NpcMind.load(
                    tag.getCompound("NpcMind"), getUUID(), level().getGameTime(), mindMinNerve());
        } else {
            this.mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
        if (tag.contains("FolkName")) {
            folkName = tag.getString("FolkName");
            if (!folkName.isEmpty()) {
                setCustomName(Component.literal(folkName));
                setCustomNameVisible(false);
            }
        }
        if (tag.contains("Places")) {
            places = NpcPlaces.load(tag.getCompound("Places"));
        } else {
            // Backward compatibility for existing saves created before §22i schedules.
            if (tag.contains("PlazaPos")) {
                BlockPos plaza = BlockPos.of(tag.getLong("PlazaPos"));
                places.setWorkplace(plaza);
                places.setLeisureSpot(plaza);
            }
            if (tag.contains("HomePos")) {
                places.setHome(BlockPos.of(tag.getLong("HomePos")));
            }
        }
    }
}
