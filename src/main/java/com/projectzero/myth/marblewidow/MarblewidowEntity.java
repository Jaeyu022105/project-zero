package com.projectzero.myth.marblewidow;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.lairs.LairLord;
import com.projectzero.magic.legendary.MirrorwallItem;
import com.projectzero.myth.MythEvents;
import com.projectzero.myth.projectile.StoneSpitEntity;
import com.projectzero.registry.ModItems;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Marblewidow (Rank B biome lord, Construct — Salt Mirror Flats, DESIGN-DOCUMENT.md §33e).
 *
 * <p>Parts for Claude's model: {@code body, serpent_tail_1..4, torso, head, mask, snake_hair_1..6, arm_l, arm_r}.
 * Synced state: {@code mask_off} (boolean), {@code gaze_charge} (0..100), action byte from {@link WaveHostile}.
 * TODO(claude-sound): marble grinding hiss, mask-slide scrape, stone petrify crack.
 */
public class MarblewidowEntity extends WaveHostile implements LairLord {
    public static final String MOB_KEY = "marblewidow";
    public static final ResourceKey<LootTable> STATUE_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, ProjectZero.id("chests/marblewidow_statue"));

    private static final EntityDataAccessor<Boolean> DATA_MASK_OFF =
            SynchedEntityData.defineId(MarblewidowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_GAZE_CHARGE =
            SynchedEntityData.defineId(MarblewidowEntity.class, EntityDataSerializers.INT);

    private static final Map<UUID, Integer> PETRIFY_BY_PLAYER = new ConcurrentHashMap<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.marblewidow"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10);

    private @Nullable BlockPos arenaCenter = null;
    private int gazeCooldown = 260;
    private int gazeTellTicks = 0;
    private int gazeActiveTicks = 0;
    private int staggerTicks = 0;

    public MarblewidowEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 160);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(MarblewidowRules.MAX_HEALTH, MarblewidowRules.ATTACK_DAMAGE,
                MarblewidowRules.MOVEMENT_SPEED, 36.0);
    }

    public static void clearPlayer(UUID id) {
        PETRIFY_BY_PLAYER.remove(id);
    }

    public static void clearAll() {
        PETRIFY_BY_PLAYER.clear();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MASK_OFF, false);
        builder.define(DATA_GAZE_CHARGE, 0);
    }

    /** Model form: 2 shows the porcelain mask (f2_mask), 1 is the bare gaze. */
    @Override
    public int waveForm() {
        return isMaskOff() ? 1 : 2;
    }

    public boolean isMaskOff() {
        return entityData.get(DATA_MASK_OFF);
    }

    public int gazeCharge() {
        return entityData.get(DATA_GAZE_CHARGE);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.0, 4.0, true);
    }

    @Override
    protected boolean canFightNow() {
        return staggerTicks <= 0 && gazeTellTicks <= 0;
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));

        if (staggerTicks > 0) {
            staggerTicks--;
            getNavigation().stop();
            attackController.reset();
            if (staggerTicks % 10 == 0) {
                sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.4, getZ(), 6, 0.4, 0.3, 0.4, 0.05);
            }
            return;
        }

        if (gazeTellTicks > 0) {
            gazeTellTicks--;
            getNavigation().stop();
            int charge = (int) (100.0 * (1.0 - (double) gazeTellTicks / MarblewidowRules.GAZE_TELL_TICKS));
            entityData.set(DATA_GAZE_CHARGE, Mth.clamp(charge, 0, 100));
            if (gazeTellTicks == 0) {
                entityData.set(DATA_MASK_OFF, true);
                gazeActiveTicks = MarblewidowRules.GAZE_ACTIVE_TICKS;
                sl.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.1F, 0.65F);
            }
            return;
        }

        if (gazeActiveTicks > 0) {
            gazeActiveTicks--;
            tickGaze(sl);
            if (gazeActiveTicks == 0) {
                entityData.set(DATA_MASK_OFF, false);
                entityData.set(DATA_GAZE_CHARGE, 0);
                gazeCooldown = randomGazeCooldown();
            }
            return;
        }

        // Decay petrify when mask is back on.
        PETRIFY_BY_PLAYER.replaceAll((id, val) -> Math.max(0, val - MarblewidowRules.PETRIFY_DECAY_PER_TICK));
        PETRIFY_BY_PLAYER.entrySet().removeIf(e -> e.getValue() <= 0);

        if (getTarget() != null && getTarget().isAlive()) {
            if (--gazeCooldown <= 0) {
                gazeTellTicks = MarblewidowRules.GAZE_TELL_TICKS;
                playAction(ACT_ALERT, MarblewidowRules.GAZE_TELL_TICKS);
                sl.playSound(null, blockPosition(), SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 1.2F, 0.5F);
            }
        }
    }

    private void tickGaze(ServerLevel sl) {
        double cosThresh = Math.cos(Math.toRadians(MarblewidowRules.GAZE_HALF_ANGLE_DEG));
        Vec3 myEye = getEyePosition();
        for (ServerPlayer player : sl.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            if (player.distanceToSqr(this) > MarblewidowRules.GAZE_RANGE * MarblewidowRules.GAZE_RANGE) continue;
            if (MythEvents.wearsAccessory(player, ModItems.WIDOWS_MASK.get())) continue;

            Vec3 toWidow = myEye.subtract(player.getEyePosition()).normalize();
            Vec3 look = player.getLookAngle().normalize();
            boolean lookingAt = look.dot(toWidow) >= cosThresh && player.hasLineOfSight(this);

            if (!lookingAt) {
                int next = Math.max(0, PETRIFY_BY_PLAYER.getOrDefault(player.getUUID(), 0) - MarblewidowRules.PETRIFY_DECAY_PER_TICK);
                if (next == 0) PETRIFY_BY_PLAYER.remove(player.getUUID());
                else PETRIFY_BY_PLAYER.put(player.getUUID(), next);
                continue;
            }

            // Shield facing Marblewidow blocks buildup; Mirrorwall reflects and staggers her!
            if (player.isBlocking() && player.getUseItem().getItem() instanceof MirrorwallItem) {
                entityData.set(DATA_MASK_OFF, false);
                entityData.set(DATA_GAZE_CHARGE, 0);
                gazeActiveTicks = 0;
                staggerTicks = MarblewidowRules.MIRROR_STAGGER_TICKS;
                gazeCooldown = randomGazeCooldown();
                sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.6F, 1.1F);
                sl.sendParticles(ParticleTypes.END_ROD, myEye.x, myEye.y, myEye.z, 20, 0.5, 0.5, 0.5, 0.12);
                player.sendSystemMessage(Component.translatable("message.projectzero.marblewidow.reflected")
                        .withStyle(ChatFormatting.AQUA));
                return;
            }
            if (player.isBlocking()) {
                continue;
            }

            int val = Math.min(100, PETRIFY_BY_PLAYER.getOrDefault(player.getUUID(), 0) + MarblewidowRules.PETRIFY_BUILD_PER_TICK);
            PETRIFY_BY_PLAYER.put(player.getUUID(), val);
            if (val >= 100) {
                PETRIFY_BY_PLAYER.put(player.getUUID(), 0);
                MythEvents.rootPetrified(player, MarblewidowRules.PETRIFY_ROOT_TICKS);
                sl.playSound(null, player.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
            } else if (val >= 40) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, val >= 75 ? 2 : 0, false, true));
            }
        }
    }

    private int randomGazeCooldown() {
        return MarblewidowRules.GAZE_COOLDOWN_MIN_TICKS
                + random.nextInt(MarblewidowRules.GAZE_COOLDOWN_MAX_TICKS - MarblewidowRules.GAZE_COOLDOWN_MIN_TICKS + 1);
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if ("stone_spit".equals(attackId) && phase == EnemyAttackPhase.STRIKE && getTarget() != null) {
            StoneSpitEntity spit = new StoneSpitEntity(level(), this);
            Vec3 aim = getTarget().getEyePosition().subtract(getEyePosition()).normalize();
            spit.setPos(getX(), getEyeY() - 0.1, getZ());
            spit.shoot(aim.x, aim.y + 0.08, aim.z, 1.35F, 2.5F);
            level().addFreshEntity(spit);
        } else if ("snake_hair_lash".equals(attackId) && phase == EnemyAttackPhase.STRIKE && getTarget() != null) {
            LivingEntity t = getTarget();
            if (distanceToSqr(t) <= 20.25) {
                t.hurt(damageSources().mobAttack(this), 4.0F);
                t.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (staggerTicks > 0) {
            amount *= MarblewidowRules.STAGGER_DAMAGE_MULT;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        bossBar.removeAllPlayers();
        if (level() instanceof ServerLevel sl) {
            BlockPos center = arenaCenter;
            if (center == null && getPersistentData().contains(com.projectzero.lairs.LairHeartBlockEntity.LAIR_HEART_X)) {
                var data = getPersistentData();
                center = new BlockPos(
                        data.getInt(com.projectzero.lairs.LairHeartBlockEntity.LAIR_HEART_X),
                        data.getInt(com.projectzero.lairs.LairHeartBlockEntity.LAIR_HEART_Y),
                        data.getInt(com.projectzero.lairs.LairHeartBlockEntity.LAIR_HEART_Z));
            }
            if (center == null) center = blockPosition();
            for (int i = 0; i < MarblewidowRules.STATUE_COUNT; i++) {
                double ang = (Math.PI * 2.0 * i) / MarblewidowRules.STATUE_COUNT;
                int x = center.getX() + Mth.floor(Math.cos(ang) * 12.0);
                int z = center.getZ() + Mth.floor(Math.sin(ang) * 12.0);
                BlockPos chestPos = new BlockPos(x, center.getY(), z);
                sl.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
                if (sl.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                    chest.setLootTable(STATUE_LOOT, sl.getRandom().nextLong());
                }
            }
        }
        super.die(source);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.arenaCenter = heartPos.immutable();
        setHealth(getMaxHealth());
        entityData.set(DATA_MASK_OFF, false);
        entityData.set(DATA_GAZE_CHARGE, 0);
        gazeTellTicks = 0;
        gazeActiveTicks = 0;
        staggerTicks = 0;
        gazeCooldown = 260;
        attackController.reset();
        moveTo(heartPos.getX() + 0.5, heartPos.getY() + 0.1, heartPos.getZ() + 0.5, 0.0F, 0.0F);
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack trophy = new ItemStack(ModItems.WIDOWS_MASK.get());
        if (!player.getInventory().add(trophy)) player.drop(trophy, false);
        player.sendSystemMessage(Component.literal("[System] First kill trophy obtained: Widow's Mask!")
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (arenaCenter != null) {
            tag.putInt("ArenaX", arenaCenter.getX());
            tag.putInt("ArenaY", arenaCenter.getY());
            tag.putInt("ArenaZ", arenaCenter.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ArenaX")) {
            arenaCenter = new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ"));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.STONE_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STONE_BREAK;
    }
}
