package com.projectzero.myth.mismane;

import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.registry.ModItems;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Mismane (Rank A biome lord, Beast — Bloodmoon Steppe, DESIGN-DOCUMENT.md §33e).
 * Three heads, three jobs: Lion (front bite & pounce), Ram head (shoulder part — Weakness hex & fire cone;
 * 30 poise cancels cast), Serpent tail (rear 120° strike; 10% HP weak point, cutting disables rear attacks).
 * At 40% HP it roars and the ram casts twice as often.
 *
 * <p>Parts for Claude's model: {@code head, ram_head, tail1..4, leg_fl, leg_fr, leg_bl, leg_br}.
 * Synced state: {@code tail_cut} (boolean), {@code ram_casting} (boolean), action byte from {@link WaveHostile}.
 * TODO(claude-sound): deep lion roar, goat bleat hex cast, serpent tail snap.
 */
public class MismaneEntity extends WaveHostile implements LairLord, BossHitPart.Owner {
    public static final String MOB_KEY = "mismane";

    private static final EntityDataAccessor<Boolean> DATA_TAIL_CUT =
            SynchedEntityData.defineId(MismaneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RAM_CASTING =
            SynchedEntityData.defineId(MismaneEntity.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.mismane"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    private final BossHitPart<MismaneEntity> ramHeadPart;
    private final BossHitPart<MismaneEntity> tailPart;
    private final BossHitPart<?>[] parts;
    private boolean partsSnapped = false;

    private float tailHealth;
    private double ramPoiseTaken = 0.0;
    private int ramCooldown = 120;
    private int ramCastTell = 0;
    private int tailCooldown = 35;
    private boolean phaseTwo = false;

    public MismaneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 260);
        this.ramHeadPart = new BossHitPart<>(this, "ram_head", 1.1F, 1.1F, 1.0F);
        this.tailPart = new BossHitPart<>(this, "tail", 1.2F, 1.2F, MismaneRules.TAIL_WEAK_MULT);
        this.parts = new BossHitPart<?>[]{ramHeadPart, tailPart};
        this.tailHealth = (float) (MismaneRules.MAX_HEALTH * MismaneRules.TAIL_HEALTH_RATIO);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(MismaneRules.MAX_HEALTH, MismaneRules.ATTACK_DAMAGE,
                MismaneRules.MOVEMENT_SPEED, 36.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TAIL_CUT, false);
        builder.define(DATA_RAM_CASTING, false);
    }

    /** Model form: 2 keeps the serpent tail (f2_tail), 1 once it is cut off. */
    @Override
    public int waveForm() {
        return isTailCut() ? 1 : 2;
    }

    public boolean isTailCut() {
        return entityData.get(DATA_TAIL_CUT);
    }

    public boolean isRamCasting() {
        return entityData.get(DATA_RAM_CASTING);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        updatePartPositions();
    }

