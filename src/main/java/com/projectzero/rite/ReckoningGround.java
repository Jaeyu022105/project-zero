package com.projectzero.rite;

import com.projectzero.den.DenEntities;
import com.projectzero.den.mob.TallybackEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.leveling.LevelingService;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What a skipped Daily Rite brings at the next dawn: a warning, then the System takes the Monarch to an endless desert
 * ({@link ReckoningWorld}) where Tallybacks come up in three waves for a minute and a half. An arch behind them leads out.
 */
final class ReckoningGround {
    enum End { NONE, SURVIVED, CLEARED, LEFT, FELL }

    final UUID id = UUID.randomUUID();
    private int warning = RiteRules.WARNING_SECONDS;
    private int second, wave, risen;
    /** Set by the death itself, since a quick respawn could be over before the next second. */
    boolean fell;
    /** Seconds until the way home once it is over, or -1 while it still runs. */
    private int after = -1;
    private @Nullable BlockPos arrival;
    private @Nullable Vec3 arch;
    private @Nullable ServerLevel level;
    private final List<TallybackEntity> beasts = new ArrayList<>();

    boolean open() { return level != null; }
    boolean over() { return after >= 0; }
    /** True for the last second before the way home. */
    boolean homeNow() { return after-- == 0; }
    int warning() { return warning; }
    int left() { return RiteRules.RECKONING_SECONDS - second; }
    int foes() { return (int) beasts.stream().filter(b -> b.isAlive() && !b.isRemoved()).count(); }

    /** One second of the warning. True when the desert takes them now. */
    boolean warn(ServerPlayer player, boolean fit) {
        if (warning > 0) warning--;
        ServerLevel desert = player.server.getLevel(ReckoningWorld.KEY);
        if (desert == null) return false;
        if (warning == 8) arrival = ReckoningWorld.arrival(desert, player.getUUID());        // the ground is made before it is needed
        if (warning > 0 && warning <= 5) player.playNotifySound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT, 1F, 0.6F);
        if (warning > 0 && warning <= 4) dust(player.serverLevel(), player.position(), 30, 1.2);
        return warning == 0 && fit;
    }

    void take(ServerPlayer player, RiteSavedData.Rite rite) {
        level = player.server.getLevel(ReckoningWorld.KEY);
        if (level == null) return;
        if (arrival == null) arrival = ReckoningWorld.arrival(level, player.getUUID());
        ReckoningWorld.raiseArch(level, arrival);
        arch = ReckoningWorld.arch(level, arrival);
        ReckoningWorld.remember(player, rite);
        player.stopRiding();
        player.fallDistance = 0;
        dust(player.serverLevel(), player.position(), 60, 1);
        player.teleportTo(level, arrival.getX() + 0.5, arrival.getY() + 0.1, arrival.getZ() + 0.5, 180, 0);
        level.playSound(null, arrival, SoundEvents.WARDEN_EMERGE, SoundSource.AMBIENT, 1.6F, 0.7F);
    }

    /** One second of the reckoning itself. */
    End tick(ServerPlayer player) {
        if (level == null || arch == null) return End.NONE;
        if (fell || !player.isAlive()) return End.FELL;
        if (player.serverLevel() != level) return End.LEFT;
        if (wave < RiteRules.WAVE_AT.length && second >= RiteRules.WAVE_AT[wave]) {
            int w = wave++;
            for (int i = 0; i < RiteRules.WAVE_SMALL[w]; i++) rise(player, false);
            for (int i = 0; i < RiteRules.WAVE_GREAT[w]; i++) rise(player, true);
        }
        for (TallybackEntity b : beasts) if (b.isAlive() && !b.isRemoved() && b.distanceTo(player) > RiteRules.LEFT_BEHIND) comeUp(b, player);
        second++;
        if (second >= RiteRules.RECKONING_SECONDS) return foes() == 0 && risen > 0 ? End.CLEARED : End.SURVIVED;
        return wave == RiteRules.WAVE_AT.length && risen > 0 && foes() == 0 ? End.CLEARED : End.NONE;
    }

    /** Every tick: light in the arch, and whether somebody steps into it. */
    boolean walksOut(ServerPlayer player) {
        if (level == null || arch == null || over() || player.serverLevel() != level) return false;
        if (level.getGameTime() % 3 == 0) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, arch.x, arch.y + 1.8, arch.z, 5, 0.75, 1.3, 0.08, 0.004);
        return player.isAlive() && ReckoningWorld.inArch(player, arch);
    }

    private void rise(ServerPlayer player, boolean great) {
        TallybackEntity beast = DenEntities.TALLYBACK.get().create(level);
        if (beast == null) return;
        int lv = Math.min(LevelingService.get(player).level(), RiteRules.LAST_LEVEL);
        GateRank rank = RiteRules.rankFor(lv);
        if (great) beast.makeGreat();
        MobScaling.apply(beast, rank, lv);
        beast.belongTo(id);
        beast.setPersistenceRequired();
        if (!comeUp(beast, player)) return;
        level.addFreshEntity(beast);
        beast.setTarget(player);
        beasts.add(beast);
        risen++;
    }

    /** Breaks out of the sand somewhere near the player. */
    private boolean comeUp(TallybackEntity beast, ServerPlayer player) {
        Vec3 at = place(player, beast);
        if (at == null) return false;
        beast.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(player.getZ() - at.z, player.getX() - at.x) * Mth.RAD_TO_DEG) - 90, 0);
        beast.yBodyRot = beast.yHeadRot = beast.getYRot();
        beast.playAction(WaveAnimated.ACT_SPAWN, 22);
        dust(level, at, 40, 1.2);
        level.playSound(null, BlockPos.containing(at), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
        return true;
    }

    /** A dry place with a floor and room to stand, near the player; null when there is none. */
    private @Nullable Vec3 place(ServerPlayer player, TallybackEntity beast) {
        RandomSource r = level.random;
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Mth.TWO_PI, near = i < 24 ? RiteRules.SPAWN_NEAR : 2.5, d = near + r.nextDouble() * ((i < 24 ? RiteRules.SPAWN_FAR : 7) - near);
            double x = player.getX() + Math.cos(a) * d, z = player.getZ() + Math.sin(a) * d;
            for (int y = player.getBlockY() + 7; y > player.getBlockY() - 9; y--) {
                Vec3 at = TallybackEntity.standAt(level, beast, x, y, z);
                if (at != null) return at;
            }
        }
        return null;
    }

    /** Whatever is left sinks away; {@code linger} leaves the player there to see it. */
    void close(boolean linger) {
        for (TallybackEntity b : beasts) if (b.isAlive() && !b.isRemoved()) b.sinkAway();
        beasts.clear();
        after = linger ? RiteRules.AFTER_SECONDS : 0;
        if (level != null && arrival != null) level.playSound(null, arrival, SoundEvents.WARDEN_DIG, SoundSource.AMBIENT, 1.4F, 0.8F);
    }

    static void dust(ServerLevel level, Vec3 at, int count, double spread) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.3, at.z);
        var floor = level.getBlockState(under);
        if (!floor.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.2, at.z, count, spread, 0.25, spread, 0.12);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.2, at.z, count / 6, spread, 0.1, spread, 0.01);
    }
}
