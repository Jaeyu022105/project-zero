package com.projectzero.transport;

import com.projectzero.registry.ModBlocks;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * Where an airship lies on its dock's lot (DESIGN-DOCUMENT §36f). A moored ship is made of blocks, so people walk aboard;
 * a flying one is an {@link AirshipEntity} at exactly the same place. The ship lies along the lot with its head toward
 * local west, its gangway side toward the hall (local north).
 */
public final class AirshipDock {
    private AirshipDock() {}

    public static final int WIDTH = 73, DEPTH = 52;
    /** The ship's gangway column and row, and the first row past the pier. */
    public static final int SHIP_X = 36, SHIP_Z = 33, PIER_END = 28;

    /** What lies at a continent's docks: airships over the third's mountains, ferries on the fourth's sea (§36m). */
    public enum Kind {
        SKY(10, "airship", "airship_lantern", "airship_junk", "airship_dragon"),
        SEA(0, "ferry", "ferry_red", "ferry_blue", "ferry_gold");

        /** The deck's floor over the lot's. */
        public final int deck;
        /** Names its messages: notice.projectzero.(name).bound and so on. */
        public final String name;
        final String[] ships;

        Kind(int deck, String name, String... ships) {
            this.deck = deck;
            this.name = name;
            this.ships = ships;
        }

        /** The kind of ship that is at home on this dock. */
        public String homeShip(int centerX, int centerZ) {
            return ships[Math.floorMod(centerX * 31 + centerZ * 17 >> 2, ships.length)];
        }

        static Kind of(Level level) {
            return Continent.of(level) == Continent.FOURTH ? SEA : SKY;
        }

        static Kind of(TrainConsist ship) {
            return ship.id.startsWith(SEA.name) ? SEA : SKY;
        }
    }

    /** Every block of a moored ship and its gangway, in lot coordinates and lot directions (west is ahead). */
    public static void blocks(TrainConsist ship, BiConsumer<int[], BlockState> out) {
        for (TrainConsist.Cell c : ship.cells()) out.accept(cell(ship, c.x(), c.y(), c.z()), c.state());
        for (int z = PIER_END; z < SHIP_Z - ship.anchor[2]; z++) {
            for (int x = -1; x <= 1; x++) out.accept(new int[]{SHIP_X + x, Kind.of(ship).deck, z}, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
    }

    private static int[] cell(TrainConsist ship, int x, int y, int z) {
        return new int[]{SHIP_X + x - ship.anchor[0], Kind.of(ship).deck + y, SHIP_Z + z - ship.anchor[1]};
    }

    static BlockPos world(TrainStationLayout.LotGeom lot, TrainConsist ship, int x, int y, int z) {
        int[] c = cell(ship, x, y, z);
        return lot.toWorld(c[0], c[1], c[2]);
    }

    /** The point a ship is steered by (middle of its gangway row, deck floor's underside) when it lies here. */
    static Vec3 berth(Level level, TrainStationLayout.LotGeom lot) {
        BlockPos p = lot.toWorld(SHIP_X, Kind.of(level).deck, SHIP_Z);
        return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }

    static float yaw(TrainStationLayout.LotGeom lot) {
        return lot.worldDir(Direction.WEST).toYRot();
    }

    /** On the pier, in front of the gangway. */
    static BlockPos pier(Level level, TrainStationLayout.LotGeom lot) {
        return lot.toWorld(SHIP_X, Kind.of(level).deck + 1, PIER_END - 4);
    }

    /** The ship that lies here now, seen by its bell cord; null when the berth is empty (or not loaded). */
    static @Nullable TrainConsist moored(Level level, TrainStationLayout.LotGeom lot) {
        TrainConsist best = null;
        int most = -1;
        for (String id : Kind.of(level).ships) {
            TrainConsist c = TrainConsist.get(id);
            if (c == null) continue;
            for (TrainConsist.Cell cell : c.cells()) {
                if (!cell.state().is(ModBlocks.TRAIN_CORD.get())) continue;
                BlockPos p = world(lot, c, cell.x(), cell.y(), cell.z());
                if (level.isLoaded(p) && level.getBlockState(p).is(ModBlocks.TRAIN_CORD.get())) {
                    int like = colours(level, lot, c);
                    if (like > most) {
                        best = c;
                        most = like;
                    }
                }
                break;
            }
        }
        return best;
    }

    /** How much of the ship's cloth hangs here: ferries are built alike and differ in their sails only. */
    private static int colours(Level level, TrainStationLayout.LotGeom lot, TrainConsist c) {
        int same = 0, seen = 0;
        for (TrainConsist.Cell cell : c.cells()) {
            if (!cell.state().is(net.minecraft.tags.BlockTags.WOOL)) continue;
            BlockPos p = world(lot, c, cell.x(), cell.y(), cell.z());
            if (level.isLoaded(p) && level.getBlockState(p).is(cell.state().getBlock())) same++;
            if (++seen >= 24) break;
        }
        return same;
    }

    static void moor(LevelAccessor level, TrainStationLayout.LotGeom lot, TrainConsist ship) {
        // Solids first, then what hangs on them.
        for (int pass = 0; pass < 2; pass++) {
            boolean attached = pass == 1;
            blocks(ship, (c, s) -> {
                if (s.canOcclude() == attached) return;
                level.setBlock(lot.toWorld(c[0], c[1], c[2]), s.rotate(TrainConsist.rotationFor(lot.worldDir(Direction.WEST))),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            });
        }
    }

    static void castOff(LevelAccessor level, TrainStationLayout.LotGeom lot, TrainConsist ship) {
        for (int pass = 0; pass < 2; pass++) {
            boolean attached = pass == 0;
            blocks(ship, (c, s) -> {
                if (s.canOcclude() == attached) return;
                BlockPos p = lot.toWorld(c[0], c[1], c[2]);
                boolean sea = Kind.of(ship) == Kind.SEA && p.getY() < level.getSeaLevel();
                level.setBlock(p, (sea ? Blocks.WATER : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            });
        }
    }

    /** Whether the whole berth is loaded. */
    static boolean loaded(Level level, TrainStationLayout.LotGeom lot) {
        for (int x = 0; x < WIDTH; x += 12) {
            for (int z = 0; z < DEPTH; z += 12) if (!level.isLoaded(lot.toWorld(x, 0, z))) return false;
        }
        return true;
    }
}
