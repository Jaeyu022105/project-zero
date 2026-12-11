package com.projectzero.guilds;

import com.projectzero.association.building.AssociationSiteData;
import com.projectzero.waypoints.WaypointRules;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Isolated guild hall chunk-claim logic (§23d).
 * Kept separate from {@link GuildService} so hall claims can move onto §16e land plots later.
 */
public final class GuildHallClaims {
    private GuildHallClaims() {}

    public record HallClaim(
            ResourceLocation dimension,
            int chunkX,
            int chunkZ,
            BlockPos originPos,
            @Nullable BlockPos waypointPos
    ) {
        public HallClaim {
            originPos = originPos.immutable();
            waypointPos = waypointPos == null ? null : waypointPos.immutable();
        }

        public boolean contains(ResourceLocation dim, BlockPos pos) {
            if (!dimension.equals(dim)) return false;
            return (pos.getX() >> 4) == chunkX && (pos.getZ() >> 4) == chunkZ;
        }

        public HallClaim withWaypoint(@Nullable BlockPos wp) {
            return new HallClaim(dimension, chunkX, chunkZ, originPos, wp);
        }
    }

    public record ValidationResult(boolean ok, String reason) {
        public static ValidationResult allow() { return new ValidationResult(true, ""); }
        public static ValidationResult deny(String reason) { return new ValidationResult(false, reason); }
    }

    /**
     * Checks whether {@code pos} in {@code level} may be claimed as a guild hall chunk for {@code guildId}.
     * Rejects non-overworld-like dimensions, Frontier Towns, Association sites, and other guilds' hall claims.
     */
    public static ValidationResult validateClaim(ServerLevel level, BlockPos pos, UUID guildId, GuildSavedData data) {
        if (!WaypointRules.isOverworldLike(level)) {
            return ValidationResult.deny("A guild hall can only be chartered in an open overworld dimension.");
        }
        ChunkPos cp = new ChunkPos(pos);
        BlockPos chunkCenter = cp.getMiddleBlockPosition(pos.getY());

        // Reject Frontier Towns (check radius + 16 block buffer around chunk center).
        TownSavedData towns = TownSavedData.get(level);
        for (TownSavedData.TownRecord town : towns.all()) {
            double maxDist = town.radius() + 16.0;
            if (town.center().distSqr(chunkCenter) <= maxDist * maxDist) {
                return ValidationResult.deny("Cannot charter a guild hall inside " + town.name() + ".");
            }
        }

        // Reject standalone Hunter Association building sites.
        AssociationSiteData sites = AssociationSiteData.get(level);
        for (BlockPos site : sites.sites()) {
            if (site.distSqr(chunkCenter) <= 40.0 * 40.0) {
                return ValidationResult.deny("Cannot charter a guild hall on Hunter's Association grounds.");
            }
        }

        // Reject overlapping guild hall claims.
        ResourceLocation dim = level.dimension().location();
        for (GuildData other : data.allGuilds()) {
            if (other.id().equals(guildId)) continue;
            HallClaim hc = other.hallClaim();
            if (hc != null && hc.dimension().equals(dim) && hc.chunkX() == cp.x && hc.chunkZ() == cp.z) {
                return ValidationResult.deny("This chunk is already chartered by [" + other.tag() + "] " + other.name() + ".");
            }
        }

        return ValidationResult.allow();
    }

    public static @Nullable GuildData findOwnerAt(GuildSavedData data, ResourceLocation dimension, BlockPos pos) {
        for (GuildData g : data.allGuilds()) {
            HallClaim hc = g.hallClaim();
            if (hc != null && hc.contains(dimension, pos)) {
                return g;
            }
        }
        return null;
    }
}
