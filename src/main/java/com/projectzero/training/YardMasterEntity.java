package com.projectzero.training;

import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimController;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Daghan Rook, the Yard Master: a retired hunter who keeps the spawn town's training yard. The first talk
 * hands over the beginner kit; after that he teaches the first lesson the player has left (strike, lock on,
 * guard, parry, dodge) with the player's own key bindings, explains why it matters, and shows the move
 * himself. Players who already know how to fight can skip the yard. Stays at his post and can't be hurt by
 * players (he steps back and grumbles instead).
 */
public class YardMasterEntity extends PathfinderMob implements DialogueSpeaker, AnimatedNpc {
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(YardMasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(YardMasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(YardMasterEntity.class, EntityDataSerializers.STRING);
    private static final int TIP_COUNT = 5;

    private @Nullable BlockPos post;
    private float postYaw;
    private int tipIndex;
    private long lastGrumble = -1000L;
    private int demoCooldown = 100;

    public YardMasterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setCustomName(Component.translatable("entity.projectzero.yard_master"));
        this.setCustomNameVisible(false);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_SHORTSWORD.get()));
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.BUCKLER.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
    }

    public void setPost(BlockPos pos, float yaw) {
        this.post = pos.immutable();
        this.postYaw = yaw;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new ReturnToPostGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel)) return;
        NpcAnimController.serverTick(this);
        // Shows the move a nearby beginner is working on, now and then.
        if (--demoCooldown <= 0) {
            demoCooldown = 160 + random.nextInt(120);
            Player near = level().getNearestPlayer(this, 9.0);
            if (near instanceof ServerPlayer sp && !DialogueService.isEntityTalking(this)
                    && getDeltaMovement().horizontalDistanceSqr() < 1.0E-3) {
                TrainingLessons.Lesson l = TrainingLessons.current(sp);
                NpcAnimId demo = l == null ? null : demoFor(l);
                if (demo != null) {
                    getLookControl().setLookAt(sp, 30F, 30F);
                    playTimedAnim(demo, 30);
                }
            }
        }
    }

    private static @Nullable NpcAnimId demoFor(TrainingLessons.Lesson lesson) {
        return switch (lesson) {
            case STRIKE -> NpcAnimId.COMBAT_ATTACK_SWORD;
            case GUARD, PARRY -> NpcAnimId.COMBAT_BLOCK;
            case DODGE -> NpcAnimId.COMBAT_DODGE;
            case LOCK_ON -> NpcAnimId.TALK_POINT;
            default -> null;
        };
    }

    // ---- talking ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            DialogueService.open(this, sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public @Nullable String factionId() {
        return com.projectzero.standing.StandingService.FACTION_FRONTIER_TOWNS;
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        if (!TrainingLessons.done(player, TrainingLessons.Lesson.KIT)) {
            return view(Component.translatable("dialogue.projectzero.yard_master.greet_new"), DialogueMood.NEUTRAL,
                    List.of(option("take_kit", OptionKind.ACTION), option("skip", OptionKind.TALK), bye()));
        }
        TrainingLessons.Lesson lesson = TrainingLessons.current(player);
        if (lesson == null) {
            return view(Component.translatable("dialogue.projectzero.yard_master.greet_done"), DialogueMood.NEUTRAL,
                    List.of(option("tip", OptionKind.TALK), bye()));
        }
        return lessonView(lesson);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        switch (optionId) {
            case "take_kit" -> {
                TrainingLessons.giveKit(player);
                playTimedAnim(NpcAnimId.TALK_OPEN_HAND, 30);
                TrainingLessons.Lesson next = TrainingLessons.current(player);
                Component line = Component.translatable("dialogue.projectzero.yard_master.kit_given",
                        next != null ? next.teach() : Component.empty());
                return view(line, DialogueMood.NEUTRAL, lessonOptions());
            }
            case "why" -> {
                TrainingLessons.Lesson l = TrainingLessons.current(player);
                if (l == null) return open(player);
                NpcAnimId demo = demoFor(l);
                if (demo != null) playTimedAnim(demo, 30);
                return view(Component.translatable("dialogue.projectzero.yard_master.why." + l.id()),
                        DialogueMood.NEUTRAL, lessonOptions());
            }
            case "skip" -> {
                TrainingLessons.skipAll(player);
                return view(Component.translatable("dialogue.projectzero.yard_master.skipped"), DialogueMood.NEUTRAL,
                        List.of(option("tip", OptionKind.TALK), bye()));
            }
            case "tip" -> {
                tipIndex = (tipIndex + 1) % TIP_COUNT;
                return view(Component.translatable("dialogue.projectzero.yard_master.tip." + tipIndex),
                        DialogueMood.NEUTRAL, List.of(option("tip", OptionKind.TALK), bye()));
            }
            case "lesson" -> {
                TrainingLessons.Lesson l = TrainingLessons.current(player);
                return l == null ? open(player) : lessonView(l);
            }
            default -> {
                return null;
            }
        }
    }

    private DialogueView lessonView(TrainingLessons.Lesson lesson) {
        return view(lesson.teach(), DialogueMood.NEUTRAL, lessonOptions());
    }

    private List<DialogueOption> lessonOptions() {
        List<DialogueOption> opts = new ArrayList<>();
        opts.add(option("lesson", OptionKind.TALK));
        opts.add(option("why", OptionKind.TALK));
        opts.add(option("skip", OptionKind.TALK));
        opts.add(bye());
        return opts;
    }

    private static DialogueOption option(String id, OptionKind kind) {
        return new DialogueOption(id, Component.translatable("dialogue.projectzero.yard_master.choice." + id), kind);
    }

    private static DialogueOption bye() {
        return new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE);
    }

    private DialogueView view(Component line, DialogueMood mood, List<DialogueOption> options) {
        return new DialogueView(getId(), Component.translatable("entity.projectzero.yard_master.name"),
                Component.translatable("entity.projectzero.yard_master.title"), line, options, mood);
    }

    // ---- can't be hurt by players ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (source.getEntity() instanceof Player attacker) {
            if (!level().isClientSide()) {
                long now = level().getGameTime();
                if (now - lastGrumble > 60) {
                    lastGrumble = now;
                    playTimedAnim(NpcAnimId.COMBAT_BLOCK, 16);
                    level().playSound(null, getX(), getY() + 1, getZ(), SoundEvents.SHIELD_BLOCK,
                            SoundSource.NEUTRAL, 0.7F, 1.1F);
                    attacker.displayClientMessage(Component.translatable("message.projectzero.yard_master.hit")
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    // ---- AnimatedNpc ----

    @Override public NpcAnimId syncedAnim() { return NpcAnimId.byOrdinal(entityData.get(DATA_ANIM_ID)); }
    @Override public int syncedAnimStartTick() { return entityData.get(DATA_ANIM_START); }
    @Override public String syncedMomentId() { return entityData.get(DATA_MOMENT_ID); }

    @Override
    public void setSyncedAnim(NpcAnimId anim) {
        int ord = anim != null ? anim.ordinal() : 0;
        if (entityData.get(DATA_ANIM_ID) != ord) {
            entityData.set(DATA_ANIM_ID, ord);
            entityData.set(DATA_ANIM_START, tickCount);
        }
    }

    @Override
    public void playTimedAnim(NpcAnimId anim, int durationTicks) {
        entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        entityData.set(DATA_ANIM_START, tickCount);
        NpcAnimController.trackerOf(getUUID()).timedRemaining = Math.max(1, durationTicks);
    }

    @Override
    public void setSyncedMoment(String momentId, NpcAnimId phase, float facingYaw) {
        entityData.set(DATA_MOMENT_ID, momentId != null ? momentId : "");
        entityData.set(DATA_ANIM_ID, phase != null ? phase.ordinal() : 0);
        entityData.set(DATA_ANIM_START, tickCount);
    }

    @Override public String npcRoleTag() { return "yard_master"; }
    @Override public boolean canStartLifeMoment() { return false; }

    @Override
    public boolean isForcedAnim() {
        return NpcAnimController.trackerOf(getUUID()).forcedRemaining > 0;
    }

    @Override
    public void forceDebugAnim(NpcAnimId anim, int ticks) {
        var tr = NpcAnimController.trackerOf(getUUID());
        tr.forcedRemaining = Math.max(0, ticks);
        entityData.set(DATA_MOMENT_ID, "");
        entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        entityData.set(DATA_ANIM_START, tickCount);
    }

    @Override
    public void queueForcedMoment(@Nullable String momentId) {
        NpcAnimController.trackerOf(getUUID()).pendingForcedMoment = momentId;
    }

    @Override
    public @Nullable String pollForcedMoment() {
        var tr = NpcAnimController.trackerOf(getUUID());
        String m = tr.pendingForcedMoment;
        tr.pendingForcedMoment = null;
        return m;
    }

    // ---- save ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (post != null) {
            tag.putLong("Post", post.asLong());
            tag.putFloat("PostYaw", postYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Post")) {
            post = BlockPos.of(tag.getLong("Post"));
            postYaw = tag.getFloat("PostYaw");
        }
    }

    /** Walks back to his post when he has drifted away (pushed, or after showing a move), then faces the yard. */
    private static final class ReturnToPostGoal extends Goal {
        private final YardMasterEntity m;

        ReturnToPostGoal(YardMasterEntity m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return m.post != null && m.distanceToSqr(m.post.getCenter()) > 2.5 * 2.5
                    && !DialogueService.isEntityTalking(m);
        }

        @Override
        public void start() {
            m.getNavigation().moveTo(m.post.getX() + 0.5, m.post.getY(), m.post.getZ() + 0.5, 0.8);
        }

        @Override
        public boolean canContinueToUse() {
            return !m.getNavigation().isDone();
        }

        @Override
        public void stop() {
            if (m.post != null && m.distanceToSqr(m.post.getCenter()) > TrainingRules.MASTER_LEASH * TrainingRules.MASTER_LEASH) {
                m.moveTo(m.post.getX() + 0.5, m.post.getY(), m.post.getZ() + 0.5, m.postYaw, 0F);
            }
            m.setYBodyRot(m.postYaw);
        }
    }
}
