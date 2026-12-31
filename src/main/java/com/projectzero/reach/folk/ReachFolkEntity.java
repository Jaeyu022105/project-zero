package com.projectzero.reach.folk;

import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimController;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.standing.StandingService;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Someone at their post: an airport's odd people, a plane's crew, an angel or a devil. They are put there when a player comes
 * near and are never saved, so there is always exactly one at each post. What they say is {@link ReachTalk}.
 */
public class ReachFolkEntity extends PathfinderMob implements DialogueSpeaker, AnimatedNpc {
    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(ReachFolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIM_START = SynchedEntityData.defineId(ReachFolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> MOMENT = SynchedEntityData.defineId(ReachFolkEntity.class, EntityDataSerializers.STRING);
    /** Role, look and post in one number. */
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(ReachFolkEntity.class, EntityDataSerializers.INT);

    private @Nullable BlockPos post;
    private float postYaw;
    private boolean seated;
    private long lastHit = -1000;

    public ReachFolkEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ANIM, 0);
        b.define(ANIM_START, 0);
        b.define(MOMENT, "");
        b.define(WHO, 0);
    }

    public ReachRole role() { return ReachRole.values()[Math.min(ReachRole.values().length - 1, entityData.get(WHO) & 255)]; }
    public int look() { return (entityData.get(WHO) >> 8 & 255) % role().looks; }
    public int postNumber() { return entityData.get(WHO) >> 16; }

    public void put(ReachRole role, int postNumber, BlockPos at, float yaw, boolean seated) {
        entityData.set(WHO, role.ordinal() | (postNumber & 255) << 8 | postNumber << 16);
        this.post = at.immutable();
        this.postYaw = yaw;
        this.seated = seated;
        setNoGravity(seated);
        noPhysics = seated;
        moveTo(at.getX() + 0.5, at.getY() + (seated ? 0.43 : 0), at.getZ() + 0.5, yaw, 0);
        yBodyRot = yHeadRot = yaw;
        setCustomName(name());
        setSyncedAnim(role.habit);
    }

    /** Out of the seat, to stand somewhere else. */
    public void standAt(BlockPos at, float yaw) {
        ReachRole r = role();
        put(r, postNumber(), at, yaw, false);
        setSyncedAnim(NpcAnimId.NONE);
        entityData.set(ANIM, NpcAnimId.IDLE_ARMS_CROSSED.ordinal());
    }

    public boolean seated() { return seated; }

    /** The named ones by their role, everyone else from a short list for their people. */
    Component name() {
        ReachRole r = role();
        return Component.translatable("folk.projectzero." + r.key() + (r.looks > 1 ? "." + Math.floorMod(postNumber(), 10) : ""));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new HomeGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 9F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean fireImmune() { return true; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        if (seated) {
            setDeltaMovement(0, 0, 0);
            yBodyRot = postYaw;
            return;
        }
        if (NpcAnimController.trackerOf(getUUID()).timedRemaining > 0) NpcAnimController.trackerOf(getUUID()).timedRemaining--;
        else if (getNavigation().isDone()) setSyncedAnim(role().habit.trainSeat() ? NpcAnimId.IDLE_ARMS_CROSSED : role().habit);
        else setSyncedAnim(NpcAnimId.NONE);
    }

    // ------------------------------------------------------------------ talk

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) DialogueService.open(this, sp);
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override public @Nullable DialogueView open(ServerPlayer player) { return ReachTalk.open(this, player); }
    @Override public @Nullable DialogueView choose(ServerPlayer player, String option) { return ReachTalk.choose(this, player, option); }
    @Override public boolean turnsToSpeaker() { return !seated; }
    @Override public @Nullable String factionId() { return role().realm == null ? null : role().realm.faction; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (source.getEntity() instanceof ServerPlayer p && level().getGameTime() - lastHit > 20) {
            lastHit = level().getGameTime();
            playTimedAnim(NpcAnimId.TALK_ANGRY, 30);
            if (factionId() != null) StandingService.onHostileAttempt(p, factionId());
        }
        return false;
    }

    // ------------------------------------------------------------------ AnimatedNpc

    @Override public NpcAnimId syncedAnim() { return NpcAnimId.byOrdinal(entityData.get(ANIM)); }
    @Override public int syncedAnimStartTick() { return entityData.get(ANIM_START); }
    @Override public String syncedMomentId() { return entityData.get(MOMENT); }
    @Override public String npcRoleTag() { return "reach_folk"; }
    @Override public boolean canStartLifeMoment() { return false; }
    @Override public boolean isForcedAnim() { return false; }
    @Override public void forceDebugAnim(NpcAnimId anim, int ticks) { playTimedAnim(anim, ticks); }
    @Override public void queueForcedMoment(@Nullable String id) {}
    @Override public @Nullable String pollForcedMoment() { return null; }

    @Override
    public void setSyncedAnim(NpcAnimId anim) {
        int o = anim == null ? 0 : anim.ordinal();
        if (entityData.get(ANIM) == o) return;
        entityData.set(ANIM, o);
        entityData.set(ANIM_START, tickCount);
    }

    @Override
    public void playTimedAnim(NpcAnimId anim, int ticks) {
        if (seated) return;
        setSyncedAnim(anim);
        entityData.set(ANIM_START, tickCount);
        NpcAnimController.trackerOf(getUUID()).timedRemaining = Math.max(1, ticks);
    }

    @Override
    public void setSyncedMoment(String id, NpcAnimId phase, float yaw) { entityData.set(MOMENT, id == null ? "" : id); }

    /** Strolls round the post now and then and always comes back to it. */
    private final class HomeGoal extends Goal {
        private int wait = 200;

        HomeGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (post == null || seated || DialogueService.isEntityTalking(ReachFolkEntity.this)) return false;
            return distanceToSqr(post.getBottomCenter()) > 36 || --wait <= 0;
        }

        @Override
        public void start() {
            wait = 160 + random.nextInt(320);
            boolean roams = role().looks > 1 && random.nextInt(3) > 0;
            int dx = roams ? random.nextInt(9) - 4 : 0, dz = roams ? random.nextInt(9) - 4 : 0;
            getNavigation().moveTo(post.getX() + 0.5 + dx, post.getY(), post.getZ() + 0.5 + dz, 0.75);
        }

        @Override public boolean canContinueToUse() { return !getNavigation().isDone(); }

        @Override
        public void stop() {
            if (distanceToSqr(post.getBottomCenter()) > 144) moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, postYaw, 0);
            if (distanceToSqr(post.getBottomCenter()) < 2) {
                setYRot(postYaw);
                setYBodyRot(postYaw);
            }
        }
    }
}
