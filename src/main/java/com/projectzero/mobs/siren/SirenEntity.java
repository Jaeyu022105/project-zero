package com.projectzero.mobs.siren;

import com.projectzero.registry.ModSounds;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.sea.swell.SeaService;
import com.projectzero.wave.base.WaveFlyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A siren of the Nordic sea stacks (DESIGN-DOCUMENT §36p). Three sisters share a nest. They sit on the rocks and sing, and
 * the song draws ships onto them. Whoever comes close, or shoots at one, has them out of their perches; as long as two live,
 * one of them stays behind and goes on singing.
 *
 * <p>Model: tools/mobs/sea_singers.py. She flies by her own steering, not by path finding: there is only air round her rocks.
 */
public class SirenEntity extends WaveFlyer implements Enemy {
    private static final EntityDataAccessor<Boolean> DATA_SINGING = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HUNTING = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SCREAM = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BOOLEAN);
    /** Which of the three voices is hers: 0 high, 1 middle, 2 low. */
    private static final EntityDataAccessor<Integer> DATA_VOICE = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.INT);

    private enum Turn { CIRCLE, COIL, DIVE, RECOVER, SCREAM_COIL, SCREAM }

    private @Nullable BlockPos perch;
    /** The nest she belongs to; {@link SirenNests#NONE} for one from an egg. */
    private long nest = SirenNests.NONE;

    private Turn turn = Turn.CIRCLE;
    private int turnTicks, wait = 30, noPrey;
    private double angle;
    private boolean struck;

    // ---- the look, eased on the client
    private float song, songOld, fold = 1, foldOld = 1;

    public SirenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 30;
        this.moveControl = new net.minecraft.world.entity.ai.control.MoveControl(this);
        this.angle = this.random.nextDouble() * Math.PI * 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(SirenRules.HEALTH, SirenRules.FLY_SPEED)
                .add(Attributes.ATTACK_DAMAGE, SirenRules.DAMAGE)
                .add(Attributes.ARMOR, SirenRules.ARMOR)
                .add(Attributes.FOLLOW_RANGE, SirenRules.HUNT_LEASH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SINGING, false);
        builder.define(DATA_HUNTING, false);
        builder.define(DATA_SCREAM, false);
        builder.define(DATA_VOICE, 0);
    }

    /** Everything she does is in {@link #waveServerTick}; the small flyers' habits are not hers. */
    @Override
    protected void registerGoals() {}

    public void settle(BlockPos perch, long nest, int voice) {
        this.perch = perch;
        this.nest = nest;
        this.entityData.set(DATA_VOICE, voice);
        this.setPersistenceRequired();
    }

    public boolean isSinging() { return this.entityData.get(DATA_SINGING) && this.isAlive(); }

    public int voice() { return this.entityData.get(DATA_VOICE); }

    // ------------------------------------------------------------------ what the animator reads

    @Override
    public int waveForm() { return this.entityData.get(DATA_HUNTING) ? 2 : 1; }

    @Override
    public String waveAttackStyle() { return this.entityData.get(DATA_SCREAM) ? "call" : "dive"; }

    @Override
    public float waveSong(float partial) { return Mth.lerp(partial, songOld, song); }

    @Override
    public float waveWingFold(float partial) { return Mth.lerp(partial, foldOld, fold); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        songOld = song;
        foldOld = fold;
        song = Mth.approach(song, isSinging() && onGround() ? 1 : 0, 0.05F);
        fold = Mth.approach(fold, onGround() ? 1 : 0, 0.09F);
        // the song made visible: slow sparks that leave her throat
        if (isSinging() && this.random.nextInt(7) == 0) {
            Vec3 f = Vec3.directionFromRotation(0, this.yBodyRot);
            level().addParticle(ParticleTypes.NOTE, getX() + f.x * 0.7, getEyeY() + 0.1, getZ() + f.z * 0.7, 0.45 + voice() * 0.05, 0, 0);
            level().addParticle(ParticleTypes.GLOW, getX() + f.x * 0.6, getEyeY() - 0.2, getZ() + f.z * 0.6, f.x * 0.2, 0.02, f.z * 0.2);
        }
    }

    // ------------------------------------------------------------------ her day

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel level) || !this.isAlive()) return;
        if (perch == null) perch = blockPosition();
        if (this.tickCount % 10 == 0) choosePrey(level);
        LivingEntity prey = getTarget();
        boolean hunts = prey != null && !staysSinging(level);
        this.entityData.set(DATA_HUNTING, hunts);
        if (hunts) {
            this.entityData.set(DATA_SINGING, false);
            hunt(level, prey);
        } else {
            turn = Turn.CIRCLE;
            turnTicks = 0;
            perchAndSing(level);
        }
    }

    private boolean fair(@Nullable LivingEntity e) {
        return e != null && e.isAlive() && e.level() == level() && canAttack(e)
                && perch != null && e.position().distanceToSqr(Vec3.atCenterOf(perch)) < SirenRules.HUNT_LEASH * SirenRules.HUNT_LEASH;
    }

    private void choosePrey(ServerLevel level) {
        LivingEntity now = getTarget();
        if (fair(now)) return;
        Player near = null;
        double least = Double.MAX_VALUE;
        List<SirenEntity> all = sisters(level);
        for (Player p : level.players()) {
            if (!fair(p)) continue;
            // whoever comes near one of their seats has all of them to deal with
            double flat = Double.MAX_VALUE;
            for (SirenEntity s : all) {
                if (s.perch != null) flat = Math.min(flat, p.position().subtract(Vec3.atCenterOf(s.perch)).multiply(1, 0, 1).lengthSqr());
            }
            if (flat < SirenRules.HUNT_RANGE * SirenRules.HUNT_RANGE && flat < least) {
                least = flat;
                near = p;
            }
        }
        setTarget(near);
    }

    private List<SirenEntity> sisters(ServerLevel level) {
        return level.getEntitiesOfClass(SirenEntity.class, getBoundingBox().inflate(70), s -> s.isAlive() && s.nest == nest);
    }

    /** With two or more alive the one with the lowest voice stays and sings, unless someone has just hurt her. */
    private boolean staysSinging(ServerLevel level) {
        if (getLastHurtByMob() != null && this.tickCount - getLastHurtByMobTimestamp() < 160) return false;
        List<SirenEntity> all = sisters(level);
        if (all.size() < 2) return false;
        for (SirenEntity s : all) if (s.voice() > voice() || s.voice() == voice() && s.getId() > getId()) return false;
        return true;
    }

    private void perchAndSing(ServerLevel level) {
        Vec3 seat = Vec3.atBottomCenterOf(perch);
        double away = position().distanceTo(seat);
        if (away > 1.4 || !onGround() && away > 0.5) {
            this.entityData.set(DATA_SINGING, false);
            // over the seat first, then down onto it
            boolean over = position().subtract(seat).multiply(1, 0, 1).length() < 2.5;
            fly(over ? seat : seat.add(0, 4, 0), over ? 0.32 : 0.6);
            if (away < 1.0) setNoGravity(false);
            else face(seat, 12);
            return;
        }
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().multiply(0.4, 1, 0.4));
        Player hears = level.getNearestPlayer(getX(), getY(), getZ(), SirenRules.SONG_RANGE, p -> !p.isSpectator());
        this.entityData.set(DATA_SINGING, hears != null);
        if (hears == null) return;
        face(hears.position(), 4);
        getLookControl().setLookAt(hears, 20, 30);
        if (this.tickCount % SirenRules.SONG_STEP == 0) SirenSong.sing(level, this);
    }

    // ------------------------------------------------------------------ the hunt

    private void go(Turn next) {
        turn = next;
        turnTicks = 0;
        struck = false;
        switch (next) {
            case COIL, SCREAM_COIL -> {
                this.entityData.set(DATA_SCREAM, next == Turn.SCREAM_COIL);
                playAction(ACT_COIL, next == Turn.COIL ? SirenRules.COIL : SirenRules.SCREAM_COIL);
                playSound(next == Turn.COIL ? SoundEvents.PHANTOM_SWOOP : SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 2F, next == Turn.COIL ? 1.1F : 0.5F);
            }
            case DIVE, SCREAM -> playAction(ACT_STRIKE, next == Turn.DIVE ? SirenRules.DIVE : SirenRules.SCREAM);
            case RECOVER -> playAction(ACT_RECOVER, 12);
            case CIRCLE -> wait = 26 + this.random.nextInt(34);
        }
    }

    private void hunt(ServerLevel level, LivingEntity prey) {
        turnTicks++;
        Vec3 at = prey.position().add(0, prey.getBbHeight() * 0.6, 0);
        if (turn != Turn.DIVE) face(at, 14);
        getLookControl().setLookAt(prey, 40, 60);
        switch (turn) {
            case CIRCLE -> {
                angle += 0.055 * ((voice() & 1) == 0 ? 1 : -1);
                double r = SirenRules.CIRCLE_RADIUS;
                fly(at.add(Math.cos(angle) * r, SirenRules.CIRCLE_HEIGHT + Math.sin(this.tickCount * 0.09) * 1.5, Math.sin(angle) * r), 0.62);
                if (turnTicks < wait || position().distanceTo(at) > 20) return;
                boolean near = position().distanceTo(at) < SirenRules.SCREAM_RADIUS + 3;
                go(near && this.random.nextInt(3) == 0 ? Turn.SCREAM_COIL : Turn.COIL);
            }
            case COIL -> {
                // hangs in the air for a breath, and rises a little
                setNoGravity(true);
                setDeltaMovement(getDeltaMovement().scale(0.7).add(0, 0.02, 0));
                if (turnTicks >= SirenRules.COIL) go(Turn.DIVE);
            }
            case DIVE -> dive(level, prey, at);
            case SCREAM_COIL -> {
                fly(at.add(position().subtract(at).multiply(1, 0, 1).normalize().scale(6)).add(0, 3.5, 0), 0.5);
                if (turnTicks >= SirenRules.SCREAM_COIL) {
                    go(Turn.SCREAM);
                    scream(level);
                }
            }
            case SCREAM -> {
                setDeltaMovement(getDeltaMovement().scale(0.6));
                if (turnTicks >= SirenRules.SCREAM) go(Turn.RECOVER);
            }
            case RECOVER -> {
                Vec3 out = position().subtract(at).multiply(1, 0, 1);
                fly(position().add(out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize().scale(5)).add(0, 4, 0), 0.5);
                if (turnTicks >= SirenRules.RECOVER) go(Turn.CIRCLE);
            }
        }
    }

    private void dive(ServerLevel level, LivingEntity prey, Vec3 at) {
        setNoGravity(true);
        Vec3 way = at.subtract(position().add(0, getBbHeight() * 0.4, 0));
        // she can bend her fall only a little: a step aside at the right moment is enough
        Vec3 v = turnTicks <= 2 ? way.normalize().scale(SirenRules.DIVE_SPEED)
                : getDeltaMovement().scale(1 / 0.91).lerp(way.normalize().scale(SirenRules.DIVE_SPEED), 0.10);
        setDeltaMovement(v);
        face(position().add(v), 40);
        if (!struck && getBoundingBox().inflate(0.7).intersects(prey.getBoundingBox())) {
            struck = true;
            if (doHurtTarget(prey)) prey.knockback(0.5, -v.x, -v.z);
            if (prey.getRootVehicle() instanceof ShipEntity ship) {
                ship.hurt(damageSources().mobAttack(this), SirenRules.SHIP_DIVE);
                ship.shove(new Vec3(v.x, 0, v.z).normalize().scale(0.10), 0.05);
            }
            go(Turn.RECOVER);
            return;
        }
        if (turnTicks >= SirenRules.DIVE || horizontalCollision || verticalCollision || getY() < sea() + 0.4) go(Turn.RECOVER);
    }

    private void scream(ServerLevel level) {
        level.playSound(null, blockPosition(), ModSounds.SIREN_SCREAM.get(), SoundSource.HOSTILE, 2.5F, 0.95F + this.random.nextFloat() * 0.1F);
        Vec3 c = getEyePosition();
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20;
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 0, Math.cos(a), -0.12, Math.sin(a), 0.75);
        }
        level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        double r = SirenRules.SCREAM_RADIUS;
        float hurt = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * SirenRules.SCREAM_SHARE;
        java.util.Set<ShipEntity> ships = new java.util.HashSet<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), x -> x.isAlive() && !(x instanceof SirenEntity))) {
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
            if (e.distanceTo(this) > r || !(e instanceof Player) && e != getTarget()) continue;
            e.hurt(damageSources().mobAttack(this), hurt);
            e.knockback(0.9, -out.x, -out.z);
            if (e.getRootVehicle() instanceof ShipEntity ship && ships.add(ship)) {
                ship.hurt(damageSources().mobAttack(this), SirenRules.SHIP_SCREAM);
                ship.shove((out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize()).scale(0.16), 0.08);
            }
        }
    }

    // ------------------------------------------------------------------ on the wing

    private double sea() {
        SeaService.Sea sea = SeaService.of(level());
        return sea == null ? level().getSeaLevel() : sea.surface(getX(), getZ());
    }

    private void fly(Vec3 to, double speed) {
        setNoGravity(true);
        Vec3 way = to.subtract(position());
        double d = way.length();
        Vec3 v = d < 0.01 ? Vec3.ZERO : way.scale(Math.min(speed, d * 0.25) / d);
        // off the rocks and out of the waves
        if (horizontalCollision) v = v.add(0, 0.35, 0);
        if (getY() < sea() + 1.5) v = new Vec3(v.x, Math.max(v.y, 0.25), v.z);
        for (SirenEntity s : level().getEntitiesOfClass(SirenEntity.class, getBoundingBox().inflate(2.5), x -> x != this && !x.onGround())) {
            Vec3 off = position().subtract(s.position());
            v = v.add(off.normalize().scale(0.08));
        }
        setDeltaMovement(getDeltaMovement().lerp(v, 0.22));
    }

    private void face(Vec3 to, float most) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(to.x - getX()), to.z - getZ()));
        setYRot(Mth.approachDegrees(getYRot(), yaw, most));
        this.yBodyRot = getYRot();
    }

    // ------------------------------------------------------------------ blows, death, saving

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && level() instanceof ServerLevel level && source.getEntity() instanceof LivingEntity by && fair(by)) {
            for (SirenEntity s : sisters(level)) if (s.getTarget() == null) s.setTarget(by);
        }
        return hit;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && nest != SirenNests.NONE && level() instanceof ServerLevel level) SirenNests.get(level).lost(level, nest, reason == RemovalReason.KILLED);
        super.remove(reason);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() { return true; }

    @Override
    public boolean removeWhenFarAway(double distSq) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (perch != null) tag.put("Perch", NbtUtils.writeBlockPos(perch));
        tag.putLong("Nest", nest);
        tag.putInt("Voice", voice());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Perch").ifPresent(p -> perch = p);
        if (tag.contains("Nest")) nest = tag.getLong("Nest");
        this.entityData.set(DATA_VOICE, tag.getInt("Voice"));
    }

    @Override protected @Nullable SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ModSounds.SIREN_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.SIREN_DEATH.get(); }
    @Override protected float getSoundVolume() { return 1.4F; }
}
