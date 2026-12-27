package com.projectzero.koi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A koi: a slow, heavy pond fish that glides, rests, noses along the bottom and comes up to be fed (DESIGN-DOCUMENT §46).
 * Fed koi learn to trust people, grow, and raise fry that take after them. They never despawn, and move by bucket.
 */
public class KoiEntity extends AbstractFish {
    /** What the fish is doing, for the model. */
    public static final byte GLIDE = 0, GULP = 1, ROOT = 2, REST = 3;

    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(KoiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(KoiEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DOING = SynchedEntityData.defineId(KoiEntity.class, EntityDataSerializers.BYTE);

    private float adultSize = 1F;
    private int age = KoiRules.GROW_TICKS;      // ticks lived, up to grown
    private int meals, love, rest;
    double thrust;                              // forward speed the fish is swimming at (server)

    // Client: what the model reads, eased from tick to tick.
    public float wave, waveO, effort, effortO, bend, bendO, tilt, tiltO, gulp, gulpO;
    private float lastYaw = Float.NaN;

    public KoiEntity(EntityType<? extends KoiEntity> type, Level level) {
        super(type, level);
        this.moveControl = new KoiGoals.Swim(this);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, KoiRules.HEALTH);
    }

    @Override
    protected void registerGoals() {
        KoiGoals.register(this, goalSelector);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOOK, 0);
        b.define(SIZE, 1F);
        b.define(DOING, GLIDE);
    }

    // ------------------------------------------------------------------ looks

    public KoiVariety variety() { return KoiVariety.byIndex(entityData.get(LOOK) >> 4); }
    public int sheet() { return (entityData.get(LOOK) & 15) % KoiVariety.SHEETS; }
    public float size() { return entityData.get(SIZE); }
    public byte doing() { return entityData.get(DOING); }
    public void setDoing(byte d) { entityData.set(DOING, d); }

    public void setLook(KoiVariety v, int sheet) {
        entityData.set(LOOK, v.ordinal() << 4 | sheet & 15);
    }

    private void setAge(int ticks) {
        age = Mth.clamp(ticks, 0, KoiRules.GROW_TICKS);
        // Rounded, so a growing fry sends a change now and then and not every tick.
        float s = Mth.lerp(age / (float) KoiRules.GROW_TICKS, KoiRules.FRY_SIZE, adultSize);
        s = Math.round(s * 50) / 50F;
        if (s != size()) entityData.set(SIZE, s);
    }

    /** A new fish of random colours; {@code grown} from 0 (fry) to 1. */
    public void randomize(float grown) {
        setLook(KoiVariety.roll(random), random.nextInt(KoiVariety.SHEETS));
        adultSize = Mth.lerp(random.nextFloat(), KoiRules.ADULT_MIN, KoiRules.ADULT_MAX);
        setAge((int) (grown * KoiRules.GROW_TICKS));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (SIZE.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(size());
    }

    @Override
    protected Component getTypeName() {
        return hasLook() ? Component.translatable("koi.projectzero." + variety().id()) : super.getTypeName();
    }

    private boolean hasLook() { return entityData != null; }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        data = super.finalizeSpawn(level, difficulty, reason, data);
        // From a bucket the fish brings its own looks (loadFromBucketTag follows).
        randomize(random.nextFloat() < 0.15F ? random.nextFloat() * 0.6F : 1F);
        return data;
    }

    // ------------------------------------------------------------------ feeding, trust, young

    public boolean grown() { return age >= KoiRules.GROW_TICKS; }
    public boolean trusts() { return meals >= KoiRules.TRUST_MEALS; }
    public boolean inLove() { return love > 0; }

