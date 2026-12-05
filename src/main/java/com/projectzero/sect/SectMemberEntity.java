package com.projectzero.sect;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * Single entity type ({@code projectzero:sect_member}) for all ten Hanging Mist Sect NPC roles.
 * Anchored to a {@link SectPostBlock}, follows the daily {@link SectSchedule} routine, stays within
 * {@link SectRules#POST_LEASH} blocks, is invulnerable except when the Senior Disciple is sparring,
 * and implements both {@link DialogueSpeaker} and {@link EnemyAttackMob}.
 */
public class SectMemberEntity extends PathfinderMob implements DialogueSpeaker, EnemyAttackMob {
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

    /** Hook fired when a player attacks an invulnerable sect member (wired to NpcAffinity in Stage 2). */
    public static BiConsumer<ServerPlayer, SectMemberEntity> onPlayerHostileAttempt = (p, m) -> {};

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private @Nullable BlockPos homePost;
    private int routineTimer = 0;

    public SectMemberEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, SectRules.SENIOR_BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, SectRules.SENIOR_BASE_ATTACK)
                .add(Attributes.ARMOR, SectRules.SENIOR_BASE_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 24.0);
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
        if (r == SectRole.SENIOR_DISCIPLE || r == SectRole.ELDER_OF_STAFF) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        } else if (r == SectRole.OUTER_DISCIPLE || r == SectRole.GATEKEEPER) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        } else {
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    public @Nullable BlockPos homePost() {
        return homePost;
    }

    public void setHomePost(@Nullable BlockPos pos) {
        this.homePost = pos == null ? null : pos.immutable();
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
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                if (isSparring() || isMeditating() || DialogueService.isEntityTalking(SectMemberEntity.this)) {
                    return false;
                }
                SectSchedule.Activity act = SectSchedule.current(level().getDayTime());
                return act == SectSchedule.Activity.CHORES && super.canUse();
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
            return;
        }

        // Daily schedule and home-post leash.
        if (DialogueService.isEntityTalking(this)) {
            this.getNavigation().stop();
            return;
        }

        SectSchedule.Activity activity = SectSchedule.current(this.level().getDayTime());
        this.entityData.set(DATA_MEDITATING, activity == SectSchedule.Activity.MEDITATION);

        if (homePost != null) {
            double distSq = this.distanceToSqr(homePost.getX() + 0.5, homePost.getY() + 1.0, homePost.getZ() + 0.5);
            double leashSq = SectRules.POST_LEASH * SectRules.POST_LEASH;
            if (distSq > leashSq && this.tickCount % 15 == 0) {
                this.getNavigation().moveTo(homePost.getX() + 0.5, homePost.getY() + 1.0, homePost.getZ() + 0.5, 1.0);
            } else if ((activity == SectSchedule.Activity.MEDITATION || activity == SectSchedule.Activity.NIGHT_WATCH)
                    && distSq > 4.0 && this.tickCount % 25 == 0) {
                this.getNavigation().moveTo(homePost.getX() + 0.5, homePost.getY() + 1.0, homePost.getZ() + 0.5, 0.8);
            } else if (activity == SectSchedule.Activity.MEDITATION || activity == SectSchedule.Activity.NIGHT_WATCH) {
                this.getNavigation().stop();
            }
        }

        if (activity == SectSchedule.Activity.TRAINING
                && (role() == SectRole.OUTER_DISCIPLE || role() == SectRole.SENIOR_DISCIPLE)) {
            if (++routineTimer >= 35) {
                routineTimer = 0;
                this.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (isSparring() && role() == SectRole.SENIOR_DISCIPLE) {
            return super.hurt(source, amount);
        }
        if (!this.level().isClientSide() && source.getEntity() instanceof ServerPlayer player) {
            onPlayerHostileAttempt.accept(player, this);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // Never despawn while its anchor post still stands; leave at unload if the post was broken.
        if (homePost == null) return false;
        return !(this.level().getBlockState(homePost).getBlock() instanceof SectPostBlock);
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
            DialogueService.open(this, sp);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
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
        if (homePost != null) {
            tag.putInt("HomeX", homePost.getX());
            tag.putInt("HomeY", homePost.getY());
            tag.putInt("HomeZ", homePost.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        SectRole parsed = SectRole.byId(tag.getString("SectRole"));
        if (parsed != null) setRole(parsed);
        if (tag.contains("HomeX")) {
            homePost = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }

    // ---------------------------------------------------------------- EnemyAttackMob (Senior Disciple spar)

    @Override
    public String enemyMobKey() {
        return "sect_senior_disciple";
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
        return "SeniorDisciple";
    }
}
