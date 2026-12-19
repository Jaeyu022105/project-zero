package com.projectzero.instance;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.towers.TowerBuilder;
import com.projectzero.towers.TowerDefinition;
import com.projectzero.towers.TowerRegistry;
import com.projectzero.towers.TowerRules;
import com.projectzero.towers.TowerSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * Debug command {@code /pz instance audit} that scans the instance or floor tower the player is in
 * and reports any air or breakable block touching the outside (void side) of the unbreakable skin,
 * with exact coordinates.
 */
public final class InstanceAuditCommand {
    private InstanceAuditCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("instance")
                        .then(Commands.literal("audit")
                                .executes(ctx -> runAudit(ctx.getSource())))));
    }

    private static int runAudit(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();

        if (InstanceProtectionService.isInstanceDimension(level.dimension())) {
            InstanceSavedData.InstanceBounds bounds = InstanceProtectionService.resolveBounds(
                    level, player.getX(), player.getY(), player.getZ(), player);
            if (bounds == null) {
                source.sendFailure(Component.literal("No instance bounds found at your position in "
                        + level.dimension().location()));
                return 0;
            }
            return auditVoidDimensionInstance(source, level, player.blockPosition(), bounds);
        }

        // Overworld check: audit a nearby Floor Tower (e.g. Thornkeep) if standing inside/near one.
        TowerSavedData towerData = TowerSavedData.get(level);
        TowerSavedData.TowerInstance nearestTower = null;
        for (TowerSavedData.TowerInstance inst : towerData.instances()) {
            TowerDefinition def = TowerRegistry.get(inst.towerId);
            if (def == null) continue;
            int maxR = def.outerRadius() + TowerRules.STAIRWELL_DEPTH + 12;
            double dx = player.getX() - inst.origin.getX();
            double dz = player.getZ() - inst.origin.getZ();
            if (dx * dx + dz * dz <= maxR * maxR) {
                nearestTower = inst;
                break;
            }
        }
        if (nearestTower != null) {
            return auditTower(source, level, nearestTower);
        }

        source.sendFailure(Component.literal(
                "Stand inside an instance dimension (dungeon, red_gate, library) or inside Thornkeep to run /pz instance audit."));
        return 0;
    }

    /**
     * Audits a void-dimension instance by padding its bounding box by 1 block, flood-filling the
     * outside (void) air from the padded border, and verifying:
     * <ol>
     *     <li>No air or fluid path connects the interior to the outside void.</li>
     *     <li>Every non-air block adjacent to the outside void is unbreakable skin ({@code destroySpeed < 0}).</li>
     *     <li>No diggable path (through air + breakable blocks) from inside reaches the outside void.</li>
     * </ol>
     */
    private static int auditVoidDimensionInstance(CommandSourceStack source, ServerLevel level,
                                                  BlockPos startPos, InstanceSavedData.InstanceBounds bounds) {
        long startNs = System.nanoTime();
        int x0 = bounds.minX() - 1;
        int y0 = Math.max(level.getMinBuildHeight(), bounds.minY() - 1);
        int z0 = bounds.minZ() - 1;
        int x1 = bounds.maxX() + 1;
        int y1 = Math.min(level.getMaxBuildHeight() - 1, bounds.maxY() + 1);
        int z1 = bounds.maxZ() + 1;

        int sx = x1 - x0 + 1;
        int sy = y1 - y0 + 1;
        int sz = z1 - z0 + 1;
        long total = (long) sx * sy * sz;

        // Large open-air Red Worlds exceed 16M full-volume cells; audit their perimeter wall, floor, and ceiling directly.
        if (bounds.circular() && total > InstanceRules.AUDIT_MAX_VOLUME_CELLS) {
            return auditCircularWorldSkin(source, level, bounds, startNs);
        }
        if (total > InstanceRules.AUDIT_MAX_VOLUME_CELLS) {
            source.sendFailure(Component.literal("Instance volume too large for full 3D BFS (" + total + " cells)."));
            return 0;
        }

        int n = (int) total;
        BitSet outsideAir = new BitSet(n);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        // Seed outside-void BFS from all 6 outer faces of the padded box where cells are air/void.
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                for (int y = 0; y < sy; y++) {
                    boolean border = x == 0 || x == sx - 1 || y == 0 || y == sy - 1 || z == 0 || z == sz - 1;
                    if (!border) continue;
                    m.set(x0 + x, y0 + y, z0 + z);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir() || !st.getFluidState().isEmpty()) {
                        int idx = idx(x, y, z, sy, sz);
                        if (!outsideAir.get(idx)) {
                            outsideAir.set(idx);
                            queue.add(idx);
                        }
                    }
                }
            }
        }

        int[] dxArr = {1, -1, 0, 0, 0, 0};
        int[] dyArr = {0, 0, 1, -1, 0, 0};
        int[] dzArr = {0, 0, 0, 0, 1, -1};

        while (!queue.isEmpty()) {
            int cur = queue.poll();
            int y = cur % sy;
            int tmp = cur / sy;
            int z = tmp % sz;
            int x = tmp / sz;
            for (int d = 0; d < 6; d++) {
                int nx = x + dxArr[d], ny = y + dyArr[d], nz = z + dzArr[d];
                if (nx < 0 || ny < 0 || nz < 0 || nx >= sx || ny >= sy || nz >= sz) continue;
                int nIdx = idx(nx, ny, nz, sy, sz);
                if (outsideAir.get(nIdx)) continue;
                m.set(x0 + nx, y0 + ny, z0 + nz);
                BlockState st = level.getBlockState(m);
                if (st.isAir() || !st.getFluidState().isEmpty()) {
                    outsideAir.set(nIdx);
                    queue.add(nIdx);
                }
            }
        }

        // Check whether player's interior start position itself was reached by outside void air!
        List<String> leaks = new ArrayList<>();
        int leakCount = 0;
        int psx = startPos.getX() - x0, psy = startPos.getY() - y0, psz = startPos.getZ() - z0;
        if (psx >= 0 && psy >= 0 && psz >= 0 && psx < sx && psy < sy && psz < sz) {
            if (outsideAir.get(idx(psx, psy, psz, sy, sz))) {
                leakCount++;
                leaks.add("INTERIOR CONNECTED TO VOID from " + startPos.toShortString());
            }
        }

        // Flood-fill from inside (startPos) across every non-unbreakable block (air + breakable terrain).
        // Any cell visited here that touches outsideAir is a genuine diggable/air breach!
        BitSet reachableInside = new BitSet(n);
        if (psx >= 0 && psy >= 0 && psz >= 0 && psx < sx && psy < sy && psz < sz) {
            int sIdx = idx(psx, psy, psz, sy, sz);
            reachableInside.set(sIdx);
            queue.add(sIdx);
        }
        int checkedCells = 0;
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            checkedCells++;
            int y = cur % sy;
            int tmp = cur / sy;
            int z = tmp % sz;
            int x = tmp / sz;

            for (int d = 0; d < 6; d++) {
                int nx = x + dxArr[d], ny = y + dyArr[d], nz = z + dzArr[d];
                if (nx < 0 || ny < 0 || nz < 0 || nx >= sx || ny >= sy || nz >= sz) continue;
                int nIdx = idx(nx, ny, nz, sy, sz);
                if (outsideAir.get(nIdx)) {
                    leakCount++;
                    if (leaks.size() < InstanceRules.AUDIT_MAX_REPORTED_LEAKS) {
                        m.set(x0 + x, y0 + y, z0 + z);
                        BlockState st = level.getBlockState(m);
                        leaks.add(m.toShortString() + " (" + st.getBlock().getName().getString() + ") touches void at "
                                + new BlockPos(x0 + nx, y0 + ny, z0 + nz).toShortString());
                    }
                    continue;
                }
                if (reachableInside.get(nIdx)) continue;
                m.set(x0 + nx, y0 + ny, z0 + nz);
                BlockState st = level.getBlockState(m);
                if (!isSkin(st)) {
                    reachableInside.set(nIdx);
                    queue.add(nIdx);
                }
            }
        }

        long ms = (System.nanoTime() - startNs) / 1_000_000L;
        reportAudit(source, bounds.id(), bounds, checkedCells, leakCount, leaks, ms);
        return leakCount == 0 ? 1 : 0;
    }

    /** Direct shell audit for large circular Red Gate worlds (checks floor, perimeter wall, and sky ceiling). */
    private static int auditCircularWorldSkin(CommandSourceStack source, ServerLevel level,
                                              InstanceSavedData.InstanceBounds bounds, long startNs) {
        int cx = bounds.centerX();
        int cz = bounds.centerZ();
        int r = bounds.radius() + 1;
        int r2 = r * r;
        int minY = bounds.minY();
        int maxY = bounds.maxY();

        List<String> leaks = new ArrayList<>();
        int leakCount = 0;
        int checked = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        // For chunk-streamed Red Gate v2 worlds, audit every built chunk column without forcing 4000+ unloaded chunks!
        com.projectzero.gates.red.RedGateSavedData.RedGateRecord redRec = null;
        if (level.dimension().equals(com.projectzero.gates.red.RedGateService.RED_GATE)) {
            redRec = com.projectzero.gates.red.RedGateSavedData.get(level)
                    .findContaining(new BlockPos(cx, minY + 10, cz));
        }
        boolean chunked = redRec != null && redRec.v2Chunked;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r2) continue;
                int x = cx + dx;
                int z = cz + dz;
                if (chunked && !redRec.builtChunks.contains(net.minecraft.world.level.ChunkPos.asLong(x >> 4, z >> 4))) {
                    continue;
                }

                // 1. Floor skin at minY
                checked++;
                BlockState floorSt = level.getBlockState(m.set(x, minY, z));
                if (!isSkin(floorSt)) {
                    leakCount++;
                    if (leaks.size() < InstanceRules.AUDIT_MAX_REPORTED_LEAKS) {
                        leaks.add("Floor gap at " + m.toShortString() + " (" + floorSt.getBlock().getName().getString() + ")");
                    }
                }

                // 2. Ceiling skin at maxY
                checked++;
                BlockState ceilSt = level.getBlockState(m.set(x, maxY, z));
                if (!isSkin(ceilSt)) {
                    leakCount++;
                    if (leaks.size() < InstanceRules.AUDIT_MAX_REPORTED_LEAKS) {
                        leaks.add("Ceiling gap at " + m.toShortString() + " (" + ceilSt.getBlock().getName().getString() + ")");
                    }
                }

                // 3. Perimeter wall skin wherever a 4-neighbor exits the disc
                boolean isRim = ((dx + 1) * (dx + 1) + dz * dz > r2)
                        || ((dx - 1) * (dx - 1) + dz * dz > r2)
                        || (dx * dx + (dz + 1) * (dz + 1) > r2)
                        || (dx * dx + (dz - 1) * (dz - 1) > r2);
                if (isRim) {
                    for (int y = minY; y <= maxY; y++) {
                        checked++;
                        BlockState wallSt = level.getBlockState(m.set(x, y, z));
                        if (!isSkin(wallSt) && !isSealedNatural(level, m, wallSt)) {
                            leakCount++;
                            if (leaks.size() < InstanceRules.AUDIT_MAX_REPORTED_LEAKS) {
                                leaks.add("Wall gap at " + m.toShortString() + " (" + wallSt.getBlock().getName().getString() + ")");
                            }
                        }
                    }
                }
            }
        }

        long ms = (System.nanoTime() - startNs) / 1_000_000L;
        reportAudit(source, bounds.id(), bounds, checked, leakCount, leaks, ms);
        return leakCount == 0 ? 1 : 0;
    }

    /** Audits an overworld Floor Tower's unbreakable wall core & floor slabs across closed floors. */
    private static int auditTower(CommandSourceStack source, ServerLevel level,
                                  TowerSavedData.TowerInstance inst) {
        long startNs = System.nanoTime();
        TowerDefinition def = TowerRegistry.get(inst.towerId);
        if (def == null) {
            source.sendFailure(Component.literal("Unknown tower definition: " + inst.towerId));
            return 0;
        }
        int cx = inst.origin.getX();
        int cz = inst.origin.getZ();
        int outerR = def.outerRadius();
        int innerR = TowerRules.INTERIOR_RADIUS;
        List<String> leaks = new ArrayList<>();
        int leakCount = 0;
        int checked = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        for (var floor : def.floors()) {
            int f = floor.floor();
            int fy = TowerBuilder.floorY(inst.origin, def, f);
            boolean openSky = "thorn_crown".equals(floor.theme());
            int topWallY = openSky ? fy + 6 : fy + def.floorHeight() - 1;

            // Check under-floor unbreakable slab at fy - 1 across interior radius
            for (int dx = -innerR; dx <= innerR; dx++) {
                for (int dz = -innerR; dz <= innerR; dz++) {
                    if (dx * dx + dz * dz > innerR * innerR) continue;
                    checked++;
                    BlockState st = level.getBlockState(m.set(cx + dx, fy - 1, cz + dz));
                    if (!isSkin(st)) {
                        leakCount++;
                        if (leaks.size() < InstanceRules.AUDIT_MAX_REPORTED_LEAKS) {
                            leaks.add("Floor " + f + " under-slab gap at " + m.toShortString()
                                    + " (" + st.getBlock().getName().getString() + ")");
                        }
                    }
                }
            }

            // Check continuous unbreakable core ring around walls (skipping intentional North/South doorways)
            for (int y = fy + 1; y <= topWallY; y++) {
                for (int deg = 0; deg < 360; deg += 2) {
                    double rad = Math.toRadians(deg);
                    double cos = Math.cos(rad), sin = Math.sin(rad);
                    int probeX = cx + (int) Math.round(cos * (outerR - 1.2));
                    int probeZ = cz + (int) Math.round(sin * (outerR - 1.2));
                    // Skip intentional doorway openings on North/South axis
                    if (Math.abs(probeX - cx) <= TowerRules.DOOR_HALF_WIDTH + 1
                            && y <= fy + TowerRules.DOOR_HEIGHT + 1) {
                        continue;
                    }
                    checked++;
                    boolean hasSealAlongRay = false;
                    for (double r = innerR + 1.0; r <= outerR; r += 0.5) {
                        int rx = cx + (int) Math.round(cos * r);
                        int rz = cz + (int) Math.round(sin * r);
                        if (isSkin(level.getBlockState(m.set(rx, y, rz)))) {
                            hasSealAlongRay = true;
                            break;
                        }
                    }
                    if (!hasSealAlongRay) {
                        leakCount++;
                        if (leaks.size() < InstanceRules.AUDIT_MAX_REPORTED_LEAKS) {
                            leaks.add("Floor " + f + " wall core gap near (" + probeX + ", " + y + ", " + probeZ + ")");
                        }
                    }
                }
            }
        }

        long ms = (System.nanoTime() - startNs) / 1_000_000L;
        int finalChecked = checked;
        if (leakCount == 0) {
            source.sendSuccess(() -> Component.literal(
                    "[Instance Audit] Tower " + inst.towerId + " at " + inst.origin.toShortString()
                            + " — SEALED (0 leaks across " + finalChecked + " checks in " + ms + " ms)")
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        int finalLeaks = leakCount;
        source.sendFailure(Component.literal(
                "[Instance Audit] Tower " + inst.towerId + " — " + finalLeaks + " leak(s) found (" + ms + " ms):"));
        for (String line : leaks) {
            source.sendFailure(Component.literal("  - " + line).withStyle(ChatFormatting.RED));
        }
        return 0;
    }

    private static void reportAudit(CommandSourceStack source, String id, InstanceSavedData.InstanceBounds bounds,
                                    int checked, int leakCount, List<String> leaks, long ms) {
        String boxStr = "[" + bounds.minX() + "," + bounds.minY() + "," + bounds.minZ()
                + "]..[" + bounds.maxX() + "," + bounds.maxY() + "," + bounds.maxZ() + "]";
        if (leakCount == 0) {
            source.sendSuccess(() -> Component.literal(
                    "[Instance Audit] " + id + " " + boxStr + " — SEALED (0 leaks, "
                            + checked + " cells verified in " + ms + " ms)")
                    .withStyle(ChatFormatting.GREEN), false);
            return;
        }
        source.sendFailure(Component.literal(
                "[Instance Audit] " + id + " " + boxStr + " — " + leakCount
                        + " leak(s) touching void (" + ms + " ms):"));
        for (String line : leaks) {
            source.sendFailure(Component.literal("  - " + line).withStyle(ChatFormatting.RED));
        }
        if (leakCount > leaks.size()) {
            source.sendFailure(Component.literal(
                    "  ... and " + (leakCount - leaks.size()) + " more.").withStyle(ChatFormatting.YELLOW));
        }
    }

    /**
     * Red gate worlds end in a forest (§9): where a tree or the forest floor crosses the rim, the
     * ring is that solid, world-generated block instead of barrier. Players can't break it (only
     * player-placed and {@code #projectzero:instance_breakable} blocks break), so it still seals.
     */
    private static boolean isSealedNatural(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (!state.blocksMotion() || state.is(InstanceProtectionService.INSTANCE_BREAKABLE)) return false;
        return !InstanceSavedData.get(level).isPlayerPlaced(pos);
    }

    private static boolean isSkin(BlockState state) {
        return InstanceProtectionService.isUnbreakableSkin(state) || state.getBlock().defaultDestroyTime() < 0.0F;
    }

    private static int idx(int x, int y, int z, int sy, int sz) {
        return (x * sz + z) * sy + y;
    }
}
