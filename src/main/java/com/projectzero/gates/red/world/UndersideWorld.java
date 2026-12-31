package com.projectzero.gates.red.world;

import com.projectzero.den.DenBlocks;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.red.RedBlocks;
import com.projectzero.gates.red.RedEntities;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.Searchlights;
import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The Underside (§28b), an S rank world: a dead grey city, and a second one hanging head down over it, the two sewn
 * together by thousands of cables. There is no sun. Lamps in the city overhead sweep the streets
 * ({@link Searchlights}); whoever stands in one too long is noticed, and what hangs on the cables comes down.
 */
public final class UndersideWorld extends ChunkedRedWorld {
    public static final String ID = "underside";
    /** The level of the streets overhead, blocks above the ground line. */
    public static final int CEILING = 141;
    private static final int PITCH = 44, ROAD = 10;

    private static final BlockPos ARENA = new BlockPos(0, 1, -198), MARKET = new BlockPos(-137, 1, 110), YARD = new BlockPos(137, 1, 110),
            LEANING = new BlockPos(-137, 1, -66), FALLEN = new BlockPos(137, 1, -66), SHELTER = new BlockPos(0, 1, 66), SQUARE = new BlockPos(0, 1, 242);

    public UndersideWorld() { super(ID); }

    @Override protected BlockPos arrival() { return new BlockPos(0, 1, 250); }
    @Override protected BlockPos bossSpot() { return ARENA; }
    @Override protected EntityType<? extends Mob> boss() { return RedEntities.SUSPENDED_SAINT.get(); }
    @Override protected double bossWakes() { return 70; }
    @Override protected List<BlockPos> landmarks() { return List.of(ARENA, LEANING, FALLEN, YARD); }

    @Override
    protected List<Place> places() {
        return List.of(new Place("gate_square", SQUARE.south(6)), new Place("last_light", SHELTER.south(3)), new Place("hollow_market", MARKET),
                new Place("cable_yard", YARD), new Place("leaning_tower", LEANING.offset(0, 0, 21)), new Place("fallen_block", FALLEN.offset(0, 0, 27)),
                new Place("the_loom", ARENA.offset(0, 0, 40)));
    }

    private static final Supplier<EntityType<? extends Mob>> HUSK = () -> RedEntities.LATTICE_HUSK.get(), LAMP = () -> RedEntities.LAMP_HUSK.get(),
            CRAWLER = () -> RedEntities.WIRE_CRAWLER.get();

    private static final List<Zone> ZONES = List.of(
            zone(0, 176, 3, HUSK), zone(-44, 200, 3, HUSK, CRAWLER), zone(44, 200, 3, HUSK, HUSK, LAMP), zone(0, 110, 4, HUSK, LAMP),
            zone(-88, 132, 4, CRAWLER), zone(-137, 110, 5, HUSK, CRAWLER, LAMP), zone(-176, 66, 4, HUSK, LAMP), zone(88, 132, 4, HUSK, LAMP),
            zone(137, 110, 5, CRAWLER, CRAWLER, HUSK), zone(176, 44, 4, LAMP, HUSK), zone(-44, 22, 4, HUSK), zone(44, 22, 4, CRAWLER, LAMP),
            zone(0, 0, 4, HUSK, LAMP), zone(-88, -44, 4, LAMP, HUSK), zone(-137, -40, 4, CRAWLER), zone(-176, -110, 4, HUSK),
            zone(88, -44, 4, HUSK, CRAWLER), zone(137, -36, 5, HUSK, LAMP), zone(176, -132, 4, CRAWLER), zone(-44, -110, 5, HUSK, LAMP),
            zone(44, -110, 5, HUSK, LAMP, CRAWLER), zone(0, -140, 5, LAMP, HUSK), zone(-88, -198, 4, HUSK), zone(88, -198, 4, HUSK, LAMP),
            zone(-220, 0, 4, CRAWLER, HUSK), zone(220, 0, 4, HUSK, CRAWLER), zone(0, -264, 4, LAMP));

    @SafeVarargs
    private static Zone zone(int x, int z, int n, Supplier<EntityType<? extends Mob>>... kinds) { return new Zone(new BlockPos(x, 1, z), n, List.of(kinds)); }

    @Override protected List<Zone> zones() { return ZONES; }
    @Override public List<EntityType<? extends Mob>> surgeMobs() { return List.of(HUSK.get(), LAMP.get(), CRAWLER.get()); }

    // ---------------------------------------------------------------- the lamps overhead

    private static final Map<UUID, Integer> SEEN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> QUIET_UNTIL = new ConcurrentHashMap<>();

    @Override
    public float hazardLevel(RedGateSavedData.RedGateRecord rec, ServerPlayer player) {
        return Math.min(1F, SEEN.getOrDefault(player.getUUID(), 0) / (float) Searchlights.NOTICE_TICKS);
    }