    /** One pellet or crumb eaten. */
    public void eat(ServerLevel level) {
        meals = Math.min(meals + 1, 100);
        heal(2);
        playSound(SoundEvents.GENERIC_DRINK, 0.35F, 1.7F + random.nextFloat() * 0.3F);
        ripple(level, 3);
        if (!grown()) {
            setAge(age + KoiRules.MEAL_GROWTH);
        } else if (rest <= 0 && love <= 0) {
            love = KoiRules.LOVE_TICKS;
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.6, getZ(), 3, 0.25, 0.15, 0.25, 0);
        }
    }

    /** Rings and drops on the water over the fish, if it is close under the surface. */
    void ripple(ServerLevel level, int n) {
        BlockPos p = blockPosition();
        while (level.getFluidState(p).is(FluidTags.WATER)) {
            if (p.getY() - getY() > 1.2) return;
            p = p.above();
        }
        double top = p.getY() - 0.1;
        level.sendParticles(ParticleTypes.FISHING, getX(), top, getZ(), n, 0.12, 0, 0.12, 0.01);
        level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), top, getZ(), Math.max(1, n / 2), 0.08, 0, 0.08, 0);
    }

    boolean canPairWith(KoiEntity o) {
        return o != this && o.isAlive() && inLove() && o.inLove();
    }

    void spawnFry(ServerLevel level, KoiEntity mate) {
        love = mate.love = 0;
        rest = mate.rest = KoiRules.BREED_REST;
        if (level.getEntitiesOfClass(KoiEntity.class, getBoundingBox().inflate(12)).size() >= KoiRules.CROWD) return;
        KoiEntity fry = KoiContent.KOI.get().create(level);
        if (fry == null) return;
        KoiVariety v = KoiVariety.child(variety(), mate.variety(), random);
        fry.setLook(v, random.nextInt(KoiVariety.SHEETS));
        fry.adultSize = Mth.clamp((adultSize + mate.adultSize) / 2 + (random.nextFloat() - 0.45F) * 0.16F, KoiRules.ADULT_MIN, KoiRules.ADULT_MAX);
        fry.setAge(0);
        fry.meals = trusts() || mate.trusts() ? 1 : 0;
        fry.moveTo((getX() + mate.getX()) / 2, (getY() + mate.getY()) / 2, (getZ() + mate.getZ()) / 2, getYRot(), 0);
        level.addFreshEntity(fry);
        level.sendParticles(ParticleTypes.HEART, fry.getX(), fry.getY() + 0.5, fry.getZ(), 5, 0.3, 0.2, 0.3, 0);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(KoiContent.KOI_FOOD)) {
            if (level() instanceof ServerLevel server) {
                eat(server);
                held.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    // ------------------------------------------------------------------ life

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            animate();
            return;
        }
        if (age < KoiRules.GROW_TICKS) setAge(age + 1);
        if (love > 0) love--;
        if (rest > 0) rest--;
        if (doing() == GULP && random.nextInt(14) == 0) ripple((ServerLevel) level(), 1);
        if (doing() == ROOT && random.nextInt(9) == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE, getX() + getLookAngle().x * 0.4, getY(), getZ() + getLookAngle().z * 0.4,
                    1, 0.05, 0.02, 0.05, 0);
        }
    }

    /** A fish floats level where it is; the plain fish sinks whenever it has nothing to do. */
    @Override
    public void travel(Vec3 input) {
        if (!isEffectiveAi() || !isInWater()) {
            super.travel(input);
            return;
        }
        moveRelative(0.01F, input);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    private void animate() {
        waveO = wave; effortO = effort; bendO = bend; tiltO = tilt; gulpO = gulp;
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        float going = (float) Math.sqrt(dx * dx + dz * dz);
        boolean wet = isInWater();
        float want = wet ? Mth.clamp(going / 0.13F, 0F, 1.4F) : 1.3F;
        // A tail beat starts at once and dies away in the glide.
        effort += (want - effort) * (want > effort ? 0.3F : 0.07F);
        wave += wet ? 0.10F + 0.55F * effort : 0.9F;
        if (Float.isNaN(lastYaw)) lastYaw = yBodyRot;
        float turn = Mth.clamp(Mth.wrapDegrees(yBodyRot - lastYaw), -14F, 14F);
        lastYaw = yBodyRot;
        bend += (turn * 0.075F - bend) * 0.25F;
        float nose = switch (doing()) {
            case GULP -> 0.62F;                                                     // nose up at the surface
            case ROOT -> -0.75F;                                                    // nose down in the gravel
            default -> going > 0.004F ? Mth.clamp((float) (dy / Math.max(going, 0.03)) * 0.6F, -0.6F, 0.6F) : 0F;
        };
        tilt += (nose - tilt) * 0.12F;
        gulp += ((doing() == GULP || doing() == ROOT ? 1F : 0F) - gulp) * 0.2F;
    }

    @Override
    public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    @Override
    public int getMaxSpawnClusterSize() { return 5; }

    @Override
    protected SoundEvent getFlopSound() { return SoundEvents.SALMON_FLOP; }

    @Override
    protected SoundEvent getAmbientSound() { return null; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SALMON_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SALMON_DEATH; }

    // ------------------------------------------------------------------ saving, buckets

    private void write(CompoundTag t) {
        t.putString("Variety", variety().id());
        t.putInt("Sheet", sheet());
        t.putFloat("AdultSize", adultSize);
        t.putInt("KoiAge", age);
        t.putInt("Meals", meals);
        t.putInt("BreedRest", rest);
    }

    private void read(CompoundTag t) {
        if (!t.contains("Variety")) return;
        KoiVariety v = KoiVariety.KOHAKU;
        for (KoiVariety k : KoiVariety.values()) if (k.id().equals(t.getString("Variety"))) v = k;
        setLook(v, t.getInt("Sheet"));
        if (t.contains("AdultSize")) adultSize = Mth.clamp(t.getFloat("AdultSize"), KoiRules.FRY_SIZE, 2F);
        setAge(t.contains("KoiAge") ? t.getInt("KoiAge") : KoiRules.GROW_TICKS);
        meals = t.getInt("Meals");
        rest = t.getInt("BreedRest");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        write(t);
        t.putInt("Love", love);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        read(t);
        love = t.getInt("Love");
    }

    @Override
    public void saveToBucketTag(ItemStack bucket) {
        super.saveToBucketTag(bucket);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket, this::write);
    }

    @Override
    public void loadFromBucketTag(CompoundTag t) {
        super.loadFromBucketTag(t);
        read(t);
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(KoiContent.KOI_BUCKET.get());
    }
}
