package com.projectzero.guilds;

import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimController;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcWalkStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Hostile human rogue hunter belonging to The Ashen Hand ({@code projectzero:ashen_rogue}, §24c).
 * Uses the shared jointed {@link AnimatedNpc} system with weapon-class sword slashes, heavy blows,
 * guard blocks, and evasive sidesteps.
 * TODO(claude-art): dedicated Ashen Hand rogue coat and mask skin (reuses lounge hunter model/skin for now).
 */
public class AshenRogueEntity extends Monster implements AnimatedNpc {
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(AshenRogueEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(AshenRogueEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(AshenRogueEntity.class, EntityDataSerializers.STRING);

    private int dodgeCooldown = 0;

    public AshenRogueEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 35;
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        this.setCustomName(Component.literal("[AH] ").withStyle(ChatFormatting.RED)
                .append(Component.literal("Ashen Hand Cutthroat").withStyle(ChatFormatting.WHITE)));
        this.setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 46.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 8.5)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (dodgeCooldown > 0) dodgeCooldown--;
            NpcAnimController.serverTick(this);
            if (!isForcedAnim() && NpcAnimController.trackerOf(this.getUUID()).timedRemaining <= 0) {
                if (this.getTarget() != null && this.getTarget().isAlive()) {
                    if (this.distanceTo(this.getTarget()) < 4.5 && dodgeCooldown == 0 && this.getRandom().nextFloat() < 0.04F) {
                        dodgeCooldown = 60;
                        playTimedAnim(this.getRandom().nextBoolean() ? NpcAnimId.COMBAT_BLOCK : NpcAnimId.COMBAT_DODGE, 16);
                    } else if (this.getDeltaMovement().horizontalDistanceSqr() < 0.002) {
                        setSyncedAnim(NpcAnimId.COMBAT_READY);
                    }
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (!this.level().isClientSide() && !isForcedAnim()) {
            playTimedAnim(this.getRandom().nextFloat() < 0.30F
                    ? NpcAnimId.COMBAT_ATTACK_HEAVY : NpcAnimId.COMBAT_ATTACK_SWORD, 16);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean ok = super.hurt(source, amount);
        if (ok && !this.level().isClientSide() && !isForcedAnim() && dodgeCooldown == 0 && this.getRandom().nextFloat() < 0.35F) {
            dodgeCooldown = 45;
            playTimedAnim(NpcAnimId.COMBAT_BLOCK, 14);
        }
        return ok;
    }

    // ---- AnimatedNpc ----

    @Override
    public NpcAnimId syncedAnim() {
        return NpcAnimId.byOrdinal(this.entityData.get(DATA_ANIM_ID));
    }

    @Override
    public int syncedAnimStartTick() { return this.entityData.get(DATA_ANIM_START); }

    @Override
    public String syncedMomentId() { return this.entityData.get(DATA_MOMENT_ID); }

    @Override
    public void setSyncedAnim(NpcAnimId anim) {
        int ord = anim != null ? anim.ordinal() : 0;
        if (this.entityData.get(DATA_ANIM_ID) != ord) {
            this.entityData.set(DATA_ANIM_ID, ord);
            this.entityData.set(DATA_ANIM_START, this.tickCount);
        }
    }

    @Override
    public void playTimedAnim(NpcAnimId anim, int durationTicks) {
        this.entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
        NpcAnimController.trackerOf(this.getUUID()).timedRemaining = Math.max(1, durationTicks);
    }

    @Override
    public void setSyncedMoment(String momentId, NpcAnimId phase, float facingYaw) {
        this.entityData.set(DATA_MOMENT_ID, momentId != null ? momentId : "");
        this.entityData.set(DATA_ANIM_ID, phase != null ? phase.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
    }

    @Override
    public NpcWalkStyle walkStyle() { return NpcWalkStyle.BRISK; }

    @Override
    public String npcRoleTag() { return "rogue"; }

    @Override
    public boolean canStartLifeMoment() { return false; }

    @Override
    public boolean isForcedAnim() {
        return NpcAnimController.trackerOf(this.getUUID()).forcedRemaining > 0;
    }

    @Override
    public void forceDebugAnim(NpcAnimId anim, int ticks) {
        var tr = NpcAnimController.trackerOf(this.getUUID());
        tr.forcedRemaining = Math.max(0, ticks);
        this.entityData.set(DATA_MOMENT_ID, "");
        this.entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
    }

    @Override
    public void queueForcedMoment(@Nullable String momentId) {
        NpcAnimController.trackerOf(this.getUUID()).pendingForcedMoment = momentId;
    }

    @Override
    public @Nullable String pollForcedMoment() {
        var tr = NpcAnimController.trackerOf(this.getUUID());
        String m = tr.pendingForcedMoment;
        tr.pendingForcedMoment = null;
        return m;
    }
}
