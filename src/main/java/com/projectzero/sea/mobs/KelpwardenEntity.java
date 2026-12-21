package com.projectzero.sea.mobs;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.sea.SeaGrab;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Kelpwarden (Rank C, Kelp Reaches): patrols kelp, drags swimmers 6 blocks into kelp using {@link SeaGrab},
 * and hoards dropped items/ore within 8 blocks (never steals from players), dropping everything on death.
 *
 * <p>Parts for Claude's model: {@code head, neck, body, kelp_fins, tail}.
 * Synced state: {@code carrying} ({@link #isCarrying()}).
 */
public class KelpwardenEntity extends WaveSwimmer {
    public static final String MOB_KEY = "kelpwarden";
    private static final EntityDataAccessor<Boolean> DATA_CARRYING =
            SynchedEntityData.defineId(KelpwardenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.KELP_REACHES);

    private final List<ItemStack> hoard = new ArrayList<>();
    private int pickupCooldown = 0;

    public KelpwardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 24);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.KELPWARDEN_HP, SeaRules.KELPWARDEN_ATTACK, SeaRules.KELPWARDEN_SPEED, 22.0)
                .add(Attributes.ARMOR, SeaRules.KELPWARDEN_ARMOR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRYING, false);
    }

    public boolean isCarrying() {
        return this.entityData.get(DATA_CARRYING);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.1, 2.5, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return "kelp_grab".equals(attackId) ? "charge" : "bite";
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        if (pickupCooldown > 0) {
            pickupCooldown--;
            return;
        }
        if (hoard.size() < SeaRules.KELPWARDEN_MAX_HOARD) {
            List<ItemEntity> drops = this.level().getEntitiesOfClass(ItemEntity.class,
                    this.getBoundingBox().inflate(SeaRules.KELPWARDEN_HOARD_RADIUS),
                    ie -> ie.isAlive() && !ie.getItem().isEmpty());
            if (!drops.isEmpty()) {
                ItemEntity ie = drops.get(0);
                if (this.distanceToSqr(ie) < 4.0) {
                    hoard.add(ie.getItem().copy());
                    ie.discard();
                    this.entityData.set(DATA_CARRYING, true);
                    pickupCooldown = 20;
                } else if (this.getTarget() == null) {
                    swimToward(ie.position(), SeaRules.KELPWARDEN_SPEED, 14.0F);
                }
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("kelp_grab".equals(attack.id())) {
            double dragPerTick = SeaRules.KELPWARDEN_DRAG_BLOCKS / SeaRules.KELPWARDEN_GRAB_TICKS;
            double dx = (this.getX() - target.getX());
            double dz = (this.getZ() - target.getZ());
            double len = Math.max(0.1, Math.hypot(dx, dz));
            SeaGrab.GrabSpec spec = new SeaGrab.GrabSpec(
                    SeaRules.KELPWARDEN_GRAB_TICKS,
                    1.6, 0.3, 2.0F, 15,
                    (dx / len) * dragPerTick * 0.4, -0.02, (dz / len) * dragPerTick * 0.4,
                    null, 15.0, 100);
            SeaGrab.tryGrab(this, target, spec);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        for (ItemStack stack : hoard) {
            if (!stack.isEmpty()) this.spawnAtLocation(stack);
        }
        hoard.clear();
        this.entityData.set(DATA_CARRYING, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (ItemStack s : hoard) {
            if (!s.isEmpty()) list.add(s.save(this.registryAccess()));
        }
        tag.put("Hoard", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hoard.clear();
        ListTag list = tag.getList("Hoard", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(this.registryAccess(), list.getCompound(i)).ifPresent(hoard::add);
        }
        this.entityData.set(DATA_CARRYING, !hoard.isEmpty());
    }

    public static boolean canSpawnKelpwarden(EntityType<KelpwardenEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 2, 24);
    }
}
