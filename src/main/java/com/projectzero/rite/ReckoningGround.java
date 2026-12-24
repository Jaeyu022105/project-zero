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
 * What a skipped Daily Rite brings at the next dawn: a warning, then a ring of ground round the Monarch where Tallybacks come
 * up in three waves for a minute and a half. It changes no block and holds nobody; whoever walks out pays with a larger rite.
 */
final class ReckoningGround {
    enum End { NONE, SURVIVED, CLEARED, LEFT, FELL }

    final UUID id = UUID.randomUUID();
    final UUID owner;
    private int warning = RiteRules.WARNING_SECONDS;
    private int second, outside, wave, risen;
    /** Set by the death itself, since a quick respawn could be over before the next second. */
    boolean fell;
    private @Nullable BlockPos middle;
    private @Nullable ServerLevel level;
    private final List<TallybackEntity> beasts = new ArrayList<>();

    ReckoningGround(ServerPlayer player) { this.owner = player.getUUID(); }

    boolean open() { return middle != null; }
    @Nullable BlockPos middle() { return middle; }
    @Nullable ServerLevel level() { return level; }
    int warning() { return warning; }
    int left() { return RiteRules.RECKONING_SECONDS - second; }
    int outside() { return outside; }
    int wave() { return wave; }
    int foes() { return (int) beasts.stream().filter(b -> b.isAlive() && !b.isRemoved()).count(); }

    /** One second of the warning. True when the ground opens now. */
    boolean warn(ServerPlayer player, boolean fit) {
        if (warning > 0) warning--;
        if (warning > 0 && warning <= 5) player.playNotifySound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT, 1F, 0.6F);
        if (warning > 0 || !fit) return false;
        level = player.serverLevel();
        middle = player.blockPosition();
        level.playSound(null, middle, SoundEvents.WARDEN_EMERGE, SoundSource.AMBIENT, 1.6F, 0.7F);
        dust(level, player.position(), 60, 5);
        return true;
    }

    /** One second of the reckoning itself. */
    End tick(ServerPlayer player) {
        if (level == null || middle == null) return End.NONE;
        if (fell || !player.isAlive()) return End.FELL;
        double out = player.serverLevel() == level ? Mth.length(player.getX() - middle.getX() - 0.5, player.getZ() - middle.getZ() - 0.5) : Double.MAX_VALUE;
        outside = out > RiteRules.RADIUS + 1.5 ? outside + 1 : 0;
        if (outside > RiteRules.LEAVE_SECONDS) return End.LEFT;
        if (wave < RiteRules.WAVE_AT.length && second >= RiteRules.WAVE_AT[wave] && outside == 0) {
            int w = wave++;
            for (int i = 0; i < RiteRules.WAVE_SMALL[w]; i++) rise(player, false);
            for (int i = 0; i < RiteRules.WAVE_GREAT[w]; i++) rise(player, true);
        }
        second++;
        if (second >= RiteRules.RECKONING_SECONDS) return foes() == 0 && risen > 0 ? End.CLEARED : End.SURVIVED;
        return wave == RiteRules.WAVE_AT.length && risen > 0 && foes() == 0 ? End.CLEARED : End.NONE;
    }

    private void rise(ServerPlayer player, boolean great) {
        TallybackEntity beast = DenEntities.TALLYBACK.get().create(level);
        if (beast == null) return;
        int lv = Math.min(LevelingService.get(player).level(), RiteRules.LAST_LEVEL);
        GateRank rank = RiteRules.rankFor(lv);
        if (great) beast.makeGreat();
        MobScaling.apply(beast, rank, lv);
        Vec3 at = place(player, beast);
        if (at == null) return;
        beast.belongTo(id);
        beast.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(player.getZ() - at.z, player.getX() - at.x) * Mth.RAD_TO_DEG) - 90, 0);
        beast.yBodyRot = beast.yHeadRot = beast.getYRot();
        beast.setPersistenceRequired();
        beast.playAction(WaveAnimated.ACT_SPAWN, 22);
        level.addFreshEntity(beast);
        beast.setTarget(player);
        beasts.add(beast);
        risen++;
        dust(level, at, 40, 1.2);
        level.playSound(null, BlockPos.containing(at), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    /** A dry place with a floor and room to stand, inside the ring and near the player; null when there is none. */
    private @Nullable Vec3 place(ServerPlayer player, TallybackEntity beast) {
        RandomSource r = level.random;
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Mth.TWO_PI, near = i < 24 ? RiteRules.SPAWN_NEAR : 2.5, d = near + r.nextDouble() * ((i < 24 ? RiteRules.SPAWN_FAR : 7) - near);
            double x = player.getX() + Math.cos(a) * d, z = player.getZ() + Math.sin(a) * d;
            if (Mth.length(x - middle.getX() - 0.5, z - middle.getZ() - 0.5) > RiteRules.RADIUS - 2) continue;
            for (int y = player.getBlockY() + 4; y > player.getBlockY() - 7; y--) {
                Vec3 at = TallybackEntity.standAt(level, beast, x, y, z);
                if (at != null) return at;
            }
        }
        return null;
    }

    /** The ground lets go: whatever is left sinks away. */
    void close() {
        for (TallybackEntity b : beasts) if (b.isAlive() && !b.isRemoved()) b.sinkAway();
        beasts.clear();
        if (level != null && middle != null) level.playSound(null, middle, SoundEvents.WARDEN_DIG, SoundSource.AMBIENT, 1.4F, 0.8F);
    }

    static void dust(ServerLevel level, Vec3 at, int count, double spread) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.3, at.z);
        var floor = level.getBlockState(under);
        if (!floor.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.2, at.z, count, spread, 0.25, spread, 0.12);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.2, at.z, count / 6, spread, 0.1, spread, 0.01);
    }
}
