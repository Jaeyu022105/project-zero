package com.projectzero.mobs.goblin;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Goblin War Totem planted by a {@link GoblinTotemBearerEntity}.
 * While standing, goblins within {@link GoblinRules#TOTEM_BUFF_RADIUS} blocks receive +20% attack
 * damage and +20% movement speed. Breaks in 3 hits or 1 hammer/mace guard-break hit, or crumbles
 * after 2 minutes / 10 seconds after its bearer dies.
 *
 * <p>No glow or lingering aura particles (owner rule: tells are pose + drum sound only).
 */
public class GoblinWarTotemEntity extends Entity {
    private @Nullable UUID packId;
    private @Nullable UUID bearerId;
    private int hitsTaken = 0;
    private int ageTicks = 0;
    private int bearerDeadTicks = 0;

    /** Hook invoked when a player smashes the totem (wired to drop Totem Shard in Stage 4). */
    public static java.util.function.Consumer<GoblinWarTotemEntity> onSmashedHook = t -> {};

    public GoblinWarTotemEntity(EntityType<? extends GoblinWarTotemEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public static GoblinWarTotemEntity spawn(ServerLevel level, GoblinTotemBearerEntity bearer, @Nullable UUID packId) {
        GoblinWarTotemEntity totem = new GoblinWarTotemEntity(ModEntities.GOBLIN_WAR_TOTEM.get(), level);
        totem.setPos(bearer.getX(), bearer.getY(), bearer.getZ());
        totem.packId = packId;
        totem.bearerId = bearer.getUUID();
        level.addFreshEntity(totem);
        level.playSound(null, totem.getX(), totem.getY() + 0.6, totem.getZ(),
                SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.HOSTILE, 1.2F, 0.75F);
        return totem;
    }

    public @Nullable UUID packId() {
        return packId;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;
        ageTicks++;
        if (ageTicks >= GoblinRules.TOTEM_MAX_LIFETIME_TICKS) {
            crumble(false);
            return;
        }
        if (ageTicks % 10 == 0 && this.level() instanceof ServerLevel sLevel && bearerId != null) {
            Entity bearer = sLevel.getEntity(bearerId);
            if (bearer == null || !bearer.isAlive()) {
                bearerDeadTicks += 10;
                if (bearerDeadTicks >= GoblinRules.TOTEM_BEARER_DEAD_GRACE_TICKS) {
                    crumble(false);
                }
            } else {
                bearerDeadTicks = 0;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isRemoved()) return false;
        if (source.isCreativePlayer()) {
            crumble(true);
            return true;
        }
        // Only hits from hunters count: fire, lava, stray goblin sling stones or other mobs never smash it.
        if (!(source.getEntity() instanceof net.minecraft.world.entity.player.Player)) return false;
        int damageHits = 1;
        if (source.getDirectEntity() instanceof ServerPlayer player) {
            double atkSpeed = WeaponFeelRules.attackSpeed(player);
            WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), atkSpeed);
            if (wc != null && WeaponClassRules.breaksGuards(wc)) {
                damageHits = GoblinRules.TOTEM_HITS_TO_BREAK;
            }
        }
        hitsTaken += damageHits;
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 0.6, this.getZ(),
                    SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 0.9F, 0.85F);
            sLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 0.7, this.getZ(),
                    5, 0.2, 0.25, 0.2, 0.08);
        }
        if (hitsTaken >= GoblinRules.TOTEM_HITS_TO_BREAK) {
            crumble(true);
        }
        return true;
    }

    private void crumble(boolean smashedByAttack) {
        if (this.isRemoved()) return;
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 0.6, this.getZ(),
                    SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
            sLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.6, this.getZ(),
                    8, 0.25, 0.3, 0.25, 0.04);
        }
        if (smashedByAttack && this.level() instanceof ServerLevel sLevel) {
            net.minecraft.world.entity.item.ItemEntity shard = new net.minecraft.world.entity.item.ItemEntity(
                    sLevel, this.getX(), this.getY() + 0.5, this.getZ(),
                    new net.minecraft.world.item.ItemStack(com.projectzero.registry.ModMaterials.TOTEM_SHARD.get()));
            shard.setDefaultPickUpDelay();
            sLevel.addFreshEntity(shard);
            onSmashedHook.accept(this);
        }
        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("PackId")) packId = tag.getUUID("PackId");
        if (tag.hasUUID("BearerId")) bearerId = tag.getUUID("BearerId");
        hitsTaken = tag.getInt("HitsTaken");
        ageTicks = tag.getInt("AgeTicks");
        bearerDeadTicks = tag.getInt("BearerDeadTicks");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (packId != null) tag.putUUID("PackId", packId);
        if (bearerId != null) tag.putUUID("BearerId", bearerId);
        tag.putInt("HitsTaken", hitsTaken);
        tag.putInt("AgeTicks", ageTicks);
        tag.putInt("BearerDeadTicks", bearerDeadTicks);
    }
}
