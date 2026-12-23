package com.projectzero.den.mob;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.combat.enemy.glyph.EnemyGlyphs;
import com.projectzero.combat.hit.Breakable;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.den.HoarCold;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * What the circles round the roof of a boss room shoot (DESIGN-DOCUMENT §38). A shard grows in its circle, flies in a
 * straight line and sticks where it lands. There it cuts whoever walks into it, can be broken with one blow, and ends
 * the way its kind does: it bursts, waits for its smith's hammer, or is pulled back out to its maker. Never saved.
 */
public class GlyphShardEntity extends Projectile implements ParryableProjectile, Breakable {
    public enum Kind {
        /** Aurelith's: bursts a while after it landed, so a round of them goes off in the order it fell. */
        STAR(ParticleTypes.END_ROD),
        /** Haesol's: pins shadows down; whoever it hits is slowed. */
        NAIL(ParticleTypes.CRIMSON_SPORE),
        /** Brondt's: stays until his hammer rings, then bursts. */
        BLADE(ParticleTypes.LAVA),
        /** Merrakhen's: the whole set bursts at once. */
        SPEAR(ParticleTypes.WAX_ON),
        /** Orvane's: bursts row by row. */
        CHALK(ParticleTypes.ELECTRIC_SPARK),
        /** Corvelle's: on a thread. She pulls them back through whoever is in between. */
        NEEDLE(ParticleTypes.CRIT),
        /** Hravane's: an icicle that chills whoever it hits and bursts into frost. */
        ICICLE(ParticleTypes.SNOWFLAKE),
        /** Caldrith's: a sword from the walls, standing where it struck until the vigil ends. */
        SWORD(ParticleTypes.CRIMSON_SPORE);

        final ParticleOptions look;
        Kind(ParticleOptions look) { this.look = look; }
        private SoundEvent landing() {
            return switch (this) {
                case STAR, ICICLE -> SoundEvents.AMETHYST_CLUSTER_BREAK;
                case CHALK -> SoundEvents.CALCITE_BREAK;
                case NAIL, NEEDLE -> SoundEvents.ARROW_HIT;
                default -> SoundEvents.TRIDENT_HIT_GROUND;
            };
        }
    }

