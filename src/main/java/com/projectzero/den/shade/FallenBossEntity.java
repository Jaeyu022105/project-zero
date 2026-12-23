package com.projectzero.den.shade;

import com.projectzero.den.DenEntities;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.skills.SkillFx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The body of a boss or an ordinary monster that fell near the Umbral Monarch. It can be called three times; every call has a chance to be
 * answered, and after the third silence the body is ash. The number of calls belongs to the body, so nobody can walk away
 * and start again.
 */
public class FallenBossEntity extends Entity {
    private static final EntityDataAccessor<String> DATA_BOSS = SynchedEntityData.defineId(FallenBossEntity.class, EntityDataSerializers.STRING);
    /** False for an ordinary monster. */
    private static final EntityDataAccessor<Boolean> DATA_NAMED = SynchedEntityData.defineId(FallenBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_TRIES = SynchedEntityData.defineId(FallenBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CHANCE = SynchedEntityData.defineId(FallenBossEntity.class, EntityDataSerializers.INT);
    /** Ticks left until the answer, 0 while it just lies there. */
    private static final EntityDataAccessor<Integer> DATA_ROUSING = SynchedEntityData.defineId(FallenBossEntity.class, EntityDataSerializers.INT);

    private GateRank rank = GateRank.E;
    private int level = 1;
    private double bossHealth = 100, bossAttack = 5;
    private int ticksLeft = ShadeRules.CORPSE_TICKS;
    private @Nullable UUID caller;

    public FallenBossEntity(EntityType<? extends FallenBossEntity> type, Level level) {
        super(type, level);
    }

    /** Leaves the body of {@code boss} behind when a Monarch is near enough to use it. */
    public static void leave(LivingEntity boss, ServerLevel level) {
        ServerPlayer monarch = MonarchAuthority.holderNear(level, boss.position(), ShadeRules.CORPSE_MONARCH_RANGE);
        if (monarch == null) return;
        FallenBossEntity body = new FallenBossEntity(DenEntities.FALLEN_BOSS.get(), level);
        GateRank r = MobScaling.getRank(boss);
        boolean named = Shades.isBoss(boss.getType(), boss);
        body.fill(EntityType.getKey(boss.getType()), named, r == null ? named ? GateRank.B : GateRank.E : r, MobScaling.effectiveLevel(boss), boss.getMaxHealth(), boss.getAttributeValue(Attributes.ATTACK_DAMAGE));
        body.moveTo(boss.getX(), boss.getY(), boss.getZ(), boss.yBodyRot, 0);
        body.updateChance(monarch);
        level.addFreshEntity(body);
        if (!named) {
            List<FallenBossEntity> lying = level.getEntitiesOfClass(FallenBossEntity.class, monarch.getBoundingBox().inflate(ShadeRules.CORPSE_MONARCH_RANGE), b -> !b.isBoss() && b.rousing() == 0);
            lying.sort(Comparator.comparingInt(b -> b.ticksLeft));
            for (int i = 0; i < lying.size() - ShadeRules.SOLDIER_CORPSES; i++) lying.get(i).crumble(level);
            return;
        }
        monarch.displayClientMessage(Component.translatable("message.projectzero.shade.corpse", boss.getType().getDescription()).withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    void fill(ResourceLocation boss, boolean named, GateRank rank, int level, double health, double attack) {
        entityData.set(DATA_BOSS, boss.toString());
        entityData.set(DATA_NAMED, named);
        if (!named) ticksLeft = ShadeRules.SOLDIER_CORPSE_TICKS;
        this.rank = rank;
        this.level = level;
        this.bossHealth = health;
        this.bossAttack = attack;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_BOSS, "");
        b.define(DATA_NAMED, true);
        b.define(DATA_TRIES, ShadeRules.TRIES);
        b.define(DATA_CHANCE, 0);
        b.define(DATA_ROUSING, 0);
    }

    public ResourceLocation boss() {
        ResourceLocation id = ResourceLocation.tryParse(entityData.get(DATA_BOSS));
        return id == null ? ResourceLocation.withDefaultNamespace("pig") : id;
    }

    public EntityType<?> bossType() { return BuiltInRegistries.ENTITY_TYPE.get(boss()); }
    public boolean isBoss() { return entityData.get(DATA_NAMED); }
    public int tries() { return entityData.get(DATA_TRIES); }
    /** In percent, for the Monarch who stands closest. */
    public int chance() { return entityData.get(DATA_CHANCE); }
    public int rousing() { return entityData.get(DATA_ROUSING); }
    public GateRank rank() { return rank; }
    public int bossLevel() { return level; }
    public double bossHealth() { return bossHealth; }
    public double bossAttack() { return bossAttack; }

    void updateChance(ServerPlayer monarch) {
        entityData.set(DATA_CHANCE, (int) Math.round(ShadeService.chance(monarch, this) * 100));
    }

    /** The Monarch says the word. False when it is already being called. */
    boolean call(ServerPlayer monarch) {
        if (rousing() > 0 || tries() <= 0) return false;
        caller = monarch.getUUID();
        updateChance(monarch);
        entityData.set(DATA_ROUSING, ShadeRules.ROUSE_TICKS);
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!onGround()) setDeltaMovement(getDeltaMovement().add(0, -0.06, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(0.5, 0.98, 0.5));
        if (!(level() instanceof ServerLevel sl)) return;
        int left = rousing();
        if (left > 0) {
            stir(sl, left);
            return;
        }
        if (tickCount % (isBoss() ? 4 : 14) == 0) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 2, 0.9, 0.2, 0.9, 0.01);
        if (tickCount % 20 == 0) {
            ServerPlayer m = MonarchAuthority.holderNear(sl, position(), ShadeRules.CORPSE_MONARCH_RANGE);
            if (m != null) updateChance(m);
        }
        if (--ticksLeft <= 0) crumble(sl);
    }

    /** The shadow under the body crawls inward and climbs, one heartbeat after another, faster and faster. */
    private void stir(ServerLevel level, int left) {
        ServerPlayer monarch = caller == null ? null : level.getServer().getPlayerList().getPlayer(caller);
        if (monarch == null || !monarch.isAlive() || monarch.level() != level || monarch.distanceToSqr(this) > 24 * 24) {
            entityData.set(DATA_ROUSING, 0);                 // nobody is there to answer to; the try is not spent
            return;
        }
        entityData.set(DATA_ROUSING, left - 1);
        double f = left / (double) ShadeRules.ROUSE_TICKS;
        if (isBoss() && (left == ShadeRules.ROUSE_TICKS || left == 36 || left == 24 || left == 15 || left == 8 || left == 3)) {
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.2F, 1.3F - (float) f * 0.5F);
            SkillFx.ring(level, position().add(0, 0.1, 0), 1 + 4 * f, SkillFx.dust(0x3A1E8C, 1.8F));
        }
        for (int i = 0; i < (isBoss() ? 5 : 1); i++) {
            double a = random.nextDouble() * Math.PI * 2, r = isBoss() ? 1 + 4.5 * f : 0.4 + 1.6 * f;
            level.sendParticles(ParticleTypes.SQUID_INK, getX() + Math.cos(a) * r, getY() + 0.1, getZ() + Math.sin(a) * r, 0, -Math.cos(a), 0.15 + (1 - f) * 0.5, -Math.sin(a), 0.22);
        }
        double wide = isBoss() ? 1.1 : 0.4;
        if (isBoss() || left % 4 == 0) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.4, getZ(), isBoss() ? 2 : 1, wide, 0.2, wide, 0.01 + (1 - f) * 0.05);
        if (left > 1) return;
        if (random.nextDouble() * 100 < chance()) {
            ShadeService.answered(monarch, this);
            discard();
            return;
        }
        int now = tries() - 1;
        entityData.set(DATA_TRIES, now);
        level.playSound(null, blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, isBoss() ? 2F : 0.6F, isBoss() ? 0.6F : 0.9F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.6, getZ(), isBoss() ? 24 : 6, wide, 0.4, wide, 0.05);
        if (isBoss()) ShadeService.say(monarch, Component.translatable(now > 0 ? "message.projectzero.shade.refused" : "message.projectzero.shade.ash",
                bossType().getDescription(), now).withStyle(now > 0 ? ChatFormatting.GRAY : ChatFormatting.RED));
        if (now <= 0) crumble(level);
    }

