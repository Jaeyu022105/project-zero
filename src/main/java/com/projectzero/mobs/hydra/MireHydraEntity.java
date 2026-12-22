package com.projectzero.mobs.hydra;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.affinity.HuntersNotes;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.lairs.LairLord;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModSounds;
import com.projectzero.sea.SeaGrab;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Vashra, the Mire Hydra (B-rank Sunken Ruins Marsh biome lord, DESIGN-DOCUMENT.md §33d).
 *
 * <p>Parts for Claude's model: {@code body, shell_peat, elder_head, head_1..8, neck_0..8, stump_0..8}.
 * Synced animation state:
 * <ul>
 *     <li>{@link #syncedHeadStates()} — 3 chars per head (state, pool index, splash tell); state
 *         {@code A}=alive, {@code S}=stump, {@code R}=regrowing, {@code C}=cauterised, {@code D}=elder downed, {@code .}=inactive.</li>
 *     <li>{@link #aliveHeadCount()}</li>
 *     <li>{@link #isSubmerged()}</li>
 *     <li>{@link #isRearing()}</li>
 *     <li>{@link #phase()} (1, 2, or 3)</li>
 * </ul>
 */
public class MireHydraEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "mire_hydra";

    public enum HeadState {
        INACTIVE('.'), ALIVE('A'), STUMP('S'), REGROWING('R'), CAUTERISED('C'), ELDER_DOWNED('D');
        final char code;
        HeadState(char code) { this.code = code; }
    }

    private static final class HeadSlot {
        HeadState state = HeadState.INACTIVE;
        float hp = 0.0F;
        int stumpTicks = 0;
        int splashTellTicks = 0;
        int poolIndex = -1;
    }

    private static final EntityDataAccessor<String> DATA_HEAD_STATES =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_HEAD_COUNT =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SUBMERGED =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_REARING =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK =
            SynchedEntityData.defineId(MireHydraEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.mire_hydra"),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final HydraHeadPart[] headParts = new HydraHeadPart[HydraRules.MAX_HEADS];
    private final HeadSlot[] slots = new HeadSlot[HydraRules.MAX_HEADS];

    private @Nullable BlockPos arenaCenter = null;
    private int elderDownedTicks = 0;
    private boolean firstRegrowNoted = false;
    private int poolRelocateTimer = 140;

    public MireHydraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = HydraRules.XP_REWARD;
        for (int i = 0; i < HydraRules.MAX_HEADS; i++) {
            headParts[i] = new HydraHeadPart(this, i, i == 0);
            slots[i] = new HeadSlot();
        }
        initStartHeads();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HydraRules.BASE_HP)
                .add(Attributes.ATTACK_DAMAGE, HydraRules.BASE_ATTACK)
                .add(Attributes.ARMOR, HydraRules.BASE_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, HydraRules.BASE_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    private void initStartHeads() {
        float ordHp = Math.max(10.0F, (float) this.getMaxHealth() * HydraRules.HEAD_HP_FRACTION);
        float eldHp = Math.max(18.0F, (float) this.getMaxHealth() * HydraRules.ELDER_HEAD_HP_FRACTION);
        for (int i = 0; i < HydraRules.MAX_HEADS; i++) {
            if (i == 0) {
                slots[i].state = HeadState.ALIVE;
                slots[i].hp = eldHp;
            } else if (i < HydraRules.START_HEADS) {
                slots[i].state = HeadState.ALIVE;
                slots[i].hp = ordHp;
            } else {
                slots[i].state = HeadState.INACTIVE;
                slots[i].hp = 0.0F;
            }
            slots[i].stumpTicks = 0;
            slots[i].splashTellTicks = 0;
            slots[i].poolIndex = i == 0 ? -1 : (i - 1) % HydraRules.SIDE_POOL_COUNT;
        }
        elderDownedTicks = 0;
        syncHeadData();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HEAD_STATES, "A-_A0_A1_A2_A3_.4_.0_.1_.2_");
        builder.define(DATA_HEAD_COUNT, HydraRules.START_HEADS);
        builder.define(DATA_SUBMERGED, false);
        builder.define(DATA_REARING, false);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_ATTACK_TICK, 0);
    }

    public String syncedHeadStates() { return this.entityData.get(DATA_HEAD_STATES); }
    public int aliveHeadCount() { return this.entityData.get(DATA_HEAD_COUNT); }
    public boolean isSubmerged() { return this.entityData.get(DATA_SUBMERGED); }
    public boolean isRearing() { return this.entityData.get(DATA_REARING); }
    public int phase() { return this.entityData.get(DATA_PHASE); }
    public boolean isElderDowned() { return slots[0].state == HeadState.ELDER_DOWNED; }
    public boolean isHeadStump(int i) { return i >= 0 && i < slots.length && (slots[i].state == HeadState.STUMP || slots[i].state == HeadState.REGROWING); }
    private void readHeadData() {
        String data = syncedHeadStates();
        for (int i = 0; i < slots.length && i * 3 + 2 < data.length(); i++) {
            char c = data.charAt(i * 3);
            for (HeadState st : HeadState.values()) if (st.code == c) slots[i].state = st;
            char p = data.charAt(i * 3 + 1);
            slots[i].poolIndex = p == '-' ? -1 : p - '0';
            slots[i].splashTellTicks = data.charAt(i * 3 + 2) == 'T' ? 1 : 0;
        }
    }

    /** Head state for the renderer: 0 inactive, 1 alive, 2 stump, 3 regrowing, 4 cauterised, 5 elder downed. */
    public int headStateOrdinal(int i) {
        return i >= 0 && i < slots.length ? slots[i].state.ordinal() : 0;
    }

    public boolean isHeadSplashing(int i) {
        return i >= 0 && i < slots.length && slots[i].splashTellTicks > 0;
    }

    public net.minecraft.world.phys.Vec3 headPartPos(int i, float partial) {
        HydraHeadPart p = headParts[i];
        return new net.minecraft.world.phys.Vec3(Mth.lerp(partial, p.xo, p.getX()), Mth.lerp(partial, p.yo, p.getY()),
                Mth.lerp(partial, p.zo, p.getZ()));
    }

    public boolean isHeadPickable(int i) {
        if (i < 0 || i >= slots.length) return false;
        HeadState s = slots[i].state;
        return s == HeadState.ALIVE || s == HeadState.STUMP || s == HeadState.REGROWING || s == HeadState.ELDER_DOWNED;
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return headParts;
    }

    /** A marsh creature: it sits in the temple pools (phase 2 fully under) and must never drown or drift. */
    @Override
    public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 0.9, 5.5, 0.2F) {
            @Override public boolean canUse() { return !isSubmerged() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !isSubmerged() && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public String enemyMobKey() { return MOB_KEY; }
    @Override
    public EnemyAttackController attackController() { return attackController; }
    @Override
    public int bossPhase() { return phase(); }
    @Override
    public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override
    public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id == null ? "" : id); }
    @Override
    public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override
    public int syncedPhaseTick() { return this.entityData.get(DATA_ATTACK_TICK); }
    @Override
    public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_ATTACK_TICK, tick); }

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
    public void aiStep() {
        super.aiStep();
        if (arenaCenter == null) arenaCenter = this.blockPosition();
        if (this.level().isClientSide) readHeadData();
        updateHeadPositions();
        if (this.level().isClientSide) return;

        attackController.tick();
        bossBar.setProgress(Mth.clamp(this.getHealth() / Math.max(1.0F, this.getMaxHealth()), 0.0F, 1.0F));

        // Phase transitions at 60% and 25% HP.
        float frac = this.getHealth() / Math.max(1.0F, this.getMaxHealth());
        int currentPhase = phase();
        if (currentPhase == 1 && frac <= HydraRules.PHASE2_HP_FRACTION) {
            enterPhase2();
        } else if (currentPhase == 2 && frac <= HydraRules.PHASE3_HP_FRACTION) {
            enterPhase3();
        }

        // Elder Head downed timer (20 s to seal with a capstone).
        if (slots[0].state == HeadState.ELDER_DOWNED) {
            elderDownedTicks--;
            if (elderDownedTicks <= 0) {
                reviveFromElderHead();
            }
        }

        // Ordinary stump regrowth timers.
        int aliveNow = countAliveHeads();
        boolean dirty = false;
        for (int i = 1; i < HydraRules.MAX_HEADS; i++) {
            HeadSlot s = slots[i];
            if (s.splashTellTicks > 0) {
                s.splashTellTicks--;
                if (s.splashTellTicks == 0) dirty = true;
                if (this.level() instanceof ServerLevel sl && s.splashTellTicks % 3 == 0) {
                    sl.sendParticles(ParticleTypes.SPLASH, headParts[i].getX(), headParts[i].getY(), headParts[i].getZ(),
                            6, 0.9, 0.4, 0.9, 0.15);
                }
            }
            if (s.state == HeadState.STUMP || s.state == HeadState.REGROWING) {
                if (aliveNow >= HydraRules.MAX_HEADS) continue; // cap reached: stop growing
                s.stumpTicks--;
                if (s.stumpTicks <= HydraRules.REGROWING_TELL_TICKS && s.state == HeadState.STUMP) {
                    s.state = HeadState.REGROWING;
                    dirty = true;
                }
                if (s.stumpTicks <= 0) {
                    regrowTwoHeads(i);
                    aliveNow = countAliveHeads();
                    dirty = true;
                }
            }
        }

        // Phase 2 pool relocation with 18-tick splash tell.
        if (isSubmerged() && phase() == 2) {
            if (--poolRelocateTimer <= 0) {
                poolRelocateTimer = 160;
                for (int i = 1; i < HydraRules.MAX_HEADS; i++) {
                    if (slots[i].state == HeadState.ALIVE) {
                        slots[i].poolIndex = (slots[i].poolIndex + 1 + this.random.nextInt(HydraRules.SIDE_POOL_COUNT - 1)) % HydraRules.SIDE_POOL_COUNT;
                        slots[i].splashTellTicks = HydraRules.POOL_SPLASH_TELL_TICKS;
                    }
                }
                dirty = true;
                if (this.level() instanceof ServerLevel sl) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.4F, 0.65F);
                }
            }
        }

        // At 9 heads: attack speed increases 20%.
        if (aliveNow >= HydraRules.MAX_HEADS && this.tickCount % 5 == 0) {
            attackController.tick();
        }

        if (dirty) syncHeadData();
    }

    private void enterPhase2() {
        this.entityData.set(DATA_PHASE, 2);
        this.entityData.set(DATA_SUBMERGED, true);
        if (arenaCenter != null) {
            this.moveTo(arenaCenter.getX() + 0.5, arenaCenter.getY() - 1.5, arenaCenter.getZ() + 0.5, this.getYRot(), this.getXRot());
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), ModSounds.HYDRA_ROAR.get(), SoundSource.HOSTILE, 2.5F, 0.85F);
            sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 2.0, this.getZ(), 45, 4.0, 1.0, 4.0, 0.25);
        }
    }

    private void enterPhase3() {
        this.entityData.set(DATA_PHASE, 3);
        this.entityData.set(DATA_SUBMERGED, false);
        if (arenaCenter != null) {
            this.moveTo(arenaCenter.getX() + 0.5, arenaCenter.getY() + 0.1, arenaCenter.getZ() + 0.5, this.getYRot(), this.getXRot());
        }
        // Halve existing stump timers.
        for (int i = 1; i < HydraRules.MAX_HEADS; i++) {
            if (slots[i].state == HeadState.STUMP || slots[i].state == HeadState.REGROWING) {
                slots[i].stumpTicks = Math.max(10, slots[i].stumpTicks / 2);
            }
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), ModSounds.HYDRA_ROAR.get(), SoundSource.HOSTILE, 3.0F, 0.72F);
        }
    }

    private void regrowTwoHeads(int stumpIndex) {
        int current = countAliveHeads();
        int toGrow = Math.min(2, HydraRules.MAX_HEADS - current);
        float ordHp = Math.max(10.0F, (float) this.getMaxHealth() * HydraRules.HEAD_HP_FRACTION);

        // First regrown head replaces the stump; second fills an inactive slot.
        slots[stumpIndex].state = HeadState.ALIVE;
        slots[stumpIndex].hp = ordHp;
        slots[stumpIndex].stumpTicks = 0;
        toGrow--;

        for (int i = 1; i < HydraRules.MAX_HEADS && toGrow > 0; i++) {
            if (slots[i].state == HeadState.INACTIVE) {
                slots[i].state = HeadState.ALIVE;
                slots[i].hp = ordHp;
                slots[i].stumpTicks = 0;
                slots[i].poolIndex = (i - 1) % HydraRules.SIDE_POOL_COUNT;
                toGrow--;
            }
        }

        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.3F, 0.65F);
            if (!firstRegrowNoted) {
                firstRegrowNoted = true;
                for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(36.0))) {
                    HuntersNotes.unlockDirect(sp, ProjectZero.id(MOB_KEY));
                    sp.sendSystemMessage(Component.literal("[Hunter's Notes] Mire Hydra: Burn what you cut.")
                            .withStyle(ChatFormatting.YELLOW));
                }
            }
        }
    }

    private void reviveFromElderHead() {
        float targetHp = (float) this.getMaxHealth() * HydraRules.ELDER_REGROW_HP_FRACTION;
        this.setHealth(Math.max(this.getHealth(), targetHp));
        initStartHeads();
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), ModSounds.HYDRA_ROAR.get(), SoundSource.HOSTILE, 3.0F, 0.6F);
            for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(36.0))) {
                sp.sendSystemMessage(Component.literal("[System] The Elder Head was not sealed. Vashra regrows!")
                        .withStyle(ChatFormatting.RED));
            }
        }
    }

    public void sealElderHead(ServerPlayer sealer) {
        if (!isElderDowned() || !this.isAlive()) return;
        elderDownedTicks = 0;
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.6F, 0.7F);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.0, this.getZ(),
                    40, 3.0, 2.0, 3.0, 0.12);
        }
        this.setHealth(0.0F);
        this.die(this.damageSources().playerAttack(sealer));
    }

    public void cauteriseStump(int headIndex, @Nullable Entity source) {
        if (headIndex <= 0 || headIndex >= HydraRules.MAX_HEADS) return;
        HeadSlot s = slots[headIndex];
        if (s.state != HeadState.STUMP && s.state != HeadState.REGROWING) return;
        s.state = HeadState.CAUTERISED;
        s.stumpTicks = 0;
        syncHeadData();
        if (this.level() instanceof ServerLevel sl) {
            HydraHeadPart p = headParts[headIndex];
            sl.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.2F, 0.85F);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 0.5, p.getZ(), 14, 0.4, 0.4, 0.4, 0.05);
            sl.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 0.5, p.getZ(), 10, 0.3, 0.3, 0.3, 0.04);
        }
    }

    private boolean isCauterisingSource(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE)) return true;
        if (AffinityService.incomingTags(source, this).contains(DamageTag.SUN)) return true;
        Entity direct = source.getDirectEntity();
        if (direct instanceof Fireball) return true;
        if (direct != null && direct.isOnFire()) return true;
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer sp) {
            if (HydraEvents.isWeaponAlight(sp)) return true;
            ItemStack held = sp.getMainHandItem();
            var fireAsp = this.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                    .getHolder(Enchantments.FIRE_ASPECT);
            if (fireAsp.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(fireAsp.get(), held) > 0) {
                return true;
            }
        }
        return false;
    }

    public boolean hurtHead(HydraHeadPart part, DamageSource source, float amount) {
        if (this.level().isClientSide || !this.isAlive()) return false;
        int idx = part.headIndex;
        HeadSlot s = slots[idx];
        boolean cauterise = isCauterisingSource(source);

        if (s.state == HeadState.STUMP || s.state == HeadState.REGROWING) {
            if (cauterise) {
                cauteriseStump(idx, source.getEntity());
                return true;
            }
            return false;
        }
        if (s.state != HeadState.ALIVE) return false;

        s.hp -= amount;
        if (part.isElder) {
            // Elder Head cannot be severed until body is below 15%.
            if (this.getHealth() > this.getMaxHealth() * HydraRules.ELDER_SEVER_HP_FRACTION) {
                s.hp = Math.max(1.0F, s.hp);
            } else if (s.hp <= 0.0F) {
                s.hp = 0.0F;
                s.state = HeadState.ELDER_DOWNED;
                elderDownedTicks = HydraRules.ELDER_REGROW_TICKS;
                syncHeadData();
                if (this.level() instanceof ServerLevel sl) {
                    sl.playSound(null, this.blockPosition(), ModSounds.HYDRA_ROAR.get(), SoundSource.HOSTILE, 2.5F, 0.55F);
                    for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(36.0))) {
                        sp.sendSystemMessage(Component.literal("[System] The Elder Head falls! Seal it with a capstone within 20 s!")
                                .withStyle(ChatFormatting.GOLD));
                    }
                }
            }
        } else if (s.hp <= 0.0F) {
            s.hp = 0.0F;
            if (cauterise) {
                s.state = HeadState.CAUTERISED;
                s.stumpTicks = 0;
            } else {
                s.state = HeadState.STUMP;
                s.stumpTicks = phase() == 3 ? HydraRules.PHASE3_REGROW_TICKS : HydraRules.REGROW_TICKS;
            }
            syncHeadData();
        }

        // Also forward reduced chip damage to the body so head hits progress the boss bar.
        return super.hurt(source, amount * 0.45F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) return super.hurt(source, amount);
        float mult = aliveHeadCount() > HydraRules.GUARD_HEAD_THRESHOLD ? HydraRules.BODY_GUARD_MULT : 1.0F;
        if (isSubmerged() && !isRearing()) {
            // While submerged, body only accepts hits from close to the centre pool.
            Entity src = source.getEntity();
            if (src != null && src.distanceToSqr(this) > (HydraRules.CENTRE_POOL_RADIUS + 4.0) * (HydraRules.CENTRE_POOL_RADIUS + 4.0)) {
                return false;
            }
        }
        float adjusted = amount * mult;
        // Body cannot die until the Elder Head is sealed with a capstone.
        if (this.getHealth() - adjusted <= 1.0F && this.isAlive()) {
            float clamped = Math.max(0.0F, this.getHealth() - 1.0F);
            boolean hit = super.hurt(source, clamped);
            if (this.getHealth() < 1.0F) this.setHealth(1.0F);
            return hit;
        }
        return super.hurt(source, adjusted);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        String id = attack.id();
        if ("rearing_crash".equals(id)) {
            this.entityData.set(DATA_REARING, phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE);
            if (phase == EnemyAttackPhase.STRIKE) {
                sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.65F);
                sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 1.0, this.getZ(), 48, 5.0, 1.5, 5.0, 0.35);
                AABB wave = this.getBoundingBox().inflate(HydraRules.REARING_CRASH_RADIUS);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, wave, ent -> ent != this && ent.isAlive())) {
                    Vec3 push = e.position().subtract(this.position()).normalize();
                    e.setDeltaMovement(e.getDeltaMovement().add(push.x * 1.15, 0.48, push.z * 1.15));
                    e.hurtMarked = true;
                    e.hurt(sl.damageSources().mobAttack(this), (float) HydraRules.BASE_ATTACK * 1.25F);
                }
            }
        } else if ("bog_spit".equals(id) && phase == EnemyAttackPhase.STRIKE && this.getTarget() != null) {
            LivingEntity t = this.getTarget();
            AreaEffectCloud puddle = new AreaEffectCloud(sl, t.getX(), t.getY(), t.getZ());
            puddle.setOwner(this);
            puddle.setRadius(3.0F);
            puddle.setDuration(HydraRules.BOG_SPIT_PUDDLE_TICKS);
            puddle.setWaitTime(5);
            puddle.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
            sl.addFreshEntity(puddle);
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("drag_under".equals(attack.id())) {
            SeaGrab.GrabSpec spec = new SeaGrab.GrabSpec(
                    HydraRules.DRAG_UNDER_TICKS,
                    4.2, 0.6, 3.0F, 15,
                    0.0, 0.0, 0.0,
                    null, 20.0, HydraRules.DRAG_UNDER_REGRAB_CD);
            SeaGrab.tryGrab(this, target, spec);
        }
    }

    private void updateHeadPositions() {
        float baseYaw = this.yBodyRot * Mth.DEG_TO_RAD;
        double cx = arenaCenter != null ? arenaCenter.getX() + 0.5 : this.getX();
        double cy = arenaCenter != null ? arenaCenter.getY() : this.getY();
        double cz = arenaCenter != null ? arenaCenter.getZ() + 0.5 : this.getZ();

        // Elder Head in the middle, highest. Heads rear high on long necks and fan out to both sides
        // (Claude 2026-12-22: the old spread put all four starting heads on the left, low over the body).
        boolean elderDown = slots[0].state == HeadState.ELDER_DOWNED;
        double ed = elderDown ? HydraRules.ELDER_FORWARD + 1.5 : HydraRules.ELDER_FORWARD;
        double ex = this.getX() - Mth.sin(baseYaw) * ed;
        double ez = this.getZ() + Mth.cos(baseYaw) * ed;
        double ey = this.getY() + (elderDown ? 0.2 : HydraRules.ELDER_UP + Mth.sin(this.tickCount * 0.05F) * 0.5);
        placeHead(0, ex, ey, ez);

        for (int i = 1; i < HydraRules.MAX_HEADS; i++) {
            HeadSlot s = slots[i];
            if (isSubmerged() && s.poolIndex >= 0 && arenaCenter != null) {
                double ang = (Mth.TWO_PI * s.poolIndex) / HydraRules.SIDE_POOL_COUNT;
                double px = cx + Math.cos(ang) * HydraRules.SIDE_POOL_OFFSET;
                double pz = cz + Math.sin(ang) * HydraRules.SIDE_POOL_OFFSET;
                double py = s.splashTellTicks > 0 ? cy - 1.5 : cy + (s.state == HeadState.ALIVE ? HydraRules.POOL_HEAD_UP : 0.8);
                placeHead(i, px, py, pz);
            } else {
                double fan = HydraRules.headFan(i);
                boolean alive = s.state == HeadState.ALIVE;
                double dist = alive ? HydraRules.HEAD_FORWARD + (i % 2) * 0.8 : HydraRules.STUMP_FORWARD;
                double yOff = alive ? HydraRules.HEAD_UP - Math.abs(fan) * 1.6
                        + Mth.sin(this.tickCount * 0.07F + i * 1.7F) * 0.5 : HydraRules.STUMP_UP;
                if (alive) {
                    // Head attacks (synced id and phase, so client and server agree): rear back in the windup,
                    // then slam down in front and stay low through the recovery, where melee can reach them.
                    double strike = headStrikeAmount(i);
                    if (strike < 0) { yOff += -strike * 2.2; dist -= -strike * 1.6; }
                    else if (strike > 0) {
                        boolean sweep = "neck_sweep".equals(syncedAttackId());
                        dist = Mth.lerp(strike, dist, sweep ? 8.5 : 8.0 - Math.abs(fan) * 0.8);   // the attacks reach 7.5-9.5
                        yOff = Mth.lerp(strike, yOff, sweep ? 2.2 : 1.4);
                        if (sweep) fan += strike * 0.5 * Mth.sin((this.syncedPhaseTick() + i * 2) * 0.25F);
                    }
                }
                double yaw = baseYaw + fan;
                placeHead(i, this.getX() - Mth.sin((float) yaw) * dist, this.getY() + yOff, this.getZ() + Mth.cos((float) yaw) * dist);
            }
        }
    }

    /**
     * -1..0 while the heads rear back for a head attack, 0..1 while they strike and lie low, 0 otherwise.
     * Odd and even heads take turns on the barrage so they hit in a ripple.
     */
    private double headStrikeAmount(int i) {
        String id = syncedAttackId();
        if (!"head_barrage".equals(id) && !"neck_sweep".equals(id) && !"drag_under".equals(id)) return 0.0;
        int t = syncedPhaseTick();
        return switch (syncedAttackPhase()) {
            case WINDUP -> -Math.min(1.0, t / 10.0);
            case SIGNAL -> -1.0;
            case STRIKE -> Math.min(1.0, (t + 1 + (i % 2)) / 3.0);
            case END_POSE -> 1.0;
            case RECOVER -> Math.max(0.0, 1.0 - Math.max(0, t - 12) / 12.0);
            default -> 0.0;
        };
    }

    /** Eases a head toward where it should be (snaps when it jumps far, like rising out of a side pool). */
    private void placeHead(int i, double x, double y, double z) {
        HydraHeadPart p = headParts[i];
        double dx = x - p.getX(), dy = y - p.getY(), dz = z - p.getZ();
        if (this.tickCount < 2 || dx * dx + dy * dy + dz * dz > 14.0 * 14.0) {
            p.place(x, y, z);
            return;
        }
        double k = syncedAttackPhase() == EnemyAttackPhase.STRIKE ? 0.7 : 0.3;
        p.place(p.getX() + dx * k, p.getY() + dy * k, p.getZ() + dz * k);
    }

    private int countAliveHeads() {
        int n = 0;
        for (HeadSlot s : slots) if (s.state == HeadState.ALIVE) n++;
        return n;
    }

    /**
     * Three chars per head: state code, pool index ('0'..'4' or '-') and 'T' while its splash tell runs.
     * The client reads it back into {@link #slots} (see {@link #readHeadData()}) so head hitboxes, picking and
     * the renderer sit where the server has them (Claude 2026-12-21: before, the client kept its spawn state).
     */
    private void syncHeadData() {
        StringBuilder sb = new StringBuilder(HydraRules.MAX_HEADS * 3);
        for (HeadSlot s : slots) {
            sb.append(s.state.code);
            sb.append(s.poolIndex >= 0 ? (char) ('0' + s.poolIndex) : '-');
            sb.append(s.splashTellTicks > 0 ? 'T' : '_');
        }
        this.entityData.set(DATA_HEAD_STATES, sb.toString());
        this.entityData.set(DATA_HEAD_COUNT, countAliveHeads());
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.arenaCenter = heartPos.immutable();
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_PHASE, 1);
        this.entityData.set(DATA_SUBMERGED, false);
        this.entityData.set(DATA_REARING, false);
        this.attackController.reset();
        SeaGrab.releaseGrabber(this);
        this.firstRegrowNoted = false;
        this.moveTo(heartPos.getX() + 0.5, heartPos.getY() + 0.1, heartPos.getZ() + 0.5, 0.0F, 0.0F);
        initStartHeads();
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack trophy = new ItemStack(ModItems.ELDER_HYDRA_EYE.get());
        if (!player.getInventory().add(trophy)) player.drop(trophy, false);
        player.sendSystemMessage(Component.literal("[System] First kill trophy obtained: Elder Hydra Eye!")
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void die(DamageSource source) {
        SeaGrab.releaseGrabber(this);
        bossBar.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase());
        tag.putBoolean("Submerged", isSubmerged());
        tag.putInt("ElderDownedTicks", elderDownedTicks);
        if (arenaCenter != null) {
            tag.putInt("ArenaX", arenaCenter.getX());
            tag.putInt("ArenaY", arenaCenter.getY());
            tag.putInt("ArenaZ", arenaCenter.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) this.entityData.set(DATA_PHASE, Math.max(1, tag.getInt("Phase")));
        if (tag.contains("Submerged")) this.entityData.set(DATA_SUBMERGED, tag.getBoolean("Submerged"));
        elderDownedTicks = tag.getInt("ElderDownedTicks");
        if (tag.contains("ArenaX")) {
            arenaCenter = new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ"));
        }
    }
}
