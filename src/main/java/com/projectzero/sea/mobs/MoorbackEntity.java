package com.projectzero.sea.mobs;

import com.projectzero.registry.ModMaterials;
import com.projectzero.registry.ModSounds;
import com.projectzero.sea.SeaLeviathanTracker;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Moorback (peaceful reef-backed gentle giant, The Blue, 40 long x 9 high).
 * Loops slowly and surfaces every 3–5 minutes so its back isle breaks the water.
 * Players can stand on its walkable box collider (carried smoothly on both server and client),
 * cannot place blocks on it, loot the weekly wreck cache, and harvest barnacle_shell with shears or pickaxe
 * (5 min cooldown per player). When hurt it dives for 5 minutes and never attacks.
 *
 * <p>Parts for Claude's model (the back isle is part of the model, not blocks):
 * {@code body, head, flippers, tail_fluke, back_isle_sand, back_isle_coral, back_isle_trees, wrecked_rowboat, barnacle_flanks}.
 * Synced state: {@code surfacing} ({@link #isSurfacing()}), {@code diving} ({@link #isDiving()}).
 */
public class MoorbackEntity extends WaveSwimmer {
    public static final String MOB_KEY = "moorback";
    private static final ResourceKey<LootTable> CACHE_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("projectzero", "chests/moorback_cache"));
    private static final EntityDataAccessor<Boolean> DATA_SURFACING =
            SynchedEntityData.defineId(MoorbackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DIVING =
            SynchedEntityData.defineId(MoorbackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.THE_BLUE);

    private Vec3 loopAnchor = null;
    private float loopAngle = 0.0F;
    private int surfaceCountdown = 0;
    private int surfaceHoldTicks = 0;
    private int diveTicks = 0;
    private long nextCacheTick = 0L;
    private final Map<UUID, Long> barnacleCooldowns = new HashMap<>();

    private double prevDeckX, prevDeckY, prevDeckZ;
    private boolean hasPrevDeck = false;

    public MoorbackEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 0);
        this.surfaceCountdown = SeaRules.MOORBACK_SURFACE_INTERVAL_MIN
                + this.random.nextInt(SeaRules.MOORBACK_SURFACE_INTERVAL_MAX - SeaRules.MOORBACK_SURFACE_INTERVAL_MIN + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.MOORBACK_HP, 0.0, SeaRules.MOORBACK_SPEED, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SURFACING, false);
        builder.define(DATA_DIVING, false);
    }

    public boolean isSurfacing() { return this.entityData.get(DATA_SURFACING); }
    public boolean isDiving() { return this.entityData.get(DATA_DIVING); }

    @Override
    protected @Nullable SoundEvent callSound() {
        return ModSounds.SEA_MOORBACK_CALL.get();
    }

    @Override
    protected int roamCallInterval() {
        return SeaRules.MOORBACK_ROAM_CALL_TICKS;
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected boolean wantsToHunt(net.minecraft.world.entity.LivingEntity target) {
        return false;
    }

    @Override
    public boolean canStartAttack(net.minecraft.world.entity.LivingEntity target) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected @Nullable String leviathanKey() {
        return MOB_KEY;
    }

    @Override
    protected boolean isPeacefulSea() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** World-space walkable back-isle collider box. */
    public AABB backDeckBox() {
        double hw = SeaRules.MOORBACK_DECK_HALF_WIDTH;
        double hl = SeaRules.MOORBACK_DECK_HALF_LENGTH;
        double top = this.getY() + SeaRules.MOORBACK_DECK_HEIGHT;
        return new AABB(this.getX() - hw, this.getY() + 1.0, this.getZ() - hl,
                this.getX() + hw, top, this.getZ() + hl);
    }

    @Override
    public void aiStep() {
        if (!hasPrevDeck) {
            prevDeckX = this.getX();
            prevDeckY = this.getY();
            prevDeckZ = this.getZ();
            hasPrevDeck = true;
        }
        super.aiStep();
        carryStandingEntities();
        prevDeckX = this.getX();
        prevDeckY = this.getY();
        prevDeckZ = this.getZ();
    }

    private void carryStandingEntities() {
        double dx = this.getX() - prevDeckX;
        double dy = this.getY() - prevDeckY;
        double dz = this.getZ() - prevDeckZ;
        if (Math.abs(dx) < 1.0E-5 && Math.abs(dy) < 1.0E-5 && Math.abs(dz) < 1.0E-5) return;

        AABB deck = backDeckBox();
        double top = deck.maxY;
        AABB search = deck.inflate(0.5, 1.25, 0.5);
        for (Entity e : this.level().getEntities(this, search, ent -> ent.isAlive() && !ent.isSpectator() && !ent.isPassenger())) {
            if (e.getY() >= top - 1.2 && e.getY() <= top + 1.2) {
                e.move(MoverType.SELF, new Vec3(dx, dy, dz));
                if (e.getY() < top && dy >= 0.0) {
                    e.setPos(e.getX(), top, e.getZ());
                }
                e.setOnGround(true);
                e.fallDistance = 0.0F;
            }
        }
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        if (loopAnchor == null) {
            loopAnchor = seaHome();   // saved, so a reload doesn't move the loop
            loopAngle = this.random.nextFloat() * Mth.TWO_PI;
        }

        int seaY = this.level().getSeaLevel();
        double targetY;
        if (diveTicks > 0) {
            diveTicks--;
            this.entityData.set(DATA_DIVING, true);
            this.entityData.set(DATA_SURFACING, false);
            targetY = Math.max(this.level().getMinBuildHeight() + 8, seaY - 26.0);
            if (diveTicks == 0) {
                this.entityData.set(DATA_DIVING, false);
                surfaceCountdown = SeaRules.MOORBACK_SURFACE_INTERVAL_MIN;
            }
        } else if (surfaceHoldTicks > 0) {
            surfaceHoldTicks--;
            this.entityData.set(DATA_SURFACING, true);
            targetY = seaY - SeaRules.MOORBACK_DECK_HEIGHT + 1.5; // back isle breaks the water
            if (surfaceHoldTicks == 0) {
                this.entityData.set(DATA_SURFACING, false);
                surfaceCountdown = SeaRules.MOORBACK_SURFACE_INTERVAL_MIN
                        + this.random.nextInt(SeaRules.MOORBACK_SURFACE_INTERVAL_MAX - SeaRules.MOORBACK_SURFACE_INTERVAL_MIN + 1);
            }
        } else {
            if (--surfaceCountdown <= 0) {
                surfaceHoldTicks = SeaRules.MOORBACK_SURFACE_HOLD_TICKS;
                this.entityData.set(DATA_SURFACING, true);
            }
            targetY = seaY - 12.0;
        }

        loopAngle += 0.004F;
        double lx = loopAnchor.x + Math.cos(loopAngle) * 42.0;
        double lz = loopAnchor.z + Math.sin(loopAngle) * 42.0;
        swimToward(new Vec3(lx, targetY, lz), SeaRules.MOORBACK_SPEED, 1.5F);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.level() instanceof ServerLevel sl) {
            long now = sl.getGameTime();
            // Barnacle shell harvesting on flanks with shears or pickaxe.
            if (stack.getItem() instanceof ShearsItem || stack.getItem() instanceof PickaxeItem) {
                long cd = barnacleCooldowns.getOrDefault(player.getUUID(), 0L);
                if (now >= cd) {
                    barnacleCooldowns.put(player.getUUID(), now + SeaRules.MOORBACK_BARNACLE_COOLDOWN_TICKS);
                    ItemStack drop = new ItemStack(ModMaterials.BARNACLE_SHELL.get(), 1 + this.random.nextInt(2));
                    if (!player.getInventory().add(drop)) player.drop(drop, false);
                    sl.playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 0.85F);
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.literal("Barnacles need time to regrow."), true);
                return InteractionResult.CONSUME;
            }
            // Weekly loot cache when interacting from atop its back isle.
            if (player.getY() >= this.getY() + SeaRules.MOORBACK_DECK_HEIGHT - 1.5) {
                if (now >= nextCacheTick) {
                    nextCacheTick = now + SeaRules.MOORBACK_CACHE_REFILL_TICKS;
                    LootTable table = sl.getServer().reloadableRegistries().getLootTable(CACHE_TABLE);
                    LootParams params = new LootParams.Builder(sl)
                            .withParameter(LootContextParams.ORIGIN, player.position())
                            .withParameter(LootContextParams.THIS_ENTITY, this)
                            .create(LootContextParamSets.CHEST);
                    List<ItemStack> loot = table.getRandomItems(params);
                    for (ItemStack item : loot) {
                        if (!player.getInventory().add(item)) player.drop(item, false);
                    }
                    sl.playSound(null, player.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.NEUTRAL, 0.9F, 1.0F);
                    player.displayClientMessage(Component.literal("Looted the Moorback's wreck cache."), true);
                } else {
                    player.displayClientMessage(Component.literal("The wreck cache is empty for now."), true);
                }
                return InteractionResult.CONSUME;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !this.level().isClientSide && amount > 0.0F) {
            diveTicks = SeaRules.MOORBACK_DIVE_TICKS;
            surfaceHoldTicks = 0;
            this.entityData.set(DATA_SURFACING, false);
            this.entityData.set(DATA_DIVING, true);
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SurfaceCountdown", surfaceCountdown);
        tag.putInt("SurfaceHold", surfaceHoldTicks);
        tag.putInt("DiveTicks", diveTicks);
        tag.putLong("NextCacheTick", nextCacheTick);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        surfaceCountdown = tag.getInt("SurfaceCountdown");
        surfaceHoldTicks = tag.getInt("SurfaceHold");
        diveTicks = tag.getInt("DiveTicks");
        nextCacheTick = tag.getLong("NextCacheTick");
        this.entityData.set(DATA_SURFACING, surfaceHoldTicks > 0);
        this.entityData.set(DATA_DIVING, diveTicks > 0);
    }

    public static boolean canSpawnMoorback(EntityType<MoorbackEntity> type, ServerLevelAccessor level,
                                           MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (!canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 16, 64)) return false;
        ServerLevel sl = level.getLevel();
        if (!SeaLeviathanTracker.get(sl).canSpawnInRegion(sl, MOB_KEY, pos.getX(), pos.getZ())) return false;
        int r = SeaRules.LEVIATHAN_REGION_CHUNKS * 8;
        return sl.getEntitiesOfClass(MoorbackEntity.class, new AABB(pos).inflate(r, 128, r)).isEmpty();
    }
}
