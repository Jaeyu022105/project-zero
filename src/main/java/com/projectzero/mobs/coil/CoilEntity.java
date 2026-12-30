package com.projectzero.mobs.coil;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.EnemyAttackRegistry;
import com.projectzero.mobs.longbeast.LongBossEntity;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModNature;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Coil Beneath the Bay (DESIGN-DOCUMENT §22e): a sea serpent as long as a street whose body runs through the sea
 * caves of a ring of karst towers.
 *
 * <p><b>How it fights.</b> Between blows it swims its ring, through every cave. It rears over a tower and strikes, winds
 * itself round a tower and squeezes everybody off it (cross the bridge), spits globes of brine, leaps over a tower, and
 * from two thirds of its health throws a wave across the whole bay (be up high). From one third a storm stands over the
 * bay and it squeezes twice running.
 *
 * <p><b>The lesson:</b> the {@link CoilKeystoneBlock keystone} on each tower holds up the cave below. It glows while the
 * serpent lies in that cave; strike it and the cave comes down on the body, which is then held fast.
 */
public class CoilEntity extends LongBossEntity {
    public static final String MOB_KEY = "coil_beneath";
    private static final EntityDataAccessor<Boolean> DATA_PINNED =
            SynchedEntityData.defineId(CoilEntity.class, EntityDataSerializers.BOOLEAN);

    private int pinned = 0, pinnedTower = -1;
    private int ringUntil = 0;
    private boolean wasBusy = false, landed = false, taught = false, again = false, cleared = false;
    private int tower = -1;
    private double climbed = 0, angle = 0;
    /** The wave rolling out over the bay: its radius, or below zero while there is none. */
    private double wave = -1;
    private final List<Globe> globes = new ArrayList<>();

    private record Globe(Vec3 from, Vec3 at, int landsAt) {}

