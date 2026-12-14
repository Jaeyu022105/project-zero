package com.projectzero.sect;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.registry.ModItems;
import com.projectzero.npc.dialogue.DialogueView;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * Single entity type ({@code projectzero:sect_member}) for all ten Hanging Mist Sect NPC roles.
 * Its {@link SectPostBlock} is its workplace, not a leash (§22i): it lives by {@link SectSchedule}, walking
 * to the training yard at dawn, its workplace for chores, the dining hall at midday, the meditation spot at
 * dusk and its quarters to sleep (in a bed when one is near), using the markers in {@link SectPlaces}.
 * Monks carry staffs and brooms, never tridents. It is invulnerable except when the Senior Disciple is
 * sparring, and implements both {@link DialogueSpeaker} and {@link EnemyAttackMob}.
 */
public class SectMemberEntity extends PathfinderMob implements DialogueSpeaker, EnemyAttackMob, com.projectzero.npc.anim.AnimatedNpc, com.projectzero.npc.mind.NpcMind.Holder {
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MEDITATING =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SPARRING =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(SectMemberEntity.class, EntityDataSerializers.STRING);

    /** Hook fired when a player attacks an invulnerable sect member (wired to NpcAffinity in Stage 2). */
    public static BiConsumer<ServerPlayer, SectMemberEntity> onPlayerHostileAttempt = (p, m) -> {};

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private @Nullable BlockPos workPost;
    private int routineTimer = 0;
    /** Where the current activity happens, and how long the member has been walking there. */
    private @Nullable BlockPos placeTarget;
    private @Nullable SectSchedule.Activity lastActivity;
    private int travelTicks = 0;
    private boolean arrived = false;
    private @Nullable com.projectzero.npc.mind.NpcMind mind;

    @Override
    public float mindMinNerve() { return 0.40F; }

