package com.projectzero.transport;

import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Caught without a ticket (§16f, owner 2026-12-19): slip onto a platform or into a train without a ticket and the
 * station guard stops you, like a border officer at a passport desk. You are held in place, the guard walks up and
 * talks with you over a few lines, then you are walked back to the ticket side of the gate and left facing away
 * from the platform. Server-only: chat, vanilla title/subtitle and position holds, so no new packets.
 */
final class GuardCatchScene {
    private GuardCatchScene() {}

    /** Ticks into the scene at which each guard line is said; the scene ends at {@link #END_TICK}. */
    private static final int[] LINE_TICKS = {0, 45, 100, 160};
    private static final int END_TICK = 215;
    /** After this the guard is placed beside the player if it has not walked up yet. */
    private static final int GUARD_ARRIVE_BY = 35;

    private static final class Scene {
        final ServerLevel level;
        final TrainSavedData.StationRecord station;
        final @Nullable UUID guardId;
        final Vec3 hold;
        final long startTick;
        final boolean modern;
        final boolean repeat;
        int nextLine;
        boolean guardArrived;

        Scene(ServerLevel level, TrainSavedData.StationRecord station, @Nullable TownsfolkEntity guard, Vec3 hold,
              long startTick, boolean modern, boolean repeat) {
            this.level = level;
            this.station = station;
            this.guardId = guard != null ? guard.getUUID() : null;
            this.hold = hold;
            this.startTick = startTick;
            this.modern = modern;
            this.repeat = repeat;
        }
    }

    private static final Map<UUID, Scene> SCENES = new HashMap<>();
    /** How many times each player has been caught this server session (the guard remembers a repeat). */
    private static final Map<UUID, Integer> OFFENCES = new HashMap<>();

    static boolean inScene(ServerPlayer player) {
        return SCENES.containsKey(player.getUUID());
    }

    static void clear() {
        SCENES.clear();
        OFFENCES.clear();
    }

    static void onLogout(ServerPlayer player) {
        SCENES.remove(player.getUUID());
    }

