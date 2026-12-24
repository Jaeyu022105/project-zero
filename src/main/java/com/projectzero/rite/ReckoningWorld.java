package com.projectzero.rite;

import com.projectzero.ProjectZero;
import com.projectzero.den.DenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The desert behind the Daily Rite (DESIGN-DOCUMENT §24c): endless dunes in a world of their own (data: dimension/reckoning).
 * Each Monarch is put down at the same place every time, in front of an arch that is the way out.
 */
public final class ReckoningWorld {
    private ReckoningWorld() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, ProjectZero.id("reckoning"));
    /** The arch stands this far behind whoever arrives. */
    private static final int ARCH_BEHIND = 7;

    static boolean isIn(ServerPlayer p) { return p.level().dimension().equals(KEY); }

    /** The Monarch's own arrival place: the most level ground near their plot's middle. Loads the ground it looks at. */
    static BlockPos arrival(ServerLevel desert, UUID player) {
        int h = player.hashCode(), n = RiteRules.PLOTS;
        int px = (Math.floorMod(h, n) - n / 2) * RiteRules.PLOT_SIZE, pz = (Math.floorMod(h >>> 16 ^ h * 31, n) - n / 2) * RiteRules.PLOT_SIZE;
        BlockPos best = null;
        int least = Integer.MAX_VALUE;
        for (int x = -16; x <= 16; x += 8) for (int z = -16; z <= 16; z += 8) {
            int mid = height(desert, px + x, pz + z), rough = 0;
            for (int i = -8; i <= 8; i += 4) for (int k = -8; k <= 8; k += 4) rough += Math.abs(height(desert, px + x + i, pz + z + k) - mid);
            if (rough < least) { least = rough; best = new BlockPos(px + x, mid, pz + z); }
        }
        return best;
    }

    /** The ground itself, so that a pillar standing on it does not count. */
    private static int height(ServerLevel l, int x, int z) {
        int y = l.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
        while (y > 8 && !l.getBlockState(new BlockPos(x, y - 1, z)).is(BlockTags.SAND)) y--;
        return y;
    }

    /** The middle of the arch's opening. */
    static Vec3 arch(ServerLevel l, BlockPos arrival) {
        int z = arrival.getZ() + ARCH_BEHIND;
        return new Vec3(arrival.getX() + 0.5, height(l, arrival.getX(), z), z + 0.5);
    }

    /** Two pillars and a lintel of counted stone, five wide and six high, put up once and mended if somebody broke it. */
    static void raiseArch(ServerLevel l, BlockPos arrival) {
        Vec3 at = arch(l, arrival);
        BlockPos m = BlockPos.containing(at);
        BlockState cut = Blocks.CUT_SANDSTONE.defaultBlockState(), tally = DenBlocks.TALLY_STONE.get().defaultBlockState(), carved = Blocks.CHISELED_SANDSTONE.defaultBlockState();
        for (int x = -3; x <= 3; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y <= 6; y++) {
            int ax = Math.abs(x);
            boolean pillar = ax >= 2 && y <= 4 && (z == 0 || ax == 2 || y <= 0), lintel = y == 5 && (z == 0 || ax < 3), crown = y == 6 && z == 0 && ax <= 1, floor = y == -1;
            BlockPos p = m.offset(x, y, z);
            if (pillar || lintel || crown || floor) l.setBlock(p, y == 0 && !floor ? carved : lintel && ax == 0 || pillar && ax == 2 && y % 2 == 1 || crown && ax == 0 ? tally : cut, 3);
            else if (ax < 2 && y <= 4 && !l.getBlockState(p).isAir()) l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        for (int z = 2; z < ARCH_BEHIND; z++) for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) {              // a clear path to it
            BlockPos p = m.offset(x, y, -z);
            if (l.getBlockState(p).is(BlockTags.SAND)) l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    static boolean inArch(ServerPlayer p, Vec3 arch) {
        return Math.abs(p.getZ() - arch.z) < 0.9 && Math.abs(p.getX() - arch.x) < 1.6 && p.getY() > arch.y - 1.5 && p.getY() < arch.y + 5;
    }

    // ---------------------------------------------------------------- there and back

    static void remember(ServerPlayer p, RiteSavedData.Rite r) {
        r.home = p.level().dimension().location().toString();
        r.homeX = p.getX();
        r.homeY = p.getY();
        r.homeZ = p.getZ();
        r.homeYaw = p.getYRot();
    }

    static @Nullable ServerLevel homeLevel(MinecraftServer server, RiteSavedData.Rite r) {
        ResourceLocation id = ResourceLocation.tryParse(r.home);
        return r.home.isEmpty() || id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    static void sendHome(ServerPlayer p, RiteSavedData.Rite r) {
        ServerLevel to = homeLevel(p.server, r);
        p.stopRiding();
        p.fallDistance = 0;
        if (to != null) p.teleportTo(to, r.homeX, r.homeY, r.homeZ, r.homeYaw, 0);
        else {
            ServerLevel world = p.server.overworld();
            BlockPos s = world.getSharedSpawnPos();
            p.teleportTo(world, s.getX() + 0.5, world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX(), s.getZ()), s.getZ() + 0.5, 0, 0);
        }
        r.home = "";
    }
}