    private void crumble(ServerLevel level) {
        double wide = isBoss() ? 1.4 : 0.5;
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.6, getZ(), isBoss() ? 160 : 40, wide, 0.5, wide, 0.02);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.4, getZ(), isBoss() ? 14 : 3, wide * 0.7, 0.2, wide * 0.7, 0.01);
        level.playSound(null, blockPosition(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, isBoss() ? 1.6F : 0.6F, isBoss() ? 0.5F : 0.8F);
        discard();
    }

    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected Entity.MovementEmission getMovementEmission() { return MovementEmission.NONE; }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) { return position(); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        GateRank r = GateRank.byName(tag.getString("Rank"));
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Boss"));
        if (id != null) fill(id, !tag.getBoolean("Soldier"), r == null ? GateRank.E : r, tag.getInt("Level"), tag.getDouble("Health"), tag.getDouble("Attack"));
        entityData.set(DATA_TRIES, tag.getInt("Tries"));
        ticksLeft = tag.getInt("Left");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Boss", entityData.get(DATA_BOSS));
        tag.putBoolean("Soldier", !isBoss());
        tag.putString("Rank", rank.name());
        tag.putInt("Level", level);
        tag.putDouble("Health", bossHealth);
        tag.putDouble("Attack", bossAttack);
        tag.putInt("Tries", tries());
        tag.putInt("Left", ticksLeft);
    }
}
