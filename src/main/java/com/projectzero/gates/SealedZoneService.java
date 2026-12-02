package com.projectzero.gates;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.SealedZoneSyncPacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for Sealed Zones (open-world domes, DESIGN-DOCUMENT.md §9).
 * Handles limits, warning shimmer, dome sealing, pushback/teleport containment, and client sync.
 */
public final class SealedZoneService {
    private SealedZoneService() {}

    private static final Map<UUID, Long> PUSH_NOTICE_COOLDOWN = new ConcurrentHashMap<>();

    /**
     * Future hook for civilization centers (§16a) and player claimed land plots (§16e).
     * Returns false until those systems exist.
     */
    public static boolean isProtected(ServerLevel level, BlockPos center, int radius) {
        return false;
    }

    /** Full spawn safety check: protected areas, world spawn buffer, player respawn buffer, and overlap. */
    public static @Nullable String checkPlacementBlocked(ServerLevel level, BlockPos center, int radius, boolean skipRespawns) {
        if (isProtected(level, center, radius)) {
            return "Protected area (civilization center or claimed land plot).";
        }
        BlockPos worldSpawn = level.getSharedSpawnPos();
        if (SealedZoneRules.horizontalDistance(center, worldSpawn.getX() + 0.5, worldSpawn.getZ() + 0.5)
                < radius + SealedZoneRules.PROTECTED_SPAWN_MARGIN) {
            return "Too close to world spawn (needs " + (radius + SealedZoneRules.PROTECTED_SPAWN_MARGIN) + " blocks clearance).";
        }
        if (!skipRespawns) {
            for (ServerPlayer p : level.players()) {
                BlockPos respawn = p.getRespawnPosition();
                if (respawn != null && level.dimension().equals(p.getRespawnDimension())) {
                    if (SealedZoneRules.horizontalDistance(center, respawn.getX() + 0.5, respawn.getZ() + 0.5)
                            < radius + SealedZoneRules.PROTECTED_SPAWN_MARGIN) {
                        return "Too close to a player's respawn point.";
                    }
                }
            }
        }
        for (SealedZoneSavedData.SealedZone existing : SealedZoneSavedData.get(level).zones()) {
            double dist = SealedZoneRules.horizontalDistance(center, existing.center.getX() + 0.5, existing.center.getZ() + 0.5);
            if (dist < radius + existing.radius + 16) {
                return "Overlaps an existing Sealed Zone.";
            }
        }
        return null;
    }

