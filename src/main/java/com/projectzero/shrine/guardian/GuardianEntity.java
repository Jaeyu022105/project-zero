package com.projectzero.shrine.guardian;

import com.projectzero.combat.PoiseService;
import com.projectzero.fx.GroundRipple;
import com.projectzero.leveling.LevelingService;
import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillFx;
import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A hidden guardian (DESIGN-DOCUMENT §28c). At home it rests or runs its test, moved by its {@link GuardianHeartBlockEntity};
 * called, it does its one great thing for the caller and leaves. Nothing can hurt it, and it is never saved with the
 * world: its heart or its caller brings it back.
 */
public class GuardianEntity extends PathfinderMob implements WaveAnimated {
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(GuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(GuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(GuardianEntity.class, EntityDataSerializers.STRING);
    public static final int REST = 0, TEST = 1, CALLED = 2, FERRY = 3;

    protected final WaveActionState actions = new WaveActionState(this, ACTION);
    private final GuardianKind kind;
    private int clock;
    private @Nullable UUID caller;
    private Vec3 home = Vec3.ZERO, from = Vec3.ZERO, to = Vec3.ZERO;
    private final Set<Integer> struck = new HashSet<>();
    private double ferrySpeed;
    private int empty;
    @Nullable GuardianHeartBlockEntity heart;

    public GuardianEntity(EntityType<? extends PathfinderMob> type, Level level, GuardianKind kind) {
        super(type, level);
        this.kind = kind;
        noPhysics = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public GuardianKind kind() { return kind; }
    public int mode() { return entityData.get(MODE); }
    public int clock() { return clock; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        WaveActionState.define(b, ACTION);
        b.define(MODE, REST);
        b.define(STYLE, "bite");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (actions != null) actions.onSynced(key);
    }

    @Override protected void registerGoals() {}
    @Override public int waveAction() { return actions.action(); }
    @Override public float waveActionTime(float partial) { return actions.time(partial); }
    @Override public String waveAttackStyle() { return entityData.get(STYLE); }

    public void act(int action, int ticks) { actions.set(action, ticks); }

    void act(int action, int ticks, String style) {
        entityData.set(STYLE, style);
        actions.set(action, ticks);
    }

    // ---------------------------------------------------------------- nothing touches it

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level() instanceof ServerLevel sl && source.getEntity() != null && tickCount % 4 == 0) {
            boolean rock = kind == GuardianKind.MOSS_SHELL_SLEEPER;
            sl.playSound(null, blockPosition(), rock ? SoundEvents.DEEPSLATE_HIT : SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.NEUTRAL, 1.2F, 0.6F);
            Entity by = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
            sl.sendParticles(rock ? new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()) : ParticleTypes.CLOUD,
                    by.getX(), by.getEyeY(), by.getZ(), 6, 0.3, 0.3, 0.3, 0.05);
        }
        return false;
    }

    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) {}
    @Override protected void pushEntities() {}
    @Override public boolean canBeCollidedWith() { return kind == GuardianKind.MOSS_SHELL_SLEEPER && mode() == REST; }
    @Override public boolean isPickable() { return mode() != CALLED || kind == GuardianKind.MOSS_SHELL_SLEEPER; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPersistenceRequired() { return true; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected boolean canRide(Entity e) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(18); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 220 * 220; }

    // ---------------------------------------------------------------- moving by hand

    /** Rests at a place, watched over by its heart. */
    void settle(Vec3 at, float yaw, int mode) {
        home = at;
        entityData.set(MODE, mode);
        place(at, yaw);
    }

    void place(Vec3 at, float yaw) {
        setPos(at.x, at.y, at.z);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    static float yawTo(Vec3 d) { return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F; }

    /** Glides toward a point, turning no faster than {@code turn} degrees a tick. */
    void glide(Vec3 goal, double speed, float turn) {
        Vec3 d = goal.subtract(position());
        double far = d.length();
        Vec3 step = far <= speed ? d : d.scale(speed / far);
        float yaw = Math.hypot(d.x, d.z) > 0.2 ? Mth.approachDegrees(getYRot(), yawTo(d), turn) : getYRot();
        setXRot((float) Mth.clamp(-Mth.atan2(step.y, Math.max(0.05, Math.hypot(step.x, step.z))) * Mth.RAD_TO_DEG, -30, 30));
        place(position().add(step), yaw);
    }

    void lookToward(Entity e) {
        Vec3 d = e.position().subtract(position());
        yHeadRot = Mth.approachDegrees(yHeadRot, getYRot() + Mth.clamp(Mth.wrapDegrees(yawTo(d) - getYRot()), -60, 60), 5);
    }

    // ---------------------------------------------------------------- called

    /** Comes for {@code player}; {@code at} is the open ground before them. */
    void answer(ServerPlayer player, boolean ferry, Vec3 at) {
        caller = player.getUUID();
        clock = 0;
        home = at;
        entityData.set(MODE, ferry ? FERRY : CALLED);
        Vec3 f = at.subtract(player.position()).multiply(1, 0, 1).normalize();
        switch (kind) {
            case MOSS_SHELL_SLEEPER -> place(at.add(0, -9, 0), yawTo(f));
            case LANTERNWHALE -> place(ferry ? at.add(f.scale(26)).add(0, 26, 0) : player.position().subtract(f.scale(44)).add(0, 26, 0), yawTo(ferry ? f.scale(-1) : f));
            case HOARFANG -> place(player.position().subtract(f.scale(26)).add(0, 16, 0), yawTo(f));
        }
    }

    protected @Nullable ServerPlayer caller() {
        return caller != null && level() instanceof ServerLevel sl && sl.getPlayerByUUID(caller) instanceof ServerPlayer p && p.isAlive() ? p : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        setDeltaMovement(Vec3.ZERO);
        actions.serverTick();
        clock++;
        if (mode() == CALLED || mode() == FERRY) {
            ServerPlayer p = caller();
            if (p == null) {
                leave(sl);
                return;
            }
            if (mode() == FERRY) ferry(sl, p);
            else switch (kind) {
                case MOSS_SHELL_SLEEPER -> sleeper(sl, p);
                case LANTERNWHALE -> whale(sl, p);
                case HOARFANG -> hoarfang(sl, p);
            }
        }
    }

    protected void leave(ServerLevel level) {
        ejectPassengers();
        level.sendParticles(kind == GuardianKind.LANTERNWHALE ? ParticleTypes.GLOW : ParticleTypes.CLOUD, getX(), getY() + 4, getZ(), 60, 4, 2, 4, 0.05);
        discard();
    }

    private void sound(SoundEvent s, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 3, getZ(), s, SoundSource.NEUTRAL, volume, pitch);
    }

    private List<Mob> enemies(Vec3 at, double range, double height) {
        return level().getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(range, height, range), m -> m instanceof Enemy && m.isAlive()
                && !m.isInvulnerable() && m.distanceToSqr(at) <= range * range * 1.3);
    }

    private static double power(ServerPlayer p, double base, double perLevel) { return base + perLevel * LevelingService.get(p).level(); }

    /** Rises out of the ground, takes every blow for its time under a dome of stone, sinks with a slam. */
    private void sleeper(ServerLevel level, ServerPlayer p) {
        int end = GuardianRules.SLEEPER_TICKS;
        ParticleOptions earth = new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(net.minecraft.core.BlockPos.containing(home).below()).isAir()
                ? Blocks.STONE.defaultBlockState() : level.getBlockState(net.minecraft.core.BlockPos.containing(home).below()));
        if (clock <= 30) {
            float t = clock / 30F;
            place(home.add(0, -9 * (1 - t * t * (3 - 2 * t)), 0), getYRot());
            if (clock == 2) {
                act(ACT_ALERT, 60);
                sound(SoundEvents.WARDEN_EMERGE, 2.5F, 0.6F);
                GroundRipple.send(level, home, 14);
            }
            if (clock % 2 == 0) level.sendParticles(earth, home.x, home.y + 0.3, home.z, 50, 4, 0.4, 4, 0.2);
            return;
        }
        if (clock >= end) {
            if (clock == end) {                                              // the slam
                act(ACT_STRIKE, 24, "slam");
                sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.5F, 0.5F);
                GroundRipple.send(level, home, 18);
                SkillFx.blockShockwave(level, home, 2, GuardianRules.SLAM_RADIUS, 10);
                double dmg = power(p, GuardianRules.SLAM_BASE, GuardianRules.SLAM_PER_LEVEL);
                for (Mob m : enemies(home, GuardianRules.SLAM_RADIUS, 6)) {
                    if (MagicDamage.hit(p, m, dmg, GuardianRules.SLAM_POISE, MagicElement.ARCANE, this, HitJuice.Weight.HEAVY)) {
                        m.push(0, 0.75, 0);
                        m.hurtMarked = true;
                    }
                }
            }
            float t = (clock - end) / 34F;
            place(home.add(0, -10 * t * t, 0), getYRot());
            if (clock % 2 == 0) level.sendParticles(earth, home.x, home.y + 0.3, home.z, 40, 4, 0.3, 4, 0.15);
            if (t >= 1) discard();
            return;
        }
        if (clock % 10 == 0) {
            for (Mob m : enemies(position(), GuardianRules.TAUNT_RANGE, 14)) if (m.getTarget() != this) m.setTarget(this);
            for (Player q : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(GuardianRules.DOME_RADIUS), e -> e.distanceToSqr(this) < GuardianRules.DOME_RADIUS * GuardianRules.DOME_RADIUS)) {
                q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false, true));
            }
        }
        double r = GuardianRules.DOME_RADIUS;
        Vec3 mid = position();
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(mid, mid).inflate(r + 2))) {
            if (shot.getOwner() instanceof Player || shot.distanceToSqr(mid) > (r + 1.5) * (r + 1.5)) continue;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), shot.getX(), shot.getY(), shot.getZ(), 14, 0.3, 0.3, 0.3, 0.1);
            level.playSound(null, shot.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.NEUTRAL, 1F, 1.2F);
            shot.discard();
        }
        if (clock % 3 == 0) {                                                // the dome, drawn in rising plates of light
            for (int i = 0; i < 34; i++) {
                double a = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * Math.PI * 0.5;
                level.sendParticles(i % 3 == 0 ? new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSSY_COBBLESTONE.defaultBlockState()) : SkillFx.dust(kind.color, 1.4F),
                        mid.x + Math.cos(a) * Math.cos(up) * r, mid.y + Math.sin(up) * r, mid.z + Math.sin(a) * Math.cos(up) * r, 1, 0, 0, 0, 0);
            }
        }
        if (clock % 80 == 0) sound(SoundEvents.RAVAGER_AMBIENT, 1.4F, 0.4F);
    }

    /** Passes over in a great slow turn; its light falls and takes hurts and curses with it. */
    private void whale(ServerLevel level, ServerPlayer p) {
        int end = GuardianRules.WHALE_TICKS;
        Vec3 c = p.position();
        if (clock > end) {
            glide(position().add(facing().scale(20)).add(0, 14, 0), 0.9, 2);
            if (clock > end + 70) leave(level);
            return;
        }
        double a = clock * 0.021 + from.x, r = 17 + 8 * Math.cos(clock * 0.03);
        if (clock == 1) from = new Vec3(Math.atan2(getZ() - c.z, getX() - c.x), 0, 0);
        double y = Math.max(c.y + 13, level.getHeight(Heightmap.Types.MOTION_BLOCKING, blockPosition().getX(), blockPosition().getZ()) + 5);
        glide(new Vec3(c.x + Math.cos(a) * r, y + 2 * Math.sin(clock * 0.05), c.z + Math.sin(a) * r), 0.75, 3.2F);
        if (clock % 110 == 10) {
            act(ACT_ALERT, 70);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4F, 0.5F);
            sound(SoundEvents.DOLPHIN_AMBIENT, 4F, 0.3F);
        }
        if (clock % 4 == 0) {
            level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 3, getZ(), 5, 4, 0.5, 4, 0);
            level.sendParticles(SkillFx.dust(kind.color, 1.2F), c.x, c.y + 3, c.z, 14, 8, 3, 8, 0);
        }
        if (clock % 20 != 0) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(GuardianRules.WHALE_RANGE, 14, GuardianRules.WHALE_RANGE),
                e -> e.isAlive() && (e instanceof Player || e instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()))) {
            List.copyOf(e.getActiveEffects()).stream().filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).forEach(i -> e.removeEffect(i.getEffect()));
            e.clearFire();
            com.projectzero.affinity.AilmentService.clearEntity(e.getUUID());
            e.heal(1 + e.getMaxHealth() * GuardianRules.WHALE_HEAL_SHARE);
            level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 1, 0.3, 0.1, 0.3, 0);
        }
    }

    /** Five pounces across the field, each a line of wind claws, then a roar that puts small things on the ground. */
    private void hoarfang(ServerLevel level, ServerPlayer p) {
        if (clock < 24) {
            glide(p.position().add(facing().scale(4)).add(0, 1, 0), 1.6, 9);
            return;
        }
        int t = (clock - 24) % 62, round = (clock - 24) / 62;
        if (round < 5) {
            if (t == 0) {
                Mob aim = null;
                double best = Double.MAX_VALUE;
                for (Mob m : enemies(p.position(), 30, 12)) {
                    double d = m.distanceToSqr(this) + (struck.contains(m.getId()) ? 600 : 0);
                    if (d < best) { best = d; aim = m; }
                }
                Vec3 d = aim != null ? aim.position().subtract(position()) : p.position().add((random.nextDouble() - 0.5) * 20, 0, (random.nextDouble() - 0.5) * 20).subtract(position());
                d = d.multiply(1, 0, 1);
                d = d.lengthSqr() < 1 ? facing() : d.normalize();
                from = position();
                to = position().add(d.scale(GuardianRules.CLAW_REACH));
                struck.clear();
                act(ACT_COIL, 22, "pounce");
                sound(SoundEvents.POLAR_BEAR_WARNING, 2.4F, 0.4F);
            }
            if (t < 20) {
                place(new Vec3(getX(), Mth.lerp(0.3, getY(), floor(level, getX(), getZ(), p.getY())), getZ()), Mth.approachDegrees(getYRot(), yawTo(to.subtract(from)), 18));
                from = position();
            } else if (t < 34) {
                if (t == 20) {
                    act(ACT_STRIKE, 14, "pounce");
                    sound(SoundEvents.WIND_CHARGE_BURST.value(), 3F, 0.6F);
                    sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F);
                }
                double k = (t - 19) / 14.0, arc = Math.sin(k * Math.PI) * 3.4;
                Vec3 at = from.lerp(to, k);
                place(new Vec3(at.x, floor(level, at.x, at.z, p.getY()) + arc, at.z), getYRot());
                claws(level, p);
            } else if (t == 34) act(ACT_RECOVER, 14, "pounce");
            return;
        }
        int e = clock - 24 - 5 * 62;
        if (e == 0) {
            act(ACT_ALERT, 50);
            sound(SoundEvents.RAVAGER_ROAR, 4F, 0.45F);
            sound(SoundEvents.TRIDENT_THUNDER.value(), 2F, 0.7F);
            GroundRipple.send(level, position(), 20);
            SkillFx.shockwave(level, position().add(0, 1, 0), 2, GuardianRules.ROAR_RANGE, 14, ParticleTypes.CLOUD);
            for (Mob m : enemies(position(), GuardianRules.ROAR_RANGE, 14)) {
                if (!MagicDamage.canHit(p, m)) continue;
                PoiseService.damagePoise(m, GuardianRules.ROAR_POISE, p);
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                if (m.getMaxHealth() < 60) PoiseService.forceStagger(m, p, 50);
            }
        }
        if (e > 50) glide(position().add(facing().scale(14)).add(0, 9, 0), 1.7, 4);
        if (e > 78) leave(level);
    }

    private void claws(ServerLevel level, ServerPlayer p) {
        double dmg = power(p, GuardianRules.CLAW_BASE, GuardianRules.CLAW_PER_LEVEL);
        Vec3 f = facing(), side = new Vec3(-f.z, 0, f.x);
        for (int i = -1; i <= 1; i++) {
            Vec3 at = position().add(side.scale(i * 2.4)).add(0, 1.4, 0);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.2, 0.2, 0.2, 0);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y - 1, at.z, 4, 0.5, 0.2, 0.5, 0.04);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 3, 0.5, 0.6, 0.5, 0.1);
        }
        for (Mob m : enemies(position().add(f.scale(3)), GuardianRules.CLAW_WIDTH + 2, 7)) {
            if (!struck.add(m.getId())) continue;
            if (MagicDamage.hit(p, m, dmg, GuardianRules.CLAW_POISE, MagicElement.STORM, this, HitJuice.Weight.HEAVY)) {
                m.push(f.x * 0.7, 0.35, f.z * 0.7);
                m.hurtMarked = true;
            }
        }
    }

    protected Vec3 facing() {
        float rad = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
    }

    /** The ground at a column, near a given height when there is a roof over it. */
    private static double floor(ServerLevel level, double x, double z, double near) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return Math.abs(y - near) > 14 ? near : y;
    }

    // ---------------------------------------------------------------- the ferry

    /** Comes down beside the caller, takes them and their friends on its back and goes where the first rider looks. */
    private void ferry(ServerLevel level, ServerPlayer p) {
        if (clock > GuardianRules.FERRY_MAX_TICKS) {
            leave(level);
            return;
        }
        if (getPassengers().isEmpty()) {
            if (++empty > GuardianRules.FERRY_EMPTY_TICKS + (clock < 1200 ? 400 : 0)) {
                glide(position().add(facing().scale(20)).add(0, 14, 0), 0.8, 3);
                if (getY() > home.y + 60) leave(level);
            } else {
                ferrySpeed = 0;
                Vec3 beside = clock < 1200 && empty == clock ? home : position();
                glide(new Vec3(beside.x, floor(level, getX(), getZ(), getY()) + 0.6 + 0.2 * Math.sin(clock * 0.08), beside.z), 0.8, 2);
            }
            return;
        }
        empty = 0;
        if (!(getPassengers().get(0) instanceof ServerPlayer rider)) return;
        ferrySpeed = Mth.clamp(ferrySpeed + (rider.zza > 0 ? 0.012 : rider.zza < 0 ? -0.03 : -0.006), 0, GuardianRules.FERRY_SPEED);
        boolean down = rider.getXRot() > 55 && rider.zza <= 0;
        float yaw = rider.zza > 0 || ferrySpeed > 0.05 ? Mth.approachDegrees(getYRot(), rider.getYRot(), 1.6F) : getYRot();
        Vec3 f = facing().scale(ferrySpeed);
        double under = Math.max(level.getSeaLevel(), highest(level));
        double goal = down ? floor(level, getX(), getZ(), getY() - 10) + 0.6 : under + GuardianRules.FERRY_HEIGHT;
        double dy = Mth.clamp((goal - getY()) * 0.06, -0.32, 0.34);
        setXRot((float) (-dy * 40));
        place(position().add(f.x, dy + Math.sin(clock * 0.06) * 0.02, f.z), yaw);
        if (clock % 160 == 0) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 3F, 0.5F);
            act(ACT_ALERT, 60);
        }
        if (clock % 6 == 0) level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 2, getZ(), 3, 4, 1, 4, 0);
    }

    /** The highest ground on the way ahead, as far as it is loaded. */
    private double highest(ServerLevel level) {
        double top = -64;
        Vec3 f = facing();
        for (int i = 0; i <= 5; i++) {
            Vec3 at = position().add(f.scale(i * 9));
            net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.containing(at);
            if (level.isLoaded(p)) top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()));
        }
        return top;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if ((mode() == REST || mode() == TEST) && hand == InteractionHand.MAIN_HAND) {
            if (player instanceof ServerPlayer sp && heart != null) heart.touched(sp);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (mode() != FERRY || hand != InteractionHand.MAIN_HAND || getPassengers().size() >= GuardianRules.FERRY_SEATS) return InteractionResult.PASS;
        if (!level().isClientSide && player.startRiding(this) && getPassengers().size() == 1) {
            player.displayClientMessage(Component.translatable("message.projectzero.guardian.ferry_how"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override protected boolean canAddPassenger(Entity e) { return mode() == FERRY && getPassengers().size() < GuardianRules.FERRY_SEATS; }
    @Override public @Nullable LivingEntity getControllingPassenger() { return null; }

    @Override
    protected void positionRider(Entity rider, Entity.MoveFunction move) {
        int i = getPassengers().indexOf(rider);
        double z = 2.6 - (i / 2) * 2.2, x = getPassengers().size() == 1 ? 0 : i % 2 == 0 ? 1.1 : -1.1;
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        move.accept(rider, getX() - Mth.sin(rad) * z + Mth.cos(rad) * x, getY() + 7.3, getZ() + Mth.cos(rad) * z + Mth.sin(rad) * x);
    }

    @Override
    protected void removePassenger(Entity e) {
        super.removePassenger(e);
        if (e instanceof LivingEntity l && !level().isClientSide) l.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, true));
    }

    @Override protected SoundEvent getAmbientSound() { return null; }
}
