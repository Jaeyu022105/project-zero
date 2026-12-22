package com.projectzero.myth.thricemaw;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.lairs.LairSavedData;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/**
 * Thricemaw (Rank A–S Bone Ossuary gate boss, Undead — DESIGN-DOCUMENT.md §33e).
 * Three heads on one neck (cinder, rime, rot) sharing one health bar with independent 30-poise meters.
 * Staggering a head disables its element and any combo using it for 10 s.
 * At 30% HP, howls for 40 ticks and summons Bone Ossuary undead.
 *
 * <p>Parts for Claude's model: {@code neck, head_cinder, head_rime, head_rot, leg_fl, leg_fr, leg_bl, leg_br, tail}.
 * Synced state: {@code stagger_mask} (3 bits: 1=cinder, 2=rime, 4=rot), {@code howling} (boolean),
 * action byte from {@link WaveHostile}.
 * TODO(claude-sound): triple-harmonized howl, fire/frost/rot breath layers.
 */
public class ThricemawEntity extends WaveHostile implements BossHitPart.Owner {
    public static final String MOB_KEY = "thricemaw";

    private static final EntityDataAccessor<Integer> DATA_STAGGER_MASK =
            SynchedEntityData.defineId(ThricemawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_HOWLING =
            SynchedEntityData.defineId(ThricemawEntity.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.thricemaw"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    private final BossHitPart<ThricemawEntity> cinderHead;
    private final BossHitPart<ThricemawEntity> rimeHead;
    private final BossHitPart<ThricemawEntity> rotHead;
    private final BossHitPart<?>[] parts;
    private boolean partsSnapped = false;

    private final double[] headPoise = new double[3];
    private final int[] headStaggerTicks = new int[3];
    private boolean howled = false;
    private int howlTicks = 0;

    public ThricemawEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 420);
        this.cinderHead = new BossHitPart<>(this, "head_cinder", 1.2F, 1.2F, 1.15F);
        this.rimeHead = new BossHitPart<>(this, "head_rime", 1.2F, 1.2F, 1.15F);
        this.rotHead = new BossHitPart<>(this, "head_rot", 1.2F, 1.2F, 1.15F);
        this.parts = new BossHitPart<?>[]{cinderHead, rimeHead, rotHead};
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(ThricemawRules.MAX_HEALTH, ThricemawRules.ATTACK_DAMAGE,
                ThricemawRules.MOVEMENT_SPEED, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STAGGER_MASK, 0);
        builder.define(DATA_HOWLING, false);
    }

    public int staggerMask() {
        return entityData.get(DATA_STAGGER_MASK);
    }

    public boolean isHeadStaggered(int bit) {
        return (staggerMask() & bit) != 0;
    }

    public boolean isHowling() {
        return entityData.get(DATA_HOWLING);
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
        updateHeadParts();
    }

