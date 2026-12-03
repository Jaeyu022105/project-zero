package com.projectzero.association.npc;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hunter Association staff NPC (Receptionist, Quest Clerk, Appraiser, Lounge Hunter).
 * Stands at its saved home post, cannot be pushed or harmed in survival, never despawns,
 * and handles role interactions via right-click (TODO(claude-art): dialogue box).
 */
public class AssociationStaffEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(AssociationStaffEntity.class, EntityDataSerializers.INT);

    private static final int REISSUE_CONFIRM_TICKS = 200;
    private static final Map<UUID, Long> PENDING_REISSUE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_RUMOR = new ConcurrentHashMap<>();

    private final StaffRole role;
    private @Nullable BlockPos homePos;
    private float homeYaw;
    private String staffName = "";

    public AssociationStaffEntity(EntityType<? extends PathfinderMob> type, Level level, StaffRole role) {
        super(type, level);
        this.role = role;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public static void clearServerCaches() {
        PENDING_REISSUE.clear();
        LAST_RUMOR.clear();
    }

    public StaffRole role() {
        return role;
    }

    public int variant() {
        return entityData.get(DATA_VARIANT);
    }

    public void setVariant(int variant) {
        entityData.set(DATA_VARIANT, Math.floorMod(variant, 3));
    }

    public void setHomePost(BlockPos pos, float yaw) {
        this.homePos = pos.immutable();
        this.homeYaw = yaw;
    }

    public @Nullable BlockPos homePos() {
        return homePos;
    }

    public String staffName() {
        if (staffName.isEmpty()) {
            staffName = AssociationNpcNames.pick(role, random);
            setCustomName(Component.literal(staffName));
            setCustomNameVisible(false);
        }
        return staffName;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new ReturnToHomeGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        setPersistenceRequired();
        if (homePos == null) {
            homePos = blockPosition().immutable();
            homeYaw = getYRot();
        }
        if (role == StaffRole.LOUNGE_HUNTER && reason == MobSpawnType.SPAWN_EGG) {
            setVariant(random.nextInt(3));
        }
        staffName();
        return out;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
        // Staff stand firmly at their posts.
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() instanceof Player p && p.getAbilities().instabuild) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

        switch (role) {
            case RECEPTIONIST -> interactReceptionist(sp);
            case LOUNGE_HUNTER -> interactLoungeHunter(sp);
            case QUEST_CLERK -> interactQuestClerk(sp);
            case APPRAISER -> interactAppraiser(sp);
        }
        return InteractionResult.CONSUME;
    }

    /** Sends a formatted {@code <Role · Name> line} chat line in System colors (TODO(claude-art): dialogue box). */
    public void say(ServerPlayer player, Component line) {
        Component prefix = Component.literal("<" + role.displayName + " · " + staffName() + "> ")
                .withStyle(ChatFormatting.AQUA);
        player.sendSystemMessage(prefix.copy().append(line.copy().withStyle(ChatFormatting.WHITE)));
    }

    private void interactReceptionist(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        if (!AssociationService.registered(player)) {
            AssociationService.register(player);
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.7F, 1.15F);
            say(player, Component.translatable("dialogue.projectzero.association.receptionist.register",
                    player.getGameProfile().getName(), AssociationService.rank(player).name()));
            return;
        }
        if (!AssociationService.hasLicense(player)) {
            Long expires = PENDING_REISSUE.get(player.getUUID());
            if (player.isShiftKeyDown() && expires != null && now <= expires) {
                PENDING_REISSUE.remove(player.getUUID());
                if (AssociationService.reissue(player)) {
                    AssociationService.sync(player);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                            SoundSource.PLAYERS, 0.8F, 1.0F);
                    say(player, Component.translatable("dialogue.projectzero.association.receptionist.reissued",
                            AssociationRules.LICENSE_REISSUE_FEE));
                } else {
                    say(player, Component.translatable("dialogue.projectzero.association.receptionist.no_funds",
                            AssociationRules.LICENSE_REISSUE_FEE));
                }
            } else {
                PENDING_REISSUE.put(player.getUUID(), now + REISSUE_CONFIRM_TICKS);
                say(player, Component.translatable("dialogue.projectzero.association.receptionist.lost_license",
                        AssociationRules.LICENSE_REISSUE_FEE));
            }
            return;
        }
        HunterRank rank = AssociationService.rank(player);
        say(player, Component.translatable("dialogue.projectzero.association.receptionist.status", rank.name()));
    }

    private void interactLoungeHunter(ServerPlayer player) {
        int last = LAST_RUMOR.getOrDefault(player.getUUID(), -1);
        int pick = random.nextInt(AssociationNpcNames.LOUNGE_RUMOR_COUNT);
        if (pick == last) {
            pick = (pick + 1) % AssociationNpcNames.LOUNGE_RUMOR_COUNT;
        }
        LAST_RUMOR.put(player.getUUID(), pick);
        say(player, Component.translatable("dialogue.projectzero.association.lounge.rumor_" + pick));
    }

    private void interactQuestClerk(ServerPlayer player) {
        // Stage 3 wires full bounty slip stamping, delivery, and turn-in here.
        say(player, Component.translatable("dialogue.projectzero.association.clerk.no_slip"));
    }

    private void interactAppraiser(ServerPlayer player) {
        // Stage 4 opens AppraiserScreen here.
        if (!AssociationService.hasLicense(player)) {
            say(player, Component.translatable("dialogue.projectzero.association.appraiser.no_license"));
            return;
        }
        say(player, Component.translatable("dialogue.projectzero.association.appraiser.greeting"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
        tag.putString("StaffName", staffName());
        if (homePos != null) {
            tag.putInt("HomeX", homePos.getX());
            tag.putInt("HomeY", homePos.getY());
            tag.putInt("HomeZ", homePos.getZ());
            tag.putFloat("HomeYaw", homeYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) setVariant(tag.getInt("Variant"));
        if (tag.contains("StaffName")) {
            staffName = tag.getString("StaffName");
            if (!staffName.isEmpty()) {
                setCustomName(Component.literal(staffName));
                setCustomNameVisible(false);
            }
        }
        if (tag.contains("HomeX")) {
            homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
            homeYaw = tag.getFloat("HomeYaw");
        }
    }

    /** Walks the NPC back to its saved post if moved away. */
    private static final class ReturnToHomeGoal extends Goal {
        private final AssociationStaffEntity staff;

        ReturnToHomeGoal(AssociationStaffEntity staff) {
            this.staff = staff;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            BlockPos home = staff.homePos;
            return home != null && staff.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 2.25;
        }

        @Override
        public void start() {
            BlockPos home = staff.homePos;
            if (home != null) {
                staff.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            BlockPos home = staff.homePos;
            return home != null && !staff.getNavigation().isDone()
                    && staff.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 1.0;
        }
    }
}