    private void updatePartPositions() {
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        double rightX = Mth.cos(rad);
        double rightZ = Mth.sin(rad);
        // Where the model draws them (tools/mobs/myth_beasts.py at render scale 1.75): the ram head on the
        // shoulder, the serpent tail rising behind.
        ramHeadPart.place(getX() + rightX * 0.75 + fwdX * 0.9, getY() + 2.55, getZ() + rightZ * 0.75 + fwdZ * 0.9);
        tailPart.place(getX() - fwdX * 2.3, getY() + 2.0, getZ() - fwdZ * 2.3);
        if (!partsSnapped) {
            ramHeadPart.snapOld();
            tailPart.snapOld();
            partsSnapped = true;
        }
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.1, 3.0, true);
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));

        if (!phaseTwo && getHealth() <= getMaxHealth() * MismaneRules.PHASE_TWO_RATIO) {
            phaseTwo = true;
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.6F, 0.85F);
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.0, getZ(), 28, 1.0, 0.8, 1.0, 0.08);
            ramCooldown = Math.min(ramCooldown, 20);
        }

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            entityData.set(DATA_RAM_CASTING, false);
            ramCastTell = 0;
            return;
        }

        // Ram head casting loop.
        if (ramCastTell > 0) {
            ramCastTell--;
            if (ramCastTell == 0) {
                entityData.set(DATA_RAM_CASTING, false);
                ramPoiseTaken = 0.0;
                performRamCast(sl, target);
                ramCooldown = phaseTwo ? MismaneRules.RAM_CAST_COOLDOWN_P2 : MismaneRules.RAM_CAST_COOLDOWN_P1;
            }
        } else if (--ramCooldown <= 0 && distanceToSqr(target) <= 18.0 * 18.0) {
            ramCastTell = MismaneRules.RAM_CAST_TELL_TICKS;
            ramPoiseTaken = 0.0;
            entityData.set(DATA_RAM_CASTING, true);
            sl.playSound(null, blockPosition(), SoundEvents.GOAT_SCREAMING_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.7F);
        }

        // Serpent tail strikes anyone inside the rear 120° arc while uncut.
        if (!isTailCut()) {
            if (tailCooldown > 0) tailCooldown--;
            if (tailCooldown <= 0 && distanceToSqr(target) <= 5.5 * 5.5 && isBehind(target)) {
                tailCooldown = MismaneRules.TAIL_STRIKE_COOLDOWN;
                target.hurt(damageSources().mobAttack(this), 10.0F);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                sl.playSound(null, tailPart.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
        }
    }

    private boolean isBehind(LivingEntity target) {
        Vec3 back = Vec3.directionFromRotation(0.0F, yBodyRot).scale(-1.0).normalize();
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        return back.dot(to) >= Math.cos(Math.toRadians(MismaneRules.TAIL_REAR_ARC_DEG * 0.5));
    }

    private void performRamCast(ServerLevel sl, LivingEntity target) {
        // Hex (Weakness 6 s) + fire cone particles/damage.
        if (random.nextBoolean()) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
            sl.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.1F, 0.75F);
        } else {
            Vec3 fwd = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            for (int step = 2; step <= 8; step++) {
                Vec3 p = position().add(fwd.scale(step)).add(0, 1.6, 0);
                sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 8, 0.6, 0.4, 0.6, 0.04);
            }
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(9.0),
                    e -> e != this && !(e instanceof MismaneEntity))) {
                Vec3 to = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                if (to.dot(fwd) >= 0.6) {
                    e.hurt(damageSources().onFire(), 9.0F);
                    e.igniteForSeconds(3);
                }
            }
            sl.playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.2F, 0.85F);
        }
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        if ("tail".equals(part.partName) && !isTailCut()) {
            float dmg = amount * MismaneRules.TAIL_WEAK_MULT;
            tailHealth -= dmg;
            if (tailHealth <= 0.0F) {
                entityData.set(DATA_TAIL_CUT, true);
                if (level() instanceof ServerLevel sl) {
                    sl.playSound(null, part.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.HOSTILE, 1.4F, 0.7F);
                    sl.sendParticles(ParticleTypes.CRIT, part.getX(), part.getY(), part.getZ(), 18, 0.5, 0.5, 0.5, 0.12);
                }
            }
            return super.hurt(source, dmg);
        }
        if ("ram_head".equals(part.partName) && isRamCasting()) {
            ramPoiseTaken += Math.max(8.0, amount * 1.4);
            if (ramPoiseTaken >= MismaneRules.RAM_STAGGER_POISE) {
                ramCastTell = 0;
                ramPoiseTaken = 0.0;
                entityData.set(DATA_RAM_CASTING, false);
                ramCooldown = phaseTwo ? MismaneRules.RAM_CAST_COOLDOWN_P2 : MismaneRules.RAM_CAST_COOLDOWN_P1;
                if (level() instanceof ServerLevel sl) {
                    sl.playSound(null, part.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.9F, 1.2F);
                }
            }
        }
        return super.hurt(source, amount);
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
    public void die(DamageSource source) {
        bossBar.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        setHealth(getMaxHealth());
        phaseTwo = false;
        entityData.set(DATA_TAIL_CUT, false);
        entityData.set(DATA_RAM_CASTING, false);
        tailHealth = getMaxHealth() * MismaneRules.TAIL_HEALTH_RATIO;
        ramPoiseTaken = 0.0;
        ramCastTell = 0;
        ramCooldown = 120;
        attackController.reset();
        moveTo(heartPos.getX() + 0.5, heartPos.getY() + 0.1, heartPos.getZ() + 0.5, 0.0F, 0.0F);
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack trophy = new ItemStack(ModItems.MISMANE_MANTLE.get());
        if (!player.getInventory().add(trophy)) player.drop(trophy, false);
        player.sendSystemMessage(Component.literal("[System] First kill trophy obtained: Mismane Mantle!")
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("TailCut", isTailCut());
        tag.putBoolean("PhaseTwo", phaseTwo);
        tag.putFloat("TailHp", tailHealth);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_TAIL_CUT, tag.getBoolean("TailCut"));
        phaseTwo = tag.getBoolean("PhaseTwo");
        if (tag.contains("TailHp")) tailHealth = tag.getFloat("TailHp");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }
}
