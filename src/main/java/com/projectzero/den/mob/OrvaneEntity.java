package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenRules;
import com.projectzero.den.block.DrawnWallBlock;
import com.projectzero.gates.GateService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Orvane, the Last Draftsman (C to A rank, the Drafted Halls). He measures the floor before he strikes it: chalk lines
 * and circles that go off a moment after they are drawn, and walls that stand only as long as he remembers them. From
 * half health he redraws the room itself, and part of the floor turns into spike traps.
 */
public class OrvaneEntity extends DenBossEntity {
    public static final String MOB_KEY = "orvane";

    public OrvaneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 220, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.ORVANE_HEALTH, DenRules.ORVANE_ATTACK, DenRules.ORVANE_SPEED, DenRules.ORVANE_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 4.2, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "plotted_points" -> "invoke";
            case "compass_sweep" -> "sweep";
            case "ruler_fall" -> "slam";
            case "raise_walls", "redraft" -> "call";
            case "drawn_circle" -> "draw";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("plotted_points") || !shooting();
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "straight_line" -> {
                Vec3 dir = flatTo(t);
                int lines = bossPhase() >= 2 ? 3 : 1;
                for (int l = 0; l < lines; l++) {
                    Vec3 d = dir.yRot((l - (lines - 1) * 0.5F) * 0.42F);
                    for (int i = 1; i <= 9; i++) mark(position().add(d.scale(i * 2.4)), 1.4, 13 + i, 1.0, ParticleTypes.ELECTRIC_SPARK, null, null);
                }
            }
            case "drawn_circle" -> {
                // First the rim, then the middle: stay in, then get out.
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI * 2 / 9;
                    mark(t.position().add(Math.cos(a) * 4.4, 0, Math.sin(a) * 4.4), 1.6, 20, 1.0, ParticleTypes.ELECTRIC_SPARK, null, null);
                }
                mark(t.position(), 2.8, 40, 1.3, ParticleTypes.ELECTRIC_SPARK, null, null);
            }
            case "raise_walls" -> pen(sl, t);
            case "redraft" -> {
                // Every other row of the room, then the rows between.
                Vec3 along = flatTo(t), side = along.yRot(Mth.HALF_PI);
                for (int row = -4; row <= 4; row++) for (int i = -4; i <= 4; i++) {
                    mark(t.position().add(side.scale(row * 3.2)).add(along.scale(i * 3.0)), 1.45, Math.floorMod(row, 2) == 0 ? 24 : 46, 1.0,
                            ParticleTypes.ELECTRIC_SPARK, null, null);
                }
            }
            case "plotted_points" -> plottedPoints(t);
            default -> { }
        }
    }

    /** Points of a grid, plotted row by row: first every other point, then the ones between. Each row bursts as the later ones land. */
    private void plottedPoints(LivingEntity t) {
        Vec3 along = flatTo(t), side = along.yRot(Mth.HALF_PI);
        for (int pass = 0; pass < (bossPhase() >= 2 ? 2 : 1); pass++) for (int row = -2; row <= 2; row++) for (int i = -2; i <= 2; i++) {
            if (Math.floorMod(row + i, 2) != pass) continue;
            Vec3 at = t.position().add(along.scale(row * 3.1)).add(side.scale(i * 3.1));
            shot(pass * 48 + (row + 2) * 6, Mth.atan2(side.z, side.x) + (i > 0 ? 0 : Math.PI) + row * 0.36 + i * 0.13, at, GlyphShardEntity.Kind.CHALK, 26);
        }
    }

    private Vec3 flatTo(LivingEntity t) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? facing() : d.normalize();
    }

    /** Draws three walls round the target, open on Orvane's side. */
    private void pen(ServerLevel level, LivingEntity t) {
        Vec3 dir = flatTo(t), side = dir.yRot(Mth.HALF_PI);
        BlockPos foot = t.blockPosition();
        for (int i = -4; i <= 4; i++) for (int y = 0; y < 3; y++) {
            draw(level, foot.getY() + y, t.position().add(dir.scale(3.5)).add(side.scale(i)));
            draw(level, foot.getY() + y, t.position().add(side.scale(4)).add(dir.scale(i * 0.8)));
            draw(level, foot.getY() + y, t.position().add(side.scale(-4)).add(dir.scale(i * 0.8)));
        }
        level.playSound(null, foot, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    private static void draw(ServerLevel level, int y, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, y, at.z);
        if (level.getBlockState(p).isAir() && level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) DrawnWallBlock.draw(level, p, DenRules.DRAWN_WALL_TICKS);
    }

    /** The room is redrawn: spike plates where there was plain floor. Only inside a gate, never in somebody's town. */
    @Override
    protected void onPhaseTwo(ServerLevel level) {
        puff(ParticleTypes.ELECTRIC_SPARK, 80, 3.0);
        if (!level.dimension().equals(GateService.DUNGEON)) return;
        for (int i = 0, made = 0; i < 200 && made < DenRules.REDRAWN_TRAPS; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 13;
            BlockPos p = BlockPos.containing(getX() + Math.cos(a) * r, getY() - 0.5, getZ() + Math.sin(a) * r);
            BlockState s = level.getBlockState(p);
            if (!s.is(DenBlocks.DRAFT_TILE.get()) && !s.is(DenBlocks.CHALK_TILE.get()) || !level.getBlockState(p.above()).isAir()) continue;
            level.setBlock(p, DenBlocks.SPIKE_TRAP.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.02);
            made++;
        }
    }

    @Override protected SoundEvent roar() { return SoundEvents.EVOKER_PREPARE_ATTACK; }
    @Override public String debugLabel() { return "Orvane"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ILLUSIONER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DEEPSLATE_BRICKS_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ILLUSIONER_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