    @Override
    protected void live(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, List<ServerPlayer> players) {
        if (rec.bossDefeated || level.getGameTime() % 2 != 0) return;
        BlockPos o = rec.regionOrigin();
        for (ServerPlayer p : players) {
            UUID id = p.getUUID();
            int seen = SEEN.getOrDefault(id, 0);
            boolean in = p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.isInvisible()
                    && Searchlights.lights(level, o, rec.insideTicks, p) && QUIET_UNTIL.getOrDefault(id, 0L) < level.getGameTime();
            int now = in ? seen + 2 : Math.max(0, seen - 1);
            if (now != seen) {
                SEEN.put(id, now);
                if (in && seen == 0) level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.8F, 0.6F);
                if (now % 8 < 2) com.projectzero.gates.red.RedGateService.syncClockToPlayer(p, rec, com.projectzero.gates.red.RedWorldRegistry.byId(ID));
            }
            if (now >= Searchlights.NOTICE_TICKS) {
                SEEN.put(id, 0);
                QUIET_UNTIL.put(id, level.getGameTime() + Searchlights.QUIET_TICKS);
                noticed(level, rec, p);
            }
        }
    }

    /** The light has settled on somebody: husks come down the cables round them. */
    private void noticed(ServerLevel level, RedGateSavedData.RedGateRecord rec, ServerPlayer p) {
        SystemNotices.system(p, NoticeType.WARNING, Component.translatable("red_world.projectzero.underside.noticed").withStyle(ChatFormatting.RED));
        level.playSound(null, p.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.6F, 0.5F);
        GateRank rank = com.projectzero.gates.red.RedWorld.combatRankFor(rec);
        int lv = (rank.minLevel() + rank.maxLevel()) / 2;
        for (int i = 0; i < Searchlights.COMING_DOWN; i++) {
            Mob m = spawn(level, i == 2 ? CRAWLER.get() : HUSK.get(), p.blockPosition(), 8, rank, lv, p);
            if (m instanceof com.projectzero.gates.red.mob.LatticeHuskEntity h) h.comeDown(14 + i * 5);
        }
    }

    // ---------------------------------------------------------------- drawing

    private static BlockState s(Block b) { return b.defaultBlockState(); }
    private static int lot(int v) { return Math.floorDiv(v + ROAD / 2, PITCH); }
    private static int in(int v) { return Math.floorMod(v + ROAD / 2, PITCH); }
    private static double reach(BlockPos p, double x, double z) { return Math.hypot(x - p.getX(), z - p.getZ()); }

    @Override
    protected void draw(RedCanvas c, int radius, GateRank rank) {
        streets(c, 0, false);
        streets(c, PITCH / 2, true);
        for (int i = lot(c.minX) - 1; i <= lot(c.maxX) + 1; i++) for (int k = lot(c.minZ) - 1; k <= lot(c.maxZ) + 1; k++) lot(c, i, k, rank);
        for (int i = lot(c.minX - PITCH / 2) - 1; i <= lot(c.maxX - PITCH / 2) + 1; i++)
            for (int k = lot(c.minZ - PITCH / 2) - 1; k <= lot(c.maxZ - PITCH / 2) + 1; k++) hangingLot(c, i, k);
        square(c);
        shelter(c, rank);
        market(c, rank);
        yard(c, rank);
        leaningTower(c, rank);
        fallenBlock(c, rank);
        arena(c, rank);
        cables(c);
    }

    /** Whether something of its own stands here instead of the usual blocks. */
    private static boolean kept(double x, double z, double margin) {
        return reach(ARENA, x, z) < 46 + margin || reach(SQUARE, x, z) < 15 + margin || reach(YARD, x, z) < 32 + margin
                || Math.abs(x - MARKET.getX()) < 18 + margin && Math.abs(z - MARKET.getZ()) < 34 + margin
                || reach(LEANING, x, z) < 16 + margin || reach(FALLEN, x, z) < 22 + margin || Math.abs(x) < 9 + margin && Math.abs(z - SHELTER.getZ()) < 5 + margin && x > 5;
    }

    private void streets(RedCanvas c, int off, boolean up) {
        for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) {
            int ix = in(x - off), iz = in(z - off);
            boolean roadX = iz < ROAD, roadZ = ix < ROAD;                                                     // a road along x, a road along z
            BlockState top;
            if (roadX && roadZ) top = s(ModCity.ASPHALT.get());
            else if (roadX || roadZ) {
                int across = roadX ? iz : ix, on = roadX ? ix : iz;
                Direction.Axis way = roadX ? Direction.Axis.X : Direction.Axis.Z;
                if (across == 0 || across == ROAD - 1) top = s(Blocks.SMOOTH_STONE);
                else if (on == ROAD + 1 || on == PITCH - 2) top = across % 2 == 1 ? ModCity.ASPHALT_CROSSING.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, way) : s(ModCity.ASPHALT.get());
                else if ((across == 4 || across == 5) && on % 6 < 3) top = ModCity.ASPHALT_LINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, way);
                else top = s(ModCity.ASPHALT.get());
            } else top = s(ModCity.PAVING_SLABS.get());
            if (up) {
                c.set(x, CEILING + 1, z, top);
                c.set(x, CEILING + 2, z, s(RedBlocks.LATTICE_PLATE.get()));
                lamps(c, x, z, ix, iz, true);
                continue;
            }
            for (int y = RedCanvas.MIN_Y + 1; y < 0; y++) c.set(x, y, z, s(y > -3 ? Blocks.COARSE_DIRT : Blocks.STONE));
            double hole = c.noise(x * 0.06, z * 0.06, 41) + c.noise(x * 0.21, z * 0.21, 42) * 0.35;
            if (hole > 0.74 && !kept(x, z, 0)) {                                                               // the road has fallen in
                c.set(x, 0, z, hole > 0.84 ? null : s(Blocks.GRAVEL));
                if (hole > 0.98) c.set(x, -1, z, (BlockState) null);
                continue;
            }
            c.set(x, 0, z, c.rnd(x, z, 43) < 0.04 && (roadX || roadZ) ? s(Blocks.GRAVEL) : top);
            double heap = c.noise(x * 0.11, z * 0.11, 44) + c.noise(x * 0.33, z * 0.33, 45) * 0.4;
            boolean avenue = Math.abs(x) < 5;                                                                   // the way to the arena stays open
            if (heap > (avenue ? 0.95 : 0.62) && !kept(x, z, 1)) {
                int high = 1 + (int) ((heap - 0.62) * 9);
                for (int y = 1; y <= Math.min(4, high); y++) c.set(x, y, z, DeadCity.rubble(c, x, y, z));
                if (c.rnd(x, z, 46) < 0.3) c.set(x, Math.min(4, high) + 1, z, s(Blocks.COBBLESTONE_SLAB));
            }
            if (c.rnd(x, z, 47) < 0.05 && c.empty(x, 1, z)) c.set(x, 1, z, Blocks.LIGHT_GRAY_CARPET.defaultBlockState()); // ash
            lamps(c, x, z, ix, iz, false);
        }
    }

    /** Street lamps: the ones overhead still burn. */
    private static void lamps(RedCanvas c, int x, int z, int ix, int iz, boolean up) {
        boolean pole = ix == ROAD && iz % 22 == 14 || iz == ROAD && ix % 22 == 14;
        boolean arm = ix == ROAD - 1 && iz % 22 == 14 || iz == ROAD - 1 && ix % 22 == 14;
        if (!pole && !arm || !up && kept(x, z, 2)) return;
        double r = c.rnd(Math.floorDiv(x, 3), Math.floorDiv(z, 3), up ? 48 : 49);
        int tall = up ? 6 : r < 0.35 ? 2 + (int) (r * 9) : 6;
        if (pole) for (int k = 1; k <= tall; k++) c.set(x, up ? CEILING + 1 - k : k, z, s(ModCity.LAMP_POLE.get()));
        else if (up) c.set(x, CEILING + 1 - tall, z, s(DenBlocks.TUBE_LAMP.get()));
        else if (tall == 6 && r > 0.9) c.set(x, 6, z, ModCity.STREET_LIGHT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ix == ROAD - 1 ? Direction.WEST : Direction.NORTH));
    }

    private void lot(RedCanvas c, int i, int k, GateRank rank) {
        int x0 = i * PITCH + ROAD / 2 + 2, z0 = k * PITCH + ROAD / 2 + 2, mid = 15;
        if (!c.touches(x0 - 1, z0 - 1, x0 + 30, z0 + 30)) return;
        int id = (int) (c.rnd(i, k, 50) * 1_000_000);
        double r = c.rnd(i, k, 51), t = c.rnd(i, k, 52);
        if (r < 0.24) {
            int h = 7 + (int) (t * 6);
            tower(c, x0 + 3, z0 + 3, 24, 24, h * DeadCity.FLOOR, id);
        } else if (r < 0.5) {
            put(c, x0, z0, 13, 30, 3 + (int) (t * 5), id);
            put(c, x0 + 17, z0, 13, 30, 3 + (int) (c.rnd(i, k, 53) * 4), id + 1);
        } else if (r < 0.86) {
            for (int n = 0; n < 4; n++) if (c.rnd(id, n, 54) < 0.92) put(c, x0 + n % 2 * 16, z0 + n / 2 * 16, 14, 14, 2 + (int) (c.rnd(id, n, 55) * 4), id + n);
        } else {
            for (int n = 0; n < 7; n++) deadTree(c, x0 + 3 + (int) (c.rnd(id, n, 56) * 24), z0 + 3 + (int) (c.rnd(id, n, 57) * 24), id + n);
        }
        // Something worth finding in one block out of three
        if (c.rnd(i, k, 58) < 0.34 && !kept(x0 + mid, z0 + mid, 16)) cache(c, x0 + 9, 1, z0 + 9, rank, r < 0.24);
    }

    private static void put(RedCanvas c, int x, int z, int w, int d, int floors, int id) {
        if (kept(x + w / 2.0, z + d / 2.0, Math.max(w, d) / 2.0)) return;
        DeadCity.building(c, x, z, w, d, floors * DeadCity.FLOOR, 0, false, style(id), id, 1, 0);
    }

    private static void tower(RedCanvas c, int x, int z, int w, int d, int h, int id) {
        if (kept(x + w / 2.0, z + d / 2.0, w / 2.0)) return;
        int low = h * 3 / 5 / DeadCity.FLOOR * DeadCity.FLOOR;
        DeadCity.building(c, x, z, w, d, low, 0, false, style(id), id, 0.35, 0);
        DeadCity.building(c, x + 3, z + 3, w - 6, d - 6, h - low, low, false, style(id), id + 7, 1, 0);
    }

    private static int style(int id) { return Math.floorMod(id / 7, 11) < 3 ? DeadCity.OFFICE : Math.floorMod(id / 7, 11) < 6 ? DeadCity.FLATS : Math.floorMod(id / 7, 11) < 8 ? DeadCity.BRUTAL : Math.floorMod(id / 7, 11) < 10 ? DeadCity.OLD : DeadCity.FRAME; }

    private void hangingLot(RedCanvas c, int i, int k) {
        int x0 = i * PITCH + ROAD / 2 + 2 + PITCH / 2, z0 = k * PITCH + ROAD / 2 + 2 + PITCH / 2, top = CEILING + 1;
        if (!c.touches(x0 - 1, z0 - 1, x0 + 30, z0 + 30)) return;
        int id = (int) (c.rnd(i, k, 60) * 1_000_000);
        double r = c.rnd(i, k, 61), t = c.rnd(i, k, 62);
        boolean overArena = reach(ARENA, x0 + 15, z0 + 15) < 52;
        int cap = overArena ? 3 : 14;
        if (r < 0.42) {
            int h = Math.min(cap, 6 + (int) (t * 7)) * DeadCity.FLOOR, low = Math.max(DeadCity.FLOOR, h * 3 / 5 / DeadCity.FLOOR * DeadCity.FLOOR);
            DeadCity.building(c, x0 + 3, z0 + 3, 24, 24, low, top, true, style(id), id, 0.2, 0);
            if (h > low) DeadCity.building(c, x0 + 6, z0 + 6, 18, 18, h - low, top - low, true, style(id), id + 7, 0.5, 0);
        } else if (r < 0.7) {
            DeadCity.building(c, x0, z0, 13, 30, Math.min(cap, 3 + (int) (t * 6)) * DeadCity.FLOOR, top, true, style(id), id, 0.5, 0);
            DeadCity.building(c, x0 + 17, z0, 13, 30, Math.min(cap, 2 + (int) (c.rnd(i, k, 63) * 6)) * DeadCity.FLOOR, top, true, style(id + 40), id + 40, 0.5, 0);
        } else for (int n = 0; n < 4; n++)
            DeadCity.building(c, x0 + n % 2 * 16, z0 + n / 2 * 16, 14, 14, Math.min(cap, 2 + (int) (c.rnd(id, n, 64) * 6)) * DeadCity.FLOOR, top, true, style(id + n * 31), id + n * 31, 0.5, 0);
    }

    private static void deadTree(RedCanvas c, int x, int z, int id) {
        if (kept(x, z, 2) || !c.near(x, z, 5)) return;
        int h = 4 + (int) (c.rnd(id, 1, 65) * 5);
        for (int y = 1; y <= h; y++) c.set(x, y, z, s(Blocks.STRIPPED_SPRUCE_WOOD));
        for (int b = 0; b < 4; b++) {
            Direction d = Direction.from2DDataValue(b);
            int from = 2 + (int) (c.rnd(id, b, 66) * (h - 2)), len = 1 + (int) (c.rnd(id, b, 67) * 3);
            for (int n = 1; n <= len; n++) c.set(x + d.getStepX() * n, from + n / 2, z + d.getStepZ() * n, s(Blocks.OAK_FENCE));
        }
    }

    static void cache(RedCanvas c, int x, int y, int z, GateRank rank, boolean high) {
        c.set(x, y, z, (BlockState) null);
        c.set(x, y + 1, z, (BlockState) null);
        c.then(x, y, z, (level, pos) -> RedGateLoot.placeCache(level, pos, rank, high, net.minecraft.util.RandomSource.create(pos.asLong())));
    }

    // ---------------------------------------------------------------- places

    private static void clear(RedCanvas c, BlockPos at, int r, int up) {
        for (int x = Math.max(c.minX, at.getX() - r); x <= Math.min(c.maxX, at.getX() + r); x++) for (int z = Math.max(c.minZ, at.getZ() - r); z <= Math.min(c.maxZ, at.getZ() + r); z++)
            if (reach(at, x, z) <= r) for (int y = 1; y <= up; y++) c.set(x, y, z, (BlockState) null);
    }

    /** Where the gate sets you down: a round of paving, a stopped clock, and the first cables. */
    private void square(RedCanvas c) {
        if (!c.near(SQUARE.getX(), SQUARE.getZ(), 16)) return;
        clear(c, SQUARE, 14, 40);
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            double d = Math.hypot(x, z);
            if (d <= 14.3) c.set(SQUARE.getX() + x, 0, SQUARE.getZ() + z, s(d > 13 ? Blocks.SMOOTH_STONE : (int) d % 4 == 0 ? ModSkyline.TERRAZZO.get() : ModCity.PAVING_SLABS.get()));
        }
        int x = SQUARE.getX() - 9, z = SQUARE.getZ() - 6;
        c.box(x - 1, 1, z - 1, x + 1, 1, z + 1, s(Blocks.POLISHED_ANDESITE));
        c.box(x, 2, z, x, 7, z, s(ModSkyline.BRUSHED_STEEL.get()));
        c.box(x - 1, 8, z - 1, x + 1, 10, z + 1, s(Blocks.POLISHED_DEEPSLATE));
        for (Direction d : Direction.Plane.HORIZONTAL) c.set(x + d.getStepX() * 2, 9, z + d.getStepZ() * 2, Blocks.WHITE_GLAZED_TERRACOTTA.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d));
        c.set(x, 11, z, s(Blocks.LIGHTNING_ROD));
    }

    /** A ticket hall somebody has kept warm; the lamps cannot see in. */
    private void shelter(RedCanvas c, GateRank rank) {
        int x0 = 6, z0 = SHELTER.getZ() - 5;
        if (!c.touches(x0 - 1, z0 - 1, x0 + 14, z0 + 11)) return;
        c.box(x0, 1, z0, x0 + 12, 6, z0 + 10, null);
        c.box(x0, 0, z0, x0 + 12, 0, z0 + 10, s(DenBlocks.STAINED_TILE.get()));
        for (int x = x0; x <= x0 + 12; x++) for (int z = z0; z <= z0 + 10; z++) {
            boolean e = x == x0 || x == x0 + 12 || z == z0 || z == z0 + 10;
            for (int y = 1; y <= 4 && e; y++) c.set(x, y, z, s(y == 3 && (x + z) % 3 != 0 ? Blocks.TINTED_GLASS : ModCity.SUBWAY_TILE.get()));
            c.set(x, 5, z, s(e ? Blocks.SMOOTH_STONE : ModCity.CAST_CONCRETE.get()));
        }
        c.box(x0, 1, z0 + 4, x0, 3, z0 + 6, null);
        c.set(x0 + 7, 1, z0 + 5, s(Blocks.CAMPFIRE));
        c.set(x0 + 4, 1, z0 + 2, s(ModStreetscape.CAFE_CHAIR.get()));
        c.set(x0 + 10, 1, z0 + 2, s(Blocks.CRAFTING_TABLE));
        c.set(x0 + 10, 1, z0 + 8, s(Blocks.BARREL));
        c.set(x0 + 9, 1, z0 + 8, s(Blocks.WHITE_WOOL));
        c.set(x0 + 8, 1, z0 + 8, s(Blocks.WHITE_CARPET));
        c.set(x0 + 6, 4, z0 + 5, s(Blocks.LANTERN).setValue(BlockStateProperties.HANGING, true));
        cache(c, x0 + 11, 1, z0 + 5, rank, false);
    }

    /** A long arcade under a broken glass roof, its stalls still laid out. */
    private void market(RedCanvas c, GateRank rank) {
        int mx = MARKET.getX(), mz = MARKET.getZ(), hw = 13, hl = 30;
        if (!c.touches(mx - hw - 1, mz - hl - 1, mx + hw + 1, mz + hl + 1)) return;
        for (int x = Math.max(c.minX, mx - hw); x <= Math.min(c.maxX, mx + hw); x++) for (int z = Math.max(c.minZ, mz - hl); z <= Math.min(c.maxZ, mz + hl); z++) {
            int dx = Math.abs(x - mx), dz = z - mz + hl, roof = 12 - (int) Math.round(dx * dx * 0.045);
            c.box(x, 1, z, x, 24, z, null);
            c.set(x, 0, z, s(((x + z) & 1) == 0 ? ModSkyline.TERRAZZO.get() : DenBlocks.STAINED_TILE.get()));
            boolean rib = dz % 6 == 0;
            if (dx == hw) {
                boolean post = rib || dz % 6 == 3;
                for (int y = 1; y <= roof; y++) c.set(x, y, z, post ? s(ModSkyline.BRUSHED_STEEL.get()) : y == 1 || y >= roof - 1 ? s(Blocks.GRAY_CONCRETE) : c.rnd(x, y, z, 70) < 0.55 && dz % 12 != 4 ? s(Blocks.GRAY_STAINED_GLASS_PANE) : null);
            } else if (rib) c.set(x, roof, z, ModSkyline.STEEL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            else if (c.noise(x * 0.2, z * 0.2, 71) < 0.15) c.set(x, roof, z, s(ModSkyline.CURTAIN_GLASS.get()));
            if (dx < 5 || dx >= hw - 1) {
                if (dx == 0 && dz % 12 == 6) c.set(x, 1, z, s(ModStreetscape.CAFE_TABLE.get()));
                if (dx == 1 && dz % 12 == 6) c.set(x, 1, z, ModStreetscape.CAFE_CHAIR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, x > mx ? Direction.WEST : Direction.EAST));
                continue;
            }
            // Stalls, 5 long with a gap, in two rows
            int along = dz % 10, stall = dz / 10 * 2 + (x > mx ? 1 : 0);
            Direction front = x > mx ? Direction.WEST : Direction.EAST;
            if (along < 2 || along > 7) continue;
            if (dx == 6) c.set(x, 1, z, along == 4 ? s(Blocks.COMPOSTER) : s(Blocks.STRIPPED_SPRUCE_WOOD));
            if (dx == 6 && c.rnd(x, z, 72) < 0.4) c.set(x, 2, z, s(c.rnd(x, z, 73) < 0.5 ? Blocks.FLOWER_POT : Blocks.CANDLE));
            if (dx == 5 && c.rnd(stall, 3, 74) < 0.75) c.set(x, 3, z, ModStreetscape.AWNINGS.get(stall % 3).get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front));
            if (dx >= 6 && dx <= 9 && (along == 2 || along == 7) && dx % 3 == 0) c.box(x, 1, z, x, 3, z, s(Blocks.SPRUCE_FENCE));
            if (dx >= 6 && dx <= 9 && c.rnd(stall, 5, 75) < 0.7) c.set(x, 4, z, s(Blocks.SPRUCE_SLAB));
            if (dx == 10 && along % 2 == 1) c.box(x, 1, z, x, 1 + (int) (c.rnd(x, z, 76) * 3), z, s(c.rnd(x, z, 77) < 0.5 ? Blocks.BARREL : ModStreetscape.GRAIN_SACKS.get()));
        }
        cache(c, mx - 8, 1, mz + 2, rank, true);
        cache(c, mx + 8, 1, mz - 18, rank, false);
    }

    /** Where the cables were wound: spools as big as houses, and two gantries over them. */
    private void yard(RedCanvas c, GateRank rank) {
        int yx = YARD.getX(), yz = YARD.getZ();
        if (!c.near(yx, yz, 33)) return;
        clear(c, YARD, 31, 60);
        for (int x = Math.max(c.minX, yx - 31); x <= Math.min(c.maxX, yx + 31); x++) for (int z = Math.max(c.minZ, yz - 31); z <= Math.min(c.maxZ, yz + 31); z++) {
            double d = reach(YARD, x, z);
            if (d > 31) continue;
            c.set(x, 0, z, s(c.rnd(x, z, 80) < 0.2 ? Blocks.GRAVEL : (x + z) % 7 == 0 ? RedBlocks.LATTICE_PLATE.get() : ModCity.CAST_CONCRETE.get()));
            if (d > 29.5 && (x * 3 + z) % 11 > 2) { c.set(x, 1, z, s(Blocks.IRON_BARS)); c.set(x, 2, z, s(Blocks.IRON_BARS)); }
        }
        int[][] spools = {{-14, -10, 6}, {2, -14, 5}, {15, -6, 6}, {-16, 9, 5}, {0, 12, 6}, {15, 13, 5}};
        for (int[] p : spools) {
            int cx = yx + p[0], cz = yz + p[1], r = p[2];
            if (!c.near(cx, cz, 9)) continue;
            for (int x = -4; x <= 4; x++) for (int z = -r; z <= r; z++) for (int y = -r; y <= r; y++) {
                double d = Math.hypot(z, y);
                boolean cheek = Math.abs(x) == 4;
                if (d > (cheek ? r + 0.3 : r - 1.2)) continue;
                BlockState b = cheek ? (d > r - 0.8 ? s(Blocks.POLISHED_DEEPSLATE) : d < 1.2 ? s(ModSkyline.BRUSHED_STEEL.get()) : (Math.abs(z) < 1 || Math.abs(y) < 1) ? s(RedBlocks.LATTICE_PLATE.get()) : null)
                        : RedBlocks.CABLE_COIL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
                if (b != null) c.set(cx + x, r + 1 + y, cz + z, b);
            }
        }
        for (int g = -1; g <= 1; g += 2) {                                                                      // gantries
            int gz = yz + g * 11 - 2;
            for (int side = -24; side <= 24; side += 48) for (int leg = -2; leg <= 2; leg += 4) c.box(yx + side, 1, gz + leg, yx + side, 22, gz + leg, s(ModSkyline.STEEL_BEAM.get()));
            for (int x = -26; x <= 26; x++) for (int leg = -2; leg <= 2; leg += 4) {
                c.set(yx + x, 22, gz + leg, ModSkyline.STEEL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                if (x % 4 == 0) c.box(yx + x, 22, gz - 1, yx + x, 22, gz + 1, ModSkyline.STEEL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            }
            int hook = yx + (g < 0 ? -7 : 8);
            c.box(hook - 1, 21, gz - 1, hook + 1, 21, gz + 1, s(RedBlocks.LATTICE_PLATE.get()));
            for (int y = 9; y <= 20; y++) c.set(hook, y, gz, s(RedBlocks.HUNG_CABLE.get()));
            c.set(hook, 8, gz, s(Blocks.ANVIL));
        }
        cache(c, yx, 1, yz, rank, true);
        cache(c, yx + 22, 1, yz + 4, rank, false);
    }

    /** A tower that has gone over by a third and leans into the city above it. The stairs still work. */
    private void leaningTower(RedCanvas c, GateRank rank) {
        int x = LEANING.getX() - 11, z = LEANING.getZ() - 11;
        if (!c.touches(x - 8, z - 8, x + 60, z + 30)) return;
        DeadCity.building(c, x, z, 22, 22, 16 * DeadCity.FLOOR, 0, false, DeadCity.OFFICE, 4242, 0.55, 0.26);
        for (int fx = x - 5; fx <= x + 26; fx++) for (int fz = z - 5; fz <= z + 26; fz++) {
            double e = Math.max(Math.max(x - fx, fx - x - 21), Math.max(z - fz, fz - z - 21));
            int high = (int) (3.4 - e * 0.7 + c.noise(fx * 0.3, fz * 0.3, 90) * 1.6);
            if (e > 0 && Math.abs(fz - z - 11) > 2 && Math.abs(fx - x - 11) > 2) for (int y = 1; y <= high; y++) c.set(fx, y, fz, DeadCity.rubble(c, fx, y, fz));
        }
        cache(c, x + 13 + (int) Math.round(40 * 0.26), 41, z + 14, rank, true);
        cache(c, x + 13 + (int) Math.round(60 * 0.26), 61, z + 8, rank, true);
    }

    /** One building of the upper city has come down and stands on its own roof, a piece of its street on top. */
    private void fallenBlock(RedCanvas c, GateRank rank) {
        int fx = FALLEN.getX(), fz = FALLEN.getZ(), up = 31;
        if (!c.near(fx, fz, 28)) return;
        for (int x = Math.max(c.minX, fx - 24); x <= Math.min(c.maxX, fx + 24); x++) for (int z = Math.max(c.minZ, fz - 24); z <= Math.min(c.maxZ, fz + 24); z++) {
            double d = reach(FALLEN, x, z);
            int high = (int) (7 - Math.max(0, d - 9) * 0.55 + c.noise(x * 0.2, z * 0.2, 95) * 2);
            for (int y = 1; y <= high; y++) c.set(x, y, z, DeadCity.rubble(c, x, y, z));
            double slab = d + c.noise(x * 0.25, z * 0.25, 96) * 4;
            if (slab < 18) {
                c.set(x, up + 1, z, s(in(x) < ROAD ? ModCity.ASPHALT.get() : ModCity.PAVING_SLABS.get()));
                c.set(x, up + 2, z, s(RedBlocks.LATTICE_PLATE.get()));
                if (slab < 12) c.set(x, up + 3, z, s(Blocks.GRAVEL));
            }
        }
        c.box(fx - 10, 1, fz - 10, fx + 9, 8, fz + 9, null);
        DeadCity.building(c, fx - 10, fz - 10, 20, 20, 35, up + 1, true, DeadCity.FLATS, 777, 0.6, 0);
        c.box(fx - 1, 1, fz + 8, fx + 1, 3, fz + 24, null);                                                      // the way in through the heap
        c.box(fx - 9, 0, fz - 9, fx + 8, 0, fz + 8, s(Blocks.GRAY_CONCRETE));
        cache(c, fx, 1, fz, rank, true);
        c.set(fx + 3, 1, fz, s(Blocks.SOUL_LANTERN));
    }

    /** The Loom: a floor of dark plate inside a ring of anchors, and high over it the ring the Saint hangs from. */
    private void arena(RedCanvas c, GateRank rank) {
        int ax = ARENA.getX(), az = ARENA.getZ();
        if (!c.near(ax, az, 47)) return;
        for (int x = Math.max(c.minX, ax - 46); x <= Math.min(c.maxX, ax + 46); x++) for (int z = Math.max(c.minZ, az - 46); z <= Math.min(c.maxZ, az + 46); z++) {
            double d = reach(ARENA, x, z), a = Math.atan2(z - az, x - ax);
            if (d > 46) continue;
            c.box(x, 1, z, x, 58, z, null);
            boolean spoke = Math.abs(Math.sin(a * 4)) < 1.1 / Math.max(3, d);
            c.set(x, 0, z, s(d > 36 ? (c.rnd(x, z, 100) < 0.15 ? Blocks.GRAVEL : ModCity.PAVING_SLABS.get()) : d > 34 ? Blocks.POLISHED_DEEPSLATE : spoke ? Blocks.WAXED_CUT_COPPER
                    : (int) d % 9 == 0 ? ModSkyline.BRUSHED_STEEL.get() : c.rnd(x, z, 101) < 0.08 ? Blocks.CRACKED_DEEPSLATE_TILES : RedBlocks.LATTICE_PLATE.get()));
            double way = Math.abs(x - ax);                                                                       // open towards the avenue
            if (d > 38 && d < 45 && !(z > az && way < 7)) {
                double h = (c.noise(x * 0.16, z * 0.16, 102) + 0.35) * 9 * (1 - Math.abs(d - 41.5) / 3.5);
                for (int y = 1; y <= h; y++) c.set(x, y, z, DeadCity.rubble(c, x, y, z));
            }
            // The ring overhead
            double t = Math.hypot(d - 17, 0);
            if (t < 3.2) for (int y = 0; y < 5; y++) if (Math.hypot(d - 17, (y - 2) * 1.2) < 2.9)
                c.set(x, 88 + y, z, s(Math.abs(d - 17) > 2 || y == 0 || y == 4 ? (int) Math.floor((a + Math.PI) * 6) % 3 == 0 ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_CUT_COPPER : ModSkyline.BRUSHED_STEEL.get()));
            if (d < 14.2 && Math.abs(Math.sin(a * 3)) < 1.2 / Math.max(2, d)) c.set(x, 90, z, s(ModSkyline.BRUSHED_STEEL.get()));
            if (d < 3.2) c.box(x, 89, z, x, 91, z, s(d < 1.6 ? DenBlocks.TUBE_LAMP.get() : Blocks.WAXED_CUT_COPPER));
        }
        for (int i = 0; i < 12; i++) {
            double a = (i + 0.5) * Math.PI / 6;
            int px = ax + (int) Math.round(Math.cos(a) * 33), pz = az + (int) Math.round(Math.sin(a) * 33);
            c.box(px - 1, 1, pz - 1, px + 1, 2, pz + 1, s(Blocks.POLISHED_DEEPSLATE));
            c.box(px, 3, pz, px, 4, pz, s(ModSkyline.BRUSHED_STEEL.get()));
            for (int y = 5; y <= CEILING; y++) c.fill(px, y, pz, s(RedBlocks.HUNG_CABLE.get()));
            int rx = ax + (int) Math.round(Math.cos(a) * 17), rz = az + (int) Math.round(Math.sin(a) * 17);
            for (int y = 93; y <= CEILING; y++) c.fill(rx, y, rz, s(RedBlocks.HUNG_CABLE.get()));
        }
        for (int i = 0; i < 4; i++) {                                                                            // where the Saint's own cables are made fast
            BlockPos w = com.projectzero.gates.red.mob.SuspendedSaintEntity.winchSpot(i);
            int wx = ax + w.getX(), wz = az + w.getZ();
            c.box(wx - 1, 0, wz - 1, wx + 1, 0, wz + 1, s(Blocks.WAXED_CUT_COPPER));
            c.set(wx, 1, wz, RedBlocks.CABLE_WINCH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, w.getZ() > 0 ? Direction.NORTH : Direction.SOUTH));
        }
        cache(c, ax - 40, 1, az, rank, true);
        cache(c, ax + 40, 1, az, rank, true);
    }

    /** Thousands of them, each from the lowest thing above a spot to the highest thing below it. */
    private void cables(RedCanvas c) {
        int cell = 6;
        for (int i = Math.floorDiv(c.minX, cell) - 1; i <= Math.floorDiv(c.maxX, cell); i++) for (int k = Math.floorDiv(c.minZ, cell) - 1; k <= Math.floorDiv(c.maxZ, cell); k++) {
            int x = i * cell + (int) (c.rnd(i, k, 110) * cell), z = k * cell + (int) (c.rnd(i, k, 111) * cell);
            if (!c.inside(x, z) || reach(ARENA, x, z) < 44) continue;
            boolean busy = reach(YARD, x, z) < 34;
            boolean road = in(x) < ROAD || in(z) < ROAD;
            if (c.rnd(i, k, 112) > (busy ? 0.5 : road ? 0.12 : 0.42)) continue;
            // From the top down: skip what hangs, then run until something stands in the way.
            int from = CEILING;
            while (from > 1 && !c.empty(x, from, z)) from--;
            while (from > 1 && !clearBelow(c, x, from, z)) from--;
            for (int y = from; y > 0 && c.empty(x, y, z); y--) c.set(x, y, z, s(RedBlocks.HUNG_CABLE.get()));
        }
    }

    /** True when nothing hangs lower than this point, so a cable from here meets no ceiling. */
    private static boolean clearBelow(RedCanvas c, int x, int y, int z) {
        for (int k = y; k > 66; k--) if (!c.empty(x, k, z)) return false;
        return true;
    }
}