    public static final int FORMING = 0, FLYING = 1, STUCK = 2, PULLED = 3;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GlyphShardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(GlyphShardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAKER = SynchedEntityData.defineId(GlyphShardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> HEADING = SynchedEntityData.defineId(GlyphShardEntity.class, EntityDataSerializers.VECTOR3);

    /** Ticks since the state last changed; both sides count. */
    private int since;
    private int stay = 100;
    private int fuse = -1;
    private float damage = 4F;
    private @Nullable Vec3 aim;
    private @Nullable LivingEntity quarry;
    private final Set<UUID> hit = new HashSet<>();

    public GlyphShardEntity(EntityType<? extends GlyphShardEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * @param aim    the spot it will land on, or null to follow {@code quarry} until shortly before it flies
     * @param stay   ticks it sticks before it ends
     */
    static GlyphShardEntity make(LivingEntity maker, Kind kind, Vec3 from, @Nullable Vec3 aim, @Nullable LivingEntity quarry, float damage, int stay) {
        GlyphShardEntity s = new GlyphShardEntity(DenEntities.GLYPH_SHARD.get(), maker.level());
        s.setOwner(maker);
        s.entityData.set(KIND, kind.ordinal());
        s.entityData.set(MAKER, maker.getId());
        s.aim = aim;
        s.quarry = quarry;
        s.damage = damage;
        s.stay = stay;
        s.setPos(from);
        s.takeAim();
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0).define(STATE, FORMING).define(MAKER, -1).define(HEADING, new Vector3f(0, -1, 0));
    }

    public Kind kind() { return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)]; }
    public int state() { return entityData.get(STATE); }
    public int since() { return since; }
    public Vector3f heading() { return entityData.get(HEADING); }
    public @Nullable Entity maker() { return level().getEntity(entityData.get(MAKER)); }
    @Override public boolean isParryable() { return state() == FLYING; }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) since = 0;
    }

    private void takeAim() {
        Vec3 to = aim != null ? aim : quarry != null ? quarry.position().add(0, 0.6, 0) : position().add(0, -5, 0);
        head(to.subtract(position()));
    }

    private void head(Vec3 d) {
        if (d.lengthSqr() > 1.0E-4) entityData.set(HEADING, d.normalize().toVector3f());
    }

    @Override
    public void tick() {
        baseTick();
        since++;
        Vec3 step = new Vec3(heading()).scale(DenRules.SHARD_SPEED);
        if (!(level() instanceof ServerLevel sl)) {
            if (state() == FLYING || state() == PULLED) {
                level().addParticle(kind().look, getX(), getY(), getZ(), 0, 0, 0);
            }
            return;
        }
        if (!(getOwner() instanceof LivingEntity maker) || !maker.isAlive() || tickCount > DenRules.SHARD_MAX_AGE) {
            shatter(sl);
            return;
        }
        switch (state()) {
            case FORMING -> {
                if (aim == null && since < DenRules.SHARD_FORM_TICKS - DenRules.SHARD_AIM_LOCK) takeAim();
                if (since < DenRules.SHARD_FORM_TICKS) return;
                to(FLYING);
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1.0F, 1.3F);
            }
            case FLYING -> {
                BlockHitResult wall = sl.clip(new ClipContext(position(), position().add(step), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                Vec3 end = wall.getType() == HitResult.Type.MISS ? position().add(step) : wall.getLocation();
                cut(sl, position(), end, damage);
                setPos(end);
                if (wall.getType() != HitResult.Type.MISS) land(sl);
                else if (since > 60) discard();
            }
            case STUCK -> stuck(sl);
            case PULLED -> {
                Vec3 home = maker.position().add(0, maker.getBbHeight() * 0.6, 0).subtract(position());
                head(home);
                Vec3 end = position().add(new Vec3(heading()).scale(Math.min(home.length(), DenRules.SHARD_SPEED)));
                cut(sl, position(), end, damage * 0.8F);
                setPos(end);
                if (home.length() < 2.0) discard();
            }
            default -> discard();
        }
    }

    private void to(int state) {
        since = 0;
        entityData.set(STATE, state);
    }

    private void land(ServerLevel level) {
        to(STUCK);
        hit.clear();
        level.playSound(null, getX(), getY(), getZ(), kind().landing(), SoundSource.HOSTILE, 1.1F, 0.8F + random.nextFloat() * 0.4F);
        level.sendParticles(kind().look, getX(), getY() + 0.1, getZ(), 8, 0.2, 0.1, 0.2, 0.05);
    }

    private void stuck(ServerLevel level) {
        if (since % DenRules.SHARD_TOUCH_INTERVAL == 0) {
            hit.clear();
            cut(level, position(), position().subtract(new Vec3(heading()).scale(1.2)), damage * DenRules.SHARD_TOUCH_RATIO);
        }
        if (fuse > 0 && --fuse == 0) {
            burst(level);
            return;
        }
        if (fuse >= 0 || since < stay) return;
        switch (kind()) {
            case NEEDLE -> {
                hit.clear();
                to(PULLED);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.HOSTILE, 1.0F, 1.6F);
            }
            case NAIL, BLADE, SWORD -> shatter(level);
            default -> light(level);
        }
    }

    /** Lights the fuse: a circle fills under it, then it bursts. */
    public void light(ServerLevel level) {
        if (state() != STUCK || fuse >= 0) return;
        fuse = DenRules.SHARD_FUSE_TICKS;
        EnemyGlyphs.Look look = look();
        if (look != null) EnemyGlyphs.onFloor(level, look, position(), DenRules.SHARD_BURST_RADIUS, fuse);
    }

    private @Nullable EnemyGlyphs.Look look() {
        return getOwner() instanceof DenBossEntity b ? EnemyGlyphs.look(b.enemyMobKey()) : null;
    }

    private void burst(ServerLevel level) {
        double r = DenRules.SHARD_BURST_RADIUS;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(r, 2, r), this::hurts)) {
            if (Math.hypot(e.getX() - getX(), e.getZ() - getZ()) <= r + e.getBbWidth() * 0.5) strike(e, damage);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        shatter(level);
    }

    private void shatter(ServerLevel level) {
        level.sendParticles(kind().look, getX(), getY() + 0.7, getZ(), 18, 0.25, 0.6, 0.25, 0.08);
        level.playSound(null, getX(), getY(), getZ(), kind().landing(), SoundSource.HOSTILE, 0.7F, 1.5F);
        discard();
    }

    private void cut(ServerLevel level, Vec3 from, Vec3 to, float amount) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.6), this::hurts)) {
            AABB box = e.getBoundingBox().inflate(0.35);
            if ((box.contains(from) || box.clip(from, to).isPresent()) && hit.add(e.getUUID())) strike(e, amount);
        }
    }

    private boolean hurts(LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && !(e instanceof Player p && p.isCreative())
                && !(getOwner() instanceof LivingEntity o && DenBossEntity.sameSide(o, e));
    }

    private void strike(LivingEntity e, float amount) {
        if (!e.hurt(damageSources().thrown(this, getOwner()), amount)) return;
        if (kind() == Kind.NAIL && state() == FLYING) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
        else if (kind() == Kind.ICICLE) HoarCold.chill(e, state() == FLYING ? DenRules.FROST_ARROW_COLD : DenRules.FROST_KNIFE_COLD);
    }

    // One blow breaks a shard that is stuck.
    @Override public boolean isPickable() { return state() == STUCK; }
    @Override public float getPickRadius() { return 0.3F; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (state() != STUCK || !(level() instanceof ServerLevel sl) || !(source.getEntity() instanceof Player)) return false;
        shatter(sl);
        return true;
    }

    @Override public boolean isBreakable() { return state() == STUCK; }
    @Override public void breakBy(ServerPlayer player) { shatter(player.serverLevel()); }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 80 * 80; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(3); }
}
