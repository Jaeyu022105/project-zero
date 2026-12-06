package com.projectzero.magic.tower;

import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Builds the Azure Spire (MAGIC-COMBAT-PLAN §10c), the mage tower: a round calcite tower of three
 * floors and an open roof deck under a blue spire, beside a paved trial courtyard with a lapis ring.
 * Ground floor: the Tailor and a Runeloom. Second floor: the Archivist, the Skill Workbench and the
 * shelves. Third floor: a quiet study. The examiner stands at the courtyard centre, where trials run.
 *
 * <p>Local frame: x to the right, z toward the courtyard ("front"), y up; the tower's centre is the
 * origin and the courtyard centre is {@link #COURT_Z} blocks in front.
 */
public final class SpireBuilder {
    private SpireBuilder() {}

    public static final int TOWER_R = 6;
    public static final int COURT_Z = 18;
    public static final int COURT_R = 12;
    private static final int[] FLOORS = {0, 7, 14, 21};

    private record Frame(BlockPos origin, Direction front) {
        BlockPos at(int x, int y, int z) {
            Direction right = front.getClockWise();
            return origin.offset(right.getStepX() * x + front.getStepX() * z, y, right.getStepZ() * x + front.getStepZ() * z);
        }

        /** A local direction (+z front, +x right) as a world direction. */
        Direction dir(int lx, int lz) {
            if (lz > 0) return front;
            if (lz < 0) return front.getOpposite();
            return lx > 0 ? front.getClockWise() : front.getCounterClockWise();
        }
    }

    /** {@code anchor} is the ground block under the courtyard centre; {@code facing} points from the tower toward the courtyard. */
    public static void build(ServerLevel level, BlockPos anchor, Direction facing) {
        BlockPos origin = anchor.relative(facing.getOpposite(), COURT_Z);
        Frame f = new Frame(origin, facing);
        courtyard(level, f);
        tower(level, f);
        interiors(level, f);
        spawnMages(level, f);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    private static double dist(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** Solid footing under every paved column so the tower never floats. */
    private static void footing(ServerLevel level, BlockPos top) {
        for (int d = 1; d <= 6; d++) {
            BlockPos p = top.below(d);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && !s.canBeReplaced()) break;
            set(level, p, Blocks.STONE_BRICKS.defaultBlockState());
        }
    }

    private static void courtyard(ServerLevel level, Frame f) {
        for (int x = -COURT_R - 1; x <= COURT_R + 1; x++) {
            for (int z = -COURT_R - 1; z <= COURT_R + 1; z++) {
                double r = dist(x, z);
                if (r > COURT_R + 0.5) continue;
                int lz = COURT_Z + z;
                for (int y = 1; y <= 10; y++) set(level, f.at(x, y, lz), Blocks.AIR.defaultBlockState());
                BlockState floor;
                if (r <= 1.5) floor = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                else if (Math.abs(r - 4.5) < 0.5) floor = Blocks.LAPIS_BLOCK.defaultBlockState();
                else if (Math.abs(r - 10.5) < 0.6) floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                else if (r > 11.2) floor = Blocks.DEEPSLATE_TILES.defaultBlockState();
                else floor = (x + z & 3) == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
                BlockPos fp = f.at(x, 0, lz);
                set(level, fp, floor);
                footing(level, fp);
                // Soul lanterns on short posts around the ring's edge, eight of them.
                if (r > 11.2 && r <= 12.5 && isCompass(x, z)) {
                    set(level, f.at(x, 1, lz), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
                    set(level, f.at(x, 2, lz), Blocks.SOUL_LANTERN.defaultBlockState());
                }
            }
        }
        // The path from the ring to the tower door.
        for (int z = TOWER_R; z < COURT_Z - COURT_R + 1; z++) {
            for (int x = -1; x <= 1; x++) {
                set(level, f.at(x, 0, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                footing(level, f.at(x, 0, z));
                for (int y = 1; y <= 4; y++) set(level, f.at(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static boolean isCompass(int x, int z) {
        return x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
    }

    private static void tower(ServerLevel level, Frame f) {
        int top = FLOORS[3];
        for (int x = -TOWER_R - 1; x <= TOWER_R + 1; x++) {
            for (int z = -TOWER_R - 1; z <= TOWER_R + 1; z++) {
                double r = dist(x, z);
                if (r > TOWER_R + 0.5) continue;
                for (int y = 1; y <= top + 12; y++) set(level, f.at(x, y, z), Blocks.AIR.defaultBlockState());
                boolean wall = r > TOWER_R - 0.5;
                for (int fl : FLOORS) {
                    BlockState s = wall || fl == 0 || fl == top ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                            : Blocks.SPRUCE_PLANKS.defaultBlockState();
                    if (fl == 0 && !wall) s = (x + z & 1) == 0 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                    if (fl == top && !wall && Math.abs(r - 4.0) < 0.5) s = Blocks.LAPIS_BLOCK.defaultBlockState();
                    set(level, f.at(x, fl, z), s);
                }
                footing(level, f.at(x, 0, z));
                if (!wall) continue;
                for (int y = 1; y < top; y++) {
                    boolean band = y % 7 == 0;
                    BlockState s = band ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
                    int inFloor = y % 7;
                    if ((inFloor == 3 || inFloor == 4) && isCompass(x, z) && !(z > 0 && x == 0)) {
                        s = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState();
                    }
                    set(level, f.at(x, y, z), s);
                }
                // Crenellations around the roof deck.
                if ((x + z & 1) == 0) set(level, f.at(x, top + 1, z), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
            }
        }
        // Door.
        for (int x = -1; x <= 1; x++) for (int y = 1; y <= 3; y++) set(level, f.at(x, y, TOWER_R), Blocks.AIR.defaultBlockState());
        set(level, f.at(0, 4, TOWER_R + 1), Blocks.LANTERN.defaultBlockState());
        // Ladder up the back wall through every floor.
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, f.dir(0, 1));
        for (int y = 1; y <= top; y++) set(level, f.at(0, y, -TOWER_R + 1), ladder);
        // The spire: a blue cone over the middle of the deck, amethyst at the tip.
        for (int h = 0; h < 10; h++) {
            double cr = 3.2 - h * 0.34;
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    double r = dist(x, z);
                    if (r <= cr + 0.3 && r > cr - 0.9) {
                        set(level, f.at(x, top + 1 + h, z), (h & 1) == 0 ? Blocks.BLUE_TERRACOTTA.defaultBlockState()
                                : Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState());
                    }
                }
            }
        }
        set(level, f.at(0, top + 11, 0), Blocks.AMETHYST_BLOCK.defaultBlockState());
        set(level, f.at(0, top + 12, 0), Blocks.END_ROD.defaultBlockState());
        // Panes take their connected shape from the finished wall.
        for (int x = -TOWER_R - 1; x <= TOWER_R + 1; x++) {
            for (int z = -TOWER_R - 1; z <= TOWER_R + 1; z++) {
                for (int y = 1; y < top; y++) {
                    BlockPos p = f.at(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.is(Blocks.LIGHT_BLUE_STAINED_GLASS_PANE) || s.is(Blocks.POLISHED_DEEPSLATE_WALL)) {
                        set(level, p, Block.updateFromNeighbourShapes(s, level, p));
                    }
                }
            }
        }
    }

    private static BlockState facing(Block block, Direction d) {
        BlockState s = block.defaultBlockState();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) s = s.setValue(HorizontalDirectionalBlock.FACING, d);
        return s;
    }

    private static void interiors(ServerLevel level, Frame f) {
        Direction toCentre = f.dir(0, 1);
        // Ground floor: the Tailor's corner.
        set(level, f.at(-3, 1, -3), facing(ModBlocks.RUNELOOM.get(), f.dir(1, 0)));
        set(level, f.at(-4, 1, -1), facing(Blocks.LOOM, f.dir(1, 0)));
        set(level, f.at(-4, 1, 1), Blocks.LIGHT_BLUE_WOOL.defaultBlockState());
        set(level, f.at(-4, 2, 1), Blocks.WHITE_WOOL.defaultBlockState());
        set(level, f.at(-4, 1, 2), Blocks.BLUE_WOOL.defaultBlockState());
        set(level, f.at(4, 1, 1), Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, f.dir(-1, 0)));
        set(level, f.at(4, 1, -1), Blocks.BARREL.defaultBlockState());
        // Second floor: the archive.
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                double r = dist(x, z);
                if (r > 4.6 && r < 5.5 && !(x == 0 && z < 0)) {
                    set(level, f.at(x, 8, z), Blocks.BOOKSHELF.defaultBlockState());
                    set(level, f.at(x, 9, z), Blocks.BOOKSHELF.defaultBlockState());
                }
            }
        }
        set(level, f.at(-2, 8, 2), facing(ModBlocks.SKILL_WORKBENCH.get(), f.dir(1, 0)));
        set(level, f.at(2, 8, 2), facing(Blocks.LECTERN, f.dir(-1, 0)));
        set(level, f.at(0, 8, 1), Blocks.ENCHANTING_TABLE.defaultBlockState());
        // Third floor: a study with an amethyst orb on a stand.
        set(level, f.at(0, 15, 0), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
        set(level, f.at(0, 16, 0), Blocks.AMETHYST_BLOCK.defaultBlockState());
        set(level, f.at(2, 15, 2), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toCentre.getOpposite()));
        set(level, f.at(-2, 15, 2), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toCentre.getOpposite()));
        set(level, f.at(3, 15, -2), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        set(level, f.at(-3, 15, -2), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        // Lanterns hang from every ceiling.
        for (int fl = 0; fl < 3; fl++) {
            int ceil = FLOORS[fl + 1] - 1;
            for (int[] at : new int[][]{{3, 0}, {-3, 0}, {0, 3}}) {
                set(level, f.at(at[0], ceil, at[1]), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
        // Deck: a small sky circle of soul lanterns.
        for (int[] at : new int[][]{{4, 2}, {-4, 2}, {4, -2}, {-4, -2}}) {
            set(level, f.at(at[0], FLOORS[3] + 1, at[1]), Blocks.SOUL_LANTERN.defaultBlockState());
        }
    }

    private static void spawnMages(ServerLevel level, Frame f) {
        BlockPos court = f.at(0, 0, COURT_Z);
        AABB area = new AABB(court).inflate(40);
        for (SpireMageEntity old : level.getEntitiesOfClass(SpireMageEntity.class, area)) old.discard();
        spawn(level, SpireRole.EXAMINER, court, f.dir(0, -1));
        spawn(level, SpireRole.TAILOR, f.at(-2, 0, -1), f.dir(0, 1));
        spawn(level, SpireRole.ARCHIVIST, f.at(0, 7, -2), f.dir(0, 1));
    }

    private static void spawn(ServerLevel level, SpireRole role, BlockPos post, Direction look) {
        SpireMageEntity e = ModEntities.SPIRE_MAGE.get().create(level);
        if (e == null) return;
        e.setRole(role);
        e.setHomePost(post);
        float yaw = look.toYRot();
        e.moveTo(post.getX() + 0.5, post.getY() + 1.0, post.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        level.addFreshEntity(e);
    }
}
