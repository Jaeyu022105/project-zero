package com.projectzero.mobs.siren;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.charybdis.MaelstromWaters;
import com.projectzero.mobs.jormungand.SerpentWaters;
import com.projectzero.registry.ModEntities;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the sirens live (DESIGN-DOCUMENT §36p). The stacks grow with the land and nobody has a list of them, so a nest is
 * looked for on the land round a player at sea, at most one to a square of {@link SirenRules#CELL} blocks, and remembered.
 * A nest that was cleared is taken again after some days.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SirenNests extends SavedData {
    private static final String NAME = "projectzero_siren_nests";
    public static final long NONE = Long.MIN_VALUE;

    private static final class Nest {
        final List<BlockPos> perches = new ArrayList<>();
        int alive;
        long emptySince = -1;
    }

    private final Map<Long, Nest> nests = new HashMap<>();

    public static SirenNests get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(SirenNests::new, SirenNests::load, null), NAME);
    }

    // ------------------------------------------------------------------ keeping them

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.getGameTime() % 40 != 7 || Continent.of(level) != Continent.FOURTH
                || level.getDifficulty() == Difficulty.PEACEFUL || level.players().isEmpty()) return;
        SirenNests all = get(level);
        for (ServerPlayer p : level.players()) all.lookRound(level, p);
    }

    private void lookRound(ServerLevel level, ServerPlayer p) {
        RandomSource r = level.random;
        int cx = Math.floorDiv(p.getBlockX(), SirenRules.CELL), cz = Math.floorDiv(p.getBlockZ(), SirenRules.CELL);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Nest n = nests.get(ChunkPos.asLong(cx + dx, cz + dz));
                if (n == null || n.alive > 0 || n.emptySince >= 0 && level.getGameTime() - n.emptySince < SirenRules.RETURN_TICKS) continue;
                double d = Math.sqrt(p.blockPosition().distSqr(n.perches.get(0)));
                if (d > 60 && d < 150 && level.hasChunkAt(n.perches.get(0))) settle(level, ChunkPos.asLong(cx + dx, cz + dz), n);
            }
        }
        // a few places at a time, far enough off that nobody sees them move in
        for (int i = 0; i < 160; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 80 + r.nextDouble() * 70;
            int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
            long cell = ChunkPos.asLong(Math.floorDiv(x, SirenRules.CELL), Math.floorDiv(z, SirenRules.CELL));
            if (nests.containsKey(cell) || !wanted(level, cell)) continue;
            BlockPos top = stack(level, x, z);
            if (top == null || !quiet(level, top)) continue;
            found(level, cell, top);
            return;
        }
    }

    private static boolean wanted(ServerLevel level, long cell) {
        return RandomSource.create(level.getSeed() ^ cell * 0x9E3779B97F4A7C15L ^ 0x51AE7L).nextDouble() < SirenRules.CELL_SHARE;
    }

    /** Not in a town's harbour and not over one of the great beasts. */
    private static boolean quiet(ServerLevel level, BlockPos p) {
        if (!com.projectzero.myth.MythSpawns.isOutsideTown(level, p)) return false;
        for (BlockPos beast : List.of(SerpentWaters.site(level).getNow(BlockPos.ZERO), MaelstromWaters.site(level).getNow(BlockPos.ZERO))) {
            if (beast != BlockPos.ZERO && p.atY(0).distSqr(beast.atY(0)) < 260 * 260) return false;
        }
        return true;
    }

    private void found(ServerLevel level, long cell, BlockPos at) {
        RandomSource r = RandomSource.create(level.getSeed() ^ cell);
        Nest n = new Nest();
        n.perches.addAll(raise(level, at, r));
        nests.put(cell, n);
        build(level, n.perches.get(0), r);
        settle(level, cell, n);
        ProjectZero.LOGGER.debug("Sirens at {}", n.perches);
    }

    private void settle(ServerLevel level, long cell, Nest n) {
        n.alive = 0;
        n.emptySince = -1;
        for (int i = 0; i < SirenRules.SISTERS; i++) {
            SirenEntity s = ModEntities.SIREN.get().create(level);
            if (s == null) continue;
            BlockPos p = n.perches.get(i % n.perches.size());
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            s.settle(p, cell, SirenRules.SISTERS - 1 - i);         // the low voice, who stays longest, has the nest
            if (level.addFreshEntity(s)) n.alive++;
        }
        setDirty();
    }

    /** One of the sisters is gone. Those the game took away (Peaceful) come back when they may. */
    void lost(ServerLevel level, long cell, boolean killed) {
        Nest n = nests.get(cell);
        if (n == null) return;
        n.alive = Math.max(0, n.alive - 1);
        if (n.alive == 0) n.emptySince = killed ? level.getGameTime() : -1;
        setDirty();
    }

    // ------------------------------------------------------------------ finding a rock

    /** The first free place on a stack that stands in the sea at x, z; null where there is none. */
    private static @Nullable BlockPos stack(ServerLevel level, int x, int z) {
        int sea = level.getSeaLevel();
        BlockPos top = seat(level, x, z);
        if (top == null || top.getY() < sea + 9 || top.getY() > sea + 48) return null;
        int open = 0;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            BlockPos q = new BlockPos(x + (int) Math.round(Math.cos(a) * 15), 0, z + (int) Math.round(Math.sin(a) * 15));
            if (!level.hasChunkAt(q)) return null;
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, q.getX(), q.getZ()) <= sea + 1) open++;
        }
        return open >= 8 ? top : null;
    }

    /** Free ground open to the sky, not the head of a tree. */
    private static @Nullable BlockPos seat(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        BlockState under = level.getBlockState(p.below());
        return under.isFaceSturdy(level, p.below(), Direction.UP) && !under.is(BlockTags.LOGS) && !under.is(BlockTags.LEAVES)
                && level.getBlockState(p).getCollisionShape(level, p).isEmpty() ? p : null;
    }

    /**
     * Makes a stack fit to be sung from: the trees on it are felled, its head is widened to a ledge, and two lower crags
     * stand in the water before it. Gives the three seats, the nest's first.
     */
    private static List<BlockPos> raise(ServerLevel level, BlockPos at, RandomSource r) {
        BlockPos top = at;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, 0, -5), at.offset(5, 0, 5))) {
            BlockPos ground = ground(level, q.getX(), q.getZ());
            if (ground.getY() > top.getY() && ground.getY() < at.getY() + 14) top = ground;
        }
        fell(level, top);
        BlockState rock = level.getBlockState(top.below(4));
        if (!rock.isSolidRender(level, top.below(4)) || !rock.is(BlockTags.BASE_STONE_OVERWORLD)) rock = Blocks.ANDESITE.defaultBlockState();
        for (int down = 1; down <= 4; down++) {
            double rad = 4.4 - (down - 1) * 0.8;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (Math.sqrt(dx * dx + dz * dz) + r.nextDouble() * 0.7 > rad) continue;
                    set(level, top.offset(dx, -down, dz), down == 1 && r.nextInt(3) > 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : stone(rock, top.getY() - down, r));
                }
            }
        }
        List<BlockPos> seats = new ArrayList<>(List.of(top.immutable()));
        double toward = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 40 && seats.size() < SirenRules.SISTERS; i++) {
            double a = toward + i * 0.41, d = 12 + r.nextInt(5);
            int x = top.getX() + Mth.floor(Math.cos(a) * d), z = top.getZ() + Mth.floor(Math.sin(a) * d);
            boolean free = level.hasChunk(x >> 4, z >> 4) && level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) <= level.getSeaLevel() + 1;
            for (BlockPos s : seats) free &= s.atY(0).distSqr(new BlockPos(x, 0, z)) > 100;
            if (free) seats.add(crag(level, x, z, level.getSeaLevel() + (seats.size() == 1 ? 10 : 6) + r.nextInt(3), rock, r));
        }
        return seats;
    }

    /** The first free place over the ground, whatever grows on it. */
    private static BlockPos ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        while (p.getY() > level.getSeaLevel() && !(level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && !level.getBlockState(p.below()).is(BlockTags.LOGS))) p.move(0, -1, 0);
        return p.immutable();
    }

    private static void fell(ServerLevel level, BlockPos top) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 26; y >= -8; y--) {
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    BlockState s = level.getBlockState(p.setWithOffset(top, dx, y, dz));
                    if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || y >= 0 && !s.isAir() && s.canBeReplaced()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
    }

    /** A crag from the sea bed up, stepped like the stacks, wet and weedy at the water, with a flat head to sit on. */
    private static BlockPos crag(ServerLevel level, int x, int z, int top, BlockState rock, RandomSource r) {
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 2;
        double turn = r.nextDouble() * 6;
        for (int y = floor; y < top; y++) {
            double t = (y - floor) / (double) (top - floor), rad = 5.2 - 2.2 * t - ((y - floor) / 3 % 2) * 0.5;
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double a = Math.atan2(dz, dx);
                    if (Math.sqrt(dx * dx + dz * dz) > rad + 0.7 * Math.sin(a * 3 + turn) + 0.4 * Math.sin(a * 5 - turn)) continue;
                    boolean wet = Math.abs(y - level.getSeaLevel()) <= 1;
                    set(level, new BlockPos(x + dx, y, z + dz), wet && r.nextInt(3) > 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                            : y == top - 1 && r.nextBoolean() ? Blocks.MOSS_BLOCK.defaultBlockState() : stone(rock, y, r));
                }
            }
        }
        return new BlockPos(x, top, z);
    }

    private static BlockState stone(BlockState rock, int y, RandomSource r) {
        if (Math.floorMod(y, 7) == 0) return Blocks.CALCITE.defaultBlockState();
        return r.nextInt(6) == 0 ? Blocks.TUFF.defaultBlockState() : r.nextInt(8) == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : rock;
    }

    private static void set(ServerLevel level, BlockPos p, BlockState state) {
        if (level.hasChunkAt(p) && level.getBlockState(p).canBeReplaced()) level.setBlock(p, state, 2 | 16);
    }

    // ------------------------------------------------------------------ what they leave about

    /** A ring of drift roots with a drowned crew's bones and chest in it, and what is left of their ship at the foot of the rock. */
    private static void build(ServerLevel level, BlockPos top, RandomSource r) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < 1.9 || d > 3.2 || r.nextInt(6) == 0) continue;
                BlockPos s = seat(level, top.getX() + dx, top.getZ() + dz);
                if (s == null || Math.abs(s.getY() - top.getY()) > 2) continue;
                level.setBlock(s, (r.nextInt(5) == 0 ? Blocks.BONE_BLOCK : Blocks.MANGROVE_ROOTS).defaultBlockState(), 3);
                if (r.nextInt(3) == 0) level.setBlock(s.above(), Blocks.MOSS_CARPET.defaultBlockState(), 3);
            }
        }
        int put = 0;
        for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
            BlockPos s = seat(level, top.getX() + d.getStepX(), top.getZ() + d.getStepZ());
            if (s == null || Math.abs(s.getY() - top.getY()) > 1) continue;
            if (put == 0) {
                level.setBlock(s, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, d), 3);
                if (level.getBlockEntity(s) instanceof RandomizableContainerBlockEntity chest) chest.setLootTable(BuiltInLootTables.SHIPWRECK_TREASURE, r.nextLong());
            } else if (put < 3) level.setBlock(s, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, r.nextInt(16)), 3);
            put++;
        }
        for (int i = 0; i < 24; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 10 + r.nextDouble() * 9;
            int x = top.getX() + (int) (Math.cos(a) * d), z = top.getZ() + (int) (Math.sin(a) * d);
            if (level.hasChunk(x >> 4, z >> 4) && level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) <= level.getSeaLevel() + 1) {
                wreck(level, new BlockPos(x, level.getSeaLevel() - 2, z), a, r);
                return;
            }
        }
    }

    /** The bones of a longship, stem up on the rock and stern under water. {@code toward} points away from the rock. */
    private static void wreck(ServerLevel level, BlockPos mid, double toward, RandomSource r) {
        double fx = -Math.cos(toward), fz = -Math.sin(toward);          // to the rock
        boolean alongX = Math.abs(fx) > Math.abs(fz);
        BlockState keel = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = -8; i <= 8; i++) {
            double y = mid.getY() + i * 0.32, half = 2.7 * Math.sqrt(Math.max(0, 1 - i * i / 70.0));
            put(level, mid.getX() + fx * i, y, mid.getZ() + fz * i, keel);
            if (i % 2 != 0) {
                // strakes between the ribs, half of them gone
                for (int s = -1; s <= 1; s += 2) if (r.nextInt(3) > 0) plank(level, mid, fx, fz, i, s * half * 0.8, y + 0.9, r);
                continue;
            }
            for (int s = -1; s <= 1; s += 2) {
                int high = 2 + r.nextInt(3);
                for (int k = 0; k <= high; k++) {
                    double out = half * Math.min(1, 0.45 + k * 0.3) * s;
                    put(level, mid.getX() + fx * i - fz * out, y + k, mid.getZ() + fz * i + fx * out, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
                }
            }
        }
        for (int k = 0; k < 6; k++) put(level, mid.getX() + fx * (8 + k * 0.45), mid.getY() + 3 + k, mid.getZ() + fz * (8 + k * 0.45), Blocks.SPRUCE_LOG.defaultBlockState());
        for (int k = 0; k < 11; k++) {                                  // the mast, fallen to one side with a rag of sail
            double lean = k * 0.42;
            put(level, mid.getX() - fz * lean, mid.getY() + 0.5 + k, mid.getZ() + fx * lean, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            if (k > 5 && k < 10) for (int j = 1; j <= 3 - (k & 1); j++) {
                put(level, mid.getX() - fz * lean + fx * j, mid.getY() + 0.5 + k - j * 0.4, mid.getZ() + fx * lean + fz * j, (j % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
            }
        }
    }

    private static void plank(ServerLevel level, BlockPos mid, double fx, double fz, int i, double out, double y, RandomSource r) {
        put(level, mid.getX() + fx * i - fz * out, y, mid.getZ() + fz * i + fx * out, (r.nextInt(3) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState());
    }

    private static void put(ServerLevel level, double x, double y, double z, BlockState state) {
        BlockPos p = BlockPos.containing(x + 0.5, y, z + 0.5);
        if (level.hasChunkAt(p) && level.getBlockState(p).canBeReplaced()) level.setBlock(p, state, 3);
    }

    // ------------------------------------------------------------------ saving

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        nests.forEach((cell, n) -> {
            CompoundTag row = new CompoundTag();
            row.putLong("cell", cell);
            row.putInt("alive", n.alive);
            row.putLong("empty", n.emptySince);
            row.putLongArray("perches", n.perches.stream().mapToLong(BlockPos::asLong).toArray());
            list.add(row);
        });
        tag.put("nests", list);
        return tag;
    }

    private static SirenNests load(CompoundTag tag, HolderLookup.Provider provider) {
        SirenNests all = new SirenNests();
        ListTag list = tag.getList("nests", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag row = list.getCompound(i);
            Nest n = new Nest();
            for (long l : row.getLongArray("perches")) n.perches.add(BlockPos.of(l));
            n.alive = row.getInt("alive");
            n.emptySince = row.getLong("empty");
            if (!n.perches.isEmpty()) all.nests.put(row.getLong("cell"), n);
        }
        return all;
    }

    // ------------------------------------------------------------------ /pz sirens

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("sirens")
                        .executes(ctx -> where(ctx.getSource(), false))
                        .then(Commands.literal("tp").executes(ctx -> where(ctx.getSource(), true)))
                        .then(Commands.literal("here").executes(ctx -> here(ctx.getSource())))));
    }

    private static int where(CommandSourceStack src, boolean go) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        Nest best = null;
        Vec3 at = src.getPosition();
        for (Nest n : get(level).nests.values()) {
            if (best == null || n.perches.get(0).distToCenterSqr(at) < best.perches.get(0).distToCenterSqr(at)) best = n;
        }
        if (best == null) {
            src.sendSuccess(() -> Component.literal("No nest found yet. Sail past the sea stacks of the fourth continent, or stand among them and use /pz sirens here."), false);
            return 0;
        }
        BlockPos p = best.perches.get(0);
        int alive = best.alive;
        src.sendSuccess(() -> Component.literal("Nearest nest: " + p.toShortString() + ", " + alive + " alive."), false);
        if (go) src.getPlayerOrException().teleportTo(level, p.getX() + 60.5, level.getSeaLevel() + 2, p.getZ() + 0.5, 90, 0);
        return 1;
    }

    /** A nest on the nearest stack in sight, whatever the squares say. */
    private static int here(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        BlockPos c = BlockPos.containing(src.getPosition()), best = null;
        for (int dx = -90; dx <= 90; dx += 2) {
            for (int dz = -90; dz <= 90; dz += 2) {
                if (best != null && dx * dx + dz * dz >= best.atY(0).distSqr(c.atY(0))) continue;
                BlockPos s = stack(level, c.getX() + dx, c.getZ() + dz);
                if (s != null) best = s;
            }
        }
        if (best == null) {
            src.sendFailure(Component.literal("No sea stack within 90 blocks."));
            return 0;
        }
        long cell = ChunkPos.asLong(Math.floorDiv(best.getX(), SirenRules.CELL), Math.floorDiv(best.getZ(), SirenRules.CELL));
        get(level).found(level, cell, best);
        BlockPos p = best;
        src.sendSuccess(() -> Component.literal("Three sirens at " + p.toShortString() + "."), false);
        return 1;
    }
}
