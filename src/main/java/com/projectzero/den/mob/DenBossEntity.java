package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.glyph.EnemyGlyphs;
import com.projectzero.den.DenRules;
import com.projectzero.den.shade.FallenBossEntity;
import com.projectzero.den.shade.ShadeRules;
import com.projectzero.den.shade.ShadeService;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.skills.SkillEffects;
import com.projectzero.skills.SkillFx;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * What the rulers of the den gates share (DESIGN-DOCUMENT §9d): the five-phase attacks of {@link WaveHostile}, a
 * boss bar, a second phase at half health, the sealed arena that resets when it empties, extra hitboxes along a long
 * body, ground marks that go off after a warning, shards from circles round the roof (§38), and helpers that count as gate monsters.
 * One that was raised by the Umbral Monarch (§9g) is the same fighter on the other side: smaller, without bar, arena or helpers.
 */
public abstract class DenBossEntity extends WaveHostile implements BossHitPart.Owner, OwnableEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(DenBossEntity.class, EntityDataSerializers.INT);
    /** 0 for a living boss, otherwise the grade of the shade plus one. */
    private static final EntityDataAccessor<Integer> DATA_SHADE =
            SynchedEntityData.defineId(DenBossEntity.class, EntityDataSerializers.INT);

    /** Where an extra hitbox sits, in blocks along and above the body. */
    private record Placed(BossHitPart<DenBossEntity> part, double forward, double up) {}

    /** A patch of ground that will go off: a ring of particles closes in, then it strikes. */
    private static final class Mark {
        final Vec3 at;
        final double radius;
        final double damage;
        final ParticleOptions look;
        final int total;
        final @Nullable Consumer<LivingEntity> onHit;
        final @Nullable Consumer<Vec3> onBurst;
        int left;

        Mark(Vec3 at, double radius, int ticks, double damage, ParticleOptions look,
             @Nullable Consumer<LivingEntity> onHit, @Nullable Consumer<Vec3> onBurst) {
            this.at = at;
            this.radius = radius;
            this.total = this.left = ticks;
            this.damage = damage;
            this.look = look;
            this.onHit = onHit;
            this.onBurst = onBurst;
        }
    }

    /** One circle at the edge of the roof: when it opens, where it hangs, and where its shard goes (null follows the target). */
    private record Shot(int when, Vec3 from, @Nullable Vec3 to, GlyphShardEntity.Kind kind, int stay) {}

    private final ServerBossEvent bossBar;
    private final List<Placed> placed = new ArrayList<>();
    private PartEntity<?>[] parts = new PartEntity<?>[0];
    private boolean partsSettled;
    private final List<Mark> marks = new ArrayList<>();
    private final List<Mob> helpers = new ArrayList<>();
    /** Shards still to come out of the circles round the roof. */
    private final List<Shot> shots = new ArrayList<>();
    private int shotClock;
    private @Nullable Vec3 home;
    private @Nullable UUID shadeOwner, shadeId;
    private int goingBack = -1;

    protected DenBossEntity(EntityType<? extends Monster> type, Level level, String key, int xp,
                            BossEvent.BossBarColor color) {
        super(type, level, key, xp);
        this.bossBar = new ServerBossEvent(getType().getDescription(), color, BossEvent.BossBarOverlay.NOTCHED_10);
    }

    protected static AttributeSupplier.Builder bossAttributes(double health, double attack, double speed, double armor) {
        return hostileAttributes(health, attack, speed, 48).add(Attributes.ARMOR, armor)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, DenRules.BOSS_STEP);
    }

    /** True for two monsters that do not hurt each other. */
    public static boolean sameSide(LivingEntity a, Entity b) {
        if (a == b) return true;
        if (b instanceof PartEntity<?> p) return sameSide(a, p.getParent());
        boolean raised = a instanceof DenBossEntity x && x.isShade();
        if (raised || b instanceof DenBossEntity y && y.isShade()) {
            Entity other = raised ? b : a;
            if (other instanceof DenBossEntity z && z.isShade()) return true;
            return !(other instanceof Enemy) && !(raised && ((Mob) a).getTarget() == b);
        }
        return b instanceof Enemy && (!(a instanceof Mob m) || m.getTarget() != b);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_SHADE, 0);
    }

    // ---------------------------------------------------------------- hitboxes

    /** Call from the constructor for each hitbox beyond the main one. */
    protected void addPart(String name, float width, float height, float damageMult, double forward, double up) {
        placed.add(new Placed(new BossHitPart<>(this, name, width, height, damageMult), forward, up));
        parts = placed.stream().map(Placed::part).toArray(PartEntity<?>[]::new);
    }

    @Override public boolean isMultipartEntity() { return parts.length > 0; }
    @Override public PartEntity<?>[] getParts() { return parts; }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        return hurt(source, amount * part.damageMult);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        for (Placed p : placed) {
            double f = p.forward * getScale();
            p.part.place(getX() - Mth.sin(rad) * f, getY() + p.up * getScale(), getZ() + Mth.cos(rad) * f);
            if (!partsSettled) p.part.snapOld();
        }
        partsSettled = true;
    }

    // ---------------------------------------------------------------- fight

    @Override public int bossPhase() { return entityData.get(DATA_PHASE); }
    @Override public int waveForm() { return bossPhase(); }
    @Override public int attackTokenCost(EnemyAttack attack) { return 2; }
    @Override protected boolean canFightNow() { return attackController.phase() != EnemyAttackPhase.TRANSITION; }
    @Override protected boolean canWanderNow() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        int d = bossPhase() >= 2 && attack.minPhase() == 1 ? -DenRules.PHASE_TWO_WINDUP_CUT : 0;
        return MobScaling.getRank(this) == GateRank.S ? d - DenRules.S_RANK_WINDUP_CUT : d;
    }

    @Override
    protected final void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (isShade()) {
            home = position();
            shadeTick(sl);
            tickMarks(sl);
            tickShots(sl);
            fightTick(sl);
            return;
        }
        if (home == null) home = position();
        updateBar(sl);
        tickArena(sl);
        tickMarks(sl);
        tickShots(sl);
        helpers.removeIf(m -> !m.isAlive() || m.isRemoved());
        if (bossPhase() == 1 && getHealth() <= getMaxHealth() * DenRules.PHASE_TWO_RATIO && isAlive()) beginPhaseTwo(sl);
        fightTick(sl);
    }

    /** The boss's own per-tick behaviour, server side. */
    protected void fightTick(ServerLevel level) {}

    /** What happens as the second half of the fight begins, after the roar has started. */
    protected void onPhaseTwo(ServerLevel level) {}

    protected abstract SoundEvent roar();

    private void beginPhaseTwo(ServerLevel level) {
        entityData.set(DATA_PHASE, 2);
        attackController.startTransition(DenRules.TRANSITION_TICKS);
        PoiseService.endStagger(this);
        PoiseService.PoiseState poise = PoiseService.state(this);
        poise.current = poise.max;
        playAction(ACT_SPECIAL, DenRules.TRANSITION_TICKS);
        level.playSound(null, getX(), getY() + 2, getZ(), roar(), SoundSource.HOSTILE, 2.4F, 0.6F);
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable("message.projectzero." + enemyMobKey() + ".phase_two").withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : fighters(level)) p.sendSystemMessage(line);
        onPhaseTwo(level);
    }

    protected float attackPower(double mult) {
        return (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * mult);
    }

    protected Vec3 facing() {
        float rad = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
    }

    /** Players, their pets and whatever the boss is fighting; never other monsters. */
    protected List<LivingEntity> foes(Vec3 at, double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius, height, radius), e ->
                e.isAlive() && !e.isSpectator() && !sameSide(this, e)
                        && (e instanceof ServerPlayer p ? !p.isCreative() : e == getTarget() || isShade() && e instanceof Enemy || isRaised(e) || e instanceof TamableAnimal t && t.isTame())
                        && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= radius + e.getBbWidth() * 0.5);
    }

    /** Marks the ground; it goes off after {@code ticks}. */
    protected void mark(Vec3 at, double radius, int ticks, double damageMult, ParticleOptions look,
                        @Nullable Consumer<LivingEntity> onHit, @Nullable Consumer<Vec3> onBurst) {
        Mark m = new Mark(onFloor(at), radius, Math.max(1, ticks), damageMult, look, onHit, onBurst);
        marks.add(m);
        EnemyGlyphs.Look circle = EnemyGlyphs.look(enemyMobKey());
        if (circle != null && level() instanceof ServerLevel sl) EnemyGlyphs.onFloor(sl, circle, m.at, radius, m.total);
    }

    // ---------------------------------------------------------------- circles round the roof

    /** A place at the edge of the roof, in front of the wall that lies in direction {@code angle} from the middle of the arena. */
    protected Vec3 roofEdge(double angle) {
        Vec3 mid = (home == null ? position() : home).add(0, 1.5, 0);
        double high = clip(mid, new Vec3(0, 1, 0), DenRules.ROOF_HEIGHT + 1.4, DenRules.ROOF_HEIGHT + 1.4) - 1.4;
        mid = mid.add(0, Math.max(3, high), 0);
        Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        return mid.add(out.scale(Math.max(4, clip(mid, out, DenRules.ROOF_REACH, DenRules.ROOF_OPEN_AIR) - 1.3)));
    }

    private double clip(Vec3 from, Vec3 dir, double reach, double miss) {
        var hit = level().clip(new ClipContext(from, from.add(dir.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? miss : hit.getLocation().distanceTo(from);
    }

    /** The middle of the arena at floor height. */
    protected Vec3 arenaMiddle() { return home == null ? position() : home; }

    /**
     * Opens a circle at the roof's edge {@code when} ticks from now; its shard grows and flies.
     *
     * @param to   where it lands, or null to go for the target
     * @param stay ticks it sticks in the floor
     */
    protected void shot(int when, double angle, @Nullable Vec3 to, GlyphShardEntity.Kind kind, int stay) {
        if (shots.isEmpty()) shotClock = 0;
        shots.add(new Shot(shotClock + when, roofEdge(angle), to == null ? null : onFloor(to), kind, stay));
    }

    protected boolean shooting() { return !shots.isEmpty(); }

    private void tickShots(ServerLevel level) {
        if (shots.isEmpty()) return;
        EnemyGlyphs.Look look = EnemyGlyphs.look(enemyMobKey());
        LivingEntity target = getTarget();
        for (var it = shots.iterator(); it.hasNext(); ) {
            Shot s = it.next();
            if (s.when > shotClock) continue;
            it.remove();
            if (s.to == null && target == null) continue;
            Vec3 to = s.to != null ? s.to : target.position(), d = to.subtract(s.from);
            level.addFreshEntity(GlyphShardEntity.make(this, s.kind, s.from, s.to, s.to == null ? target : null, attackPower(DenRules.SHARD_DAMAGE), s.stay));
            level.playSound(null, s.from.x, s.from.y, s.from.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.6F, 0.7F + random.nextFloat() * 0.5F);
            if (look == null) continue;
            EnemyGlyphs.portal(level, look, s.from, d.normalize(), 1.5, DenRules.SHARD_FORM_TICKS);
            if (s.to != null) EnemyGlyphs.landing(level, look, to, 0.75, DenRules.SHARD_FORM_TICKS + (int) (d.length() / DenRules.SHARD_SPEED));
        }
        shotClock++;
    }

    /** Every shard of this boss that is stuck in the floor. */
    protected List<GlyphShardEntity> stuckShards(ServerLevel level) {
        return level.getEntitiesOfClass(GlyphShardEntity.class, getBoundingBox().inflate(40, 16, 40), s -> s.getOwner() == this && s.state() == GlyphShardEntity.STUCK);
    }

    /** The floor under (or just above) a point, so a mark is never hidden in the rock. */
    private Vec3 onFloor(Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at.x, at.y + 3, at.z).mutable();
        for (int i = 0; i < 12; i++, p.move(0, -1, 0)) {
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty()
                    && level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()) {
                return new Vec3(at.x, p.getY() + 1.05, at.z);
            }
        }
        return at;
    }

    private void tickMarks(ServerLevel level) {
        for (var it = marks.iterator(); it.hasNext(); ) {
            Mark m = it.next();
            if (--m.left > 0) {
                // A caster's mark is a magic circle and only needs a few sparks; a beast's is all sparks.
                if (EnemyGlyphs.look(enemyMobKey()) != null) {
                    if (m.left % 5 == 0) level.sendParticles(m.look, m.at.x, m.at.y + 0.1, m.at.z, 2, m.radius * 0.5, 0.05, m.radius * 0.5, 0.01);
                } else if (m.left % 2 == 0) {
                    int n = (int) Math.max(10, m.radius * 9);
                    double closing = m.radius * m.left / m.total;
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + m.left * 0.05;
                        level.sendParticles(m.look, m.at.x + Math.cos(a) * m.radius, m.at.y, m.at.z + Math.sin(a) * m.radius, 1, 0, 0, 0, 0);
                        if (i % 2 == 0) level.sendParticles(m.look, m.at.x + Math.cos(a) * closing, m.at.y, m.at.z + Math.sin(a) * closing, 1, 0, 0, 0, 0);
                    }
                }
                continue;
            }
            it.remove();
            level.sendParticles(m.look, m.at.x, m.at.y + 0.4, m.at.z, (int) (22 * m.radius), m.radius * 0.45, 0.5, m.radius * 0.45, 0.08);
            level.playSound(null, m.at.x, m.at.y, m.at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.7F, 1.4F);
            for (LivingEntity e : foes(m.at, m.radius, 2.5)) {
                if (m.damage > 0 && !e.hurt(damageSources().mobAttack(this), attackPower(m.damage))) continue;
                if (m.onHit != null) m.onHit.accept(e);
            }
            if (m.onBurst != null) m.onBurst.accept(m.at);
        }
    }

    /** Throws a fan of globs at the target from {@code from}. */
    protected void volley(DenGlobEntity.Kind kind, Vec3 from, int count, float spreadDeg, double damageMult, float speed) {
        LivingEntity t = getTarget();
        Vec3 aim = t != null ? t.position().add(0, t.getBbHeight() * 0.5, 0) : from.add(facing().scale(8));
        Vec3 d = aim.subtract(from);
        double flat = Math.hypot(d.x, d.z);
        d = d.add(0, flat * 0.07 * (1.5 / speed), 0);
        for (int i = 0; i < count; i++) {
            Vec3 dir = d.yRot((i - (count - 1) * 0.5F) * spreadDeg * Mth.DEG_TO_RAD);
            DenGlobEntity glob = new DenGlobEntity(level(), this, kind, attackPower(damageMult), true);
            glob.setPos(from);
            glob.shoot(dir.x, dir.y, dir.z, speed, 1.0F);
            level().addFreshEntity(glob);
        }
    }

    /** A shade calls nobody: it reports a full house. */
    protected int helperCount() { return isShade() ? DenRules.MAX_HELPERS : helpers.size(); }

    /** Calls a monster in as a helper of the same gate and rank; null when enough are already here. */
    protected @Nullable Mob callHelper(ServerLevel level, EntityType<?> type, Vec3 at) {
        if (helperCount() >= DenRules.MAX_HELPERS || !(type.create(level) instanceof Mob mob)) return null;
        Vec3 spot = onFloor(at);
        mob.moveTo(spot.x, spot.y, spot.z, random.nextFloat() * 360F, 0);
        if (!level.noCollision(mob)) mob.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360F, 0);
        AbstractBeastEntity.inheritGate(this, mob);
        mob.setPersistenceRequired();
        mob.setTarget(getTarget());
        if (!level.addFreshEntity(mob)) return null;
        helpers.add(mob);
        return mob;
    }

    // ---------------------------------------------------------------- arena and boss bar

    private @Nullable DungeonSavedData.DungeonRecord dungeon(ServerLevel level) {
        if (!level.dimension().equals(GateService.DUNGEON)
                || !getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) return null;
        return DungeonSavedData.get(level).record(getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY));
    }

    protected List<ServerPlayer> fighters(ServerLevel level) {
        var rec = dungeon(level);
        if (rec != null && !rec.sea) {
            AABB arena = GateDungeonArena.bossArenaBounds(rec.slot, rec.size, false);
            return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && arena.contains(p.position()));
        }
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator()
                && p.distanceToSqr(this) <= DenRules.BOSS_BAR_RADIUS * DenRules.BOSS_BAR_RADIUS);
    }

    private void updateBar(ServerLevel level) {
        bossBar.setName(getDisplayName());
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0F, 1F));
        if (tickCount % 5 != 0) return;
        List<ServerPlayer> seen = fighters(level);
        for (ServerPlayer p : List.copyOf(bossBar.getPlayers())) if (!seen.contains(p)) bossBar.removePlayer(p);
        for (ServerPlayer p : seen) bossBar.addPlayer(p);
    }

    /** Inside a gate the way out is sealed while the boss fights somebody, and the fight resets if everyone is gone. */
    private void tickArena(ServerLevel level) {
        var rec = dungeon(level);
        if (rec == null || rec.sea || rec.cleared || !isAlive()) return;
        if (!BossArenaLockService.isLocked(level, rec.slot)) {
            AABB arena = GateDungeonArena.bossArenaBounds(rec.slot, rec.size, false);
            if (getTarget() instanceof ServerPlayer p && p.isAlive() && arena.contains(p.position())) {
                BossArenaLockService.lockArena(level, rec.slot);
            }
        } else if (fighters(level).isEmpty()) {
            BossArenaLockService.unlockArena(level, rec.slot);
            resetFight();
        }
    }

    public void resetFight() {
        setHealth(getMaxHealth());
        entityData.set(DATA_PHASE, 1);
        setTarget(null);
        marks.clear();
        shots.clear();
        helpers.forEach(Entity::discard);
        helpers.clear();
        attackController.reset();
        PoiseService.endStagger(this);
        PoiseService.PoiseState poise = PoiseService.state(this);
        poise.current = poise.max;
        if (home != null) teleportTo(home.x, home.y, home.z);
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        marks.clear();
        shots.clear();
        bossBar.removeAllPlayers();
        if (isShade() && shadeId != null && level() instanceof ServerLevel) ShadeService.onFell(owner(), shadeId);
        if (level() instanceof ServerLevel sl) {
            var rec = dungeon(sl);
            if (rec != null) BossArenaLockService.unlockArena(sl, rec.slot);
        }
    }

    /** Leaves a body behind for the Umbral Monarch, if there is one near. */
    @Override
    protected void tickDeath() {
        if (deathTime == 17 && !isShade() && level() instanceof ServerLevel sl) FallenBossEntity.leave(this, sl);
        super.tickDeath();
    }

    @Override
    public void remove(RemovalReason reason) {
        bossBar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DenPhase", bossPhase());
        if (home != null) {
            tag.putDouble("HomeX", home.x);
            tag.putDouble("HomeY", home.y);
            tag.putDouble("HomeZ", home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_PHASE, Mth.clamp(tag.getInt("DenPhase"), 1, 2));
        if (tag.contains("HomeX")) home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
    }

    // ---------------------------------------------------------------- raised by the Umbral Monarch (§9g)

    public boolean isShade() { return entityData.get(DATA_SHADE) > 0; }
    private static boolean isRaised(Entity e) { return e instanceof DenBossEntity b && b.isShade(); }
    public @Nullable UUID shadeId() { return shadeId; }
    @Override public boolean waveShade() { return isShade(); }
    @Override public @Nullable UUID getOwnerUUID() { return shadeOwner; }
    private @Nullable ServerPlayer owner() { return getOwner() instanceof ServerPlayer p ? p : null; }

    /** Turns a freshly made boss into the shade of one. Call before it joins the world. */
    public void becomeShade(ServerPlayer owner, UUID id, ShadeRules.Grade grade, Component name, double health, double attack, float whole) {
        shadeOwner = owner.getUUID();
        shadeId = id;
        targetSelector.removeAllGoals(g -> true);
        getPersistentData().putBoolean(SkillEffects.SUMMON_TAG, true);          // no XP, no loot, no milestones
        getPersistentData().putLong(SkillEffects.SUMMON_EXPIRE_TAG, Long.MAX_VALUE);
        setPersistenceRequired();
        setGrade(grade, name, health, attack);
        setHealth(Math.max(1F, getMaxHealth() * whole));
        playAction(ACT_SPAWN, 24);
    }

    public void setGrade(ShadeRules.Grade grade, Component name, double health, double attack) {
        float share = getHealth() / getMaxHealth();
        entityData.set(DATA_SHADE, grade.ordinal() + 1);
        entityData.set(DATA_PHASE, grade.phase());
        base(Attributes.MAX_HEALTH, health);
        base(Attributes.ATTACK_DAMAGE, attack);
        base(Attributes.SCALE, grade.size);
        setHealth(getMaxHealth() * share);
        setCustomName(name);
        setCustomNameVisible(true);
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, double value) {
        var a = getAttribute(what);
        if (a != null) a.setBaseValue(value);
    }

    /** Sinks back into the shadow of its Monarch. */
    public void sendBack() {
        if (goingBack >= 0) return;
        goingBack = 16;
        playAction(ACT_VANISH, 0);
        attackController.cancelCurrentAttack();
        getNavigation().stop();
    }

    public void goBackNow() {
        if (isRemoved() || !isAlive()) return;
        if (shadeId != null) ShadeService.onSentBack(owner(), shadeId, getHealth() / getMaxHealth());
        discard();
    }

    private void shadeTick(ServerLevel level) {
        if (tickCount % 3 == 0) level.sendParticles(tickCount % 2 == 0 ? SkillFx.dust(0x4A2CC8, 1.3F) : ParticleTypes.SMOKE,
                getX(), getY() + getBbHeight() * 0.35, getZ(), 2, getBbWidth() * 0.35, getBbHeight() * 0.3, getBbWidth() * 0.35, 0.01);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(shadeOwner);
        if (goingBack >= 0 || owner == null || !owner.isAlive() || owner.level() != level) {
            if (goingBack-- <= 0) {
                level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 30, 0.5, 0.8, 0.5, 0.05);
                goBackNow();
            }
            return;
        }
        if (tickCount % 8 == 0) setTarget(prey(owner));
        double d = distanceTo(owner);
        if (d > ShadeRules.FOLLOW_TELEPORT || getTarget() == null && tickCount % 40 == 0 && d > 14 && getNavigation().isDone()) stepOutOfShadow(level, owner);
        else if (getTarget() == null && attackController.currentAttack() == null && tickCount % 10 == 0) {
            if (d > ShadeRules.FOLLOW_START) getNavigation().moveTo(owner, 1.2);
            else getNavigation().stop();
        }
    }

    /** What the Monarch fights, then what fights the Monarch, then whatever is close and hostile to either of them. */
    private @Nullable LivingEntity prey(ServerPlayer owner) {
        LivingEntity hit = owner.getLastHurtMob();
        if (hit != null && owner.tickCount - owner.getLastHurtMobTimestamp() < 160 && fair(hit, owner)) return hit;
        LivingEntity by = owner.getLastHurtByMob();
        if (by != null && fair(by, owner)) return by;
        if (getTarget() != null && fair(getTarget(), owner)) return getTarget();
        LivingEntity best = null;
        for (Mob m : level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(ShadeRules.SEEK_RANGE, 8, ShadeRules.SEEK_RANGE), m -> m instanceof Enemy && fair(m, owner)
                && (m.getTarget() == owner || m.getTarget() == this || m.getPersistentData().getBoolean(MobScaling.GATE_MONSTER_KEY)))) {
            if ((best == null || distanceToSqr(m) < distanceToSqr(best)) && hasLineOfSight(m)) best = m;
        }
        return best;
    }

    private boolean fair(LivingEntity e, ServerPlayer owner) {
        return e.isAlive() && !e.isRemoved() && e.level() == level() && !isRaised(e) && e.distanceToSqr(owner) < 28 * 28
                && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == owner) && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    private void stepOutOfShadow(ServerLevel level, ServerPlayer owner) {
        attackController.cancelCurrentAttack();
        for (int i = 0; i < 12; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 2.5 + random.nextDouble() * 2.5;
            Vec3 at = onFloor(owner.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            if (i < 11 && !level.noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) continue;
            if (i == 11) at = owner.position();
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 20, 0.5, 0.8, 0.5, 0.05);
            teleportTo(at.x, at.y, at.z);
            getNavigation().stop();
            level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 1, at.z, 20, 0.5, 0.8, 0.5, 0.05);
            return;
        }
    }

    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        return isShade() ? !sameSide(this, candidate) : defaultValid || isRaised(candidate);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isShade() && source.getEntity() != null && sameSide(this, source.getEntity())) return false;
        return super.hurt(source, amount);
    }

    @Override public boolean isAlliedTo(Entity e) { return isShade() ? sameSide(this, e) : super.isAlliedTo(e); }
    @Override public void push(Entity e) { if (!isShade()) super.push(e); }
    @Override public boolean shouldBeSaved() { return !isShade() && super.shouldBeSaved(); }
    @Override protected boolean shouldDespawnInPeaceful() { return !isShade() && super.shouldDespawnInPeaceful(); }

    /** A burst of the given particles around the boss, for roars and landings. */
    protected void puff(ParticleOptions what, int count, double spread) {
        if (level() instanceof ServerLevel sl) sl.sendParticles(what, getX(), getY() + 0.6, getZ(), count, spread, 0.4, spread, 0.05);
    }

    protected static final ParticleOptions DUST = ParticleTypes.CAMPFIRE_COSY_SMOKE;
}