    @Override
    public com.projectzero.npc.mind.NpcMind npcMind() {
        if (mind == null) {
            mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
        return mind;
    }

    public SectMemberEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, SectRules.SENIOR_BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, SectRules.SENIOR_BASE_ATTACK)
                .add(Attributes.ARMOR, SectRules.SENIOR_BASE_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, SectRole.OUTER_DISCIPLE.ordinal());
        builder.define(DATA_MEDITATING, false);
        builder.define(DATA_SPARRING, false);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
    }

    public SectRole role() {
        return SectRole.byOrdinal(this.entityData.get(DATA_ROLE));
    }

    public void setRole(SectRole role) {
        SectRole safe = role != null ? role : SectRole.OUTER_DISCIPLE;
        this.entityData.set(DATA_ROLE, safe.ordinal());
        this.setCustomName(Component.translatable(safe.titleKey()));
        this.setCustomNameVisible(false);
        equipRoleGear(safe);
    }

    private void equipRoleGear(SectRole r) {
        equipFor(r, SectSchedule.current(this.level().getDayTime()));
    }

    /** Staffs for the fighting roles, a training staff or a broom for disciples by task, nothing for the rest. */
    private void equipFor(SectRole r, SectSchedule.Activity activity) {
        ItemStack held = switch (r) {
            case SENIOR_DISCIPLE, ELDER_OF_STAFF, GATEKEEPER -> new ItemStack(ModItems.IRON_SHOD_STAFF.get());
            case OUTER_DISCIPLE -> activity == SectSchedule.Activity.CHORES
                    ? new ItemStack(ModItems.BROOM.get()) : new ItemStack(ModItems.TRAINING_STAFF.get());
            default -> ItemStack.EMPTY;
        };
        if ((activity == SectSchedule.Activity.SLEEP || activity == SectSchedule.Activity.MEAL)
                && r != SectRole.GATEKEEPER && !isSparring()) {
            held = ItemStack.EMPTY;
        }
        if (!ItemStack.isSameItem(held, this.getMainHandItem())) {
            this.setItemSlot(EquipmentSlot.MAINHAND, held);
        }
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public @Nullable BlockPos workPost() {
        return workPost;
    }

    public void setWorkPost(@Nullable BlockPos pos) {
        this.workPost = pos == null ? null : pos.immutable();
        this.placeTarget = null;
        this.lastActivity = null;
    }

    public boolean isMeditating() {
        return this.entityData.get(DATA_MEDITATING);
    }

    public boolean isSparring() {
        return this.entityData.get(DATA_SPARRING);
    }

    public void setSparring(boolean sparring) {
        this.entityData.set(DATA_SPARRING, sparring);
        if (!sparring) {
            this.setTarget(null);
            this.attackController.reset();
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EnemyApproachGoal(this, attackController, 1.05, 2.8, 0.45F) {
            @Override
            public boolean canUse() {
                return isSparring() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isSparring() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(2, new com.projectzero.npc.mind.MindGoal<>(this));
        this.goalSelector.addGoal(3, new com.projectzero.npc.moments.NpcMomentGoal<>(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                if (isSparring() || isMeditating() || DialogueService.isEntityTalking(SectMemberEntity.this)) {
                    return false;
                }
                SectSchedule.Activity act = SectSchedule.current(level().getDayTime());
                return arrived && SectSchedule.wanderRadius(act) > 0.0 && super.canUse();
            }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        if (isSparring()) {
            this.entityData.set(DATA_MEDITATING, false);
            attackController.tick();
            if (!isForcedAnim()) {
                setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.SECT_SPAR_IDLE);
            }
            return;
        }

        com.projectzero.npc.anim.NpcAnimController.serverTick(this);

        if (DialogueService.isEntityTalking(this)) {
            this.getNavigation().stop();
            return;
        }

        SectSchedule.Activity activity = SectSchedule.current(this.level().getDayTime());
        if (activity != lastActivity) {
            startActivity(activity);
        }
        if (this.tickCount % 200 == 0 && discardIfDuplicate()) return;

        if (placeTarget != null) {
            double dist = Math.sqrt(this.distanceToSqr(placeTarget.getX() + 0.5, placeTarget.getY() + 1.0,
                    placeTarget.getZ() + 0.5));
            double wander = SectSchedule.wanderRadius(activity);
            if (!arrived && dist <= SectRules.ARRIVE_DISTANCE) {
                arrived = true;
                travelTicks = 0;
                if (wander > 0.0) this.restrictTo(placeTarget, (int) Math.ceil(wander));
                if (activity == SectSchedule.Activity.SLEEP) tryLieDown();
            } else if (arrived && wander > 0.0 && dist > wander + 4.0) {
                arrived = false;  // strayed (pushed, knocked off a bridge): walk back
                this.clearRestriction();
            }
            if (!arrived) {
                travelTicks++;
                if (this.tickCount % 20 == 0) {
                    this.getNavigation().moveTo(placeTarget.getX() + 0.5, placeTarget.getY() + 1.0,
                            placeTarget.getZ() + 0.5, 0.85);
                }
                if (travelTicks > SectRules.STUCK_TELEPORT_TICKS && !seenByPlayer()) {
                    // Long monastery walks over rope bridges can fail to path; nobody is watching, so step there.
                    this.getNavigation().stop();
                    this.teleportTo(placeTarget.getX() + 0.5, placeTarget.getY() + 1.0, placeTarget.getZ() + 0.5);
                    travelTicks = 0;
                }
            } else if (wander <= 0.0 && !this.isSleeping()) {
                this.getNavigation().stop();
            }
        } else {
            arrived = true;  // no post and no markers (spawn egg): just live where it stands
        }

        boolean seated = arrived && (activity == SectSchedule.Activity.MEDITATION
                || activity == SectSchedule.Activity.SLEEP && !this.isSleeping() && role() != SectRole.GATEKEEPER);
        this.entityData.set(DATA_MEDITATING, seated);

        if (!isForcedAnim() && !syncedAnim().isMomentPhase()
                && com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).timedRemaining <= 0) {
            if (seated) {
                setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.SECT_MEDITATE);
            } else if (activity == SectSchedule.Activity.TRAINING && arrived && trainsAtDawn(role())) {
                setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.SECT_STAFF_KATA);
                if (++routineTimer >= 35) {
                    routineTimer = 0;
                    this.swing(InteractionHand.MAIN_HAND);
                }
            } else if (activity == SectSchedule.Activity.CHORES && arrived
                    && this.getMainHandItem().is(ModItems.BROOM.get())) {
                setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.SECT_SWEEP_BROOM);
            } else if (syncedAnim() == com.projectzero.npc.anim.NpcAnimId.SECT_MEDITATE
                    || syncedAnim() == com.projectzero.npc.anim.NpcAnimId.SECT_STAFF_KATA
                    || syncedAnim() == com.projectzero.npc.anim.NpcAnimId.SECT_SWEEP_BROOM
                    || syncedAnim() == com.projectzero.npc.anim.NpcAnimId.SECT_SPAR_IDLE) {
                setSyncedAnim(com.projectzero.npc.anim.NpcAnimId.NONE);
            }
        }
    }

    // ---- AnimatedNpc ----

    @Override
    public com.projectzero.npc.anim.NpcAnimId syncedAnim() {
        return com.projectzero.npc.anim.NpcAnimId.byOrdinal(this.entityData.get(DATA_ANIM_ID));
    }

    @Override
    public int syncedAnimStartTick() { return this.entityData.get(DATA_ANIM_START); }

    @Override
    public String syncedMomentId() { return this.entityData.get(DATA_MOMENT_ID); }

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
        SectRole r = role();
        if (r == SectRole.SECT_MASTER || r == SectRole.ELDER_OF_STAFF || r == SectRole.ELDER_OF_PALM
                || r == SectRole.ELDER_OF_STEPS) {
            return com.projectzero.npc.anim.NpcWalkStyle.SLOW;
        }
        return com.projectzero.npc.anim.NpcWalkStyle.NORMAL;
    }

    @Override
    public String npcRoleTag() { return "monk"; }

    @Override
    public boolean canStartLifeMoment() {
        return !isSparring() && !isMeditating() && !this.isSleeping();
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

    private static boolean trainsAtDawn(SectRole r) {
        return r == SectRole.OUTER_DISCIPLE || r == SectRole.SENIOR_DISCIPLE
                || r == SectRole.ELDER_OF_STAFF || r == SectRole.ELDER_OF_PALM;
    }

    /** Picks where {@code activity} happens: its marker near the workplace, else the workplace itself. */
    private void startActivity(SectSchedule.Activity activity) {
        lastActivity = activity;
        if (this.isSleeping()) this.stopSleeping();
        this.clearRestriction();
        arrived = false;
        travelTicks = 0;
        BlockPos anchor = workPost != null ? workPost : this.blockPosition();
        SectRole marker = SectSchedule.placeFor(role(), activity);
        BlockPos place = null;
        if (marker != null) {
            place = SectPlaces.pick(this.level(), marker, anchor, SectRules.PLACE_SEARCH_RADIUS, this.getUUID());
            if (place == null && marker == SectRole.MEDITATION_SPOT) {
                place = SectPlaces.pick(this.level(), SectRole.STILLNESS_SEAT, anchor,
                        SectRules.PLACE_SEARCH_RADIUS, this.getUUID());
            }
        }
        placeTarget = place != null ? place : workPost;
        equipFor(role(), activity);
    }

    /** Lies down in the nearest free bed around the quarters marker; sits on the floor if there is none. */
    private void tryLieDown() {
        if (placeTarget == null) return;
        int r = SectRules.BED_SEARCH;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(placeTarget.offset(-r, -1, -r), placeTarget.offset(r, 2, r))) {
            BlockState st = this.level().getBlockState(p);
            if (st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD
                    && !st.getValue(BedBlock.OCCUPIED)) {
                double d = p.distSqr(this.blockPosition());
                if (d < bestD) {
                    bestD = d;
                    best = p.immutable();
                }
            }
        }
        if (best != null) {
            this.getNavigation().stop();
            this.startSleeping(best);
        }
    }

    private boolean seenByPlayer() {
        return this.level().getNearestPlayer(this, SectRules.UNSEEN_DISTANCE) != null;
    }

    /** Two members bound to the same post (a post that respawned one while the other was out): keep one. */
    private boolean discardIfDuplicate() {
        if (workPost == null) return false;
        double r = SectRules.PLACE_SEARCH_RADIUS + 16.0;
        for (SectMemberEntity other : this.level().getEntitiesOfClass(SectMemberEntity.class,
                this.getBoundingBox().inflate(r), m -> m != this && m.isAlive() && workPost.equals(m.workPost())
                        && m.role() == role())) {
            if (other.getUUID().compareTo(this.getUUID()) < 0) {
                if (this.isSleeping()) this.stopSleeping();
                this.discard();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (isSparring() && (role() == SectRole.SENIOR_DISCIPLE || role() == SectRole.SECT_MASTER)) {
            return super.hurt(source, amount);
        }
        if (!this.level().isClientSide() && source.getEntity() instanceof ServerPlayer player) {
            onPlayerHostileAttempt.accept(player, this);
            com.projectzero.npc.mind.NpcMind.recordHurt(this, player);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // Never despawn while its workplace post still stands; leave at unload if the post was broken.
        if (workPost == null) return false;
        return !(this.level().getBlockState(workPost).getBlock() instanceof SectPostBlock);
    }

    @Override
    protected void dropAllDeathLoot(net.minecraft.server.level.ServerLevel level, DamageSource source) {
        // Sect members never drop items.
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (isSparring()) return InteractionResult.PASS;
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
            if (this.isSleeping()) this.stopSleeping();  // woken up to talk; stays sitting up until the next activity
            DialogueService.open(this, sp);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public String factionId() {
        return com.projectzero.standing.StandingService.FACTION_HANGING_MIST;
    }

    @Override
    public @Nullable DialogueView open(ServerPlayer player) {
        return SectDialogue.open(this, player);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        return SectDialogue.choose(this, player, optionId);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("SectRole", role().id());
        if (workPost != null) {
            // Saved under the old "Home" keys so worlds from before §22i keep their members' posts.
            tag.putInt("HomeX", workPost.getX());
            tag.putInt("HomeY", workPost.getY());
            tag.putInt("HomeZ", workPost.getZ());
        }
        tag.put("NpcMind", npcMind().save());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        SectRole parsed = SectRole.byId(tag.getString("SectRole"));
        if (parsed != null) setRole(parsed);
        if (tag.contains("HomeX")) {
            workPost = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
        if (tag.contains("NpcMind")) {
            this.mind = com.projectzero.npc.mind.NpcMind.load(
                    tag.getCompound("NpcMind"), getUUID(), level().getGameTime(), mindMinNerve());
        } else {
            this.mind = com.projectzero.npc.mind.NpcMind.createFresh(getUUID(), level().getGameTime(), mindMinNerve());
        }
    }

    // ---------------------------------------------------------------- EnemyAttackMob (Senior Disciple spar)

    @Override
    public String enemyMobKey() {
        return role() == SectRole.SECT_MASTER ? "sect_master" : "sect_senior_disciple";
    }

    @Override
    public EnemyAttackController attackController() {
        return attackController;
    }

    @Override
    public String syncedAttackId() {
        return this.entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public void setSyncedAttackId(String attackId) {
        this.entityData.set(DATA_ATTACK_ID, attackId);
    }

    @Override
    public EnemyAttackPhase syncedAttackPhase() {
        return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE));
    }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) {
        this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal());
    }

    @Override
    public int syncedPhaseTick() {
        return this.entityData.get(DATA_PHASE_TICK);
    }

    @Override
    public void setSyncedPhaseTick(int tick) {
        this.entityData.set(DATA_PHASE_TICK, tick);
    }

    @Override
    public String debugLabel() {
        return role() == SectRole.SECT_MASTER ? "SectMaster" : "SeniorDisciple";
    }
}
