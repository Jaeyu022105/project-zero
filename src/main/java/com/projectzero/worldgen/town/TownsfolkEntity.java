package com.projectzero.worldgen.town;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Ambient frontier townsfolk NPC (DESIGN-DOCUMENT.md §16a).
 * Wanders around the town plaza by day and returns indoors to their assigned house at night.
 * Full NPC jobs and schedules come later (§22i).
 */
public class TownsfolkEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(TownsfolkEntity.class, EntityDataSerializers.INT);

    private @Nullable BlockPos plazaPos;
    private @Nullable BlockPos homePos;

    public TownsfolkEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
    }

    public int variant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, Math.floorMod(variant, 3));
    }

    public void assignTownSpots(BlockPos plaza, BlockPos home) {
        this.plazaPos = plaza.immutable();
        this.homePos = home.immutable();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new TownRoutineGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!this.level().isClientSide() && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer attacker) {
            com.projectzero.standing.StandingService.onHostileAttempt(
                    attacker, com.projectzero.standing.StandingService.FACTION_FRONTIER_TOWNS);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
        if (plazaPos != null) tag.putLong("PlazaPos", plazaPos.asLong());
        if (homePos != null) tag.putLong("HomePos", homePos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("PlazaPos")) plazaPos = BlockPos.of(tag.getLong("PlazaPos"));
        if (tag.contains("HomePos")) homePos = BlockPos.of(tag.getLong("HomePos"));
    }

    /** Day: stroll around the plaza. Night: return indoors to the assigned house. */
    private static final class TownRoutineGoal extends Goal {
        private final TownsfolkEntity npc;
        private int waitTicks = 0;

        TownRoutineGoal(TownsfolkEntity npc) {
            this.npc = npc;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (npc.plazaPos == null && npc.homePos == null) return false;
            if (waitTicks > 0) {
                waitTicks--;
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            boolean night = !npc.level().isDay();
            if (night && npc.homePos != null) {
                if (npc.blockPosition().distSqr(npc.homePos) > 6.0) {
                    npc.getNavigation().moveTo(
                            npc.homePos.getX() + 0.5, npc.homePos.getY(), npc.homePos.getZ() + 0.5, 0.85);
                }
                waitTicks = 80 + npc.getRandom().nextInt(60);
                return;
            }
            BlockPos anchor = npc.plazaPos != null ? npc.plazaPos : npc.homePos;
            if (anchor == null) return;
            double angle = npc.getRandom().nextDouble() * Math.PI * 2.0;
            double r = 3.0 + npc.getRandom().nextDouble() * 10.0;
            double tx = anchor.getX() + 0.5 + Math.cos(angle) * r;
            double tz = anchor.getZ() + 0.5 + Math.sin(angle) * r;
            npc.getNavigation().moveTo(tx, anchor.getY(), tz, 0.72);
            waitTicks = 70 + npc.getRandom().nextInt(90);
        }

        @Override
        public boolean canContinueToUse() {
            return !npc.getNavigation().isDone();
        }
    }
}