    public CoilEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, CoilRules.SHAPE, 900, BossEvent.BossBarColor.BLUE, BossAffinity.Kind.AQUATIC);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, CoilRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, CoilRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, CoilRules.ARMOR)
                .add(Attributes.FOLLOW_RANGE, CoilRules.FOLLOW_RANGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PINNED, false);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        // it is found in its ring, deep between two towers, not on the heart
        double a = CoilRules.bearing(home, 0) + Math.PI / CoilRules.TOWERS;
        this.setPos(home.getX() + 0.5 + Math.cos(a) * CoilRules.RING, sea() - 8, home.getZ() + 0.5 + Math.sin(a) * CoilRules.RING);
        heading = new Vec3(-Math.sin(a), 0, Math.cos(a));
        this.setYRot((float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90F);
        return res;
    }

    @Override protected double arenaRadius() { return CoilRules.ARENA_RADIUS; }
    @Override protected float phaseTwoAt() { return CoilRules.PHASE_TWO; }
    @Override protected float phaseThreeAt() { return CoilRules.PHASE_THREE; }
    @Override protected int deathTicks() { return CoilRules.DEATH_TICKS; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String debugLabel() { return "The Coil"; }
    @Override public int windupAdjustment(EnemyAttack attack) { return -4 * (bossPhase() - 1); }
    @Override protected @Nullable SoundEvent getAmbientSound() { return SoundEvents.ELDER_GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.55F + this.random.nextFloat() * 0.1F; }

    public boolean isPinned() {
        return this.entityData.get(DATA_PINNED);
    }

    @Override protected float headMultiplier() { return pinned > 0 ? CoilRules.PINNED_MULT + 0.3F : super.headMultiplier(); }
    @Override protected float bodyMultiplier() { return pinned > 0 ? CoilRules.PINNED_MULT : 1F; }

    @Override
    protected boolean jawWantsOpen(String attack, EnemyAttackPhase phase, int tick) {
        if (isPinned() || phase == EnemyAttackPhase.TRANSITION) return true;
        return switch (attack) {
            case "strike" -> phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE && tick < 9;
            case "brine_spit" -> phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE;
            case "squeeze" -> phase == EnemyAttackPhase.STRIKE && tick > CoilRules.CLENCH_TICK - 6;
            case "breach" -> phase == EnemyAttackPhase.STRIKE;
            default -> false;
        };
    }

    // ---------------------------------------------------------------- the bay

    /** The first air over still water. */
    private int sea() {
        return this.level().getSeaLevel();
    }

    private boolean towerStands(int k) {
        return this.level().getBlockState(CoilRules.keystone(home, k, sea())).is(ModBlocks.COIL_KEYSTONE.get());
    }

    /** The tower somebody stands on or right beside, or -1. */
    private int towerOf(Vec3 p) {
        for (int k = 0; k < CoilRules.TOWERS; k++) {
            Vec3 t = CoilRules.tower(home, k, p.y);
            if (t.distanceTo(p) < CoilRules.CLENCH_REACH && p.y > sea() - 1) return k;
        }
        return -1;
    }

    private boolean inCave(int k, Vec3 p) {
        return CoilRules.inCave(home, k, p.x, p.y, p.z, sea());
    }

    private boolean bodyInCave(int k) {
        Vec3 t = CoilRules.tower(home, k, sea());
        for (int i = 1; i < body.length; i++) {
            if (body[i] != null && inCave(k, body[i]) && Math.hypot(body[i].x - t.x, body[i].z - t.z) < CoilRules.TOWER_RADIUS - 2) return true;
        }
        return false;
    }

    private void setKeystone(ServerLevel level, int k, CoilKeystoneBlock.State want) {
        BlockPos pos = CoilRules.keystone(home, k, sea());
        if (!level.isLoaded(pos)) return;
        BlockState s = level.getBlockState(pos);
        if (s.is(ModBlocks.COIL_KEYSTONE.get()) && s.getValue(CoilKeystoneBlock.STATE) != want) {
            level.setBlock(pos, s.setValue(CoilKeystoneBlock.STATE, want), 3);
        }
    }

    private boolean spent(int k) {
        BlockState s = this.level().getBlockState(CoilRules.keystone(home, k, sea()));
        return s.is(ModBlocks.COIL_KEYSTONE.get()) && s.getValue(CoilKeystoneBlock.STATE) == CoilKeystoneBlock.State.SPENT;
    }

    private void tendKeystones(ServerLevel level) {
        if (this.tickCount % 5 != 0) return;
        for (int k = 0; k < CoilRules.TOWERS; k++) {
            if (!level.isLoaded(CoilRules.keystone(home, k, sea())) || spent(k)) continue;
            setKeystone(level, k, this.getTarget() != null && pinned == 0 && bodyInCave(k) ? CoilKeystoneBlock.State.READY : CoilKeystoneBlock.State.WHOLE);
        }
    }

    /** Fills or empties the cave of a tower. The stones only lie there while the serpent is held under them. */
    private void rubble(ServerLevel level, int k, boolean fill) {
        Vec3 t = CoilRules.tower(home, k, sea());
        int r = (int) CoilRules.TOWER_RADIUS;
        BlockState stone = ModBlocks.COIL_RUBBLE.get().defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(t.x) - r, sea() - CoilRules.CAVE_DOWN - 1, Mth.floor(t.z) - r,
                Mth.floor(t.x) + r, sea() + CoilRules.CAVE_UP + 1, Mth.floor(t.z) + r)) {
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (fill) {
                if (!(s.isAir() || s.is(Blocks.WATER)) || !inCave(k, Vec3.atCenterOf(p))) continue;
                if (Math.hypot(p.getX() + 0.5 - t.x, p.getZ() + 0.5 - t.z) > 7.5 || Math.floorMod(p.getX() * 73 ^ p.getY() * 179 ^ p.getZ() * 283, 10) > 6) continue;
                level.setBlock(p, stone, Block.UPDATE_CLIENTS);
            } else if (s.is(ModBlocks.COIL_RUBBLE.get())) {
                level.setBlock(p, (p.getY() < sea() ? Blocks.WATER : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void crash(ServerLevel level, int k, int n) {
        Vec3 t = CoilRules.tower(home, k, sea());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModNature.LIMESTONE.get().defaultBlockState()), t.x, t.y + 3, t.z, n, 5, 3, 5, 0.3);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, t.x, t.y + 4, t.z, n / 5, 6, 3, 6, 0.03);
        level.playSound(null, t.x, t.y, t.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4F, 0.5F);
        level.playSound(null, t.x, t.y, t.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 4F, 0.4F);
    }

    /** Somebody struck a glowing keystone. True when the cave came down. */
    public boolean keystoneStruck(ServerLevel level, BlockPos pos, Player player) {
        if (pinned > 0 || this.isDeadOrDying() || attackController.phase() == EnemyAttackPhase.TRANSITION) return false;
        for (int k = 0; k < CoilRules.TOWERS; k++) {
            if (!pos.equals(CoilRules.keystone(home, k, sea())) || spent(k) || !bodyInCave(k)) continue;
            setKeystone(level, k, CoilKeystoneBlock.State.SPENT);
            crash(level, k, 260);
            rubble(level, k, true);
            attackController.cancelCurrentAttack();
            this.hurt(this.damageSources().playerAttack(player), this.getMaxHealth() * CoilRules.PIN_HEALTH);
            if (player instanceof ServerPlayer sp) PoiseService.damagePoise(this, PoiseService.maxPoise(this) * CoilRules.PIN_POISE, sp);
            pinned = CoilRules.PIN_TICKS;
            pinnedTower = k;
            this.entityData.set(DATA_PINNED, true);
            level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_HURT, SoundSource.HOSTILE, 5F, 0.45F);
            if (!taught) {
                taught = true;
                tell(level, homeCentre(), arenaRadius(), messageKey("pinned"));
            }
            return true;
        }
        return false;
    }

    private void tickPinned(ServerLevel level) {
        pinned--;
        // the free end thrashes; the body under the stones stays where it is
        speed += (0.03 - speed) * 0.4;
        double a = this.tickCount * 0.45;
        Vec3 side = new Vec3(-heading.z, 0, heading.x);
        lookAt = headCentre().add(heading.scale(6)).add(side.scale(Math.sin(a) * 6)).add(0, Math.cos(a * 0.7) * 4, 0);
        if (this.tickCount % 8 == 0) crumbs(level, pinnedTower);
        if (this.tickCount % 30 == 0) level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3F, 0.8F);
        if (pinned == 0) free(level);
    }

    private void crumbs(ServerLevel level, int k) {
        Vec3 t = CoilRules.tower(home, k, sea());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), t.x, t.y + 3, t.z, 24, 5, 2, 5, 0.1);
        level.sendParticles(ParticleTypes.SPLASH, t.x, t.y, t.z, 30, 7, 0.4, 7, 0.4);
    }

    private void free(ServerLevel level) {
        if (pinnedTower >= 0) {
            rubble(level, pinnedTower, false);
            crash(level, pinnedTower, 120);
        }
        pinned = 0;
        pinnedTower = -1;
        this.entityData.set(DATA_PINNED, false);
        ringUntil = this.tickCount + 30;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void tickBeast(ServerLevel level) {
        if (!cleared) {
            // stones left over from a fight the world was closed on
            cleared = true;
            for (int k = 0; k < CoilRules.TOWERS; k++) rubble(level, k, false);
        }
        tendKeystones(level);
        tickGlobes(level);
        tickWave(level);
        if (bossPhase() >= 3) {
            SeaService.Sea sea = SeaService.of(level);
            if (sea != null) sea.stirredUntil = level.getGameTime() + 100;
        }
        if (pinned > 0) {
            tickPinned(level);
            bossEvent.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0F, 1F));
            return;
        }
        super.tickBeast(level);
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return this.tickCount >= ringUntil && pinned == 0;
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        double up = target.getY() - sea();
        return switch (attack.id()) {
            case "squeeze" -> {
                int k = towerOf(target.position());
                yield k >= 0 && towerStands(k);
            }
            case "tidal_wave" -> up < CoilRules.TOP + 4 && wave < 0;
            default -> true;
        };
    }

    /** Swims its ring: through every cave, the back just breaking the water. */
    @Override
    protected void between(ServerLevel level) {
        if (wasBusy) {
            wasBusy = false;
            ringUntil = this.tickCount + CoilRules.RING_TICKS - 25 * (bossPhase() - 1);
        }
        Vec3 c = homeCentre(), r = this.position().subtract(c).multiply(1, 0, 1);
        int dir = r.x * heading.z - r.z * heading.x >= 0 ? 1 : -1;
        double off = r.length() - CoilRules.RING, a = Math.atan2(r.z, r.x) + dir * Mth.clamp(0.24 - Math.abs(off) * 0.004, 0.06, 0.24);
        double y = waterAt(this.getX(), this.getZ()) - 1.7 - shape.headHeight() * 0.5 + Math.sin(swum * 0.12) * 0.7;
        Vec3 dest = new Vec3(c.x + Math.cos(a) * CoilRules.RING, y, c.z + Math.sin(a) * CoilRules.RING);
        boolean hunting = this.getTarget() != null;
        if (Math.abs(off) > 4) dest = round(dest);
        steer(dest, hunting ? CoilRules.HUNT_SPEED : CoilRules.RING_SPEED, 9, 0.08);
    }

    /** {@code dest}, bent aside where a tower stands in the way. */
    private Vec3 round(Vec3 dest) {
        Vec3 p = this.position(), to = dest.subtract(p).multiply(1, 0, 1);
        double far = to.length();
        if (far < 1 || p.y > sea() + CoilRules.TOP + 2 && dest.y > sea() + CoilRules.TOP + 2) return dest;
        Vec3 n = to.scale(1 / far);
        for (int k = 0; k < CoilRules.TOWERS; k++) {
            Vec3 t = CoilRules.tower(home, k, p.y).subtract(p);
            double along = t.x * n.x + t.z * n.z, side = t.x * -n.z + t.z * n.x, clear = CoilRules.TOWER_RADIUS + 5;
            if (along <= 0 || along > Math.min(far + 4, 34) || Math.abs(side) >= clear) continue;
            Vec3 out = new Vec3(-n.z, 0, n.x).scale(side > 0 ? -1 : 1);
            return p.add(n.scale(along)).add(out.scale(clear - Math.abs(side) + 3)).add(0, dest.y - p.y, 0);
        }
        return dest;
    }

    private void go(Vec3 dest, double top, double deg) {
        double d = dest.distanceTo(this.position());
        steer(round(dest), Mth.clamp(d * 0.14, 0.12, top), deg, 0.2);
    }

    @Override
    protected void act(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t) {
        wasBusy = true;
        LivingEntity target = this.getTarget();
        Vec3 tp = target != null ? target.position() : locked;
        boolean windup = phase == EnemyAttackPhase.WINDUP, strike = phase == EnemyAttackPhase.STRIKE;
        switch (atk.id()) {
            case "strike" -> strike(level, atk, phase, t, tp, target);
            case "brine_spit" -> {
                rear(tp, 24, 10);
                if (target != null) lookAt = target.getEyePosition();
                if (strike && t % 6 == 0 && t / 6 < (bossPhase() >= 2 ? 5 : 3)) spit(level, target, tp);
            }
            case "squeeze" -> squeeze(level, atk, phase, t, tp);
            case "tidal_wave" -> {
                Vec3 c = homeCentre();
                if (!strike && phase != EnemyAttackPhase.RECOVER && phase != EnemyAttackPhase.END_POSE) {
                    go(new Vec3(c.x + 7, sea() + (windup ? 2 : 17), c.z), 1.6, 20);
                } else if (strike) {
                    steer(new Vec3(c.x - 6, sea() - 3, c.z), 1.8, 40, 0.5);
                    if (!landed && this.getY() < sea() + 1) {
                        landed = true;
                        wave = 3;
                        splash(level, new Vec3(this.getX(), sea(), this.getZ()), 9, 3);
                        level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5F, 0.5F);
                    }
                } else between(level);
                wasBusy = true;
            }
            case "breach" -> breach(level, atk, phase, t, tp);
            default -> between(level);
        }
    }

    /** Lifts the head to look over {@code tp} from {@code back} blocks off, on the side it is already on. */
    private void rear(Vec3 tp, double back, double up) {
        Vec3 away = this.position().subtract(tp).multiply(1, 0, 1);
        away = away.lengthSqr() < 1 ? new Vec3(1, 0, 0) : away.normalize();
        go(tp.add(away.scale(back)).add(0, up, 0), 1.9, 18);
    }

    private void strike(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 tp, @Nullable LivingEntity target) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                rear(tp, CoilRules.STRIKE_FROM, 8);
                if (target != null) lookAt = target.getEyePosition();
            }
            case STRIKE -> {
                double left = locked.distanceTo(this.position());
                if (landed || left < 5) {
                    landed = true;
                    steer(locked.add(heading.scale(6)).add(0, 1, 0), 0.12, 6, 0.5);
                } else steer(locked.add(0, 0.5, 0), CoilRules.STRIKE_SPEED, 40, 0.6);
                if (t < 12) for (LivingEntity v : victims(level, mouth(), CoilRules.STRIKE_RADIUS)) land(level, atk, v, 1F, headCentre(), 100, 0.3);
                rock(level, mouth(), 4, 18F);
            }
            default -> {
                // the head lies where it struck: the time to hit back
                steer(this.position().add(heading.scale(4)), 0.04, 3, 0.2);
                if (target != null && t > 25) lookAt = target.getEyePosition();
            }
        }
    }

    private void spit(ServerLevel level, @Nullable LivingEntity target, Vec3 tp) {
        Vec3 lead = target != null ? target.getDeltaMovement().multiply(CoilRules.GLOBE_FLIGHT * 0.7, 0, CoilRules.GLOBE_FLIGHT * 0.7) : Vec3.ZERO;
        double spread = globes.isEmpty() ? 0 : 4;
        Vec3 at = tp.add(lead).add(this.random.nextGaussian() * spread, 0, this.random.nextGaussian() * spread);
        globes.add(new Globe(mouth(), at, this.tickCount + CoilRules.GLOBE_FLIGHT));
        Vec3 m = mouth();
        level.playSound(null, m.x, m.y, m.z, SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 3F, 0.4F);
        level.playSound(null, m.x, m.y, m.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 2F, 0.8F);
    }

    private void tickGlobes(ServerLevel level) {
        globes.removeIf(g -> {
            double k = 1 - (g.landsAt - this.tickCount) / (double) CoilRules.GLOBE_FLIGHT;
            Vec3 p = g.from.lerp(g.at, k).add(0, Math.sin(k * Math.PI) * 9, 0);
            level.sendParticles(ParticleTypes.FALLING_WATER, p.x, p.y, p.z, 26, 0.6, 0.6, 0.6, 0);
            level.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 10, 0.5, 0.5, 0.5, 0.02);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.3, 0.3, 0.3, 0.01);
            if (this.tickCount % 3 == 0) ring(level, g.at.add(0, 0.2, 0), CoilRules.GLOBE_RADIUS, 14);
            if (this.tickCount < g.landsAt) return false;
            splash(level, g.at, CoilRules.GLOBE_RADIUS, 1.4);
            level.playSound(null, g.at.x, g.at.y, g.at.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 2F, 0.6F);
            EnemyAttack atk = EnemyAttackRegistry.get(MOB_KEY, "brine_spit");
            if (atk != null) for (LivingEntity v : victims(level, g.at, CoilRules.GLOBE_RADIUS)) land(level, atk, v, 1F, g.at, 10, 0.25);
            return true;
        });
    }

    private void ring(ServerLevel level, Vec3 c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(ParticleTypes.SPLASH, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 2, 0.1, 0, 0.1, 0);
        }
    }

    /** Once round the tower from the water to the top, then the whole body draws tight. */
    private void squeeze(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 tp) {
        if (phase == EnemyAttackPhase.WINDUP && t <= 1 || tower < 0) tower = Math.max(0, towerOf(tp));
        Vec3 c = CoilRules.tower(home, tower, sea()), r = this.position().subtract(c).multiply(1, 0, 1);
        double here = Math.atan2(r.z, r.x);
        switch (phase) {
            case WINDUP, SIGNAL -> {
                double a = here + orbitDir * 0.5;
                steer(new Vec3(c.x + Math.cos(a) * CoilRules.SQUEEZE_RADIUS, sea() - 2.5, c.z + Math.sin(a) * CoilRules.SQUEEZE_RADIUS), 1.35, 16, 0.2);
                if (t % 6 == 0) warn(level, c);
            }
            case STRIKE -> {
                double k = Math.min(1, t / (double) CoilRules.CLENCH_TICK), a = here + orbitDir * 0.42;
                double y = Mth.lerp(k, sea() - 2.0, sea() + CoilRules.TOP + 1.5);
                if (t < CoilRules.CLENCH_TICK) {
                    steer(new Vec3(c.x + Math.cos(a) * CoilRules.SQUEEZE_RADIUS, y, c.z + Math.sin(a) * CoilRules.SQUEEZE_RADIUS), CoilRules.SQUEEZE_SPEED, 22, 0.4);
                    if (t % 6 == 0) warn(level, c);
                } else {
                    steer(new Vec3(c.x + Math.cos(a) * (CoilRules.SQUEEZE_RADIUS - 2), y, c.z + Math.sin(a) * (CoilRules.SQUEEZE_RADIUS - 2)), 0.25, 14, 0.4);
                }
                if (t == CoilRules.CLENCH_TICK) clench(level, atk, c);
            }
            default -> {
                if (t > 14) between(level);
                wasBusy = true;
            }
        }
    }

    private void warn(ServerLevel level, Vec3 c) {
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModNature.LIMESTONE.get().defaultBlockState()),
                    c.x + Math.cos(a) * 9.5, sea() + CoilRules.TOP + 1.2, c.z + Math.sin(a) * 9.5, 2, 0.3, 0.1, 0.3, 0.05);
        }
        level.playSound(null, c.x, sea() + CoilRules.TOP, c.z, SoundEvents.DEEPSLATE_STEP, SoundSource.HOSTILE, 3F, 0.4F);
    }

    private void clench(ServerLevel level, EnemyAttack atk, Vec3 c) {
        crash(level, tower, 200);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, sea() + CoilRules.TOP + 1, c.z, 10, 6, 0.6, 6, 0);
        Vec3 mid = c.add(0, CoilRules.TOP * 0.5, 0);
        for (LivingEntity v : victims(level, mid, 30)) {
            Vec3 d = v.position().subtract(c);
            if (Math.hypot(d.x, d.z) <= CoilRules.CLENCH_REACH && d.y > -3 && d.y < CoilRules.TOP + 7) land(level, atk, v, 1F, c, 100, 0.7);
        }
        // the cave under this tower is crushed: its keystone is gone for the rest of the fight
        if (towerStands(tower)) setKeystone(level, tower, CoilKeystoneBlock.State.SPENT);
        again = bossPhase() >= 3 && !again;
    }

    private void tickWave(ServerLevel level) {
        if (wave < 0) return;
        wave += CoilRules.WAVE_SPEED;
        Vec3 c = homeCentre();
        int n = (int) (wave * 2.2);
        double fade = 1 - wave / (CoilRules.ARENA_RADIUS * 0.8);
        if (fade <= 0) {
            wave = -1;
            return;
        }
        double high = CoilRules.WAVE_HEIGHT * Math.min(1, fade + 0.35);
        for (int i = 0; i < n; i++) {
            double a = (i + this.random.nextDouble()) * Math.PI * 2 / n, x = c.x + Math.cos(a) * wave, z = c.z + Math.sin(a) * wave;
            level.sendParticles(ParticleTypes.CLOUD, x, sea() + high, z, 1, 0.5, 0.4, 0.5, 0.02);
            level.sendParticles(ParticleTypes.FALLING_WATER, x, sea() + high * 0.5, z, 5, 0.6, high * 0.3, 0.6, 0);
            level.sendParticles(ParticleTypes.SPLASH, x, sea() + high * 0.4, z, 3, 0.6, high * 0.25, 0.6, 0.2);
        }
        if (this.tickCount % 6 == 0) level.playSound(null, c.x + wave * 0.7, sea(), c.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 4F, 0.5F);
        EnemyAttack atk = EnemyAttackRegistry.get(MOB_KEY, "tidal_wave");
        if (atk == null) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || p.getY() > sea() + high || p.getY() < sea() - 8) continue;
            double d = p.position().subtract(c).multiply(1, 0, 1).length();
            if (Math.abs(d - wave) < 2.2) land(level, atk, p, 1F, c, 60, 0.6);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            rock(level, new Vec3(c.x + Math.cos(a) * wave, sea(), c.z + Math.sin(a) * wave), 3, 14F);
        }
    }

    /** Out of the water on one side, over the marked line and down on the other. */
    private void breach(ServerLevel level, EnemyAttack atk, EnemyAttackPhase phase, int t, Vec3 tp) {
        switch (phase) {
            case WINDUP -> {
                Vec3 away = this.position().subtract(tp).multiply(1, 0, 1);
                away = away.lengthSqr() < 1 ? new Vec3(1, 0, 0) : away.normalize();
                Vec3 from = tp.add(away.scale(CoilRules.BREACH_REACH + 2));
                go(new Vec3(from.x, sea() - 9, from.z), 1.7, 18);
            }
            case SIGNAL -> {
                steer(new Vec3(locked.x, sea() - 9, locked.z), 0.4, 20, 0.3);
                markLine(level);
            }
            case STRIKE -> {
                Vec3 flat = locked.subtract(lockedFrom).multiply(1, 0, 1);
                Vec3 n = flat.lengthSqr() < 1 ? heading : flat.normalize();
                double k = Mth.clamp((t + 5) / 44.0, 0, 1.15), s = (k * 2 - 1);
                double top = Math.max(locked.y + 2.5, sea() + 3), arch = Math.max(-0.4, 1 - s * s * s * s);
                Vec3 at = locked.add(n.scale(s * CoilRules.BREACH_REACH));
                steer(new Vec3(at.x, sea() - 7 + (top - sea() + 7) * arch, at.z), 1.95, 34, 0.5);
                if (t < 12) markLine(level);
                for (LivingEntity v : victims(level, headCentre(), CoilRules.BREACH_RADIUS)) land(level, atk, v, 1F, headCentre(), 100, 0.35);
                for (int i = 1; i < 9; i++) {
                    if (body[i].distanceToSqr(bodyOld[i]) < 0.3) continue;
                    for (LivingEntity v : victims(level, body[i], shape.linkHitbox() * 0.5 + 0.4)) land(level, atk, v, 0.7F, headCentre(), 100, 0.3);
                }
                rock(level, headCentre(), 5, 20F);
            }
            default -> {
                between(level);
                wasBusy = true;
            }
        }
    }

    private void markLine(ServerLevel level) {
        Vec3 n = locked.subtract(lockedFrom).multiply(1, 0, 1);
        n = n.lengthSqr() < 1 ? heading : n.normalize();
        if (this.tickCount % 3 != 0) return;
        for (double d = -11; d <= 11; d += 1.4) {
            level.sendParticles(ParticleTypes.SPLASH, locked.x + n.x * d, locked.y + 0.2, locked.z + n.z * d, 5, 1.2, 0, 1.2, 0);
            level.sendParticles(ParticleTypes.CLOUD, locked.x + n.x * d, locked.y + 0.1, locked.z + n.z * d, 1, 1.2, 0, 1.2, 0);
        }
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        super.onAttackPhaseStart(attack, phase);
        if (phase == EnemyAttackPhase.WINDUP) {
            landed = false;
            tower = -1;
        }
        if (phase == EnemyAttackPhase.RECOVER && again && "squeeze".equals(attack.id())) {
            // enraged: straight on to whoever crossed the bridge
            if (this.getTarget() != null && towerOf(this.getTarget().position()) >= 0) attackController.forceNextAttack("squeeze");
            else again = false;
        }
    }

    @Override
    protected void rage(ServerLevel level, int t) {
        go(homeCentre().add(5, 14, 0), 1.3, 16);
        if (this.getTarget() != null) lookAt = this.getTarget().getEyePosition();
        if (t % 12 == 0) splash(level, new Vec3(this.getX(), sea(), this.getZ()), 6, 1.6);
    }

    @Override
    protected void stunned(ServerLevel level) {
        steer(this.position().add(heading.x * 5, this.getY() > sea() + CoilRules.TOP ? 0 : -0.4, heading.z * 5), 0.06, 8, 0.2);
    }

    // ---------------------------------------------------------------- client, reset, saving

    @Override
    protected void clientEffects() {
        if (body[0] == null) return;
        // white water wherever the body breaks the surface
        for (int n = 0; n < 5; n++) {
            int i = this.random.nextInt(body.length);
            Vec3 b = body[i];
            double top = waterAt(b.x, b.z);
            if (Math.abs(b.y - top) > 2.6 || b.distanceToSqr(bodyOld[i]) < 0.02) continue;
            for (int k = 0; k < 3; k++) {
                this.level().addParticle(ParticleTypes.SPLASH, b.x + this.random.nextGaussian() * 2, top + 0.1, b.z + this.random.nextGaussian() * 2, 0, 0.2, 0);
            }
        }
        if (this.isDeadOrDying()) {
            Vec3 b = body[Mth.clamp(shownLinks(0), 0, body.length - 1)];
            for (int n = 0; n < 24; n++) {
                this.level().addParticle(n % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.FALLING_WATER, true, b.x + this.random.nextGaussian() * 2,
                        b.y + this.random.nextGaussian() * 2, b.z + this.random.nextGaussian() * 2, 0, 0.05, 0);
            }
        }
    }

    private void restoreBay() {
        if (!(this.level() instanceof ServerLevel level)) return;
        for (int k = 0; k < CoilRules.TOWERS; k++) {
            rubble(level, k, false);
            setKeystone(level, k, CoilKeystoneBlock.State.WHOLE);
        }
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        super.resetLairFight(heartPos);
        pinned = 0;
        pinnedTower = -1;
        this.entityData.set(DATA_PINNED, false);
        globes.clear();
        wave = -1;
        again = taught = false;
        restoreBay();
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        globes.clear();
        restoreBay();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cleared = false;
    }
}
