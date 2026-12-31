package com.projectzero.reach.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.reach.ReachContent;
import com.projectzero.reach.ReachRules;
import com.projectzero.reach.ReachTowers;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The six keepers of the lower floors (§16h). Above: Dawnhart in the orchard, the Stillwader over the drowned city, the
 * Stormwright on the stair. Below: the Cairnback in the ash, the Slagwarden in the foundry, the Gloamgullet in the black
 * water. Each has its own five or six attacks; what they share is the arena and that everyone on the floor conquers it together.
 */
public class FloorKeeperEntity extends DenBossEntity {
    private Vec3 line = Vec3.ZERO;
    private int storm;

    public FloorKeeperEntity(EntityType<? extends Monster> type, Level level, String key) {
        super(type, level, key, 900, switch (key) {
            case "dawnhart", "stillwader", "stormwright" -> BossEvent.BossBarColor.YELLOW;
            default -> BossEvent.BossBarColor.RED;
        });
        switch (key) {
            case "dawnhart" -> {
                addPart("head", 2.4F, 3.0F, 1.25F, 4.6, 5.6);
                addPart("haunch", 3.0F, 4.0F, 1F, -2.4, 1.6);
            }
            case "stillwader" -> {
                addPart("head", 1.8F, 2.0F, 1.3F, 3.0, 8.4);
                addPart("neck", 1.6F, 3.0F, 1.1F, 2.4, 5.6);
                addPart("tail", 2.6F, 2.4F, 0.9F, -2.4, 4.0);
            }
            case "stormwright" -> addPart("head", 1.8F, 1.8F, 1.25F, 0.3, 7.0);
            case "cairnback" -> {
                addPart("head", 3.0F, 2.6F, 1.3F, 5.6, 0.8);
                addPart("rump", 3.8F, 3.4F, 0.7F, -3.4, 0.2);
                addPart("tail", 2.0F, 1.6F, 0.9F, -7.2, 0.8);
            }
            case "slagwarden" -> addPart("door", 2.2F, 2.0F, 1.35F, 1.0, 2.6);
            case "gloamgullet" -> {
                addPart("jaw", 4.4F, 2.8F, 1.0F, 3.4, 0.2);
                addPart("lantern", 1.4F, 1.6F, 1.6F, 3.6, 6.2);
                addPart("rump", 3.0F, 2.6F, 0.9F, -3.2, 0.4);
            }
            default -> { }
        }
    }

    @Override protected void registerGoals() { standardGoals(1.2, 3.6, true); }
    @Override protected boolean leavesBody() { return false; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "antler_gore", "bone_charge", "rush_of_wings" -> "charge";
            case "antler_sweep", "hammer_sweep", "chain_sweep" -> "claw";
            case "tail_sweep" -> "sweep";
            case "hoof_quake", "bone_march", "belly_slam" -> "quake";
            case "beak_lance" -> "thrust";
            case "wing_buffet", "shoulder" -> "shove";
            case "mirror_step" -> "dash";
            case "hammer_fall", "ladle_pour" -> "slam";
            case "bolt_cast" -> "shoot";
            case "furnace_breath", "bone_spit" -> "spit";
            case "tongue_lash", "drag_chain" -> "haul";
            case "swallow", "bone_bite" -> "bite";
            case "call_the_watch", "call_the_deep" -> "call";
            case "bell_toll", "lure_light" -> "cast";
            default -> "invoke";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().startsWith("call_the") || helperCount() < 2;
    }

    private boolean above() { return switch (enemyMobKey()) { case "dawnhart", "stillwader", "stormwright" -> true; default -> false; }; }

    private ParticleOptions spark() {
        return switch (enemyMobKey()) {
            case "dawnhart" -> ParticleTypes.CHERRY_LEAVES;
            case "stillwader" -> ParticleTypes.SPLASH;
            case "stormwright" -> ParticleTypes.ELECTRIC_SPARK;
            case "cairnback" -> ParticleTypes.CAMPFIRE_COSY_SMOKE;
            case "gloamgullet" -> ParticleTypes.SCULK_SOUL;
            default -> ParticleTypes.FLAME;
        };
    }

    /** {@code n} marks round {@code c} at distance {@code r}. */
    private void circle(Vec3 c, double r, int n, double size, int ticks, double damage) {
        double turn = random.nextDouble() * 6.28;
        for (int i = 0; i < n; i++) mark(c.add(Math.cos(turn + i * 6.2832 / n) * r, 0, Math.sin(turn + i * 6.2832 / n) * r), size, ticks, damage, spark(), this::touch, null);
    }

