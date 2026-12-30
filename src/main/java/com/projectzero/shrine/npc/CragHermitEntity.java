package com.projectzero.shrine.npc;

import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimController;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.economy.WalletService;
import com.projectzero.shrine.ShrineContent;
import com.projectzero.shrine.ShrineMarks;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.skills.SkillService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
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

/**
 * Who lives in a Cragperch tower (DESIGN-DOCUMENT §28d): a retired hunter, a herbalist or an old cartographer. Each knows where
 * this continent's hidden guardian and its bound swords are, sells one rare thing and teaches one lesson once.
 */
public class CragHermitEntity extends PathfinderMob implements DialogueSpeaker, AnimatedNpc {
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(CragHermitEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(CragHermitEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(CragHermitEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(CragHermitEntity.class, EntityDataSerializers.INT);
    public static final String[] ROLES = {"hunter", "herbalist", "cartographer"};
    private static final int HINTS = 3;

    private @Nullable BlockPos post;
    private float postYaw;
    private int hintIndex = -1;
    private long lastGrumble = -1000L;

    public CragHermitEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setCustomName(Component.translatable("entity.projectzero.crag_hermit"));
        this.setCustomNameVisible(false);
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
        builder.define(DATA_ROLE, 0);
    }

    public int role() { return Math.floorMod(entityData.get(DATA_ROLE), ROLES.length); }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        entityData.set(DATA_ROLE, random.nextInt(ROLES.length));
        post = blockPosition();
        postYaw = getYRot();
        return super.finalizeSpawn(level, difficulty, reason, data);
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
    }

    // ---- talking ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide() && player instanceof ServerPlayer sp) DialogueService.open(this, sp);
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private String key(String what) { return "dialogue.projectzero.crag_hermit." + ROLES[role()] + "." + what; }

    private int lesson() { return ShrineMarks.HERMIT_HUNTER << role(); }

    private long price() { return new long[]{ShrineRules.HORN_PRICE, ShrineRules.TONIC_PRICE, ShrineRules.MAP_PRICE}[role()]; }

    @Override
    public DialogueView open(ServerPlayer player) {
        return view(Component.translatable(key("greet")), DialogueMood.NEUTRAL, options(player));
    }

    private List<DialogueOption> options(ServerPlayer player) {
        List<DialogueOption> out = new ArrayList<>();
        out.add(new DialogueOption("hint", Component.translatable("dialogue.projectzero.crag_hermit.choice.hint"), OptionKind.TALK));
        out.add(new DialogueOption("buy", Component.translatable(key("choice.buy"), price()), OptionKind.ACTION));
        if (!ShrineMarks.did(player, lesson())) out.add(new DialogueOption("learn", Component.translatable(key("choice.learn")), OptionKind.ACTION));
        out.add(new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE));
        return out;
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        switch (optionId) {
            case "hint" -> {
                hintIndex = (hintIndex + 1) % HINTS;
                int land = Continent.orFirst(level()).number();
                playTimedAnim(NpcAnimId.TALK_POINT, 30);
                return view(Component.translatable("dialogue.projectzero.crag_hermit.hint." + land + "." + hintIndex), DialogueMood.NEUTRAL, options(player));
            }
            case "buy" -> {
                if (!WalletService.canAfford(player, price())) return view(Component.translatable("dialogue.projectzero.crag_hermit.poor"), DialogueMood.WORRIED, options(player));
                ItemStack goods = goods(player);
                if (goods.isEmpty()) return view(Component.translatable("dialogue.projectzero.crag_hermit.nothing"), DialogueMood.WORRIED, options(player));
                WalletService.charge(player, price());
                if (!player.getInventory().add(goods)) player.drop(goods, false);
                playTimedAnim(NpcAnimId.TALK_OPEN_HAND, 30);
                return view(Component.translatable(key("sold")), DialogueMood.HAPPY, options(player));
            }
            case "learn" -> {
                if (!ShrineMarks.did(player, lesson())) {
                    ShrineMarks.mark(player, lesson());
                    SkillService.addSkillPoints(player, 1);
                    SystemNotices.system(player, NoticeType.SKILL, Component.translatable("message.projectzero.crag_hermit.lesson"));
                }
                return view(Component.translatable(key("lesson")), DialogueMood.HAPPY, options(player));
            }
            default -> { return null; }
        }
    }

    private ItemStack goods(ServerPlayer player) {
        return switch (role()) {
            case 0 -> new ItemStack(ShrineContent.CRAG_HORN.get());
            case 1 -> new ItemStack(ShrineContent.CLIFFROOT_TONIC.get());
            default -> HermitMap.draw(player);
        };
    }

    private DialogueView view(Component line, DialogueMood mood, List<DialogueOption> options) {
        return new DialogueView(getId(), Component.translatable("entity.projectzero.crag_hermit." + ROLES[role()]),
                Component.translatable("entity.projectzero.crag_hermit"), line, options, mood);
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
                    attacker.displayClientMessage(Component.translatable("message.projectzero.crag_hermit.hit")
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

    @Override public String npcRoleTag() { return "crag_hermit"; }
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
        tag.putInt("Role", role());
        if (post != null) {
            tag.putLong("Post", post.asLong());
            tag.putFloat("PostYaw", postYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_ROLE, tag.getInt("Role"));
        if (tag.contains("Post")) {
            post = BlockPos.of(tag.getLong("Post"));
            postYaw = tag.getFloat("PostYaw");
        }
    }

    /** Walks back to his post when he has drifted away (pushed, or after showing a move), then faces the yard. */
    private static final class ReturnToPostGoal extends Goal {
        private final CragHermitEntity m;

        ReturnToPostGoal(CragHermitEntity m) {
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
            if (m.post != null && m.distanceToSqr(m.post.getCenter()) > 9 * 9) {
                m.moveTo(m.post.getX() + 0.5, m.post.getY(), m.post.getZ() + 0.5, m.postYaw, 0F);
            }
            m.setYBodyRot(m.postYaw);
        }
    }
}
