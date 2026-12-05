package com.projectzero.mobs.ape;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Mist Macaque (D-rank, Beast): agile troop monkey on Sky Pillars tops that snatches one hotbar
 * item (never armor, offhand, or held weapon) and flees across the cliffs. Never deletes items
 * (persisted in NBT, dropped on death or escape despawn).
 */
public class MistMacaqueEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "mist_macaque";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(MistMacaqueEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(MistMacaqueEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(MistMacaqueEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private boolean hasStolen = false;
    private ItemStack stolenStack = ItemStack.EMPTY;
    private int fleeTicks = 0;

    public MistMacaqueEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 9;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ApeRules.MACAQUE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ApeRules.MACAQUE_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, ApeRules.MACAQUE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.1, 2.4, 0.5F) {
            @Override public boolean canUse() { return fleeTicks <= 0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return fleeTicks <= 0 && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (spawnType == MobSpawnType.NATURAL && !MobScaling.isScaled(this)) {
            MobScaling.apply(this, GateRank.D, GateRank.D.randomLevel(level.getRandom()));
        }
        return res;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        if (fleeTicks > 0) fleeTicks--;
        onBridgeShakeHook();
        attackController.tick();
    }

    /** Hook for shaking physics rope bridges (§15 / §22c) when bridge entities are added. */
    protected void onBridgeShakeHook() {
        // TODO: shake nearby rope bridge entity when §15 physics bridges exist.
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return fleeTicks <= 0;
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (fleeTicks > 0 && target != null && target.isAlive()) {
            Vec3 away = this.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1.0, 0.0, 0.0);
            Vec3 dest = this.position().add(away.normalize().scale(9.0));
            if (this.tickCount % 5 == 0) {
                this.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.3);
            }
        }
        if (!stolenStack.isEmpty() && this.level() instanceof ServerLevel sLevel) {
            Player nearest = sLevel.getNearestPlayer(this, ApeRules.MACAQUE_ESCAPE_DIST + 4.0);
            if (nearest == null || nearest.distanceTo(this) > ApeRules.MACAQUE_ESCAPE_DIST) {
                dropStolenStack();
                this.discard();
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!"snatch_swipe".equals(attack.id())) return;
        if (hasStolen || !stolenStack.isEmpty() || !(target instanceof ServerPlayer player)) return;
        if (this.random.nextDouble() >= ApeRules.MACAQUE_THEFT_CHANCE) return;

        Inventory inv = player.getInventory();
        int heldSlot = inv.selected;
        List<Integer> hotbarSlots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (i == heldSlot) continue;
            ItemStack st = inv.items.get(i);
            if (st.isEmpty()) continue;
            if (EnchantmentHelper.has(st, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) continue;
            hotbarSlots.add(i);
        }
        if (hotbarSlots.isEmpty()) return;

        int slot = hotbarSlots.get(this.random.nextInt(hotbarSlots.size()));
        ItemStack taken = inv.items.get(slot).copy();
        inv.items.set(slot, ItemStack.EMPTY);
        inv.setChanged();
        player.inventoryMenu.broadcastChanges();

        hasStolen = true;
        stolenStack = taken;
        fleeTicks = ApeRules.MACAQUE_FLEE_TICKS;
        this.setItemSlot(EquipmentSlot.OFFHAND, taken.copy());
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);

        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 0.5, this.getZ(),
                    SoundEvents.ITEM_PICKUP, SoundSource.HOSTILE, 0.9F, 1.5F);
        }
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.macaque_theft",
                        taken.getHoverName(), taken.getCount()).withStyle(ChatFormatting.YELLOW)));
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide()) {
            dropStolenStack();
            if (source.getEntity() instanceof ServerPlayer player
                    && com.projectzero.sect.SectTrialService.isInTrial(player, com.projectzero.sect.SectTrialService.TRIAL_RELICS)
                    && this.random.nextDouble() < ApeRules.MACAQUE_RELIC_DROP_CHANCE
                    && this.level() instanceof ServerLevel sLevel) {
                ItemEntity relic = new ItemEntity(sLevel, this.getX(), this.getY() + 0.4, this.getZ(),
                        new ItemStack(ModItems.STOLEN_SECT_RELIC.get()));
                relic.setDefaultPickUpDelay();
                sLevel.addFreshEntity(relic);
            }
        }
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide() && reason == RemovalReason.DISCARDED && !stolenStack.isEmpty()) {
            dropStolenStack();
        }
        super.remove(reason);
    }

    private void dropStolenStack() {
        if (stolenStack.isEmpty() || !(this.level() instanceof ServerLevel sLevel)) return;
        ItemStack toDrop = stolenStack.copy();
        stolenStack = ItemStack.EMPTY;
        this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        ItemEntity drop = new ItemEntity(sLevel, this.getX(), this.getY() + 0.4, this.getZ(), toDrop);
        drop.setDefaultPickUpDelay();
        sLevel.addFreshEntity(drop);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("HasStolen", hasStolen);
        tag.putInt("FleeTicks", fleeTicks);
        if (!stolenStack.isEmpty()) {
            tag.put("StolenItem", stolenStack.save(this.registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hasStolen = tag.getBoolean("HasStolen");
        fleeTicks = tag.getInt("FleeTicks");
        if (tag.contains("StolenItem")) {
            stolenStack = ItemStack.parseOptional(this.registryAccess(), tag.getCompound("StolenItem"));
            this.setItemSlot(EquipmentSlot.OFFHAND, stolenStack.copy());
            this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        }
    }

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
    @Override public String debugLabel() { return "MistMacaque"; }
}