    private void march(double angle, int n, double step, double size, int first, int every, double damage) {
        Vec3 d = facing().yRot((float) angle);
        for (int i = 1; i <= n; i++) mark(position().add(d.scale(2 + i * step)), size, first + i * every, damage, spark(), this::touch, null);
    }

    private void touch(LivingEntity e) {
        switch (enemyMobKey()) {
            case "slagwarden" -> e.igniteForSeconds(4);
            case "stillwader" -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            case "gloamgullet" -> e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
            case "cairnback" -> e.push(0, 0.5, 0);
            default -> { }
        }
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!(level() instanceof ServerLevel sl)) return;
        boolean second = bossPhase() >= 2;
        Vec3 mid = position().add(0, getBbHeight() * 0.55, 0);
        if (phase == EnemyAttackPhase.SIGNAL && t != null && styleFor(id).equals("haul")) {
            line = t.position().add(0, 0.9, 0).subtract(mid).normalize();
            ReachRules.trail(sl, mid, line, 5, ParticleTypes.CRIT);
        }
        if (phase == EnemyAttackPhase.WINDUP && id.equals("mirror_step") && t != null) {
            // Its reflection walks round you: it is where your back was.
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 2, getZ(), 80, 1.4, 1.6, 1.4, 0.2);
            Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(7));
            if (behind.distanceTo(arenaMiddle()) < 24 && level().noCollision(this, getBoundingBox().move(behind.subtract(position())))) teleportTo(behind.x, behind.y, behind.z);
            lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.FEET, t.position());
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            // ---- Dawnhart
            case "hoof_quake" -> {
                GroundRipple.send(sl, position().add(facing().scale(3)), second ? 14 : 10);
                circle(position(), 5, 7, 1.8, 10, 0.9);
                circle(position(), 9.5, 12, 1.8, 20, 0.9);
                if (second) circle(position(), 14, 16, 1.8, 30, 0.9);
            }
            case "petal_fall" -> {
                for (int i = 0; i < (second ? 16 : 10); i++) {
                    Vec3 at = (t == null || i > 3 ? arenaMiddle() : t.position()).add((random.nextDouble() - 0.5) * (i > 3 ? 36 : 7), 0, (random.nextDouble() - 0.5) * (i > 3 ? 36 : 7));
                    mark(at, 2.2, 20 + i * 4, 0.9, spark(), null, p -> sl.sendParticles(ParticleTypes.CHERRY_LEAVES, p.x, p.y + 3, p.z, 40, 1, 1.4, 1, 0));
                }
            }
            case "call_the_watch" -> {
                for (int i = -1; i <= 1; i += 2) callHelper(sl, ReachContent.VIGIL_LION.get(), position().add(facing().yRot(i * 1.2F).scale(6)));
            }
            // ---- Stillwader
            case "bell_toll" -> {
                for (int r = 0; r < (second ? 4 : 3); r++) circle(position(), 4 + r * 4.2, 6 + r * 5, 2.0, 12 + r * 13, 1.0);
                sl.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3F, 0.5F);
            }
            case "still_water" -> storm = second ? 110 : 80;
            // ---- Stormwright
            case "hammer_fall" -> {
                GroundRipple.send(sl, position().add(facing().scale(3.4)), 9);
                for (int k = 0; k < (second ? 5 : 3); k++) march((k - (second ? 2 : 1)) * 0.5, 5, 2.6, 1.6, 4, 4, 0.9);
            }
            case "bolt_cast" -> volley(DenGlobEntity.Kind.STAR, mid.add(facing().scale(2)), second ? 7 : 5, 8F, 0.7, 1.9F);
            case "held_storm" -> {
                // Bolts come down in rows that cross; the squares between them are safe.
                Vec3 m = arenaMiddle();
                boolean turned = random.nextBoolean();
                for (int row = -2; row <= 2; row++) for (int i = -5; i <= 5; i++) {
                    Vec3 at = turned ? m.add(row * 8.4, 0, i * 3.6) : m.add(i * 3.6, 0, row * 8.4);
                    mark(at, 1.8, 24 + (row + 2) * 6, 1.1, spark(), null, ReachRules.bolt(sl));
                    if (second) mark(turned ? m.add(i * 3.6, 0, row * 8.4) : m.add(row * 8.4, 0, i * 3.6), 1.8, 66 + (row + 2) * 6, 1.1, spark(), null, ReachRules.bolt(sl));
                }
            }
            // ---- Cairnback
            case "bone_march" -> {
                GroundRipple.send(sl, position().add(facing().scale(4)), 8);
                for (int k = -1; k <= 1; k++) march(k * 0.42, second ? 9 : 6, 2.4, 1.6, 6, 3, 0.95);
            }
            case "bone_spit" -> volley(DenGlobEntity.Kind.SPEAR, mid.add(facing().scale(5)), second ? 9 : 5, 7F, 0.7, 1.5F);
            case "grave_rise" -> { for (int i = 0; i < 4; i++) if (t != null) mark(t.position().add((random.nextDouble() - 0.5) * 5 * i, 0, (random.nextDouble() - 0.5) * 5 * i), 2.6, 16 + i * 11, 1.0, spark(), this::touch, null); }
            // ---- Slagwarden
            case "ladle_pour" -> { circle(position().add(facing().scale(5)), 0, 1, 3.6, 5, 1.1); march(0, 6, 2.6, 1.9, 8, 4, 0.8); march(0.5, 5, 2.6, 1.7, 10, 4, 0.7); march(-0.5, 5, 2.6, 1.7, 10, 4, 0.7); }
            case "furnace_breath" -> volley(DenGlobEntity.Kind.EMBER, mid.add(facing().scale(2)), second ? 9 : 6, 9F, 0.6, 1.2F);
            case "flue_rain" -> storm = second ? 120 : 80;
            // ---- Gloamgullet
            case "lure_light" -> {
                // Everyone looks at the light, and the light is where the mouth is.
                for (LivingEntity e : foes(position(), 26, 12)) { ReachRules.drag(this, e, 1.7); e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0)); }
                mark(position().add(facing().scale(4)), 5.0, 24, 1.5, spark(), this::touch, null);
            }
            case "belly_slam" -> { GroundRipple.send(sl, position(), 13); circle(position(), 6, 9, 2.2, 8, 0.9); circle(position(), 11, 14, 2.2, 18, 0.9); }
            case "lights_out" -> {
                for (LivingEntity e : foes(position(), 40, 16)) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
                storm = 90;
            }
            case "call_the_deep" -> { for (int i = -1; i <= 1; i += 2) callHelper(sl, ReachContent.ASHLISTENER.get(), position().add(facing().yRot(i * 1.4F).scale(6))); }
            // ---- hooks and tongues
            case "tongue_lash", "drag_chain" -> {
                ReachRules.trail(sl, mid, line, 17, id.equals("drag_chain") ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIMSON_SPORE);
                ReachRules.hook(this, mid, line, 17, 1.5, attackPower(0.5), 2.4);
            }
            default -> { }
        }
    }

    @Override
    protected void fightTick(ServerLevel level) {
        LivingEntity t = getTarget();
        if (storm > 0 && storm-- % 8 == 0 && t != null) {
            // The ground answers under whoever keeps running in one direction.
            Vec3 ahead = t.position().subtract(t.xo, t.yo, t.zo).multiply(1, 0, 1).scale(12);
            if (ahead.lengthSqr() > 25) ahead = ahead.normalize().scale(5);
            mark(t.position().add(ahead), 2.1, 18, 0.95, spark(), this::touch, null);
        }
        if (tickCount % 6 == 0) level.sendParticles(above() ? ParticleTypes.END_ROD : spark(), getX(), getY() + getBbHeight() * 0.6, getZ(), 1, getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.01);
    }

    @Override
    public void resetFight() {
        super.resetFight();
        storm = 0;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl) {
            dismissHelpers(sl);
            ReachTowers.onFell(sl, this);
        }
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected SoundEvent roar() {
        return switch (enemyMobKey()) {
            case "dawnhart" -> SoundEvents.GOAT_SCREAMING_PREPARE_RAM;
            case "stillwader" -> SoundEvents.PHANTOM_DEATH;
            case "stormwright" -> SoundEvents.TRIDENT_THUNDER.value();
            case "slagwarden" -> SoundEvents.BLAZE_DEATH;
            case "gloamgullet" -> SoundEvents.WARDEN_ROAR;
            default -> SoundEvents.RAVAGER_ROAR;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return switch (enemyMobKey()) {
            case "stormwright", "slagwarden" -> SoundEvents.IRON_GOLEM_HURT;
            case "stillwader" -> SoundEvents.PHANTOM_HURT;
            case "dawnhart" -> SoundEvents.HORSE_HURT;
            default -> SoundEvents.RAVAGER_HURT;
        };
    }

    @Override protected SoundEvent getDeathSound() { return above() ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.WARDEN_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
    @Override protected float getSoundVolume() { return 2F; }
}
