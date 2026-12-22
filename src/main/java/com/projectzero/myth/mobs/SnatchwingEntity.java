package com.projectzero.myth.mobs;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythRules;
import com.projectzero.myth.MythWorldData;
import com.projectzero.wave.base.WaveFlyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Snatchwing (Rank D–C, Beast — DESIGN-DOCUMENT.md §33e).
 * Dives in packs, steals the player's held item (never quest/story/soulbound or {@code #projectzero:unstealable}),
 * flies back to a cliff nest placed within 64 blocks on spawn, and deposits it there.
 * Killing the thief before deposit drops the item; nests decay after 3 days dropping everything.
 *
 * <p>Parts for Claude's model: {@code body, head, hair_veil, wing_l, wing_r, talon_l, talon_r, tail}.
 * Synced state: {@code carrying} (boolean), action byte from {@link WaveFlyer}.
 * TODO(claude-sound): replace vanilla phantom sounds with screeching cliff thief calls.
 */
public class SnatchwingEntity extends WaveFlyer {
    public static final TagKey<Item> UNSTEALABLE =
            TagKey.create(Registries.ITEM, ProjectZero.id("unstealable"));

    private static final EntityDataAccessor<Boolean> DATA_CARRYING =
            SynchedEntityData.defineId(SnatchwingEntity.class, EntityDataSerializers.BOOLEAN);

    private ItemStack stolen = ItemStack.EMPTY;
    private @Nullable BlockPos nestPos = null;
    private int stealCooldown = 20;

    public SnatchwingEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 18;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(34.0, 0.58)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRYING, false);
    }

    /** Model form: 2 shows the stolen bundle in its talons (f2_loot). */
    @Override
    public int waveForm() {
        return isCarrying() ? 2 : 1;
    }

    public boolean isCarrying() {
        return entityData.get(DATA_CARRYING);
    }

    public @Nullable BlockPos nestPos() {
        return nestPos;
    }

    @Override
    protected void addOwnGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> !isCarrying() && stealCooldown <= 0));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        if (level instanceof ServerLevel sl && nestPos == null) {
            nestPos = ensureNest(sl, blockPosition());
        }
        return out;
    }

    private BlockPos ensureNest(ServerLevel level, BlockPos around) {
        int r = MythRules.SNATCHWING_NEST_SEARCH_RADIUS;
        BlockPos best = null;
        int bestY = Integer.MIN_VALUE;
        for (int i = 0; i < 12; i++) {
            int x = around.getX() + random.nextInt(r * 2 + 1) - r;
            int z = around.getZ() + random.nextInt(r * 2 + 1) - r;
            if (!level.isLoaded(new BlockPos(x, around.getY(), z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p.below()).isSolid() && y > bestY
                    && com.projectzero.myth.MythSpawns.isOutsideTown(level, p)) {   // never on a town roof
                bestY = y;
                best = p;
            }
        }
        if (best == null) {
            best = around;
        }
        // Build a small stick-and-hay nest on the ledge.
        if (level.isEmptyBlock(best) || level.getBlockState(best).canBeReplaced()) {
            level.setBlock(best, Blocks.HAY_BLOCK.defaultBlockState(), 3);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) != 1) continue;
                BlockPos rim = best.offset(dx, 0, dz);
                if (level.isEmptyBlock(rim) && level.getBlockState(rim.below()).isSolid()) {
                    level.setBlock(rim, Blocks.DEAD_BUSH.defaultBlockState(), 3);
                }
            }
        }
        MythWorldData.get(level).registerNest(level, best);
        return best;
    }

    public static boolean isStealable(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(UNSTEALABLE)) return false;
        var custom = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (custom != null) {
            CompoundTag tag = custom.copyTag();
            if (tag.getBoolean("Soulbound") || tag.getBoolean("Bound") || tag.getBoolean("QuestItem")) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (stealCooldown > 0) stealCooldown--;

        if (isCarrying()) {
            if (nestPos == null) {
                nestPos = ensureNest(sl, blockPosition());
            }
            Vec3 dest = Vec3.atCenterOf(nestPos).add(0, 1.2, 0);
            getMoveControl().setWantedPosition(dest.x, dest.y, dest.z, 1.45);
            if (position().distanceToSqr(dest) <= 6.25) {
                MythWorldData.get(sl).addStolenItem(sl, nestPos, stolen);
                stolen = ItemStack.EMPTY;
                entityData.set(DATA_CARRYING, false);
                stealCooldown = MythRules.SNATCHWING_STEAL_COOLDOWN;
                playSound(SoundEvents.ITEM_PICKUP, 0.9F, 0.8F);
            }
            return;
        }

        LivingEntity target = getTarget();
        if (!(target instanceof Player player) || !target.isAlive()) return;
        if (stealCooldown > 0) {
            Vec3 circle = player.position().add(Math.cos(tickCount * 0.08) * 8, 6, Math.sin(tickCount * 0.08) * 8);
            getMoveControl().setWantedPosition(circle.x, circle.y, circle.z, 1.2);
            return;
        }

        // Dive at the player to snatch their held item.
        getMoveControl().setWantedPosition(player.getX(), player.getY() + 1.2, player.getZ(), 1.5);
        if (distanceToSqr(player) <= 6.25) {
            ItemStack main = player.getMainHandItem();
            if (!player.getAbilities().instabuild && isStealable(main)) {
                stolen = main.copy();
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                entityData.set(DATA_CARRYING, true);
                if (nestPos == null) nestPos = ensureNest(sl, blockPosition());
                setTarget(null);
                playSound(SoundEvents.PHANTOM_BITE, 1.0F, 1.3F);
                playAction(ACT_STRIKE, 8);
            } else {
                doHurtTarget(player);
                stealCooldown = 60;
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !stolen.isEmpty()) {
            ItemEntity drop = new ItemEntity(level(), getX(), getY() + 0.5, getZ(), stolen.copy());
            drop.setDefaultPickUpDelay();
            level().addFreshEntity(drop);
            stolen = ItemStack.EMPTY;
            entityData.set(DATA_CARRYING, false);
        }
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!stolen.isEmpty()) {
            tag.put("Stolen", stolen.save(registryAccess()));
        }
        if (nestPos != null) {
            tag.putInt("NestX", nestPos.getX());
            tag.putInt("NestY", nestPos.getY());
            tag.putInt("NestZ", nestPos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Stolen")) {
            ItemStack.parse(registryAccess(), tag.getCompound("Stolen")).ifPresent(s -> stolen = s);
            entityData.set(DATA_CARRYING, !stolen.isEmpty());
        }
        if (tag.contains("NestX")) {
            nestPos = new BlockPos(tag.getInt("NestX"), tag.getInt("NestY"), tag.getInt("NestZ"));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }
}