    private void updateHeadParts() {
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        double rightX = Mth.cos(rad);
        double rightZ = Mth.sin(rad);
        // Where the model draws them (tools/mobs/myth_beasts.py at render scale 2.0): cinder in the middle,
        // rime on the model's +x side, rot on its -x side.
        cinderHead.place(getX() + fwdX * 2.9, getY() + 2.75, getZ() + fwdZ * 2.9);
        rimeHead.place(getX() + fwdX * 2.8 + rightX * 0.9, getY() + 2.75, getZ() + fwdZ * 2.8 + rightZ * 0.9);
        rotHead.place(getX() + fwdX * 2.8 - rightX * 0.9, getY() + 2.75, getZ() + fwdZ * 2.8 - rightZ * 0.9);
        if (!partsSnapped) {
            cinderHead.snapOld();
            rimeHead.snapOld();
            rotHead.snapOld();
            partsSnapped = true;
        }
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.05, 4.0, true);
    }

    @Override
    protected boolean canFightNow() {
        return !isHowling();
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));

        // Update head stagger timers & mask.
        int mask = 0;
        for (int i = 0; i < 3; i++) {
            if (headStaggerTicks[i] > 0) {
                headStaggerTicks[i]--;
                if (headStaggerTicks[i] > 0) mask |= (1 << i);
                else headPoise[i] = 0.0;
            }
        }
        if (mask != staggerMask()) {
            entityData.set(DATA_STAGGER_MASK, mask);
        }

        // Howl at 30% HP once to call Bone Ossuary undead.
        if (!howled && getHealth() <= getMaxHealth() * ThricemawRules.HOWL_HP_RATIO) {
            howled = true;
            howlTicks = ThricemawRules.HOWL_TELL_TICKS;
            entityData.set(DATA_HOWLING, true);
            attackController.reset();
            getNavigation().stop();
            sl.playSound(null, blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 2.0F, 0.55F);
            playAction(ACT_ALERT, ThricemawRules.HOWL_TELL_TICKS);
        }

        if (howlTicks > 0) {
            howlTicks--;
            getNavigation().stop();
            if (howlTicks == 0) {
                entityData.set(DATA_HOWLING, false);
                summonUndeadWave(sl);
            }
        }
    }

    private void summonUndeadWave(ServerLevel sl) {
        EntityType<?>[] pool = {
                ModEntities.VOWLESS_SWORN.get(),
                ModEntities.VOWLESS_LANCER.get(),
                ModEntities.SALT_WALKER.get()
        };
        for (int i = 0; i < ThricemawRules.HOWL_SUMMON_COUNT; i++) {
            double ang = (Math.PI * 2.0 * i) / ThricemawRules.HOWL_SUMMON_COUNT;
            double sx = getX() + Math.cos(ang) * 5.0;
            double sz = getZ() + Math.sin(ang) * 5.0;
            EntityType<?> type = pool[random.nextInt(pool.length)];
            if (type.create(sl) instanceof Mob mob) {
                mob.moveTo(sx, getY(), sz, random.nextFloat() * 360.0F, 0.0F);
                AbstractBeastEntity.inheritGate(this, mob);
                sl.addFreshEntity(mob);
            }
        }
        sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 2.0, getZ(), 32, 2.0, 1.0, 2.0, 0.08);
    }

    /** Public helper for tests/debugging to stagger a head directly (0=cinder, 1=rime, 2=rot). */
    public void staggerHead(int index) {
        if (index < 0 || index > 2) return;
        headStaggerTicks[index] = ThricemawRules.HEAD_STAGGER_TICKS;
        headPoise[index] = 0.0;
        entityData.set(DATA_STAGGER_MASK, staggerMask() | (1 << index));
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, parts[index].blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.9F);
            sl.sendParticles(ParticleTypes.CRIT, parts[index].getX(), parts[index].getY(), parts[index].getZ(), 14, 0.4, 0.4, 0.4, 0.1);
        }
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        int idx = switch (part.partName) {
            case "head_cinder" -> 0;
            case "head_rime" -> 1;
            case "head_rot" -> 2;
            default -> -1;
        };
        if (idx >= 0 && headStaggerTicks[idx] <= 0) {
            headPoise[idx] += Math.max(8.0, amount * 1.5);
            if (headPoise[idx] >= ThricemawRules.HEAD_POISE_MAX) {
                staggerHead(idx);
            }
        }
        return super.hurt(source, amount * part.damageMult);
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        String id = attack.id();
        if ("cinder_breath".equals(id)) return !isHeadStaggered(ThricemawRules.BIT_CINDER);
        if ("rime_breath".equals(id)) return !isHeadStaggered(ThricemawRules.BIT_RIME);
        if ("rot_breath".equals(id)) return !isHeadStaggered(ThricemawRules.BIT_ROT);
        if ("combo_steam".equals(id)) {
            return !isHeadStaggered(ThricemawRules.BIT_CINDER) && !isHeadStaggered(ThricemawRules.BIT_RIME);
        }
        if ("combo_toxic_flare".equals(id)) {
            return !isHeadStaggered(ThricemawRules.BIT_ROT) && !isHeadStaggered(ThricemawRules.BIT_CINDER);
        }
        return true;
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (target == null) return;
        Vec3 fwd = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        switch (attackId) {
            case "cinder_breath" -> {
                if (isHeadStaggered(ThricemawRules.BIT_CINDER)) return;
                coneBreath(sl, fwd, ParticleTypes.FLAME, 9.0, 10.0F, e -> e.igniteForSeconds(4));
            }
            case "rime_breath" -> {
                if (isHeadStaggered(ThricemawRules.BIT_RIME)) return;
                coneBreath(sl, fwd, ParticleTypes.SNOWFLAKE, 9.0, 8.0F,
                        e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1)));
            }
            case "rot_breath" -> {
                if (isHeadStaggered(ThricemawRules.BIT_ROT)) return;
                spawnCloud(sl, target.position(), 3.6F, 120, new MobEffectInstance(MobEffects.POISON, 80, 1), ParticleTypes.SPORE_BLOSSOM_AIR);
            }
            case "combo_steam" -> {
                if (isHeadStaggered(ThricemawRules.BIT_CINDER) || isHeadStaggered(ThricemawRules.BIT_RIME)) return;
                spawnCloud(sl, target.position(), 5.0F, 120, new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), ParticleTypes.CAMPFIRE_COSY_SMOKE);
                sl.playSound(null, target.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.4F, 0.8F);
            }
            case "combo_toxic_flare" -> {
                if (isHeadStaggered(ThricemawRules.BIT_ROT) || isHeadStaggered(ThricemawRules.BIT_CINDER)) return;
                sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 24, 1.8, 0.8, 1.8, 0.1);
                sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1.0, target.getZ(), 18, 1.8, 0.8, 1.8, 0.08);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.5),
                        e -> e != this && !(e instanceof ThricemawEntity))) {
                    e.hurt(damageSources().magic(), 12.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                }
            }
            default -> { }
        }
    }

    private void coneBreath(ServerLevel sl, Vec3 fwd, net.minecraft.core.particles.ParticleOptions particle,
                            double range, float damage, java.util.function.Consumer<LivingEntity> extra) {
        for (int step = 2; step <= (int) range; step++) {
            Vec3 p = position().add(fwd.scale(step)).add(0, 1.8, 0);
            sl.sendParticles(particle, p.x, p.y, p.z, 8, 0.6, 0.5, 0.6, 0.04);
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range + 1.0),
                e -> e != this && !(e instanceof ThricemawEntity))) {
            Vec3 to = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (to.dot(fwd) >= 0.6) {
                e.hurt(damageSources().mobAttack(this), damage);
                extra.accept(e);
            }
        }
    }

    private void spawnCloud(ServerLevel sl, Vec3 at, float radius, int duration, MobEffectInstance effect,
                            net.minecraft.core.particles.ParticleOptions particle) {
        AreaEffectCloud cloud = new AreaEffectCloud(sl, at.x, at.y, at.z);
        cloud.setOwner(this);
        cloud.setRadius(radius);
        cloud.setWaitTime(0);
        cloud.setDuration(duration);
        cloud.addEffect(effect);
        cloud.setParticle(particle);
        sl.addFreshEntity(cloud);
    }

    @Override
    public void die(DamageSource source) {
        bossBar.removeAllPlayers();
        if (level() instanceof ServerLevel sl && source.getEntity() instanceof ServerPlayer sp) {
            if (LairSavedData.get(sl).markFirstKill("projectzero:thricemaw", sp.getUUID())) {
                ItemStack collar = new ItemStack(ModItems.THRICEMAW_COLLAR.get());
                if (!sp.getInventory().add(collar)) sp.drop(collar, false);
                sp.sendSystemMessage(Component.literal("[System] First kill trophy obtained: Thricemaw Collar!")
                        .withStyle(ChatFormatting.GOLD));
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Howled", howled);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        howled = tag.getBoolean("Howled");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }
}
