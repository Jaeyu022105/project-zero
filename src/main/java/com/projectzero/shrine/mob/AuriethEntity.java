package com.projectzero.shrine.mob;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.den.mob.GlyphShardEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.shrine.ShrineContent;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.shrine.block.UnclaimedBladeBlock;
import com.projectzero.skills.SkillFx;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Aurieth, Keeper of the Unclaimed Blade (DESIGN-DOCUMENT §28b). Unseen until someone draws the sword from the top step
 * of the Spirewreck. First she fights on the stair with six wings of beaten gold; at half health her two stone hands
 * come out of the steps and take the sword up; near the end she goes from spire to spire, drops burning bells and dives.
 */
public class AuriethEntity extends DenBossEntity implements LairLord {
    public static final String MOB_KEY = "aurieth";
    private static final EntityDataAccessor<Boolean> UNSEEN = SynchedEntityData.defineId(AuriethEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SPIRES = SynchedEntityData.defineId(AuriethEntity.class, EntityDataSerializers.BOOLEAN);
    /** Bit 1 the left stone hand is broken, bit 2 the right one. */
    private static final EntityDataAccessor<Integer> BROKEN = SynchedEntityData.defineId(AuriethEntity.class, EntityDataSerializers.INT);
    private static final int GROUND = 0, RISE = 1, PERCH = 2, DIVE = 3;

    private int descending, air = GROUND, airClock;
    private final float[] fingers = new float[2];
    private final int[] back = new int[2];
    private final List<Vec3> spires = new ArrayList<>();
    private Vec3 from = Vec3.ZERO, goal = Vec3.ZERO;
    private int spire;

    public AuriethEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 900, BossEvent.BossBarColor.YELLOW);
        addPart("hand_l", 1.1F, 0.8F, 1F, 0.4, 0.7);
        addPart("hand_r", 1.1F, 0.8F, 1F, 0.4, 0.7);
        addPart("wings", 2.6F, 0.9F, 0.85F, -0.35, 1.25);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(ShrineRules.AURIETH_HEALTH, ShrineRules.AURIETH_ATTACK, ShrineRules.AURIETH_SPEED, ShrineRules.AURIETH_ARMOR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(UNSEEN, true);
        b.define(SPIRES, false);
        b.define(BROKEN, 0);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 6.5, true); }

    public boolean unseen() { return entityData.get(UNSEEN); }
    public boolean brokenHand(boolean right) { return (entityData.get(BROKEN) & (right ? 2 : 1)) != 0; }

    @Override public int bossPhase() { return entityData.get(SPIRES) ? 3 : super.bossPhase(); }
    @Override public int waveForm() { return bossPhase() == 2 ? 2 : 1; }
    @Override protected boolean resting() { return unseen(); }
    @Override protected boolean leavesBody() { return false; }
    @Override public boolean isInvisible() { return unseen() || super.isInvisible(); }
    @Override public boolean isPickable() { return !unseen() && super.isPickable(); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeSeenAsEnemy() { return !unseen() && super.canBeSeenAsEnemy(); }
    @Override protected boolean isImmobile() { return super.isImmobile() || unseen() || descending > 0; }
    @Override protected boolean canFightNow() { return !unseen() && descending <= 0 && air == GROUND && super.canFightNow(); }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || (unseen() || descending > 0) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** The lair puts its lord just over the heart, which is buried in the stair; she belongs on top of it. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        if (reason == MobSpawnType.STRUCTURE) {
            BlockPos.MutableBlockPos p = blockPosition().mutable();
            for (int i = 0; i < 16 && !(level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above(3)).isAir()); i++) p.move(0, 1, 0);
            moveTo(getX(), p.getY(), getZ(), getYRot(), 0);
        } else entityData.set(UNSEEN, false);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    // ---------------------------------------------------------------- waking

    /** Somebody drew at the sword long enough. */
    public void called(ServerLevel level, ServerPlayer by) {
        if (!unseen()) return;
        entityData.set(UNSEEN, false);
        descending = 60;
        setNoGravity(true);
        goal = arenaMiddle();
        from = goal.add(0, 32, 0);
        moveTo(from.x, from.y, from.z, yawTo(by.position().subtract(goal)), 0);
        playAction(ACT_SPAWN, 60);
        setTarget(by);
        CompoundTag d = getPersistentData();
        if (d.contains(LairHeartBlockEntity.LAIR_HEART_X)) {
            BlockPos heart = new BlockPos(d.getInt(LairHeartBlockEntity.LAIR_HEART_X), d.getInt(LairHeartBlockEntity.LAIR_HEART_Y), d.getInt(LairHeartBlockEntity.LAIR_HEART_Z));
            if (level.getBlockEntity(heart) instanceof LairHeartBlockEntity h) h.setOpenMode(level, true, 62);
        }
        level.playSound(null, goal.x, goal.y + 8, goal.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 5F, 0.5F);
        level.playSound(null, goal.x, goal.y + 8, goal.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4F, 0.6F);
        Component line = Component.translatable("message.projectzero.aurieth.wake");
        for (ServerPlayer p : fighters(level)) SystemNotices.system(p, NoticeType.WARNING, getType().getDescription(), line, line);
    }

    private static float yawTo(Vec3 d) { return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F; }

    private void place(Vec3 at) {
        setPos(at.x, at.y, at.z);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
    }

    private void face(Vec3 toward, float turn) {
        float yaw = Mth.approachDegrees(getYRot(), yawTo(toward.subtract(position())), turn);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "low_wing", "high_wing" -> "sweep";
            case "step_breaker" -> "dive";
            case "light_lances", "feather_fan" -> "cast";
            case "blade_raised" -> "slam";
            case "blade_turned" -> "haul";
            case "closing_hands" -> "snap";
            default -> "invoke";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if (air != GROUND) return false;
        return switch (attack.id()) {
            case "blade_raised", "blade_turned", "closing_hands" -> bossPhase() == 2 && entityData.get(BROKEN) == 0;
            case "halo_rain" -> !shooting();
            default -> true;
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "light_lances" -> volley(DenGlobEntity.Kind.SPEAR, position().add(0, 7.5, 0), 3, 9, 0.8, 1.9F);
            case "feather_fan" -> volley(DenGlobEntity.Kind.BLADE, position().add(0, 6, 0), bossPhase() == 1 ? 7 : 9, 9, 0.6, 1.5F);
            case "step_breaker" -> crack(sl, position(), 6);
            case "blade_raised" -> {                                        // the sword comes down along a line
                Vec3 f = facing();
                for (int i = 1; i <= 6; i++) mark(position().add(f.scale(2 + i * 2.4)), 1.7, 3 + i * 2, 1.3, ParticleTypes.CRIT, e -> lift(e, 0.5), null);
                crack(sl, position().add(f.scale(6)), 9);
            }
            case "closing_hands" -> mark(t.position(), 3.4, 16, 1.5, ParticleTypes.CRIT, e -> lift(e, 0.8), at -> crack(sl, at, 6));
            case "halo_rain" -> {
                double turn = random.nextDouble() * Math.PI * 2;
                int n = bossPhase() == 1 ? 12 : 18;
                for (int i = 0; i < n; i++) {
                    double a = turn + i * 2.4, r = 2 + (i % 6) * 2.2;
                    shot(i * 4, a, i % 3 == 2 ? null : t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), GlyphShardEntity.Kind.SPEAR, 60);
                }
            }
            default -> { }
        }
    }

    private void crack(ServerLevel level, Vec3 at, double size) {
        GroundRipple.send(level, at, size);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()), at.x, at.y + 0.3, at.z, 70, 1.6, 0.3, 1.6, 0.25);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2F, 0.5F);
    }

    private static void lift(LivingEntity e, double up) {
        e.setDeltaMovement(e.getDeltaMovement().x, up, e.getDeltaMovement().z);
        e.hurtMarked = true;
    }

    // ---------------------------------------------------------------- the stone hands

    @Override
    public void aiStep() {
        super.aiStep();
        var parts = getParts();
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        for (int i = 0; i < 2; i++) {
            if (!(parts[i] instanceof BossHitPart<?> p)) continue;
            boolean out = waveForm() == 2 && !brokenHand(i == 1);
            double side = out ? (i == 0 ? 4.6 : -4.6) : 0, ahead = out ? 2.4 : 0, up = out ? 2.2 : 3;
            p.place(getX() - Mth.sin(rad) * ahead + Mth.cos(rad) * side, getY() + up, getZ() + Mth.cos(rad) * ahead + Mth.sin(rad) * side);
        }
    }

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        int i = part.partName.equals("hand_l") ? 0 : part.partName.equals("hand_r") ? 1 : -1;
        if (i < 0 || waveForm() != 2 || brokenHand(i == 1)) return super.hurtFromPart(part, source, amount);
        boolean blunt = AffinityService.incomingTags(source, this).contains(DamageTag.BLUNT);
        if (!(level() instanceof ServerLevel sl)) return false;
        fingers[i] += amount * (blunt ? 2.2F : 0.7F);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_STONE.defaultBlockState()), part.getX(), part.getY() + 1.5, part.getZ(), 14, 0.8, 0.8, 0.8, 0.1);
        if (fingers[i] >= getMaxHealth() * ShrineRules.HAND_SHARE) {
            fingers[i] = 0;
            back[i] = ShrineRules.HAND_BACK_TICKS;
            entityData.set(BROKEN, entityData.get(BROKEN) | 1 << i);
            crack(sl, part.position(), 8);
            attackController.cancelCurrentAttack();
            PoiseService.forceStagger(this, source.getEntity() instanceof ServerPlayer p ? p : null, ShrineRules.HAND_STAGGER);
        }
        return super.hurt(source, amount * (blunt ? 0.6F : 0.3F));
    }

    // ---------------------------------------------------------------- the fight, tick by tick

    @Override
    protected void restTick(ServerLevel level) {
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (tickCount % 30 == 0) level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 4, getZ(), 6, 3, 3, 3, 0.02);
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (descending > 0) {
            descending--;
            double t = 1 - descending / 60.0;
            place(from.lerp(goal, t * t * (3 - 2 * t)));
            if (getTarget() != null) face(getTarget().position(), 4);
            if (descending % 2 == 0) level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 4, getZ(), 12, 4, 3, 4, 0.05);
            if (descending == 0) {
                setNoGravity(false);
                crack(level, goal, 14);
                playAction(ACT_ALERT, 30);
            }
            return;
        }
        for (int i = 0; i < 2; i++) if (back[i] > 0 && --back[i] == 0) {
            entityData.set(BROKEN, entityData.get(BROKEN) & ~(1 << i));
            crack(level, position(), 6);
        }
        if (bossPhase() == 2 && getHealth() <= getMaxHealth() * ShrineRules.AURIETH_PHASE_THREE && isAlive()) toTheSpires(level);
        if (bossPhase() == 3) spires(level);
        if (tickCount % 6 == 0) level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 6, getZ(), 2, 3, 2, 3, 0.02);
    }

    private void toTheSpires(ServerLevel level) {
        entityData.set(SPIRES, true);
        attackController.cancelCurrentAttack();
        PoiseService.endStagger(this);
        level.playSound(null, getX(), getY() + 4, getZ(), roar(), SoundSource.HOSTILE, 4F, 0.4F);
        for (ServerPlayer p : fighters(level)) SystemNotices.system(p, NoticeType.STORY, Component.translatable("message.projectzero.aurieth.phase_three"));
        findSpires(level);
        launch(level);
    }

    /** The highest places round the stair, well apart from each other. */
    private void findSpires(ServerLevel level) {
        spires.clear();
        Vec3 c = arenaMiddle();
        List<Vec3> tops = new ArrayList<>();
        for (int r = 14; r <= 46; r += 4) for (int i = 0; i < r; i++) {
            double a = i * Math.PI * 2 / r;
            int x = Mth.floor(c.x + Math.cos(a) * r), z = Mth.floor(c.z + Math.sin(a) * r);
            if (!level.isLoaded(new BlockPos(x, (int) c.y, z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > c.y + 10) tops.add(new Vec3(x + 0.5, y, z + 0.5));
        }
        tops.sort((p, q) -> Double.compare(q.y, p.y));
        for (Vec3 t : tops) if (spires.size() < 6 && spires.stream().allMatch(s -> Math.hypot(s.x - t.x, s.z - t.z) > 15)) spires.add(t);
        for (int i = spires.size(); i < 4; i++) {                           // open ground: she stands on the air
            double a = i * Math.PI / 2 + 0.4;
            spires.add(c.add(Math.cos(a) * 18, 14, Math.sin(a) * 18));
        }
    }

    private void launch(ServerLevel level) {
        if (spires.isEmpty()) findSpires(level);
        spire = (spire + 1 + random.nextInt(Math.max(1, spires.size() - 1))) % spires.size();
        air = RISE;
        airClock = 0;
        from = position();
        goal = spires.get(spire);
        attackController.cancelCurrentAttack();
        getNavigation().stop();
        setNoGravity(true);
        playAction(ACT_COIL, 40);
        level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 4F, 0.6F);
    }

    private void spires(ServerLevel level) {
        airClock++;
        LivingEntity t = getTarget();
        switch (air) {
            case GROUND -> {
                if (airClock > ShrineRules.GROUND_TICKS && !PoiseService.isStaggered(this) && attackController.phase() == EnemyAttackPhase.IDLE) launch(level);
            }
            case RISE -> {
                double k = Math.min(1, airClock / 40.0), s = k * k * (3 - 2 * k);
                place(from.lerp(goal, s).add(0, Math.sin(k * Math.PI) * 7, 0));
                face(goal, 12);
                if (airClock >= 40) {
                    air = PERCH;
                    airClock = 0;
                    playAction(ACT_SPECIAL, ShrineRules.PERCH_TICKS);
                }
            }
            case PERCH -> {
                place(goal);
                if (t == null || !t.isAlive()) {
                    if (airClock > ShrineRules.PERCH_TICKS) launch(level);
                    return;
                }
                face(t.position(), 8);
                if (airClock % 16 == 4) {                                   // a burning bell, let go over somebody's head
                    double a = random.nextDouble() * Math.PI * 2, r = random.nextInt(3) == 0 ? 0 : 2 + random.nextDouble() * 5;
                    Vec3 at = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    level.playSound(null, at.x, at.y + 12, at.z, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3F, 0.5F);
                    for (int i = 0; i < 9; i++) {
                        int h = 18 - i * 2;
                        SkillFx.later(i * 3, () -> level.sendParticles(ParticleTypes.FLAME, at.x, at.y + h, at.z, 16, 0.6, 0.6, 0.6, 0.02));
                    }
                    mark(at, 2.6, 27, 1.1, ParticleTypes.FLAME, e -> e.igniteForSeconds(4), b -> {
                        level.playSound(null, b.x, b.y, b.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2F, 0.8F);
                        level.sendParticles(ParticleTypes.LAVA, b.x, b.y + 0.5, b.z, 14, 1, 0.4, 1, 0);
                    });
                }
                if (airClock == 50) volley(DenGlobEntity.Kind.SPEAR, position().add(0, 6, 0), 3, 8, 0.8, 2.1F);
                if (airClock >= ShrineRules.PERCH_TICKS) {
                    air = DIVE;
                    airClock = 0;
                    from = position();
                    goal = t.position();
                    playAction(ACT_COIL, 22);
                    level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 5F, 0.4F);
                    mark(goal, 4.4, 36, 1.6, ParticleTypes.CRIT, e -> lift(e, 0.7), at -> crack(level, at, 12));
                }
            }
            default -> {
                face(goal, 20);
                if (airClock < 20) place(from.add(0, airClock * 0.12, 0));
                else {
                    if (airClock == 20) playAction(ACT_STRIKE, 16);
                    double k = Math.min(1, (airClock - 20) / 16.0);
                    place(from.add(0, 2.4, 0).lerp(goal, k * k));
                }
                if (airClock >= 36) {
                    air = GROUND;
                    airClock = 0;
                    setNoGravity(false);
                    playAction(ACT_RECOVER, 20);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the lair

    /** Back out of sight; the sword stands in the step again. */
    @Override
    public void resetFight() {
        super.resetFight();
        entityData.set(SPIRES, false);
        entityData.set(BROKEN, 0);
        air = GROUND;
        descending = 0;
        fingers[0] = fingers[1] = back[0] = back[1] = 0;
        entityData.set(UNSEEN, true);
        if (level() instanceof ServerLevel sl) UnclaimedBladeBlock.standAgain(sl, blockPosition());
    }

    @Override public void resetLairFight(BlockPos heart) { resetFight(); }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack blade = new ItemStack(ShrineContent.UNCLAIMED_BLADE_ITEM.get());
        if (!player.getInventory().add(blade)) player.drop(blade, false);
        SystemNotices.system(player, NoticeType.ITEM, Component.translatable("message.projectzero.aurieth.blade"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Unseen", unseen());
        tag.putBoolean("Spires", entityData.get(SPIRES));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(UNSEEN, tag.getBoolean("Unseen"));
        entityData.set(SPIRES, tag.getBoolean("Spires"));
        setNoGravity(unseen());
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.BELL_RESONATE; }
    @Override public String debugLabel() { return "Aurieth"; }
    @Override protected SoundEvent getAmbientSound() { return unseen() ? null : SoundEvents.AMETHYST_BLOCK_CHIME; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ANVIL_PLACE; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BELL_RESONATE; }
    @Override public float getVoicePitch() { return 1.5F; }
}
