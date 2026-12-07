package com.projectzero.mobs.wyvern;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.registry.ModItems;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Young Wyvern (A-rank Draconic monster on Shattered Sky Plateau & A/S gates; §22f, §23f).
 *
 * <p>Wild young wyverns can be subdued below 1/3 HP (calm for 20s) and fed raw beast meat 4-6 times
 * to tame. Wild adults can never be tamed. Tamed wyverns follow, sit, defend their owner, never
 * despawn, and never drop monster parts on death.
 */
public class YoungWyvernEntity extends Monster implements EnemyAttackMob, OwnableEntity, HasCustomInventoryScreen {
    public static final String MOB_KEY = "young_wyvern";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_TRUST =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TRUST_REQUIRED =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CALM_TICKS =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SITTING =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WILD_ADULT =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_GROWTH_TICKS =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GROWTH_STAGE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SADDLED =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final SimpleContainer mountInventory = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            syncSaddleFromInventory();
        }
    };
    private int calmRetryCooldown = 0;
    private int fedTicks = 0;

    // Client-only animation state (YoungWyvernModel): how folded the wings are, and a spring that
    // makes the tail and neck swing after the body when it turns.
    private float wingFold = 1F, wingFoldO = 1F;
    private float tailSwing, tailSwingO, tailVel;

    public YoungWyvernEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, WyvernRules.WYVERN_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, WyvernRules.WYVERN_ATTACK)
                .add(Attributes.ARMOR, WyvernRules.WYVERN_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, WyvernRules.WYVERN_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, WyvernRules.WYVERN_SPEED)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_OWNER_UUID, Optional.empty());
        builder.define(DATA_TRUST, 0);
        builder.define(DATA_TRUST_REQUIRED, 0);
        builder.define(DATA_CALM_TICKS, 0);
        builder.define(DATA_SITTING, false);
        builder.define(DATA_WILD_ADULT, false);
        builder.define(DATA_GROWTH_TICKS, 0);
        builder.define(DATA_GROWTH_STAGE, WyvernGrowthStage.YOUNG.index());
        builder.define(DATA_SADDLED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WyvernSitGoal(this));
        this.goalSelector.addGoal(2, new WyvernApproachGoal(this, attackController, 1.1, 3.6, 32.0F));
        this.goalSelector.addGoal(4, new WyvernFollowOwnerGoal(this));
        this.goalSelector.addGoal(6, new WyvernStrollGoal(this, 0.9));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new WyvernOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new WyvernOwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new WyvernHurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(
                this, Player.class, 10, true, false,
                player -> !this.isTamed() && !this.isCalm()));
    }

    // ---- Ownership, taming & calm state ----

    @Override
    public @Nullable UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNER_UUID, Optional.ofNullable(uuid));
    }

    public boolean isTamed() {
        return getOwnerUUID() != null;
    }

    public boolean isOwnedBy(LivingEntity entity) {
        UUID ownerId = getOwnerUUID();
        return ownerId != null && entity != null && ownerId.equals(entity.getUUID());
    }

    /** Wild adult wyverns (if spawned/flagged as such) can never be tamed or saddled (§23f). */
    public boolean isWildAdult() {
        return !isTamed() && this.entityData.get(DATA_WILD_ADULT);
    }

    public void setWildAdult(boolean wildAdult) {
        this.entityData.set(DATA_WILD_ADULT, wildAdult);
        this.refreshDimensions();
    }

    // ---- Growth stages (§23f) ----

    public int growthTicks() {
        return this.entityData.get(DATA_GROWTH_TICKS);
    }

    public WyvernGrowthStage growthStage() {
        if (isWildAdult()) return WyvernGrowthStage.ADULT;
        return WyvernGrowthStage.byIndex(this.entityData.get(DATA_GROWTH_STAGE));
    }

    /** Visual & hitbox scale multiplier read by both {@link #getDefaultDimensions(Pose)} and Claude's renderer. */
    public float growthScale() {
        return growthStage().scale();
    }

    /** Normalized growth progress from 0.0 (freshly tamed young) to 1.0 (full adult). */
    public float growthProgress() {
        return Mth.clamp(growthTicks() / (float) WyvernRules.GROWTH_ADULT_TICKS, 0.0F, 1.0F);
    }

    /** Only tamed adult wyverns can sustain full flight; young and juvenile glide only (§23f). */
    public boolean canFly() {
        return isTamed() && growthStage().canFly();
    }

    public int fedTicks() {
        return fedTicks;
    }

    public boolean isFed() {
        return fedTicks > 0;
    }

    // ---- Saddle & mount inventory (§23f) ----

    public SimpleContainer mountInventory() {
        return mountInventory;
    }

    public boolean isSaddled() {
        return this.entityData.get(DATA_SADDLED);
    }

    public ItemStack saddleStack() {
        return mountInventory.getItem(WyvernInventoryMenu.SADDLE_SLOT);
    }

    public void setSaddleStack(ItemStack stack) {
        mountInventory.setItem(WyvernInventoryMenu.SADDLE_SLOT, stack);
        syncSaddleFromInventory();
    }

    private void syncSaddleFromInventory() {
        if (!this.level().isClientSide()) {
            boolean hasSaddle = !mountInventory.getItem(WyvernInventoryMenu.SADDLE_SLOT).isEmpty();
            this.entityData.set(DATA_SADDLED, hasSaddle);
        }
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp && isTamed() && isOwnedBy(sp)) {
            sp.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new WyvernInventoryMenu(id, inv, this),
                    Component.translatable("screen.projectzero.wyvern.title")),
                    buf -> buf.writeVarInt(this.getId()));
        }
    }

    /** Sets the growth stage directly (used by `/pz wyvern grow` and stage transitions). */
    public void setGrowthStage(WyvernGrowthStage stage) {
        int ticks = switch (stage) {
            case YOUNG -> 0;
            case JUVENILE -> WyvernRules.GROWTH_JUVENILE_TICKS;
            case ADULT -> WyvernRules.GROWTH_ADULT_TICKS;
        };
        this.entityData.set(DATA_GROWTH_TICKS, ticks);
        applyGrowthStage(stage, false);
    }

    private void addGrowthTicks(int amount, boolean notifyOwner) {
        if (!isTamed() || amount <= 0) return;
        int current = growthTicks();
        if (current >= WyvernRules.GROWTH_ADULT_TICKS) return;
        int next = Math.min(WyvernRules.GROWTH_ADULT_TICKS, current + amount);
        this.entityData.set(DATA_GROWTH_TICKS, next);
        WyvernGrowthStage targetStage = WyvernGrowthStage.fromGrowthTicks(next);
        if (targetStage != growthStage()) {
            applyGrowthStage(targetStage, notifyOwner);
        }
    }

    private void applyGrowthStage(WyvernGrowthStage stage, boolean celebrate) {
        float prevMax = this.getMaxHealth();
        this.entityData.set(DATA_GROWTH_STAGE, stage.index());
        applyGrowthAttributes(stage);
        float hpGain = this.getMaxHealth() - prevMax;
        if (hpGain > 0.0F) {
            this.heal(hpGain);
        } else if (this.getHealth() > this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }
        this.refreshDimensions();

        if (celebrate && this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.CLOUD,
                    getX(), getY() + getBbHeight() * 0.5, getZ(),
                    18, getBbWidth() * 0.45, getBbHeight() * 0.35, getBbWidth() * 0.45, 0.05);
            sLevel.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                    SoundSource.NEUTRAL, 0.9F, stage == WyvernGrowthStage.ADULT ? 0.8F : 1.05F);
            if (getOwner() instanceof ServerPlayer sp) {
                String key = stage == WyvernGrowthStage.ADULT
                        ? "notice.projectzero.wyvern.grew_adult"
                        : "notice.projectzero.wyvern.grew_juvenile";
                SystemNotices.system(sp, NoticeType.LEVEL_UP,
                        Component.translatable("notice.projectzero.wyvern.grew.title"),
                        Component.translatable(key),
                        Component.translatable(key));
            }
        }
    }

    private void applyGrowthAttributes(WyvernGrowthStage stage) {
        applyModifier(Attributes.MAX_HEALTH, WyvernRules.GROWTH_HEALTH_MOD, stage.bonusHealth());
        applyModifier(Attributes.ATTACK_DAMAGE, WyvernRules.GROWTH_ATTACK_MOD, stage.bonusAttack());
        applyModifier(Attributes.ARMOR, WyvernRules.GROWTH_ARMOR_MOD, stage.bonusArmor());
    }

    private void applyModifier(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
                               net.minecraft.resources.ResourceLocation id, double amount) {
        AttributeInstance inst = this.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0.0) {
            inst.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GROWTH_STAGE.equals(key) || DATA_WILD_ADULT.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        float scale = growthScale();
        return EntityDimensions.scalable(WyvernRules.WYVERN_WIDTH * scale, WyvernRules.WYVERN_HEIGHT * scale);
    }

    public int trust() {
        return this.entityData.get(DATA_TRUST);
    }

    public int trustRequired() {
        int req = this.entityData.get(DATA_TRUST_REQUIRED);
        if (req <= 0 && !this.level().isClientSide()) {
            req = WyvernRules.TAME_FEEDINGS_MIN
                    + this.random.nextInt(WyvernRules.TAME_FEEDINGS_MAX - WyvernRules.TAME_FEEDINGS_MIN + 1);
            this.entityData.set(DATA_TRUST_REQUIRED, req);
        }
        return req <= 0 ? WyvernRules.TAME_FEEDINGS_MIN : req;
    }

    public int calmTicks() {
        return this.entityData.get(DATA_CALM_TICKS);
    }

    public boolean isCalm() {
        return !isTamed() && calmTicks() > 0;
    }

    public boolean isSitting() {
        return this.entityData.get(DATA_SITTING);
    }

    public void setSitting(boolean sitting) {
        this.entityData.set(DATA_SITTING, sitting);
        if (sitting) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.attackController.reset();
        }
    }

    /** True if {@code other} is the owner, a rider/passenger, or another pet owned by the same player. */
    public boolean isFriendlyTo(@Nullable Entity other) {
        if (other == null) return false;
        if (other == this || this.hasPassenger(other)) return true;
        UUID ownerId = getOwnerUUID();
        if (ownerId == null) return false;
        if (ownerId.equals(other.getUUID())) return true;
        if (other instanceof OwnableEntity ownable && ownerId.equals(ownable.getOwnerUUID())) {
            return true;
        }
        return false;
    }

    /** Tames this wyvern to {@code player} immediately (used by feeding completion and `/pz wyvern tame`). */
    public boolean tameTo(Player player) {
        if (isWildAdult()) return false;
        int req = trustRequired();
        setOwnerUUID(player.getUUID());
        this.entityData.set(DATA_TRUST, req);
        this.entityData.set(DATA_CALM_TICKS, 0);
        this.entityData.set(DATA_WILD_ADULT, false);
        setSitting(false);
        setTarget(null);
        attackController.reset();
        setPersistenceRequired();
        this.fedTicks = Math.max(this.fedTicks, WyvernRules.FED_TICKS_PER_MEAT);
        applyGrowthStage(WyvernGrowthStage.fromGrowthTicks(growthTicks()), false);
        setHealth(getMaxHealth());

        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.HEART,
                    getX(), getY() + getBbHeight() * 0.65, getZ(),
                    14, getBbWidth() * 0.45, 0.5, getBbWidth() * 0.45, 0.04);
            sLevel.playSound(null, blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.NEUTRAL, 0.9F, 1.15F);
        }
        if (player instanceof ServerPlayer sp) {
            SystemNotices.system(sp, NoticeType.ITEM,
                    Component.translatable("notice.projectzero.wyvern.tamed.title"),
                    Component.translatable("notice.projectzero.wyvern.tamed.body"),
                    Component.translatable("notice.projectzero.wyvern.tamed.chat"));
        }
        return true;
    }

    private void enterCalm(@Nullable Player subduer) {
        this.entityData.set(DATA_CALM_TICKS, WyvernRules.TAME_CALM_TICKS);
        this.setTarget(null);
        this.attackController.reset();
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.CLOUD,
                    getX(), getY() + 0.8, getZ(),
                    12, getBbWidth() * 0.4, 0.35, getBbWidth() * 0.4, 0.03);
            sLevel.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                    SoundSource.NEUTRAL, 0.6F, 1.4F);
        }
        if (subduer instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("notice.projectzero.wyvern.calm")
                    .withStyle(ChatFormatting.AQUA), true);
            alertNearbyWildWyverns(sp);
        }
    }

    /** Nearby wild wyverns within 24 blocks target the player who is taming a young wyvern (§23f). */
    private void alertNearbyWildWyverns(Player tamer) {
        if (tamer.isCreative() || tamer.isSpectator()) return;
        AABB search = this.getBoundingBox().inflate(WyvernRules.WILD_PROTECT_RADIUS);
        List<YoungWyvernEntity> nearby = this.level().getEntitiesOfClass(
                YoungWyvernEntity.class, search,
                other -> other != this && other.isAlive() && !other.isTamed() && !other.isCalm());
        for (YoungWyvernEntity wild : nearby) {
            wild.setTarget(tamer);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean wasCalm = isCalm();
        float prevHealth = this.getHealth();
        boolean hurt = super.hurt(source, amount);
        if (!hurt || this.level().isClientSide()) return hurt;

        Entity attacker = source.getEntity();
        if (!isTamed() && isAlive()) {
            if (wasCalm) {
                // Hitting a calm wild wyvern resets trust and ends the calm immediately (§23f).
                this.entityData.set(DATA_TRUST, 0);
                this.entityData.set(DATA_CALM_TICKS, 0);
                this.calmRetryCooldown = WyvernRules.TAME_CALM_RETRY_COOLDOWN;
                if (this.level() instanceof ServerLevel sLevel) {
                    sLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                            getX(), getY() + getBbHeight() * 0.7, getZ(),
                            6, 0.5, 0.4, 0.5, 0.02);
                }
                if (attacker instanceof Player p) {
                    if (p instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("notice.projectzero.wyvern.calm_broken")
                                .withStyle(ChatFormatting.RED), true);
                    }
                    if (!p.isCreative() && !p.isSpectator()) {
                        this.setTarget(p);
                    }
                }
            } else if (!isWildAdult() && calmRetryCooldown <= 0) {
                float threshold = this.getMaxHealth() * WyvernRules.TAME_CALM_HEALTH_FRACTION;
                if (this.getHealth() <= threshold && (prevHealth > threshold || attacker instanceof Player)) {
                    enterCalm(attacker instanceof Player p ? p : null);
                }
            }
        } else if (isTamed() && isSitting() && attacker instanceof LivingEntity living && !isFriendlyTo(living)) {
            setSitting(false);
        }
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Wild adult wyverns reject all taming food and saddles (§23f).
        if (isWildAdult()) {
            if (!this.level().isClientSide()
                    && (WyvernRules.isTamingMeat(stack) || stack.is(ModItems.WYVERN_SADDLE.get()))) {
                player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.wild_adult_reject")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            return super.mobInteract(player, hand);
        }

        // Wild young wyvern: feed raw beast meat while calm to build trust.
        if (!isTamed()) {
            if (WyvernRules.isTamingMeat(stack)) {
                if (this.level().isClientSide()) {
                    return InteractionResult.SUCCESS;
                }
                if (!isCalm()) {
                    player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.too_hostile")
                            .withStyle(ChatFormatting.GRAY), true);
                    return InteractionResult.CONSUME;
                }
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                int nextTrust = trust() + 1;
                int required = trustRequired();
                this.entityData.set(DATA_TRUST, nextTrust);
                this.entityData.set(DATA_CALM_TICKS, WyvernRules.TAME_CALM_TICKS);
                this.heal(WyvernRules.TAME_FEED_HEAL);
                this.level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT,
                        SoundSource.NEUTRAL, 0.9F, 0.95F + this.random.nextFloat() * 0.15F);
                alertNearbyWildWyverns(player);

                if (nextTrust >= required) {
                    tameTo(player);
                } else {
                    if (this.level() instanceof ServerLevel sLevel) {
                        sLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                getX(), getY() + getBbHeight() * 0.6, getZ(),
                                7, 0.5, 0.35, 0.5, 0.02);
                    }
                    player.displayClientMessage(Component.translatable(
                            "notice.projectzero.wyvern.trust", nextTrust, required)
                            .withStyle(ChatFormatting.AQUA), true);
                }
                return InteractionResult.CONSUME;
            }
            return super.mobInteract(player, hand);
        }

        // Tamed wyvern interactions (owner only).
        if (!isOwnedBy(player)) {
            return super.mobInteract(player, hand);
        }

        // Feed raw beast meat to heal, keep fed, and speed up growth (§23f).
        if (WyvernRules.isTamingMeat(stack) && hand == InteractionHand.MAIN_HAND) {
            if (this.level().isClientSide()) return InteractionResult.SUCCESS;
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            this.heal(WyvernRules.TAMED_FEED_HEAL);
            this.fedTicks = Math.min(WyvernRules.MAX_FED_TICKS, this.fedTicks + WyvernRules.FED_TICKS_PER_MEAT);
            boolean growing = growthStage() != WyvernGrowthStage.ADULT;
            if (growing) {
                addGrowthTicks(WyvernRules.FEED_GROWTH_BOOST_TICKS, true);
            }
            this.level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT,
                    SoundSource.NEUTRAL, 0.9F, 1.0F);
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(ParticleTypes.HEART,
                        getX(), getY() + getBbHeight() * 0.65, getZ(),
                        5, 0.4, 0.3, 0.4, 0.02);
            }
            if (growing) {
                int pct = Math.round(growthProgress() * 100.0F);
                player.displayClientMessage(Component.translatable(
                        "notice.projectzero.wyvern.fed_growth",
                        Component.translatable("wyvern.projectzero.stage." + growthStage().id()), pct)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.CONSUME;
        }

        // Put saddle on with use (owner only, tamed, not yet saddled).
        if (stack.is(ModItems.WYVERN_SADDLE.get()) && !isSaddled() && hand == InteractionHand.MAIN_HAND) {
            if (this.level().isClientSide()) return InteractionResult.SUCCESS;
            ItemStack equipped = stack.copyWithCount(1);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            setSaddleStack(equipped);
            this.level().playSound(null, blockPosition(), SoundEvents.HORSE_SADDLE,
                    SoundSource.NEUTRAL, 0.9F, 0.95F);
            player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.saddled")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Remove saddle with shears (owner only, saddled).
        if (stack.getItem() instanceof ShearsItem && isSaddled() && hand == InteractionHand.MAIN_HAND) {
            if (this.level().isClientSide()) return InteractionResult.SUCCESS;
            ItemStack removed = saddleStack().copy();
            setSaddleStack(ItemStack.EMPTY);
            if (!removed.isEmpty() && !player.getInventory().add(removed)) {
                this.spawnAtLocation(removed);
            }
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
            this.level().playSound(null, blockPosition(), SoundEvents.SHEEP_SHEAR,
                    SoundSource.NEUTRAL, 0.9F, 1.0F);
            player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.unsaddled")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Sneak + empty main hand toggles sitting.
        if (player.isShiftKeyDown() && stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide()) {
                boolean nextSit = !isSitting();
                setSitting(nextSit);
                player.displayClientMessage(Component.translatable(
                        nextSit ? "notice.projectzero.wyvern.sit" : "notice.projectzero.wyvern.stand")
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // Sneak + non-empty hand opens the tiny wyvern inventory screen (also opens with E while riding).
        if (player.isShiftKeyDown() && !stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide()) {
                openCustomInventoryScreen(player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isTamed();
    }

    @Override
    public boolean shouldDropExperience() {
        return !isTamed();
    }

    @Override
    protected boolean shouldDropLoot() {
        return !isTamed();
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        // Saddle always drops when the wyvern dies, even though tamed wyverns never drop parts (§23f).
        ItemStack saddle = saddleStack();
        if (!saddle.isEmpty()) {
            this.spawnAtLocation(saddle.copy());
            setSaddleStack(ItemStack.EMPTY);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        // Wing-glide slow descent over Shattered Sky Plateau chasms.
        Vec3 dm = this.getDeltaMovement();
        if (!this.onGround() && dm.y < -0.18) {
            this.setDeltaMovement(dm.x, -0.18, dm.z);
        }
        if (!this.level().isClientSide) {
            if (calmRetryCooldown > 0) calmRetryCooldown--;
            int calm = calmTicks();
            if (calm > 0) {
                if (isTamed()) {
                    this.entityData.set(DATA_CALM_TICKS, 0);
                } else {
                    this.entityData.set(DATA_CALM_TICKS, calm - 1);
                    this.setTarget(null);
                    this.getNavigation().stop();
                }
            }
            if (isTamed()) {
                // Passive growth while fed (3 in-game days to adult; pauses when unfed).
                if (fedTicks > 0) {
                    fedTicks--;
                    if (growthStage() != WyvernGrowthStage.ADULT) {
                        addGrowthTicks(1, true);
                    }
                }
                LivingEntity target = this.getTarget();
                if (target != null && (isFriendlyTo(target) || (target instanceof Player && target != getLastHurtByMob()))) {
                    // Tamed wyverns never proactively target players or allies.
                    LivingEntity owner = getOwner();
                    if (owner == null || (owner.getLastHurtByMob() != target && owner.getLastHurtMob() != target)) {
                        this.setTarget(null);
                    }
                }
            }
            attackController.tick();
        } else {
            tickAnimationState();
        }
    }

    private void tickAnimationState() {
        wingFoldO = wingFold;
        boolean folded = this.onGround() || this.isInWater() || this.isCalm() || this.isSitting();
        float target = folded ? 1F : 0F;
        wingFold += (target - wingFold) * WyvernRules.WING_FOLD_RATE;

        tailSwingO = tailSwing;
        float turn = Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO) * Mth.DEG_TO_RAD;
        tailVel = tailVel * WyvernRules.TAIL_SPRING_DAMPING - turn * WyvernRules.TAIL_SPRING_PUSH - tailSwing * WyvernRules.TAIL_SPRING_STIFFNESS;
        tailSwing = Mth.clamp(tailSwing + tailVel, -0.9F, 0.9F);
    }

    /** 1 when standing/calm/sitting (wings folded into front legs), 0 in flight. Client side. */
    public float wingFold(float partialTick) {
        return Mth.lerp(partialTick, wingFoldO, wingFold);
    }

    /** Spring lag of the tail and neck after a turn, in radians. Client side. */
    public float tailSwing(float partialTick) {
        return Mth.lerp(partialTick, tailSwingO, tailSwing);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID ownerId = getOwnerUUID();
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putInt("Trust", trust());
        tag.putInt("TrustRequired", this.entityData.get(DATA_TRUST_REQUIRED));
        tag.putInt("CalmTicks", calmTicks());
        tag.putBoolean("Sitting", isSitting());
        tag.putBoolean("WildAdult", this.entityData.get(DATA_WILD_ADULT));
        tag.putInt("GrowthTicks", growthTicks());
        tag.putInt("GrowthStage", this.entityData.get(DATA_GROWTH_STAGE));
        tag.putInt("FedTicks", fedTicks);
        ItemStack saddle = saddleStack();
        if (!saddle.isEmpty()) {
            tag.put("Saddle", saddle.save(this.registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            setOwnerUUID(tag.getUUID("Owner"));
        } else {
            setOwnerUUID(null);
        }
        this.entityData.set(DATA_TRUST, tag.getInt("Trust"));
        this.entityData.set(DATA_TRUST_REQUIRED, tag.getInt("TrustRequired"));
        this.entityData.set(DATA_CALM_TICKS, tag.getInt("CalmTicks"));
        this.entityData.set(DATA_SITTING, tag.getBoolean("Sitting"));
        this.entityData.set(DATA_WILD_ADULT, tag.getBoolean("WildAdult"));
        int savedGrowth = tag.getInt("GrowthTicks");
        this.entityData.set(DATA_GROWTH_TICKS, savedGrowth);
        WyvernGrowthStage stage = tag.contains("GrowthStage")
                ? WyvernGrowthStage.byIndex(tag.getInt("GrowthStage"))
                : WyvernGrowthStage.fromGrowthTicks(savedGrowth);
        this.fedTicks = tag.getInt("FedTicks");
        this.entityData.set(DATA_GROWTH_STAGE, stage.index());
        if (tag.contains("Saddle", CompoundTag.TAG_COMPOUND)) {
            setSaddleStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("Saddle")));
        } else {
            setSaddleStack(ItemStack.EMPTY);
        }
        applyGrowthAttributes(stage);
        this.refreshDimensions();
        if (isTamed()) {
            setPersistenceRequired();
        }
    }

    // ---- EnemyAttackMob implementation ----

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        if (isCalm() || isSitting() || isVehicle()) return false;
        if (isTamed() && isFriendlyTo(target)) return false;
        return true;
    }

    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        if (!isTamed()) return defaultValid;
        if (isFriendlyTo(candidate)) return false;
        return candidate == this.getTarget();
    }

    // ---- Wyvern AI goals ----

    private static final class WyvernSitGoal extends Goal {
        private final YoungWyvernEntity wyvern;

        private WyvernSitGoal(YoungWyvernEntity wyvern) {
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (wyvern.isVehicle()) return false;
            return (wyvern.isTamed() && wyvern.isSitting()) || wyvern.isCalm();
        }

        @Override
        public void start() {
            wyvern.getNavigation().stop();
        }

        @Override
        public void tick() {
            wyvern.getNavigation().stop();
            wyvern.setDeltaMovement(wyvern.getDeltaMovement().multiply(0.5, 1.0, 0.5));
        }
    }

    private static final class WyvernApproachGoal extends EnemyApproachGoal {
        private final YoungWyvernEntity wyvern;

        private WyvernApproachGoal(YoungWyvernEntity wyvern, EnemyAttackController controller,
                                   double speedModifier, double preferredDistance, float strafeSpeed) {
            super(wyvern, controller, speedModifier, preferredDistance, strafeSpeed);
            this.wyvern = wyvern;
        }

        @Override
        public boolean canUse() {
            if (wyvern.isCalm() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            return super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            if (wyvern.isCalm() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            return super.canContinueToUse();
        }
    }

    private static final class WyvernStrollGoal extends WaterAvoidingRandomStrollGoal {
        private final YoungWyvernEntity wyvern;

        private WyvernStrollGoal(YoungWyvernEntity wyvern, double speed) {
            super(wyvern, speed);
            this.wyvern = wyvern;
        }

        @Override
        public boolean canUse() {
            if (wyvern.isCalm() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            return super.canUse();
        }
    }

    private static final class WyvernFollowOwnerGoal extends Goal {
        private final YoungWyvernEntity wyvern;
        private @Nullable LivingEntity owner;
        private int timeToRecalcPath;

        private WyvernFollowOwnerGoal(YoungWyvernEntity wyvern) {
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            if (wyvern.getTarget() != null) return false;
            LivingEntity o = wyvern.getOwner();
            if (o == null || o.isSpectator() || o.level() != wyvern.level()) return false;
            if (wyvern.distanceToSqr(o) < WyvernRules.FOLLOW_START_DIST * WyvernRules.FOLLOW_START_DIST) return false;
            this.owner = o;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle() || wyvern.getTarget() != null) return false;
            if (owner == null || !owner.isAlive() || owner.level() != wyvern.level()) return false;
            return wyvern.distanceToSqr(owner) > WyvernRules.FOLLOW_STOP_DIST * WyvernRules.FOLLOW_STOP_DIST;
        }

        @Override
        public void start() {
            timeToRecalcPath = 0;
        }

        @Override
        public void stop() {
            owner = null;
            wyvern.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (owner == null) return;
            wyvern.getLookControl().setLookAt(owner, 15.0F, (float) wyvern.getMaxHeadXRot());
            if (--timeToRecalcPath > 0) return;
            timeToRecalcPath = 10;

            double distSq = wyvern.distanceToSqr(owner);
            if (distSq >= WyvernRules.FOLLOW_TELEPORT_DIST * WyvernRules.FOLLOW_TELEPORT_DIST) {
                tryTeleportNearOwner(owner);
            } else {
                wyvern.getNavigation().moveTo(owner, WyvernRules.FOLLOW_SPEED_MOD);
            }
        }

        private void tryTeleportNearOwner(LivingEntity o) {
            BlockPos center = o.blockPosition();
            for (int i = 0; i < 12; i++) {
                int dx = wyvern.getRandom().nextIntBetweenInclusive(-4, 4);
                int dz = wyvern.getRandom().nextIntBetweenInclusive(-4, 4);
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                int dy = wyvern.getRandom().nextIntBetweenInclusive(-2, 2);
                BlockPos pos = center.offset(dx, dy, dz);
                BlockState below = wyvern.level().getBlockState(pos.below());
                if (below.isFaceSturdy(wyvern.level(), pos.below(), net.minecraft.core.Direction.UP)
                        && wyvern.level().noCollision(wyvern, wyvern.getBoundingBox().move(
                        pos.getX() + 0.5 - wyvern.getX(), pos.getY() - wyvern.getY(), pos.getZ() + 0.5 - wyvern.getZ()))) {
                    wyvern.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, wyvern.getYRot(), wyvern.getXRot());
                    wyvern.getNavigation().stop();
                    return;
                }
            }
        }
    }

    private static final class WyvernOwnerHurtByTargetGoal extends TargetGoal {
        private final YoungWyvernEntity wyvern;
        private @Nullable LivingEntity ownerLastHurtBy;
        private int timestamp;

        private WyvernOwnerHurtByTargetGoal(YoungWyvernEntity wyvern) {
            super(wyvern, false);
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            LivingEntity owner = wyvern.getOwner();
            if (owner == null) return false;
            this.ownerLastHurtBy = owner.getLastHurtByMob();
            int i = owner.getLastHurtByMobTimestamp();
            return i != this.timestamp
                    && this.ownerLastHurtBy != null
                    && !wyvern.isFriendlyTo(this.ownerLastHurtBy)
                    && this.canAttack(this.ownerLastHurtBy, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.ownerLastHurtBy);
            LivingEntity owner = wyvern.getOwner();
            if (owner != null) {
                this.timestamp = owner.getLastHurtByMobTimestamp();
            }
            super.start();
        }
    }

    private static final class WyvernOwnerHurtTargetGoal extends TargetGoal {
        private final YoungWyvernEntity wyvern;
        private @Nullable LivingEntity ownerLastHurt;
        private int timestamp;

        private WyvernOwnerHurtTargetGoal(YoungWyvernEntity wyvern) {
            super(wyvern, false);
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            LivingEntity owner = wyvern.getOwner();
            if (owner == null) return false;
            this.ownerLastHurt = owner.getLastHurtMob();
            int i = owner.getLastHurtMobTimestamp();
            return i != this.timestamp
                    && this.ownerLastHurt != null
                    && !wyvern.isFriendlyTo(this.ownerLastHurt)
                    && this.canAttack(this.ownerLastHurt, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.ownerLastHurt);
            LivingEntity owner = wyvern.getOwner();
            if (owner != null) {
                this.timestamp = owner.getLastHurtMobTimestamp();
            }
            super.start();
        }
    }

    private static final class WyvernHurtByTargetGoal extends HurtByTargetGoal {
        private final YoungWyvernEntity wyvern;

        private WyvernHurtByTargetGoal(YoungWyvernEntity wyvern) {
            super(wyvern);
            this.wyvern = wyvern;
        }

        @Override
        public boolean canUse() {
            if (wyvern.isCalm() || wyvern.isVehicle()) return false;
            LivingEntity attacker = wyvern.getLastHurtByMob();
            if (wyvern.isTamed() && wyvern.isFriendlyTo(attacker)) return false;
            return super.canUse();
        }
    }
}
