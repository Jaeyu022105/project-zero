package com.projectzero.magic.tower;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.fx.Fx;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The mages of the Azure Spire (MAGIC-COMBAT-PLAN §10c): examiner, tailor, archivist, and the
 * trial-only candidates and doubles. They wear real mage robes (the robe model renders on them).
 * Invulnerable outside the trial stages that let them be hit; the examiner fights the Circle duel
 * through the enemy attack framework (data in {@code enemy_attacks/spire_examiner/}).
 */
public class SpireMageEntity extends PathfinderMob implements DialogueSpeaker, EnemyAttackMob {
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(SpireMageEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_DUEL =
            SynchedEntityData.defineId(SpireMageEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(SpireMageEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(SpireMageEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(SpireMageEntity.class, EntityDataSerializers.INT);

    private static final Map<UUID, Long> WARNED = new ConcurrentHashMap<>();

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private @Nullable BlockPos homePost;
    /** Doubles and candidates exist only for one trial; they never survive a reload. */
    private boolean trialOnly;
    private int blinkCooldown;
    private int rayCooldown;

    public SpireMageEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MagicRules.EXAMINER_BASE_HP)
                .add(Attributes.ATTACK_DAMAGE, MagicRules.EXAMINER_BASE_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, SpireRole.TAILOR.ordinal());
        builder.define(DATA_DUEL, false);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    // ---- role and gear ----

    public SpireRole role() {
        return SpireRole.byOrdinal(entityData.get(DATA_ROLE));
    }

    public void setRole(SpireRole role) {
        entityData.set(DATA_ROLE, role.ordinal());
        setCustomName(Component.translatable(role.titleKey()));
        setCustomNameVisible(false);
        Item[] core = MageArmor.coreItems();
        EquipmentSlot[] slots = MageArmor.CORE;
        for (int i = 0; i < core.length && i < slots.length; i++) {
            ItemStack piece = MageArmor.create(core[i], role.robes);
            setItemSlot(slots[i], piece);
            setDropChance(slots[i], 0F);
        }
        setItemSlot(EquipmentSlot.MAINHAND, role.staff ? new ItemStack(ModItems.APPRENTICE_STAFF.get())
                : role == SpireRole.CANDIDATE ? new ItemStack(ModItems.APPRENTICE_WAND.get()) : ItemStack.EMPTY);
        setDropChance(EquipmentSlot.MAINHAND, 0F);
    }

    public @Nullable BlockPos homePost() {
        return homePost;
    }

    public void setHomePost(@Nullable BlockPos pos) {
        homePost = pos == null ? null : pos.immutable();
    }

    public void markTrialOnly() {
        trialOnly = true;
    }

    public boolean isDueling() {
        return entityData.get(DATA_DUEL);
    }

    public void setDueling(boolean duel) {
        entityData.set(DATA_DUEL, duel);
        if (!duel) {
            setTarget(null);
            attackController.reset();
        }
    }

    // ---- AI ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnemyApproachGoal(this, attackController, 1.0, 7.0, 0.5F) {
            @Override
            public boolean canUse() {
                return isDueling() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isDueling() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        if (isDueling()) {
            attackController.tick();
            tickBlink();
            return;
        }
        if (role() == SpireRole.CANDIDATE) {
            tickCandidate();
            return;
        }
        if (DialogueService.isEntityTalking(this) || CircleTrialService.holds(this)) {
            getNavigation().stop();
            return;
        }
        if (homePost != null && tickCount % 20 == 0) {
            double d = distanceToSqr(homePost.getX() + 0.5, homePost.getY() + 1.0, homePost.getZ() + 0.5);
            if (d > 9.0) getNavigation().moveTo(homePost.getX() + 0.5, homePost.getY() + 1.0, homePost.getZ() + 0.5, 0.8);
        }
    }

    /** In a duel the examiner blinks away when crowded (§5d Blink, the same flash the player's makes). */
    private void tickBlink() {
        if (blinkCooldown > 0) {
            blinkCooldown--;
            return;
        }
        LivingEntity t = getTarget();
        if (t == null || distanceToSqr(t) > 9.0 || !attackController.isIdle()) return;
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
        away = away.normalize().yRot((random.nextFloat() - 0.5F) * 1.6F).scale(6.0);
        Vec3 to = position().add(away);
        Vec3 from = position();
        if (randomTeleport(to.x, to.y, to.z, false)) {
            ModNetwork.sendToTrackingEntity(this, new SpellFxPacket(SpellFxPacket.KIND_BLINK, from.x, from.y, from.z,
                    getX(), getY(), getZ(), 0.6F, MagicElement.ARCANE.edge, 8, 0));
            // TODO(sound): our own blink.
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 1.6F);
            blinkCooldown = MagicRules.EXAMINER_BLINK_COOLDOWN;
        }
    }

    /** NPC candidates fire a mana ray at the nearest wave mob (direct hit, so it never strays into players). */
    private void tickCandidate() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (getHealth() < getMaxHealth() * MagicRules.CANDIDATE_DOWNED) {
            getNavigation().stop();
            return;
        }
        Mob foe = CircleTrialService.nearestWaveMob(this);
        if (foe == null) return;
        getLookControl().setLookAt(foe, 30F, 30F);
        if (distanceToSqr(foe) > 100.0) getNavigation().moveTo(foe, 0.9);
        else getNavigation().stop();
        if (--rayCooldown > 0 || distanceToSqr(foe) > 256.0 || !hasLineOfSight(foe)) return;
        rayCooldown = MagicRules.CANDIDATE_RAY_TICKS + random.nextInt(15);
        swing(InteractionHand.MAIN_HAND);
        Vec3 from = getEyePosition();
        ModNetwork.sendToTrackingEntity(this, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z,
                foe.getX(), foe.getY(0.6), foe.getZ(), 0.08F, MagicElement.ARCANE.edge, 6, 0));
        foe.hurt(damageSources().indirectMagic(this, this), foe.getMaxHealth() * MagicRules.CANDIDATE_RAY);
        sl.sendParticles(Fx.spark(MagicElement.ARCANE.edge, 0.8F), foe.getX(), foe.getY(0.6), foe.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
    }

    // ---- damage ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide()) return false;
        if (isDueling()) return super.hurt(source, amount);
        if (role() == SpireRole.CANDIDATE && source.getEntity() instanceof Mob m && CircleTrialService.isWaveMob(m)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() instanceof ServerPlayer p) {
            if (CircleTrialService.readingHit(this, p)) return false;
            if (trialOnly) return false;
            if (p.getAbilities().instabuild) return super.hurt(source, amount);
            long now = level().getGameTime();
            Long last = WARNED.get(p.getUUID());
            if (last == null || now - last > 200) {
                WARNED.put(p.getUUID(), now);
                SpireStanding.add(p, -MagicRules.STANDING_HOSTILE);
                p.sendSystemMessage(Component.translatable("magic.projectzero.spire.hostile").withStyle(ChatFormatting.RED));
            }
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {}

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (trialOnly || isDueling()) return InteractionResult.PASS;
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            DialogueService.open(this, sp);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable DialogueView open(ServerPlayer player) {
        return SpireDialogue.open(this, player);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        return SpireDialogue.choose(this, player, optionId);
    }

    // ---- save ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("SpireRole", role().id);
        tag.putBoolean("TrialOnly", trialOnly);
        if (homePost != null) {
            tag.putInt("HomeX", homePost.getX());
            tag.putInt("HomeY", homePost.getY());
            tag.putInt("HomeZ", homePost.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        SpireRole r = SpireRole.byId(tag.getString("SpireRole"));
        if (r != null) entityData.set(DATA_ROLE, r.ordinal());
        trialOnly = tag.getBoolean("TrialOnly");
        if (tag.contains("HomeX")) homePost = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
    }

    @Override
    public void tick() {
        super.tick();
        // A trial double or candidate left over from a crash or reload goes away quietly.
        if (!level().isClientSide() && trialOnly && tickCount > 20 && !CircleTrialService.owns(this)) discard();
    }

    // ---- EnemyAttackMob (the examiner's duel) ----

    @Override
    public String enemyMobKey() {
        return "spire_examiner";
    }

    @Override
    public EnemyAttackController attackController() {
        return attackController;
    }

    @Override
    public String syncedAttackId() {
        return entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public void setSyncedAttackId(String attackId) {
        entityData.set(DATA_ATTACK_ID, attackId);
    }

    @Override
    public EnemyAttackPhase syncedAttackPhase() {
        return EnemyAttackPhase.byOrdinal(entityData.get(DATA_ATTACK_PHASE));
    }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) {
        entityData.set(DATA_ATTACK_PHASE, phase.ordinal());
    }

    @Override
    public int syncedPhaseTick() {
        return entityData.get(DATA_PHASE_TICK);
    }

    @Override
    public void setSyncedPhaseTick(int tick) {
        entityData.set(DATA_PHASE_TICK, tick);
    }

    /** Higher Circles cast faster: 2 ticks off every wind-up per Circle above II. */
    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return -2 * Math.max(0, CircleTrialService.duelCircle(this) - 2);
    }

    @Override
    public String debugLabel() {
        return "SpireExaminer";
    }
}