    /** Starts a Sealed Zone in WARNING state at {@code center}. Returns null if blocked. */
    public static @Nullable SealedZoneSavedData.SealedZone startZone(
            ServerLevel level, BlockPos center, GateRank rank, boolean fromCommand) {
        if (!fromCommand && !SealedZoneRules.isEnabled(level)) return null;
        int radius = SealedZoneRules.radiusFor(rank);
        String blocked = checkPlacementBlocked(level, center, radius, fromCommand);
        if (blocked != null) return null;

        SealedZoneSavedData data = SealedZoneSavedData.get(level);
        int themeSeed = level.getRandom().nextInt(100_000);
        SealedZoneSavedData.SealedZone zone = new SealedZoneSavedData.SealedZone(
                UUID.randomUUID(), center, radius, rank, themeSeed,
                SealedZoneSavedData.State.WARNING, level.getGameTime());
        data.put(zone);

        Component body = Component.literal("A ")
                .withStyle(ChatFormatting.WHITE)
                .append(Component.literal(rank.name() + "-Rank Sealed Zone").withStyle(rank.chatColor(), ChatFormatting.BOLD))
                .append(Component.literal(" is closing in " + (SealedZoneRules.WARNING_TICKS / 20) + "s! Leave the dome now or be trapped inside.")
                        .withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : level.players()) {
            if (SealedZoneRules.horizontalDistance(center, p.getX(), p.getZ()) <= radius + SealedZoneRules.WARNING_NOTIFY_MARGIN) {
                SystemNotices.system(p, NoticeType.WARNING, Component.literal("SEALED ZONE WARNING"), body, body);
                p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 0.8F, 0.65F);
            }
        }
        syncDimension(level);
        return zone;
    }

    /** True if {@code player} is currently trapped inside any SEALED zone in their current dimension. */
    public static boolean isTrappedInSealedZone(ServerPlayer player) {
        return trappedZoneOf(player) != null;
    }

    public static @Nullable SealedZoneSavedData.SealedZone trappedZoneOf(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (SealedZoneSavedData.SealedZone z : SealedZoneSavedData.get(level).zones()) {
            if (z.state == SealedZoneSavedData.State.SEALED && z.playersInside.contains(player.getUUID())) {
                return z;
            }
        }
        return null;
    }

    public static @Nullable SealedZoneSavedData.SealedZone nearestZone(ServerLevel level, BlockPos pos) {
        SealedZoneSavedData.SealedZone best = null;
        double bestDist = Double.MAX_VALUE;
        for (SealedZoneSavedData.SealedZone z : SealedZoneSavedData.get(level).zones()) {
            double d = SealedZoneRules.horizontalDistance(z.center, pos.getX() + 0.5, pos.getZ() + 0.5);
            if (d < bestDist) {
                bestDist = d;
                best = z;
            }
        }
        return best;
    }

    /** Aborts a zone immediately, lifts the dome, and restores any corrupted land. */
    public static boolean abortZone(ServerLevel level, SealedZoneSavedData.SealedZone zone) {
        CorruptionService.clearImmediate(level, zone.center);
        SealedZoneSavedData.get(level).remove(zone.id);
        syncDimension(level);
        return true;
    }

    /** Clears a zone as if its boss died (Task 5 will add full clear rewards, bonus chest, and 45s outer-ring heal). */
    public static boolean clearZone(ServerLevel level, SealedZoneSavedData.SealedZone zone, @Nullable ServerPlayer killer) {
        zone.state = SealedZoneSavedData.State.CLEARED;
        zone.playersInside.clear();
        CorruptionService.startRecede(level, zone.center);
        SealedZoneSavedData.get(level).remove(zone.id);
        syncDimension(level);

        Component title = Component.literal("SEALED ZONE CLEARED").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        Component body = Component.literal("The " + zone.rank.name() + "-Rank dome has lifted.").withStyle(ChatFormatting.WHITE);
        for (ServerPlayer p : level.players()) {
            if (SealedZoneRules.horizontalDistance(zone.center, p.getX(), p.getZ()) <= zone.radius + 64) {
                p.connection.send(new ClientboundSetTitleTextPacket(title));
                p.connection.send(new ClientboundSetSubtitleTextPacket(body));
                SystemNotices.system(p, NoticeType.GATE, Component.literal("ZONE CLEARED"), body, body);
            }
        }
        return true;
    }

    public static void onPlayerDeath(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SealedZoneSavedData data = SealedZoneSavedData.get(level);
        boolean changed = false;
        for (SealedZoneSavedData.SealedZone z : data.zones()) {
            if (z.playersInside.remove(player.getUUID())) changed = true;
        }
        if (changed) data.setDirty();
    }

    public static void tickServerLevel(ServerLevel level) {
        SealedZoneSavedData data = SealedZoneSavedData.get(level);
        if (data.zones().isEmpty()) return;

        long now = level.getGameTime();
        boolean dirty = false;
        boolean needSync = false;

        for (SealedZoneSavedData.SealedZone z : new ArrayList<>(data.zones())) {
            if (z.state == SealedZoneSavedData.State.WARNING) {
                if (now % 5L == 0L) {
                    emitWarningShimmer(level, z);
                }
                if (now >= z.stateStartTick + SealedZoneRules.WARNING_TICKS) {
                    z.state = SealedZoneSavedData.State.SEALED;
                    z.stateStartTick = now;
                    z.nextWaveTick = now + 40L;
                    for (ServerPlayer p : level.players()) {
                        if (!p.isSpectator() && SealedZoneRules.isInsideDome(z.center, z.radius, p.getX(), p.getY(), p.getZ())) {
                            z.playersInside.add(p.getUUID());
                        }
                        if (SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ()) <= z.radius + SealedZoneRules.WARNING_NOTIFY_MARGIN) {
                            p.connection.send(new ClientboundSetTitleTextPacket(
                                    Component.literal("SEALED ZONE").withStyle(z.rank.chatColor(), ChatFormatting.BOLD)));
                            p.connection.send(new ClientboundSetSubtitleTextPacket(
                                    Component.literal("The dome has closed — slay the boss to escape").withStyle(ChatFormatting.GRAY)));
                            p.level().playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 0.9F, 0.7F);
                        }
                    }
                    dirty = true;
                    needSync = true;
                }
            } else if (z.state == SealedZoneSavedData.State.SEALED) {
                for (ServerPlayer p : level.players()) {
                    if (!p.isAlive() || p.isSpectator()) continue;
                    boolean inside = SealedZoneRules.isInsideDome(z.center, z.radius, p.getX(), p.getY(), p.getZ());
                    if (inside) {
                        if (z.playersInside.add(p.getUUID())) {
                            dirty = true;
                            SystemNotices.system(p, NoticeType.WARNING, Component.literal("SEALED ZONE"),
                                    Component.literal("You crossed into a Sealed Zone. The dome will not let you leave.").withStyle(ChatFormatting.WHITE), null);
                        }
                    } else if (z.playersInside.contains(p.getUUID())) {
                        pushPlayerInside(level, z, p, now);
                    }
                }
            }
        }

        if (dirty) data.setDirty();
        if (needSync) syncDimension(level);
    }

    private static void emitWarningShimmer(ServerLevel level, SealedZoneSavedData.SealedZone z) {
        // Only emit along the edge near loaded chunks where a player is nearby.
        for (ServerPlayer p : level.players()) {
            double dist = SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ());
            if (Math.abs(dist - z.radius) > 48.0) continue;
            double baseAngle = Math.atan2(p.getZ() - (z.center.getZ() + 0.5), p.getX() - (z.center.getX() + 0.5));
            for (int k = -4; k <= 4; k++) {
                double a = baseAngle + k * 0.08;
                double x = z.center.getX() + 0.5 + Math.cos(a) * z.radius;
                double zc = z.center.getZ() + 0.5 + Math.sin(a) * z.radius;
                BlockPos col = BlockPos.containing(x, p.getY(), zc);
                if (!level.isLoaded(col)) continue;
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, p.getY() + 1.5, zc, 3, 0.15, 2.0, 0.15, 0.02);
            }
        }
    }

    private static void pushPlayerInside(ServerLevel level, SealedZoneSavedData.SealedZone z, ServerPlayer p, long now) {
        double cx = z.center.getX() + 0.5;
        double cz = z.center.getZ() + 0.5;
        double dx = p.getX() - cx;
        double dz = p.getZ() - cz;
        double dy = Math.max(0.0, p.getY() - z.center.getY());
        double dist3d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double horizDist = Math.sqrt(dx * dx + dz * dz);

        double targetR = Math.max(2.0, z.radius - 1.75);
        Vec3 inward;
        double clampedX, clampedY, clampedZ;

        if (p.getY() <= z.center.getY()) {
            double len = Math.max(1.0E-4, horizDist);
            inward = new Vec3(-dx / len, 0.15, -dz / len);
            clampedX = cx + (dx / len) * targetR;
            clampedY = p.getY();
            clampedZ = cz + (dz / len) * targetR;
        } else {
            double len = Math.max(1.0E-4, dist3d);
            inward = new Vec3(-dx / len, -dy / len, -dz / len);
            clampedX = cx + (dx / len) * targetR;
            clampedY = z.center.getY() + (dy / len) * targetR;
            clampedZ = cz + (dz / len) * targetR;
        }

        // Apply inward pushback velocity + teleport fallback if more than 1 block past the wall.
        p.setDeltaMovement(inward.scale(0.65));
        p.hurtMarked = true;
        double overshoot = (p.getY() <= z.center.getY() ? horizDist : dist3d) - z.radius;
        if (overshoot > 0.75) {
            p.teleportTo(level, clampedX, clampedY, clampedZ, p.getYRot(), p.getXRot());
        }

        Long lastNotice = PUSH_NOTICE_COOLDOWN.get(p.getUUID());
        if (lastNotice == null || now - lastNotice >= 40L) {
            PUSH_NOTICE_COOLDOWN.put(p.getUUID(), now);
            p.displayClientMessage(Component.literal("The Sealed Zone dome bars your exit.").withStyle(ChatFormatting.RED), true);
            level.playSound(null, p.blockPosition(), SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.6F, 0.65F);
        }
    }

    public static void syncPlayer(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, buildSyncPacket(player.serverLevel()));
    }

    public static void syncDimension(ServerLevel level) {
        SealedZoneSyncPacket packet = buildSyncPacket(level);
        for (ServerPlayer p : level.players()) {
            ModNetwork.sendToPlayer(p, packet);
        }
    }

    private static SealedZoneSyncPacket buildSyncPacket(ServerLevel level) {
        List<SealedZoneSyncPacket.ZoneView> list = new ArrayList<>();
        for (SealedZoneSavedData.SealedZone z : SealedZoneSavedData.get(level).zones()) {
            list.add(new SealedZoneSyncPacket.ZoneView(z.id, z.center, z.radius, z.rank, z.state.ordinal()));
        }
        return new SealedZoneSyncPacket(list);
    }

    public static void clearServerCaches() {
        PUSH_NOTICE_COOLDOWN.clear();
    }
}