    /** Starts the scene unless one is already running for this player. */
    static void start(ServerPlayer player, ServerLevel level, TrainSavedData.StationRecord station,
                      @Nullable TownsfolkEntity guard, boolean modern) {
        if (station.lot() == null || SCENES.containsKey(player.getUUID())) return;
        if (player.isPassenger()) player.stopRiding();
        int offences = OFFENCES.merge(player.getUUID(), 1, Integer::sum);
        Vec3 hold = player.position();
        if (!player.onGround()) {
            // Caught mid-jump over the barrier: hold them on the floor below, not in the air.
            BlockPos feet = player.blockPosition();
            for (int i = 0; i < 4 && !standable(level, feet); i++) feet = feet.below();
            if (standable(level, feet)) hold = new Vec3(hold.x, feet.getY(), hold.z);
        }
        Scene s = new Scene(level, station, guard, hold, level.getGameTime(), modern, offences > 1);
        SCENES.put(player.getUUID(), s);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, END_TICK + 10, 6, false, false, false));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(4, 50, 8));
        if (guard != null) {
            guard.getNavigation().moveTo(player, 1.25);
            lookAt(player, guard.getEyePosition());
        }
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL,
                0.7F, 0.7F);
    }

    static void tick(ServerLevel level) {
        if (SCENES.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Scene>> it = SCENES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Scene> e = it.next();
            Scene s = e.getValue();
            if (s.level != level) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (player == null || !player.isAlive() || player.level() != level) {
                it.remove();
                continue;
            }
            int t = (int) (now - s.startTick);
            TownsfolkEntity guard = guard(level, s);

            // Hold the player where they were caught.
            if (player.position().distanceToSqr(s.hold) > 0.3 * 0.3 || player.isPassenger()) {
                if (player.isPassenger()) player.stopRiding();
                player.teleportTo(level, s.hold.x, s.hold.y, s.hold.z, player.getYRot(), player.getXRot());
            }

            if (guard != null) {
                guard.getLookControl().setLookAt(player, 30.0F, 30.0F);
                double d2 = guard.distanceToSqr(player);
                if (!s.guardArrived && d2 < 2.6 * 2.6) {
                    s.guardArrived = true;
                    guard.getNavigation().stop();
                    lookAt(player, guard.getEyePosition());
                } else if (!s.guardArrived && t >= GUARD_ARRIVE_BY) {
                    Vec3 beside = besidePlayer(s, player);
                    guard.teleportTo(beside.x, beside.y, beside.z);
                    guard.getNavigation().stop();
                    s.guardArrived = true;
                    lookAt(player, guard.getEyePosition());
                } else if (s.guardArrived && d2 > 4.0 * 4.0) {
                    guard.getNavigation().moveTo(player, 1.1);
                    s.guardArrived = false;
                } else if (s.guardArrived) {
                    guard.getNavigation().stop();
                }
            }

            if (s.nextLine < LINE_TICKS.length && t >= LINE_TICKS[s.nextLine]) {
                say(player, s, guard, lineKey(s, s.nextLine));
                s.nextLine++;
            }

            if (t >= END_TICK) {
                finish(player, level, s, guard);
                it.remove();
            }
        }
    }

    private static String lineKey(Scene s, int i) {
        String base = "dialogue.projectzero.train.caught." + (s.repeat && i == 1 ? "again" : String.valueOf(i));
        return s.modern ? base + "_modern" : base;
    }

    private static void say(ServerPlayer player, Scene s, @Nullable TownsfolkEntity guard, String key) {
        String name = guard != null ? guard.folkName() : "Station Guard";
        Component line = Component.translatable(key, s.station.townName());
        player.sendSystemMessage(Component.literal("[" + name + " — Station Guard] ")
                .withStyle(ChatFormatting.AQUA).append(line.copy().withStyle(ChatFormatting.YELLOW)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal(name + ": ").withStyle(ChatFormatting.AQUA)
                        .append(line.copy().withStyle(ChatFormatting.WHITE))));
    }

    /** Walk the player back to the ticket side of the gate, facing away from the platform. */
    private static void finish(ServerPlayer player, ServerLevel level, Scene s, @Nullable TownsfolkEntity guard) {
        TrainStationLayout.LotGeom g = s.station.lot();
        BlockPos town = TrainStationLayout.gateTownSide(g);
        BlockPos platform = TrainStationLayout.gatePlatformSide(g);
        double dx = town.getX() - platform.getX();
        double dz = town.getZ() - platform.getZ();
        double len = Math.max(1.0E-3, Math.sqrt(dx * dx + dz * dz));
        dx /= len;
        dz /= len;
        BlockPos out = town.offset((int) Math.round(dx * 2), 0, (int) Math.round(dz * 2));
        if (!standable(level, out)) out = town;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.teleportTo(level, out.getX() + 0.5, out.getY(), out.getZ() + 0.5, yaw, 0.0F);
        player.setYHeadRot(yaw);
        say(player, s, guard, s.modern ? "dialogue.projectzero.train.caught.end_modern"
                : "dialogue.projectzero.train.caught.end");
        SystemNotices.system(player, NoticeType.WARNING,
                Component.translatable("notice.projectzero.train.turned_back"));
        if (guard != null) {
            BlockPos post = TrainStationLayout.stationGuardPos(g);
            guard.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1.0);
        }
    }

    private static boolean standable(ServerLevel level, BlockPos feet) {
        return level.isLoaded(feet)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
    }

    /** A spot 1.6 blocks from the player toward the gate's ticket side, at the player's height. */
    private static Vec3 besidePlayer(Scene s, ServerPlayer player) {
        BlockPos town = TrainStationLayout.gateTownSide(s.station.lot());
        Vec3 to = new Vec3(town.getX() + 0.5 - s.hold.x, 0, town.getZ() + 0.5 - s.hold.z);
        if (to.lengthSqr() < 1.0E-4) to = player.getLookAngle().multiply(1, 0, 1);
        to = to.normalize().scale(1.6);
        Vec3 p = s.hold.add(to);
        BlockPos bp = BlockPos.containing(p);
        if (!standable(s.level, bp)) return s.hold.add(to.scale(0.6));
        return p;
    }

    private static @Nullable TownsfolkEntity guard(ServerLevel level, Scene s) {
        if (s.guardId == null) return null;
        return level.getEntity(s.guardId) instanceof TownsfolkEntity t && t.isAlive() ? t : null;
    }

    private static void lookAt(ServerPlayer player, Vec3 target) {
        Vec3 eye = player.getEyePosition();
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), yaw, pitch);
        player.setYHeadRot(yaw);
    }
}
