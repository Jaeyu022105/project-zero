package com.projectzero.peoples;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.npc.anim.NpcWalkStyle;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.NpcPlaces;
import com.projectzero.npc.schedule.NpcSchedule;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * An elf or a dwarf (DESIGN-DOCUMENT.md §51). They keep a day like the people of the human towns, with their own hours,
 * work, wares and talk, and belong to a name stone in the wall of their home. The master of each people fights in the
 * last Grandmaster trial ({@link FolkTrials}); apart from that nobody can be hurt.
 */
public class FolkEntity extends TownsfolkEntity implements EnemyAttackMob {
    private static final EntityDataAccessor<String> DATA_ROLE = SynchedEntityData.defineId(FolkEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_DUEL = SynchedEntityData.defineId(FolkEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_ATTACK = SynchedEntityData.defineId(FolkEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(FolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK = SynchedEntityData.defineId(FolkEntity.class, EntityDataSerializers.INT);
    private static final EntityDimensions ELF = EntityDimensions.scalable(0.6F, 1.95F).withEyeHeight(1.76F);
    private static final EntityDimensions DWARF = EntityDimensions.scalable(0.75F, 1.5F).withEyeHeight(1.3F);

    private final EnemyAttackController attacks = new EnemyAttackController(this, this);
    private @Nullable BlockPos stone;

    public FolkEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TownsfolkEntity.createAttributes().add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 4).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, FolkRole.VILLAGER.id());
        builder.define(DATA_DUEL, false);
        builder.define(DATA_ATTACK, "");
        builder.define(DATA_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ROLE.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (pose == Pose.SLEEPING) return super.getDefaultDimensions(pose);
        return people() == People.ELVES ? ELF : DWARF;
    }

    public FolkRole role() { return FolkRole.byId(entityData.get(DATA_ROLE)); }

    public People people() { return role().people(); }

    public void setRole(FolkRole role) {
        entityData.set(DATA_ROLE, role.id());
        setJob(role.like());
        refreshDimensions();
    }

    /** Gives somebody their life: what they do, where, and the stone with their name on it. */
    void settle(FolkRole role, NpcPlaces places, BlockPos stone, String name) {
        setRole(role);
        this.places = places.copy();
        this.stone = stone.immutable();
        if (name.isEmpty()) {
            // nobody in a settlement shares a name while there are names left
            int first = stone.hashCode() * 31 + getUUID().hashCode(), n = 0;
            var others = level().getEntitiesOfClass(FolkEntity.class, new net.minecraft.world.phys.AABB(stone).inflate(200), o -> o != this && o.hasCustomName())
                    .stream().map(TownsfolkEntity::folkName).collect(java.util.stream.Collectors.toSet());
            while (n < 19 && others.contains(people().name(first + n))) n++;
            name = people().name(first + n);
        }
        nameFolk(name);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, propFor(role.schedule().blockAt(level().getDayTime())));
    }

    @Override
    public String folkName() {
        if (!hasCustomName()) nameFolk(people().name(getUUID().hashCode()));
        return super.folkName();
    }

    // ------------------------------------------------------------------ the day

    @Override
    public NpcSchedule npcSchedule() { return role().schedule(); }

    @Override
    public NpcActivity resolveActivity(ScheduleBlock block, long dayTime) {
        if (practising(block, dayTime)) return NpcActivity.DRILL_YARD;
        return block == ScheduleBlock.WORK ? role().work() : npcSchedule().defaultActivityFor(block, dayTime);
    }

    /** Somebody with a place to practise (the thane, on the rune ring) spends the first and the last hours of work there. */
    private boolean practising(ScheduleBlock block, long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return block == ScheduleBlock.WORK && npcPlaces().dawnSpot() != null && (t < FolkRules.PRACTICE_UNTIL || t >= FolkRules.PRACTICE_AGAIN);
    }

    @Override
    public @Nullable BlockPos resolveDestination(ScheduleBlock block, long dayTime) {
        return practising(block, dayTime) ? npcPlaces().dawnSpot() : super.resolveDestination(block, dayTime);
    }

    @Override
    protected ItemStack propFor(ScheduleBlock block) {
        if (inDuel()) return getMainHandItem();
        return block == ScheduleBlock.WORK ? role().prop() : ItemStack.EMPTY;
    }

    @Override
    public @Nullable String shopId() { return role().shop(); }

    @Override
    public String scheduleRoleLabel() { return role().title().getString(); }

    @Override
    public boolean pauseSchedule() { return inDuel(); }

    @Override
    public NpcWalkStyle walkStyle() {
        return role() == FolkRole.SPIRIT_ELDER || role() == FolkRole.CHRONICLER ? NpcWalkStyle.SLOW : super.walkStyle();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new EnemyApproachGoal(this, attacks, 1.25, 2.8, 0.5F) {
            @Override
            public boolean canUse() { return inDuel() && super.canUse(); }

            @Override
            public boolean canContinueToUse() { return inDuel() && super.canContinueToUse(); }
        });
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        if (inDuel()) {
            attacks.tick();
            return;
        }
        // one person to a stone: if it has called somebody else in the meantime, this one goes
        if (tickCount % 100 == 0 && stone != null && level().isLoaded(stone)
                && level().getBlockEntity(stone) instanceof FolkMarkerBlockEntity be && !be.belongsTo(this)) discard();
    }

    // ------------------------------------------------------------------ talk

    @Override
    public String factionId() { return people().faction(); }

    @Override
    public DialogueView open(ServerPlayer player) { return FolkDialogue.open(this, player); }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) { return FolkDialogue.choose(this, player, optionId); }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || inDuel()) return InteractionResult.PASS;
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            if (FolkTrials.onInteract(sp, this)) return InteractionResult.CONSUME;
            DialogueService.open(this, sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    // ------------------------------------------------------------------ the duel

    public boolean inDuel() { return entityData.get(DATA_DUEL); }

    void setDuel(boolean duel) {
        entityData.set(DATA_DUEL, duel);
        if (duel) return;
        setTarget(null);
        attacks.reset();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (inDuel() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return FolkTrials.duelWith(this, source.getEntity()) && hurtForReal(source, amount);
        }
        return super.hurt(source, amount);
    }

    @Override
    public String enemyMobKey() { return role() == FolkRole.FORGE_THANE ? "forge_thane" : "bladesinger"; }

    @Override
    public EnemyAttackController attackController() { return attacks; }

    @Override
    public String syncedAttackId() { return entityData.get(DATA_ATTACK); }

    @Override
    public void setSyncedAttackId(String id) { entityData.set(DATA_ATTACK, id); }

    @Override
    public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(entityData.get(DATA_PHASE)); }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) { entityData.set(DATA_PHASE, phase.ordinal()); }

    @Override
    public int syncedPhaseTick() { return entityData.get(DATA_PHASE_TICK); }

    @Override
    public void setSyncedPhaseTick(int tick) { entityData.set(DATA_PHASE_TICK, tick); }

    @Override
    public String debugLabel() { return folkName(); }

    // ------------------------------------------------------------------ saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("FolkRole", role().id());
        if (stone != null) tag.putLong("NameStone", stone.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("FolkRole")) setRole(FolkRole.byId(tag.getString("FolkRole")));
        if (tag.contains("NameStone")) stone = BlockPos.of(tag.getLong("NameStone"));
    }
}
