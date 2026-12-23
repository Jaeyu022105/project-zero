package com.projectzero.gates;

import com.projectzero.ProjectZero;
import com.projectzero.den.Den;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a gate's dungeon in {@code projectzero:dungeon} (DESIGN-DOCUMENT.md §9).
 *
 * A dungeon is a remnant of another world: a big cave system of domed chambers joined by
 * winding tunnels, from an entrance cavern to a huge boss cavern, with side caves. Each dungeon
 * rolls a "world" (crystal grotto, sunken ruins, fungal hollow, frozen tomb, ember depths, bone
 * ossuary, sculk abyss, mossy crypt) weighted by rank. Walls carry mineable mana crystals,
 * chambers hold broken ruins of whatever lived there, and chests are scattered around.
 *
 * Even a small gate is big: 4 chambers and a boss cavern, roughly 130 blocks end to end.
 *
 * The layout is deterministic from the slot and size, so {@link #exitPortalCenter} and
 * {@link #entranceSpawn} recompute positions without saving anything. The world type also
 * comes from the slot, so a gate keeps its look. Slots are never reused.
 *
 * Only a 3-block shell around the caves is placed (the dimension is a void), which keeps a
 * large dungeon to a few hundred thousand block writes on first entry.
 */
public final class GateDungeonArena {
    private GateDungeonArena() {}

    public static final String DUNGEON_SLOT_KEY = ProjectZero.MOD_ID + ":dungeon_slot";

    /** Bulk writes: tell clients, skip neighbour shape updates (we place whole shapes at once). */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SHELL = 3;
    private static final int ENTRANCE_Z = 18;

    // ---------------------------------------------------------------- layout

    enum Kind { ENTRANCE, CHAMBER, SIDE, TREASURE, BOSS }

    /** A domed cave: floor at {@code floor}, horizontal radii rx/rz, dome height h. */
    record Cave(Kind kind, int x, int floor, int z, int rx, int rz, int h) {
        double reach() { return Math.max(rx, rz); }
    }

    /** A tunnel from a to b through a bend point, radius w, height hgt. */
    record Tunnel(Cave a, Cave b, double bendX, double bendZ, int w, int hgt) {}

    record Layout(List<Cave> caves, List<Tunnel> tunnels) {
        Cave entrance() { return caves.get(0); }
        Cave boss() {
            for (Cave c : caves) if (c.kind == Kind.BOSS) return c;
            return caves.get(caves.size() - 1);
        }
    }

    /**
     * Slots built as a climb ({@link Den#climbs}). Everything that asks for a layout knows only slot and size, so the saved
     * records note it here when they are loaded or a dungeon is built.
     */
    private static final java.util.Set<Integer> CLIMBS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static void noteClimb(int slot, int world) {
        Den den = Den.byWorld(world);
        if (den != null && den.climbs()) CLIMBS.add(slot);
        else CLIMBS.remove(slot);
    }

    static void forgetClimbs() { CLIMBS.clear(); }

    public static BlockPos origin(int slot) {
        return new BlockPos(slot * GateRules.DUNGEON_SLOT_STRIDE, GateRules.DUNGEON_FLOOR_Y, 0);
    }

    static Layout layout(int slot, GateSize size) {
        return layout(slot, size, false);
    }

    /**
     * Sea dungeons: same plan, but every cave floor sits below the entrance floor and the whole
     * dungeon is flooded up to it (see {@link #waterLevel}); chambers keep an air pocket under
     * their domes to come up for breath.
     */
    static Layout layout(int slot, GateSize size, boolean sea) {
        RandomSource random = RandomSource.create(slot * 7919L + size.ordinal() * 31L + 17L);
        boolean climb = !sea && CLIMBS.contains(slot);
        int gap = climb ? DenRules.STOREY_GAP : 0;
        BlockPos o = origin(slot);
        int chain = switch (size) { case SMALL -> 4; case MEDIUM -> 6; case LARGE -> 8; };
        int sides = switch (size) { case SMALL -> 1; case MEDIUM -> 2; case LARGE -> 4; };
        int treasures = switch (size) { case SMALL -> 1; case MEDIUM -> 2; case LARGE -> 3; };
        int maxR = switch (size) { case SMALL -> 13; case MEDIUM -> 15; case LARGE -> 18; };

        List<Cave> caves = new ArrayList<>();
        List<Tunnel> tunnels = new ArrayList<>();
        Cave entrance = new Cave(Kind.ENTRANCE, o.getX(), o.getY(), o.getZ() + ENTRANCE_Z, 10, 10, 9);
        caves.add(entrance);

        // Main chain winding forward (+z), up and down a little.
        Cave prev = entrance;
        double heading = 0;
        List<Cave> chainCaves = new ArrayList<>();
        for (int i = 0; i < chain; i++) {
            int r = 9 + random.nextInt(maxR - 8);
            Cave next = null;
            for (int attempt = 0; attempt < 12 && next == null; attempt++) {
                double h = Math.max(-1.0, Math.min(1.0, heading + (random.nextDouble() - 0.5) * 1.4));
                // Stay inside this slot's lane (slots are 512 apart on X).
                if (prev.x - o.getX() > 110) h = -Math.abs(h);
                else if (prev.x - o.getX() < -110) h = Math.abs(h);
                double dist = prev.reach() + r + 10 + gap + random.nextInt(10);
                int nx = (int) Math.round(prev.x + Math.sin(h) * dist);
                int nz = (int) Math.round(prev.z + Math.cos(h) * dist);
                int floor = climb ? prev.floor + DenRules.STOREY_RISE : sea ? o.getY() - 6 - random.nextInt(8)
                        : Math.max(o.getY() - 8, Math.min(o.getY() + 10, prev.floor + random.nextInt(9) - 4));
                int dome = sea ? (o.getY() - floor) + 5 + random.nextInt(6) : 9 + random.nextInt(8);
                Cave c = new Cave(Kind.CHAMBER, nx, floor, nz, r + random.nextInt(3) - 1, r + random.nextInt(3) - 1, dome);
                if (fits(caves, c, 6)) { next = c; heading = h * 0.6; }
            }
            if (next == null) continue;
            caves.add(next);
            chainCaves.add(next);
            tunnels.add(tunnel(prev, next, random));
            prev = next;
        }

        // Boss cavern straight-ish ahead (sized by GateSize and boss height from ArenaRules, §26e).
        int bossR = com.projectzero.lairs.ArenaRules.dungeonBossRadius(size, com.projectzero.lairs.ArenaRules.DEFAULT_DUNGEON_BOSS_HEIGHT);
        int bossH = com.projectzero.lairs.ArenaRules.dungeonBossHeight(size, com.projectzero.lairs.ArenaRules.DEFAULT_DUNGEON_BOSS_HEIGHT);
        Cave boss = null;
        for (int attempt = 0; attempt < 20 && boss == null; attempt++) {
            double h = (random.nextDouble() - 0.5) * 0.6;
            double dist = prev.reach() + bossR + 12 + gap + attempt * 2;
            Cave c = new Cave(Kind.BOSS, (int) Math.round(prev.x + Math.sin(h) * dist), sea ? o.getY() - 10 : climb ? prev.floor + DenRules.STOREY_RISE : prev.floor,
                    (int) Math.round(prev.z + Math.cos(h) * dist), bossR, bossR, sea ? bossH + 1 : bossH);
            if (fits(caves, c, 6)) boss = c;
        }
        if (boss == null) {
            boss = new Cave(Kind.BOSS, prev.x, climb ? prev.floor + DenRules.STOREY_RISE : prev.floor, (int) (prev.z + prev.reach() + bossR + 18 + gap), bossR, bossR, bossH);
        }
        caves.add(boss);
        tunnels.add(tunnel(prev, boss, random));

        // Side caves and treasure caves branch off the chain.
        for (int i = 0; i < sides + treasures && !chainCaves.isEmpty(); i++) {
            Kind kind = i < treasures ? Kind.TREASURE : Kind.SIDE;
            Cave host = chainCaves.get(random.nextInt(chainCaves.size()));
            for (int attempt = 0; attempt < 10; attempt++) {
                double a = (random.nextBoolean() ? 1 : -1) * (Math.PI / 2 + (random.nextDouble() - 0.5) * 0.9);
                int r = kind == Kind.TREASURE ? 7 + random.nextInt(3) : 9 + random.nextInt(5);
                double dist = host.reach() + r + 9 + random.nextInt(8);
                int floor = sea ? o.getY() - 5 - random.nextInt(6) : host.floor + random.nextInt(5) - 2;
                int h = sea ? (o.getY() - floor) + 4 + random.nextInt(4) : kind == Kind.TREASURE ? 7 : 9 + random.nextInt(5);
                Cave c = new Cave(kind, (int) Math.round(host.x + Math.sin(a) * dist), floor,
                        (int) Math.round(host.z + Math.cos(a) * dist), r, r, h);
                // Reserve the +Z corridor behind the boss cavern for physical Hidden Sections (§9).
                boolean cutsHiddenZone = (c.z + c.rz) >= (boss.z + boss.rz - 6)
                        && Math.abs(c.x - boss.x) <= (com.projectzero.gates.hidden.HiddenDungeonRules.TRIAL_HALF_WIDTH + c.rx + 10);
                if (!cutsHiddenZone && fits(caves, c, 6) && !(climb && besideStair(tunnels, host, c))) {
                    caves.add(c);
                    tunnels.add(tunnel(host, c, random));
                    break;
                }
            }
        }
        return new Layout(caves, tunnels);
    }

    private static boolean fits(List<Cave> caves, Cave c, int gap) {
        for (Cave o : caves) {
            double d = Math.hypot(o.x - c.x, o.z - c.z);
            if (d < o.reach() + c.reach() + gap) return false;
        }
        return true;
    }

    /** A side room whose way in would run along a stair could be a way round the bars. */
    private static boolean besideStair(List<Tunnel> tunnels, Cave host, Cave side) {
        double sx = side.x - host.x, sz = side.z - host.z, sl = Math.hypot(sx, sz);
        for (Tunnel t : tunnels) {
            if (t.a != host && t.b != host) continue;
            double dx = t.bendX - host.x, dz = t.bendZ - host.z;
            if ((dx * sx + dz * sz) / (sl * Math.max(1, Math.hypot(dx, dz))) > 0.6) return true;
        }
        return false;
    }

    /** How far a built room reaches in the direction (dx, dz), see {@link #carveRoom}. */
    private static double rim(Cave c, double dx, double dz) {
        double len = Math.max(1.0E-4, Math.hypot(dx, dz)), nx = dx / len / c.rx, nz = dz / len / c.rz;
        return 1 / (c.kind == Kind.BOSS ? Math.hypot(nx, nz) : Math.pow(nx * nx * nx * nx + nz * nz * nz * nz, 0.25));
    }

    private static Tunnel tunnel(Cave a, Cave b, RandomSource random) {
        double mx = (a.x + b.x) / 2.0, mz = (a.z + b.z) / 2.0;
        double dx = b.x - a.x, dz = b.z - a.z, len = Math.max(1, Math.hypot(dx, dz));
        double off = (random.nextDouble() - 0.5) * Math.min(16, len * 0.35);
        // Wide and tall enough so 3-5 block mobs (Orcs, Rootwalkers, Dusk Wardens) never wedge in tunnels.
        return new Tunnel(a, b, mx - dz / len * off, mz + dx / len * off, 4 + random.nextInt(2), 7 + random.nextInt(2));
    }

    public static Vec3 entranceSpawn(int slot) {
        BlockPos o = origin(slot);
        return new Vec3(o.getX() + 0.5, o.getY() + 1.0, o.getZ() + ENTRANCE_Z + 0.5);
    }

    /** Bottom-left block of the 2x3 exit rift, near the far side of the boss cavern. */
    public static BlockPos exitPortalCenter(int slot, GateSize size) {
        return exitPortalCenter(slot, size, false);
    }

    public static BlockPos exitPortalCenter(int slot, GateSize size, boolean sea) {
        Cave b = layout(slot, size, sea).boss();
        // Sea: on top of the island that rises out of the water.
        return new BlockPos(b.x, sea ? waterLevel(slot) + 1 : b.floor + 2, b.z + b.rz - 7);
    }

    /** Public boss cavern geometry exposed to {@link com.projectzero.gates.hidden.HiddenSectionBuilder}. */
    public record BossCaveInfo(int x, int floor, int z, int rx, int rz, int h) {}

    public static BossCaveInfo bossCaveInfo(int slot, GateSize size, boolean sea) {
        Cave b = layout(slot, size, sea).boss();
        return new BossCaveInfo(b.x, b.floor, b.z, b.rx, b.rz, b.h);
    }

    /** Bounding box enclosing the boss cavern of {@code slot}. */
    public static AABB bossArenaBounds(int slot, GateSize size, boolean sea) {
        Cave b = layout(slot, size, sea).boss();
        return new AABB(
                b.x - b.rx - 2, b.floor - 2, b.z - b.rz - 2,
                b.x + b.rx + 3, b.floor + b.h + 4, b.z + b.rz + 3);
    }

    /**
     * Candidate block positions spanning the tunnel mouth into the boss cavern so
     * {@link BossArenaLockService} can plug all air cells with {@code rift_seal}.
     */
    public static List<BlockPos> bossTunnelMouthPositions(int slot, GateSize size, boolean sea) {
        Layout layout = layout(slot, size, sea);
        Cave boss = layout.boss();
        Tunnel entrance = null;
        for (Tunnel t : layout.tunnels) {
            if (t.b == boss || t.a == boss) {
                entrance = t;
                break;
            }
        }
        if (entrance == null) return List.of();

        double dx = entrance.bendX - boss.x;
        double dz = entrance.bendZ - boss.z;
        double len = Math.hypot(dx, dz);
        if (len < 1.0E-4) return List.of();
        double dirX = dx / len;
        double dirZ = dz / len;
        double perpX = -dirZ;
        double perpZ = dirX;

        // Place the plug just outside the boss cavern rim inside the incoming tunnel.
        double rimDist = Math.min(len * 0.75, boss.reach() + 2.0);
        double cx = boss.x + dirX * rimDist;
        double cz = boss.z + dirZ * rimDist;
        Cave other = entrance.b == boss ? entrance.a : entrance.b;
        double f = rimDist / len;
        int floorY = (int) Math.round(boss.floor + (((boss.floor + other.floor) / 2.0) - boss.floor) * f);

        int halfWidth = entrance.w + 3;
        int minY = floorY - 1;
        int maxY = floorY + entrance.hgt + 3;
        if (!sea && CLIMBS.contains(slot)) {          // the top of a stair, which may still be a few steps short of the hall
            minY = boss.floor - 5;
            maxY = boss.floor + entrance.hgt + 3;
        }

        java.util.LinkedHashSet<BlockPos> out = new java.util.LinkedHashSet<>();
        for (int along = -1; along <= 1; along++) {
            for (int side = -halfWidth; side <= halfWidth; side++) {
                int bx = (int) Math.round(cx + dirX * along + perpX * side);
                int bz = (int) Math.round(cz + dirZ * along + perpZ * side);
                for (int y = minY; y <= maxY; y++) {
                    out.add(new BlockPos(bx, y, bz));
                }
            }
        }
        return new ArrayList<>(out);
    }

    /** Sea dungeons are flooded up to (and including) this Y: the entrance floor. */
    static int waterLevel(int slot) {
        return origin(slot).getY();
    }

    // ---------------------------------------------------------------- worlds

    /** One "other world" look. Blocks are picked with noise so patches read as strata. */
    private record World(String name, BlockState[] walls, BlockState[] floors, BlockState ceiling, BlockState deep,
                         BlockState boundSkin,
                         BlockState[] ruin, BlockState ceilingLight, BlockState floorLight, BlockState hanging,
                         BlockState[] flora, BlockState wallGrowth, double crystals) {}

    /** Public read-only palette for a dungeon slot's theme, used by Dungeon Break corruption spread. */
    public record CorruptionPalette(String themeName, BlockState[] ground, BlockState[] subsurface,
                                    BlockState[] accents, BlockState lightBlock, boolean sea) {}

    public static CorruptionPalette themePaletteFor(MinecraftServer server, int slot, GateRank rank, boolean sea) {
        World w = world(worldOf(server, slot, rank, sea));
        return new CorruptionPalette(w.name, w.floors, w.walls, w.ruin, w.ceilingLight, sea);
    }

    private static World world(int index) {
        return switch (index) {
            case 0 -> new World("Crystal Grotto",
                    s(Blocks.TUFF, Blocks.CALCITE, Blocks.SMOOTH_BASALT), s(Blocks.TUFF, Blocks.CALCITE),
                    b(Blocks.TUFF), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_TUFF.get()),
                    s(Blocks.TUFF_BRICKS, Blocks.CHISELED_TUFF_BRICKS, Blocks.POLISHED_TUFF),
                    b(Blocks.AMETHYST_BLOCK), b(Blocks.AMETHYST_CLUSTER), null,
                    s(Blocks.SMALL_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD), Blocks.GLOW_LICHEN.defaultBlockState(), 2.2);
            case 1 -> new World("Sunken Ruins",
                    s(Blocks.PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICKS), s(Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY),
                    b(Blocks.DARK_PRISMARINE), b(Blocks.STONE), b(ModBlocks.BOUND_PRISMARINE.get()),
                    s(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE),
                    b(Blocks.SEA_LANTERN), b(Blocks.SEA_LANTERN), null,
                    s(Blocks.DEAD_BRAIN_CORAL, Blocks.DEAD_TUBE_CORAL, Blocks.DEAD_FIRE_CORAL), null, 1.0);
            case 2 -> new World("Fungal Hollow",
                    s(Blocks.MUD, Blocks.MOSS_BLOCK, Blocks.PACKED_MUD), s(Blocks.MOSS_BLOCK, Blocks.MYCELIUM, Blocks.ROOTED_DIRT),
                    b(Blocks.MOSS_BLOCK), b(Blocks.DIRT), b(ModBlocks.BOUND_MUD_BRICKS.get()),
                    s(Blocks.MUD_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.PACKED_MUD),
                    b(Blocks.SHROOMLIGHT), b(Blocks.SHROOMLIGHT), b(Blocks.HANGING_ROOTS),
                    s(Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.MOSS_CARPET, Blocks.SHORT_GRASS), Blocks.GLOW_LICHEN.defaultBlockState(), 0.8);
            case 3 -> new World("Frozen Tomb",
                    s(Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK), s(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE),
                    b(Blocks.PACKED_ICE), b(Blocks.STONE), b(ModBlocks.BOUND_PACKED_ICE.get()),
                    s(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_DIORITE),
                    b(Blocks.SEA_LANTERN), b(Blocks.SOUL_LANTERN), null,
                    s(Blocks.SNOW), null, 1.2);
            case 4 -> new World("Ember Depths",
                    s(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.SMOOTH_BASALT), s(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.MAGMA_BLOCK),
                    b(Blocks.BLACKSTONE), b(Blocks.BASALT), b(ModBlocks.BOUND_BLACKSTONE.get()),
                    s(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE),
                    b(Blocks.SHROOMLIGHT), b(Blocks.LANTERN), null,
                    s(Blocks.CRIMSON_ROOTS), null, 1.0);
            case 5 -> new World("Bone Ossuary",
                    s(Blocks.SOUL_SOIL, Blocks.BONE_BLOCK, Blocks.DEEPSLATE), s(Blocks.SOUL_SOIL, Blocks.SOUL_SAND),
                    b(Blocks.DEEPSLATE), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(Blocks.DEEPSLATE_BRICKS, Blocks.BONE_BLOCK, Blocks.CRACKED_DEEPSLATE_BRICKS),
                    b(Blocks.OCHRE_FROGLIGHT), b(Blocks.SOUL_LANTERN), null,
                    s(Blocks.COBWEB, Blocks.SKELETON_SKULL), null, 1.0);
            case 6 -> new World("Sculk Abyss",
                    s(Blocks.DEEPSLATE, Blocks.SCULK, Blocks.COBBLED_DEEPSLATE), s(Blocks.SCULK, Blocks.DEEPSLATE),
                    b(Blocks.DEEPSLATE), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(Blocks.REINFORCED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.CHISELED_DEEPSLATE),
                    b(Blocks.VERDANT_FROGLIGHT), b(Blocks.SOUL_LANTERN), null,
                    s(Blocks.SCULK_SENSOR), Blocks.SCULK_VEIN.defaultBlockState(), 1.4);
            case 8 -> new World("Amber Nest",
                    s(DenBlocks.CHEWED_EARTH.get(), Blocks.PACKED_MUD, DenBlocks.BROOD_COMB.get()), s(DenBlocks.CHEWED_EARTH.get(), Blocks.ROOTED_DIRT, Blocks.PACKED_MUD),
                    b(DenBlocks.CHEWED_EARTH.get()), b(Blocks.DIRT), b(ModBlocks.BOUND_MUD_BRICKS.get()),
                    s(DenBlocks.CHEWED_EARTH.get(), DenBlocks.BROOD_COMB.get(), Blocks.PACKED_MUD),
                    b(DenBlocks.NEST_AMBER.get()), b(DenBlocks.NEST_AMBER.get()), b(Blocks.HANGING_ROOTS),
                    s(DenBlocks.NEST_RESIN.get(), DenBlocks.NEST_RESIN.get(), DenBlocks.NEST_RESIN.get(), DenBlocks.NEST_RESIN.get(), DenBlocks.BROOD_EGG.get()), null, 0.5);
            case 9 -> new World("Pale Hollow",
                    s(DenBlocks.WEBBED_STONE.get(), Blocks.DEEPSLATE, DenBlocks.SILK_BALE.get()), s(DenBlocks.WEBBED_STONE.get(), Blocks.DEEPSLATE, Blocks.TUFF),
                    b(DenBlocks.WEBBED_STONE.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.SILK_BALE.get(), DenBlocks.WEBBED_STONE.get(), Blocks.COBBLED_DEEPSLATE),
                    b(DenBlocks.GLOW_SILK.get()), b(DenBlocks.GLOW_SILK.get()), b(DenBlocks.SILK_DRAPE.get()),
                    s(Blocks.COBWEB, DenBlocks.SILK_COCOON.get(), Blocks.AIR, Blocks.AIR), null, 0.8);
            case 10 -> new World("Serpent Mire",
                    s(DenBlocks.COIL_STONE.get(), Blocks.MUD, Blocks.MOSSY_COBBLESTONE), s(Blocks.MUD, Blocks.MOSS_BLOCK, DenBlocks.COIL_STONE.get()),
                    b(DenBlocks.COIL_STONE.get()), b(Blocks.STONE), b(ModBlocks.BOUND_STONE.get()),
                    s(DenBlocks.COIL_STONE.get(), DenBlocks.COIL_CARVING.get(), Blocks.MOSSY_COBBLESTONE),
                    b(DenBlocks.MIRE_LAMP.get()), b(DenBlocks.MIRE_LAMP.get()), b(Blocks.HANGING_ROOTS),
                    s(DenBlocks.SHED_SKIN.get(), Blocks.MOSS_CARPET, Blocks.MOSS_CARPET, Blocks.BROWN_MUSHROOM), Blocks.GLOW_LICHEN.defaultBlockState(), 0.6);
            case 11 -> new World("Orc Warhold",
                    s(Blocks.DRIPSTONE_BLOCK, Blocks.STONE, Blocks.COARSE_DIRT), s(Blocks.COARSE_DIRT, Blocks.PACKED_MUD, Blocks.GRAVEL),
                    b(Blocks.DRIPSTONE_BLOCK), b(Blocks.STONE), b(ModBlocks.BOUND_STONE.get()),
                    s(DenBlocks.HIDE_WALL.get(), Blocks.STRIPPED_SPRUCE_LOG, Blocks.BONE_BLOCK),
                    b(Blocks.MAGMA_BLOCK), b(DenBlocks.WAR_BRAZIER.get()), null,
                    s(Blocks.SKELETON_SKULL, Blocks.AIR, Blocks.AIR, Blocks.AIR), null, 0.6);
            case 12 -> new World("Drafted Halls",
                    s(DenBlocks.DRAFT_STONE.get()), s(DenBlocks.DRAFT_TILE.get()),
                    b(DenBlocks.DRAFT_STONE.get()), b(Blocks.STONE), b(ModBlocks.BOUND_STONE.get()),
                    s(DenBlocks.DRAFT_STONE.get(), DenBlocks.DRAFT_TILE.get(), DenBlocks.CHALK_TILE.get()),
                    b(DenBlocks.PLAN_LAMP.get()), b(DenBlocks.PLAN_LAMP.get()), null, s(), null, 0.4);
            case 13 -> new World("Relic Tomb",
                    s(DenBlocks.BURIAL_STONE.get()), s(DenBlocks.BURIAL_STONE.get(), Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES),
                    b(DenBlocks.BURIAL_STONE.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.BURIAL_STONE.get(), DenBlocks.GILT_RELIEF.get(), Blocks.POLISHED_DEEPSLATE),
                    b(DenBlocks.VOTIVE_LAMP.get()), b(DenBlocks.VOTIVE_LAMP.get()), null, s(), null, 0.4);
            case 14 -> new World("Last Playhouse",
                    s(DenBlocks.PLAYHOUSE_PANEL.get()), s(DenBlocks.STAGE_BOARDS.get()),
                    b(Blocks.DARK_OAK_PLANKS), b(Blocks.STONE), b(ModBlocks.BOUND_STONE.get()),
                    s(DenBlocks.STAGE_BOARDS.get(), DenBlocks.PLAYHOUSE_PANEL.get(), DenBlocks.VELVET_DRAPE.get()),
                    b(DenBlocks.LIMELIGHT.get()), b(DenBlocks.LIMELIGHT.get()), b(DenBlocks.HUNG_PUPPET.get()), s(), null, 0.3);
            case 15 -> new World("Swallowed Deep",
                    s(DenBlocks.GULLET_FLESH.get(), DenBlocks.GULLET_FLESH.get(), DenBlocks.PULSE_VEIN.get()), s(DenBlocks.GULLET_FLESH.get()),
                    b(DenBlocks.GULLET_FLESH.get()), b(Blocks.STONE), b(ModBlocks.BOUND_MUD_BRICKS.get()),
                    s(DenBlocks.RIB_BONE.get(), DenBlocks.GULLET_FLESH.get(), DenBlocks.PULSE_VEIN.get()),
                    b(DenBlocks.BILE_SAC.get()), b(DenBlocks.BILE_SAC.get()), null,
                    s(DenBlocks.VILLI.get(), DenBlocks.VILLI.get(), DenBlocks.VILLI.get(), Blocks.AIR), null, 0.5);
            case 16 -> new World("Lost Line",
                    s(DenBlocks.STAINED_TILE.get()), s(DenBlocks.PLATFORM_CONCRETE.get()),
                    b(DenBlocks.PLATFORM_CONCRETE.get()), b(Blocks.STONE), b(ModBlocks.BOUND_STONE.get()),
                    s(DenBlocks.STAINED_TILE.get(), DenBlocks.PLATFORM_CONCRETE.get(), Blocks.TUFF),
                    b(DenBlocks.TUBE_LAMP.get()), b(DenBlocks.TUBE_LAMP.get()), b(DenBlocks.HANGING_STRAP.get()), s(), null, 0.3);
            case 17 -> new World("Cold Foundry",
                    s(DenBlocks.SOOT_BRICK.get()), s(DenBlocks.SOOT_BRICK.get(), DenBlocks.SOOT_BRICK.get(), DenBlocks.CAST_PLATE.get()),
                    b(DenBlocks.SOOT_BRICK.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.SOOT_BRICK.get(), DenBlocks.CAST_PLATE.get(), Blocks.BLACKSTONE),
                    b(DenBlocks.VAT_LAMP.get()), b(DenBlocks.VAT_LAMP.get()), b(DenBlocks.HUNG_BLADE.get()), s(), null, 0.5);
            case 18 -> new World("Ledger Court",
                    s(DenBlocks.COURT_LACQUER.get()), s(DenBlocks.COURT_FLAG.get()),
                    b(DenBlocks.COURT_LACQUER.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.COURT_LACQUER.get(), DenBlocks.COURT_LATTICE.get(), DenBlocks.COURT_FLAG.get()),
                    b(DenBlocks.HANJI_LANTERN.get()), b(DenBlocks.HANJI_LANTERN.get()), null,
                    s(DenBlocks.NAME_SLIP.get(), DenBlocks.SPIDER_LILY.get(), Blocks.AIR), null, 0.4);
            case 19 -> new World("Watching Stage",
                    s(DenBlocks.NIGHT_STONE.get()), s(DenBlocks.NIGHT_STONE.get()),
                    b(DenBlocks.NIGHT_STONE.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.VERSE_MARBLE.get(), DenBlocks.NIGHT_STONE.get(), DenBlocks.SKY_PANE.get()),
                    b(DenBlocks.STAR_LAMP.get()), b(DenBlocks.STAR_LAMP.get()), null,
                    s(DenBlocks.STAR_CLUSTER.get(), Blocks.AIR, Blocks.AIR), null, 0.6);
            case 20 -> new World("Hoarfrost Hold",
                    s(DenBlocks.RIME_STONE.get(), DenBlocks.HOAR_BARK.get()), s(DenBlocks.RIME_STONE.get(), DenBlocks.RIME_STONE.get(), Blocks.SNOW_BLOCK),
                    b(DenBlocks.RIME_STONE.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.HOAR_BARK.get(), DenBlocks.RIME_STONE.get(), Blocks.PACKED_ICE),
                    b(DenBlocks.AURORA_ICE.get()), b(DenBlocks.AURORA_ICE.get()), b(DenBlocks.ICICLE_FRINGE.get()),
                    s(DenBlocks.FROST_FERN.get(), Blocks.AIR), null, 0.4);
            case 22 -> new World("Pyrehold",
                    s(DenBlocks.PYRE_BRICK.get()), s(Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS),
                    b(Blocks.POLISHED_BLACKSTONE_BRICKS), b(Blocks.BLACKSTONE), b(ModBlocks.BOUND_BLACKSTONE.get()),
                    s(DenBlocks.PYRE_BRICK.get(), DenBlocks.PYRE_TILE.get(), Blocks.POLISHED_BLACKSTONE),
                    b(DenBlocks.BRAND_LAMP.get()), b(DenBlocks.BRAND_LAMP.get()), null,
                    s(Blocks.AIR), null, 0.4);
            case 21 -> new World("Vacant Throne",
                    s(DenBlocks.VIGIL_STONE.get()), s(Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.DEEPSLATE_TILES),
                    b(DenBlocks.VIGIL_STONE.get()), b(Blocks.DEEPSLATE), b(ModBlocks.BOUND_DEEPSLATE.get()),
                    s(DenBlocks.VIGIL_STONE.get(), DenBlocks.OATH_TILE.get()),
                    b(DenBlocks.VIGIL_LAMP.get()), b(DenBlocks.VIGIL_LAMP.get()), null,
                    s(Blocks.AIR), null, 0.3);
            default -> new World("Mossy Crypt",
                    s(Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE), s(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.GRAVEL),
                    b(Blocks.STONE), b(Blocks.STONE), b(ModBlocks.BOUND_STONE.get()),
                    s(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS),
                    b(Blocks.SHROOMLIGHT), b(Blocks.LANTERN), b(Blocks.CAVE_VINES_PLANT),
                    s(Blocks.MOSS_CARPET, Blocks.COBWEB), Blocks.GLOW_LICHEN.defaultBlockState(), 1.0);
        };
    }

    /** Worlds each rank can roll: index into {@link #world(int)}. */
    private static int[] worldsFor(GateRank rank) {
        return switch (rank) {
            case E -> new int[]{7, 2, 0};
            case D -> new int[]{2, 7, 1, 0};
            case C -> new int[]{0, 1, 3, 5};
            case B -> new int[]{4, 3, 5};
            case A -> new int[]{1, 4, 5, 6};
            case S -> new int[]{6, 4, 5};
        };
    }

    /** Returns the first unused-style slot offset that rolls {@code worldIndex} for {@code rank}. */
    public static int slotForWorld(int baseSlot, GateRank rank, int worldIndex) {
        for (int i = 0; i < 256; i++) {
            int candidate = baseSlot + i;
            if (worldIndexFor(candidate, rank, false) == worldIndex) return candidate;
        }
        return baseSlot;
    }

    /** World theme index ({@link #world(int)}) a dungeon slot rolls for this rank; sea gates are always Sunken Ruins. */
    public static int worldIndexFor(int slot, GateRank rank, boolean sea) {
        return worldIndex(slot, rank, sea, DenRules.roll(slot, rank));
    }

    /** What a dungeon built before the second four dens looks like, for records that did not write it down. */
    static int worldBeforeSecondDens(int slot, GateRank rank, boolean sea) {
        return worldIndex(slot, rank, sea, DenRules.rollBeforeSecondDens(slot, rank));
    }

    private static int worldIndex(int slot, GateRank rank, boolean sea, @Nullable Den den) {
        if (sea) return 1;
        if (den != null) return den.world;
        int[] pool = worldsFor(rank);
        return pool[Math.floorMod(slot * 31 + 7, pool.length)];
    }

    /** The world of gate {@code slot}: the one it was built with, or what it will roll when somebody walks in. */
    public static int worldOf(MinecraftServer server, int slot, GateRank rank, boolean sea) {
        ServerLevel dungeon = server.getLevel(GateService.DUNGEON);
        var record = dungeon == null ? null : DungeonSavedData.get(dungeon).record(slot);
        return record != null && record.world >= 0 ? record.world : worldIndexFor(slot, rank, sea);
    }

    /**
     * The gate's monster pool: the rank's base families plus the families that fit the world theme
     * (DESIGN-DOCUMENT §22f "In the gates"). Duplicates raise a family's odds. Vanilla stand-ins stay only
     * where no fitting mob of ours exists yet (undead in Bone Ossuary and Frozen Tomb, A/S ranks).
     */
    private static EntityType<?>[] mobsFor(GateRank rank, int world) {
        Den den = Den.byWorld(world);
        if (den != null) return den.monsters().toArray(new EntityType<?>[0]);
        EntityType<?> scavenger = com.projectzero.registry.ModEntities.RIFT_SCAVENGER.get();
        EntityType<?> gobCutter = com.projectzero.registry.ModEntities.GOBLIN_CUTTER.get();
        EntityType<?> gobSlinger = com.projectzero.registry.ModEntities.GOBLIN_SLINGER.get();
        EntityType<?> gobHexer = com.projectzero.registry.ModEntities.GOBLIN_HEXER.get();
        EntityType<?> hobShield = com.projectzero.registry.ModEntities.HOBGOBLIN_SHIELDBEARER.get();
        EntityType<?> hobSpear = com.projectzero.registry.ModEntities.HOBGOBLIN_SPEARMAN.get();
        EntityType<?> manaSlime = com.projectzero.registry.ModEntities.MANA_SLIME.get();
        EntityType<?> brineSlime = com.projectzero.registry.ModEntities.BRINE_SLIME.get();
        EntityType<?> sulfurSlime = com.projectzero.registry.ModEntities.SULFUR_SLIME.get();
        EntityType<?> bogSlime = com.projectzero.registry.ModEntities.BOG_SLIME.get();
        EntityType<?> rimeSlime = com.projectzero.registry.ModEntities.RIME_SLIME.get();
        EntityType<?> snapjaw = com.projectzero.registry.ModEntities.SNAPJAW.get();
        EntityType<?> spitbloom = com.projectzero.registry.ModEntities.SPITBLOOM.get();
        EntityType<?> thornwalker = com.projectzero.registry.ModEntities.THORNWALKER.get();
        EntityType<?> orcBrute = com.projectzero.registry.ModEntities.ORC_BRUTE.get();
        EntityType<?> orcRavager = com.projectzero.registry.ModEntities.ORC_RAVAGER.get();
        EntityType<?> orcBonecaller = com.projectzero.registry.ModEntities.ORC_BONECALLER.get();
        EntityType<?> warg = com.projectzero.registry.ModEntities.WARG.get();
        EntityType<?> wargRider = com.projectzero.registry.ModEntities.WARG_RIDER.get();
        EntityType<?> rootwalker = com.projectzero.registry.ModEntities.ROOTWALKER.get();
        EntityType<?> duskBlade = com.projectzero.registry.ModEntities.DUSK_BLADE.get();
        EntityType<?> duskArcher = com.projectzero.registry.ModEntities.DUSK_ARCHER.get();
        EntityType<?> hexweaver = com.projectzero.registry.ModEntities.HEXWEAVER.get();
        EntityType<?> duskWarden = com.projectzero.registry.ModEntities.DUSK_WARDEN.get();
        EntityType<?> spellblade = com.projectzero.registry.ModEntities.DUSKBORN_SPELLBLADE.get();
        EntityType<?> youngWyvern = com.projectzero.registry.ModEntities.YOUNG_WYVERN.get();
        EntityType<?> gnawer = com.projectzero.registry.ModEntities.CRYSTAL_GNAWER.get();
        EntityType<?> crawler = com.projectzero.registry.ModEntities.LANTERN_CRAWLER.get();
        EntityType<?> brood = com.projectzero.registry.ModEntities.SILKFANG_BROOD.get();
        EntityType<?> matron = com.projectzero.registry.ModEntities.LOOM_MATRON.get();
        EntityType<?> rampager = com.projectzero.registry.ModEntities.TUSKED_RAMPAGER.get();
        EntityType<?> moth = com.projectzero.registry.ModEntities.GRAVEMOTH.get();
        EntityType<?> skWarrior = com.projectzero.registry.ModEntities.SCALEKIN_WARRIOR.get();
        EntityType<?> skSpitter = com.projectzero.registry.ModEntities.SCALEKIN_SPITTER.get();
        EntityType<?> skPriest = com.projectzero.registry.ModEntities.SCALEKIN_BROOD_PRIEST.get();
        EntityType<?> sworn = com.projectzero.registry.ModEntities.VOWLESS_SWORN.get();
        EntityType<?> lancer = com.projectzero.registry.ModEntities.VOWLESS_LANCER.get();
        EntityType<?> banneret = com.projectzero.registry.ModEntities.VOWLESS_BANNERET.get();
        EntityType<?> rimeHusk = com.projectzero.registry.ModEntities.RIME_HUSK.get();
        EntityType<?> saltWalker = com.projectzero.registry.ModEntities.SALT_WALKER.get();
        java.util.List<EntityType<?>> out = new java.util.ArrayList<>(java.util.List.of(switch (rank) {
            case E -> new EntityType<?>[]{scavenger, scavenger, scavenger, gobCutter, gobCutter, gobSlinger,
                    gnawer, crawler, snapjaw};
            case D -> new EntityType<?>[]{scavenger, gobCutter, gobCutter, gobHexer, gnawer, crawler,
                    brood, brood, rampager, moth, warg};
            case C -> new EntityType<?>[]{scavenger, gobCutter, hobShield, hobSpear, hobShield,
                    rampager, brood, warg, moth, thornwalker, rootwalker, skWarrior, skSpitter, sworn};
            case B -> new EntityType<?>[]{thornwalker, rootwalker, rampager,
                    orcBrute, orcRavager, orcBonecaller, warg, wargRider, duskBlade, duskArcher, spellblade};
            case A -> new EntityType<?>[]{EntityType.DROWNED, rimeHusk, EntityType.VINDICATOR, EntityType.EVOKER,
                    duskBlade, duskArcher, hexweaver, duskWarden, youngWyvern, spellblade};
            case S -> new EntityType<?>[]{EntityType.WITHER_SKELETON, EntityType.VINDICATOR, EntityType.BLAZE, EntityType.SKELETON,
                    hexweaver, duskWarden, youngWyvern};
        }));
        boolean low = rank.ordinal() <= GateRank.C.ordinal();
        switch (world) {
            case 0 -> { // Crystal Grotto: Mana Slimes, Gnawers, Crawlers
                out.addAll(java.util.List.of(manaSlime, manaSlime, gnawer, gnawer, crawler));
            }
            case 1 -> { // Sunken Ruins: Brine Slimes, Crawlers in the dark, Salt-walkers
                out.addAll(java.util.List.of(brineSlime, brineSlime, crawler, saltWalker));
            }
            case 2 -> { // Fungal Hollow: mutated plants, Bog Slimes, Gravemoths, a Scalekin band (marsh)
                out.addAll(java.util.List.of(snapjaw, spitbloom, spitbloom, bogSlime, bogSlime, moth));
                if (rank != GateRank.E) out.addAll(java.util.List.of(skWarrior, skSpitter));
            }
            case 3 -> { // Frozen Tomb: Rime Slimes and Rime Husks
                out.addAll(java.util.List.of(rimeSlime, rimeSlime, rimeHusk, rimeHusk));
            }
            case 4 -> { // Ember Depths: Sulfur Slimes, orcs and Scalekin from the hot springs
                out.addAll(java.util.List.of(sulfurSlime, sulfurSlime, orcBrute, rampager, skWarrior, skPriest));
            }
            case 5 -> { // Bone Ossuary: Vowless Knights and Salt-walkers, moths, a spider lair
                out.addAll(java.util.List.of(sworn, sworn, lancer, saltWalker, moth, brood));
                if (rank.ordinal() >= GateRank.C.ordinal()) out.add(banneret);
                if (rank == GateRank.D || rank == GateRank.C) out.add(matron);
            }
            case 6 -> { // Sculk Abyss
                out.addAll(java.util.List.of(crawler, moth));
            }
            default -> { // Mossy Crypt: Rootwalkers, Snapjaws, a Silkfang lair
                out.addAll(java.util.List.of(snapjaw, snapjaw, brood, moth));
                if (low && rank != GateRank.E) out.addAll(java.util.List.of(rootwalker, matron));
            }
        }
        com.projectzero.wave.WaveGatePools.add(out, rank, world);
        return out.toArray(new EntityType<?>[0]);
    }

    private static BlockState b(Block block) { return block.defaultBlockState(); }

    private static BlockState[] s(Block... blocks) {
        BlockState[] out = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) out[i] = blocks[i].defaultBlockState();
        return out;
    }

    // ---------------------------------------------------------------- carving

    /** Boolean air grid over the dungeon's bounding box (plus the shell margin). */
    static final class Grid {
        final int x0, y0, z0, sx, sy, sz;
        final byte[] cells;   // 0 solid/void, 1 air, 2..(1+SHELL) shell depth
        Grid(int x0, int y0, int z0, int x1, int y1, int z1) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0;
            sx = x1 - x0 + 1; sy = y1 - y0 + 1; sz = z1 - z0 + 1;
            cells = new byte[sx * sy * sz];
        }
        boolean in(int x, int y, int z) {
            return x >= x0 && y >= y0 && z >= z0 && x < x0 + sx && y < y0 + sy && z < z0 + sz;
        }
        int idx(int x, int y, int z) { return ((x - x0) * sz + (z - z0)) * sy + (y - y0); }
        byte get(int x, int y, int z) { return in(x, y, z) ? cells[idx(x, y, z)] : 0; }
        void set(int x, int y, int z, byte v) { if (in(x, y, z)) cells[idx(x, y, z)] = v; }
        boolean air(int x, int y, int z) { return get(x, y, z) == 1; }
        boolean solid(int x, int y, int z) { byte v = get(x, y, z); return v >= 2; }
    }

    /** Deterministic bounding box enclosing the entire carved cave + unbreakable outer skin of {@code slot}. */
    public static net.minecraft.world.level.levelgen.structure.BoundingBox dungeonShellBox(int slot, GateSize size, boolean sea) {
        Layout layout = layout(slot, size, sea);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Cave c : layout.caves) {
            int r = (int) Math.ceil(c.reach() * 1.25);
            minX = Math.min(minX, c.x - r); maxX = Math.max(maxX, c.x + r);
            minZ = Math.min(minZ, c.z - r); maxZ = Math.max(maxZ, c.z + r);
            minY = Math.min(minY, c.floor - 2); maxY = Math.max(maxY, c.floor + c.h + 4);
        }
        for (Tunnel t : layout.tunnels) {
            int tr = (int) Math.ceil(t.w * 1.35) + 2;
            int bx = (int) Math.round(t.bendX);
            int bz = (int) Math.round(t.bendZ);
            minX = Math.min(minX, bx - tr); maxX = Math.max(maxX, bx + tr);
            minZ = Math.min(minZ, bz - tr); maxZ = Math.max(maxZ, bz + tr);
            int lowF = Math.min(t.a.floor, t.b.floor);
            int highF = Math.max(t.a.floor, t.b.floor);
            minY = Math.min(minY, lowF - 2); maxY = Math.max(maxY, highF + t.hgt + 3);
        }
        int m = SHELL + 2;
        return new net.minecraft.world.level.levelgen.structure.BoundingBox(
                minX - m, minY - m, minZ - m, maxX + m, maxY + m, maxZ + m);
    }

    private static Grid carve(Layout layout, SimplexNoise noise, boolean built) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Cave c : layout.caves) {
            int r = (int) Math.ceil(c.reach() * 1.25);
            minX = Math.min(minX, c.x - r); maxX = Math.max(maxX, c.x + r);
            minZ = Math.min(minZ, c.z - r); maxZ = Math.max(maxZ, c.z + r);
            minY = Math.min(minY, c.floor - 2); maxY = Math.max(maxY, c.floor + c.h + 4);
        }
        for (Tunnel t : layout.tunnels) {
            int tr = (int) Math.ceil(t.w * 1.35) + 2;
            int bx = (int) Math.round(t.bendX);
            int bz = (int) Math.round(t.bendZ);
            minX = Math.min(minX, bx - tr); maxX = Math.max(maxX, bx + tr);
            minZ = Math.min(minZ, bz - tr); maxZ = Math.max(maxZ, bz + tr);
            int lowF = Math.min(t.a.floor, t.b.floor);
            int highF = Math.max(t.a.floor, t.b.floor);
            minY = Math.min(minY, lowF - 2); maxY = Math.max(maxY, highF + t.hgt + 3);
        }
        int m = SHELL + 2;
        Grid g = new Grid(minX - m, minY - m, minZ - m, maxX + m, maxY + m, maxZ + m);

        for (Cave c : layout.caves) { if (built) carveRoom(g, c); else carveCave(g, c, noise); }
        for (Tunnel t : layout.tunnels) {
            carveTunnel(g, t.a, t.bendX, t.bendZ, t, noise, true, built);
            carveTunnel(g, t.b, t.bendX, t.bendZ, t, noise, false, built);
        }

        // Shell: SHELL layers of solid around every air cell.
        for (int layer = 0; layer < SHELL; layer++) {
            byte from = (byte) (layer + 1), to = (byte) (layer + 2);
            for (int x = g.x0; x < g.x0 + g.sx; x++)
                for (int z = g.z0; z < g.z0 + g.sz; z++)
                    for (int y = g.y0; y < g.y0 + g.sy; y++) {
                        if (g.get(x, y, z) != 0) continue;
                        if (g.get(x + 1, y, z) == from || g.get(x - 1, y, z) == from || g.get(x, y + 1, z) == from
                                || g.get(x, y - 1, z) == from || g.get(x, y, z + 1) == from || g.get(x, y, z - 1) == from) {
                            g.set(x, y, z, to);
                        }
                    }
        }
        return g;
    }

    private static void carveCave(Grid g, Cave c, SimplexNoise noise) {
        int r = (int) Math.ceil(c.reach() * 1.25);
        boolean flat = c.kind == Kind.BOSS || c.kind == Kind.ENTRANCE;
        for (int x = c.x - r; x <= c.x + r; x++) {
            for (int z = c.z - r; z <= c.z + r; z++) {
                double nx = (x - c.x) / (double) c.rx, nz = (z - c.z) / (double) c.rz;
                double wobble = 0.18 * noise.getValue(x * 0.07, c.floor * 0.07, z * 0.07);
                double d = Math.sqrt(nx * nx + nz * nz) / (1 + wobble);
                if (d >= 1) continue;
                int floorBump = flat ? 0 : (int) Math.round(1.2 * noise.getValue(x * 0.11, 7.3, z * 0.11));
                int top = (int) Math.round(c.h * Math.sqrt(1 - d * d) * (0.9 + 0.2 * noise.getValue(x * 0.09, 3.1, z * 0.09)));
                top = Math.max(top, 4);
                for (int y = c.floor + 1 + Math.max(0, floorBump); y <= c.floor + top; y++) g.set(x, y, z, (byte) 1);
            }
        }
    }

    /**
     * The same room as a mason would leave it: chambers are squares with rounded corners under a stepped level roof,
     * the boss room is a round hall under a stepped dome. Never smaller than the cave along the axes.
     */
    private static void carveRoom(Grid g, Cave c) {
        int r = (int) Math.ceil(c.reach() * 1.25);
        boolean round = c.kind == Kind.BOSS;
        for (int x = c.x - r; x <= c.x + r; x++) {
            for (int z = c.z - r; z <= c.z + r; z++) {
                double nx = (x - c.x) / (double) c.rx, nz = (z - c.z) / (double) c.rz;
                double d = round ? Math.sqrt(nx * nx + nz * nz) : Math.pow(nx * nx * nx * nx + nz * nz * nz * nz, 0.25);
                if (d >= 1) continue;
                int top = round ? (int) Math.round(c.h * (d < 0.35 ? 1.0 : d < 0.6 ? 0.88 : d < 0.82 ? 0.72 : 0.56))
                        : Math.min(c.h, 11) - (d < 0.7 ? 0 : d < 0.88 ? 1 : 2);
                for (int y = c.floor + 1; y <= c.floor + Math.max(top, 5); y++) g.set(x, y, z, (byte) 1);
            }
        }
    }

    /** One leg of a tunnel: from cave {@code c}'s centre to the bend point. */
    private static void carveTunnel(Grid g, Cave c, double bx, double bz, Tunnel t, SimplexNoise noise, boolean firstLeg, boolean built) {
        double ax = c.x, az = c.z;
        double len = Math.hypot(bx - ax, bz - az);
        int steps = (int) Math.ceil(len);
        Cave other = firstLeg ? t.b : t.a;
        boolean stair = built && Math.abs(c.floor - other.floor) == DenRules.STOREY_RISE;
        for (int i = 0; i <= steps; i++) {
            double f = steps == 0 ? 0 : i / (double) steps;
            double px = ax + (bx - ax) * f, pz = az + (bz - az) * f;
            // Floor ramps from this cave's floor to the midpoint between both floors.
            double floor = c.floor + (((c.floor + other.floor) / 2.0) - c.floor) * f;
            if (stair) floor = stairFloor(t, firstLeg ? i : Math.hypot(t.bendX - t.a.x, t.bendZ - t.a.z) + len - i);
            double w = built ? t.w : t.w * (1 + 0.25 * noise.getValue(px * 0.1, 11.0, pz * 0.1));
            int ri = (int) Math.ceil(w);
            for (int x = (int) Math.floor(px) - ri; x <= (int) Math.ceil(px) + ri; x++) {
                for (int z = (int) Math.floor(pz) - ri; z <= (int) Math.ceil(pz) + ri; z++) {
                    double d = Math.hypot(x - px, z - pz) / w;
                    if (d >= 1) continue;
                    int fy = (int) Math.round(floor);
                    int top = built ? t.hgt - (d < 0.75 ? 1 : 2) : Math.max(3, (int) Math.round(t.hgt * Math.sqrt(1 - d * d)));
                    for (int y = fy + 1; y <= fy + top; y++) g.set(x, y, z, (byte) 1);
                }
            }
        }
    }

    /**
     * The floor {@code along} blocks into a stair, counted from the middle of the room below. It is level to the rim, then
     * rises evenly; the round brush drags the lower steps forward by its own radius, so it is done that much before the top.
     */
    private static double stairFloor(Tunnel t, double along) {
        double adx = t.bendX - t.a.x, adz = t.bendZ - t.a.z, bdx = t.bendX - t.b.x, bdz = t.bendZ - t.b.z;
        double from = rim(t.a, adx, adz), to = Math.hypot(adx, adz) + Math.hypot(bdx, bdz) - rim(t.b, bdx, bdz) - t.w - 1;
        return t.a.floor + (t.b.floor - t.a.floor) * Math.max(0, Math.min(1, (along - from) / Math.max(1, to - from)));
    }

    /** Lets down the bars at the foot of every stair but the first. Returns a block of each, by the room it is kept from. */
    private static java.util.Map<Cave, BlockPos> lowerBars(ServerLevel level, Grid g, Layout layout) {
        java.util.Map<Cave, BlockPos> doors = new java.util.LinkedHashMap<>();
        BlockState bars = DenBlocks.TOLL_BARS.get().defaultBlockState().setValue(com.projectzero.den.block.TollBarsBlock.LOCKED, true);
        for (Tunnel t : layout.tunnels) {
            if (t.a.kind != Kind.CHAMBER || t.b.floor - t.a.floor != DenRules.STOREY_RISE) continue;
            double dx = t.bendX - t.a.x, dz = t.bendZ - t.a.z, len = Math.max(1, Math.hypot(dx, dz));
            dx /= len; dz /= len;
            double at = rim(t.a, dx, dz) + 1;
            // Far enough out that no end of the line is back inside the room.
            for (boolean inside = true; inside; ) {
                inside = false;
                for (int side = -t.w - 1; side <= t.w + 1; side++) {
                    double x = dx * at - dz * side, z = dz * at + dx * side;
                    inside |= Math.hypot(x, z) < rim(t.a, x, z) + 0.8;
                }
                if (inside) at += 0.5;
            }
            for (double side = -t.w - 1; side <= t.w + 1; side += 0.25) {
                int x = (int) Math.round(t.a.x + dx * at - dz * side), z = (int) Math.round(t.a.z + dz * at + dx * side);
                for (int y = t.a.floor; y <= t.a.floor + t.hgt + DenRules.STOREY_RISE; y++) {
                    if (!g.air(x, y, z)) continue;
                    BlockPos p = new BlockPos(x, y, z);
                    level.setBlock(p, bars, FLAGS);
                    g.set(x, y, z, (byte) 0);
                    doors.putIfAbsent(t.a, p);
                }
            }
        }
        return doors;
    }

    /** One Tollkeeper to a set of bars, standing between them and the middle of its room. */
    private static void postKeepers(ServerLevel level, int slot, Grid g, java.util.Map<Cave, BlockPos> doors, GateRank rank, RandomSource random, int surges) {
        doors.forEach((c, door) -> {
            double dx = door.getX() - c.x, dz = door.getZ() - c.z, len = Math.max(1, Math.hypot(dx, dz)), r = Math.min(c.rx, c.rz) * 0.55;
            int x = c.x + (int) Math.round(dx / len * r), z = c.z + (int) Math.round(dz / len * r), y = floorAt(g, x, z, c.floor + 1);
            Mob mob = createGateMonsterOfType(level, slot, rank, surges, DenEntities.TOLLKEEPER.get(),
                    new Vec3(x + 0.5, y == Integer.MIN_VALUE ? c.floor + 1 : y, z + 0.5), random);
            if (!(mob instanceof com.projectzero.den.mob.TollkeeperEntity keeper)) return;
            keeper.keep(door);
            keeper.setYRot((float) Math.toDegrees(Math.atan2(dx, -dz)));
            level.addFreshEntity(keeper);
        });
    }

    // ---------------------------------------------------------------- build

    public static void buildAndPopulate(ServerLevel level, int slot, GateRank rank, GateSize size) {
        buildAndPopulate(level, slot, rank, size, false, 0);
    }

    public static void buildAndPopulate(ServerLevel level, int slot, GateRank rank, GateSize size, boolean sea) {
        buildAndPopulate(level, slot, rank, size, sea, 0);
    }

    public static void buildAndPopulate(ServerLevel level, int slot, GateRank rank, GateSize size, boolean sea, int surges) {
        long started = System.nanoTime();
        int worldIndex = worldIndexFor(slot, rank, sea);
        DungeonSavedData.get(level).setWorld(slot, worldIndex);      // before the layout: a climb is laid out differently
        Layout layout = layout(slot, size, sea);
        RandomSource random = RandomSource.create(slot * 104729L + rank.ordinal());
        World world = world(worldIndex);
        Den den = Den.byWorld(worldIndex);
        SimplexNoise noise = new SimplexNoise(RandomSource.create(slot * 13L + 5L));
        int water = sea ? waterLevel(slot) : Integer.MIN_VALUE;

        Grid g = carve(layout, noise, den != null && den.builtRooms());
        int placed = placeShell(level, g, world, noise, random);
        if (sea) placed += flood(level, g, water);
        java.util.Map<Cave, BlockPos> doors = den != null && den.climbs() ? lowerBars(level, g, layout) : java.util.Map.of();
        decorate(level, g, layout, world, den, rank, random, water, surges);
        populate(level, slot, layout, g, rank, size, random, sea, surges);
        postKeepers(level, slot, g, doors, rank, random, surges);
        com.projectzero.instance.InstanceProtectionService.registerDungeonBounds(
                level, slot,
                new net.minecraft.world.level.levelgen.structure.BoundingBox(
                        g.x0, g.y0, g.z0, g.x0 + g.sx - 1, g.y0 + g.sy - 1, g.z0 + g.sz - 1),
                BlockPos.containing(entranceSpawn(slot)));
        com.projectzero.gates.hidden.HiddenDungeonService.maybeBuildHiddenSection(level, slot, rank, size, sea);

        ProjectZero.LOGGER.info("[Gates] Built {} dungeon slot {} ({} {} surges={}): {} blocks in {} ms, boss cavern at {} {} {}", world.name, slot,
                rank, size, surges, placed, (System.nanoTime() - started) / 1_000_000, layout.boss().x, layout.boss().floor + 1, layout.boss().z);
        ProjectZero.LOGGER.debug("[Gates] Rooms of slot {}: {}", slot, layout.caves);
    }

    private static BlockState pick(BlockState[] palette, SimplexNoise noise, int x, int y, int z, double scale) {
        double v = noise.getValue(x * scale, y * scale * 1.6, z * scale);
        if (palette.length == 1 || v < 0.15) return palette[0];
        if (palette.length == 2 || v < 0.5) return palette[1];
        return palette[2];
    }

    private static int placeShell(ServerLevel level, Grid g, World w, SimplexNoise noise, RandomSource random) {
        int count = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = g.x0; x < g.x0 + g.sx; x++) {
            for (int z = g.z0; z < g.z0 + g.sz; z++) {
                for (int y = g.y0; y < g.y0 + g.sy; y++) {
                    byte v = g.get(x, y, z);
                    if (v < 2) continue;
                    BlockState s;
                    if (v == 2) {
                        if (g.air(x, y + 1, z)) s = pick(w.floors, noise, x, y, z, 0.12);
                        else if (g.air(x, y - 1, z)) s = w.ceiling;
                        else s = pick(w.walls, noise, x, y, z, 0.08);
                    } else {
                        // Outermost shell layer (v == 2 + SHELL - 1) is unbreakable themed bound_* rock.
                        s = v == 2 + SHELL - 1 ? w.boundSkin : pick(w.walls, noise, x, y, z, 0.08);
                    }
                    level.setBlock(p.set(x, y, z), s, FLAGS);
                    count++;
                }
            }
        }
        return count;
    }

    /** Fills every cave cell at or below {@code water} with still water. */
    private static int flood(ServerLevel level, Grid g, int water) {
        BlockState w = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int x = g.x0; x < g.x0 + g.sx; x++)
            for (int z = g.z0; z < g.z0 + g.sz; z++)
                for (int y = g.y0; y <= Math.min(water, g.y0 + g.sy - 1); y++)
                    if (g.air(x, y, z)) { level.setBlock(p.set(x, y, z), w, FLAGS); n++; }
        return n;
    }

    // ---------------------------------------------------------------- decoration

    private static void decorate(ServerLevel level, Grid g, Layout layout, World w, @Nullable Den den, GateRank rank,
                                 RandomSource random, int water, int surges) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Direction[] dirs = Direction.values();
        boolean built = den != null && den.builtRooms();

        // Surface pass: lights, growth, flora, crystal seeds.
        List<BlockPos> crystalSeeds = new ArrayList<>();
        for (int x = g.x0; x < g.x0 + g.sx; x++) {
            for (int z = g.z0; z < g.z0 + g.sz; z++) {
                for (int y = g.y0; y < g.y0 + g.sy; y++) {
                    if (!g.air(x, y, z)) continue;
                    boolean wet = y <= water;
                    boolean floorBelow = g.solid(x, y - 1, z);
                    if (wet) {
                        // Underwater: seagrass, kelp and sea pickles on the floor, nothing on walls.
                        if (floorBelow) {
                            int roll = random.nextInt(1000);
                            if (roll < 12) {
                                level.setBlock(p.set(x, y, z), Blocks.SEA_PICKLE.defaultBlockState()
                                        .setValue(net.minecraft.world.level.block.SeaPickleBlock.PICKLES, 1 + random.nextInt(4)), FLAGS);
                            } else if (roll < 140) {
                                level.setBlock(p.set(x, y, z), Blocks.SEAGRASS.defaultBlockState(), FLAGS);
                            } else if (roll < 175) {
                                int top = y;
                                while (top + 1 <= water - 1 && g.air(x, top + 1, z) && top - y < 6) top++;
                                for (int ky = y; ky < top; ky++) level.setBlock(p.set(x, ky, z), Blocks.KELP_PLANT.defaultBlockState(), FLAGS);
                                level.setBlock(p.set(x, top, z), Blocks.KELP.defaultBlockState(), FLAGS);
                            }
                        }
                        if (random.nextInt(10000) < 15 * w.crystals) {
                            for (Direction d : dirs) {
                                if (d.getAxis() != Direction.Axis.Y && g.solid(x + d.getStepX(), y, z + d.getStepZ())) {
                                    crystalSeeds.add(new BlockPos(x, y, z));
                                    break;
                                }
                            }
                        }
                        continue;
                    }
                    boolean ceilingAbove = g.solid(x, y + 1, z);
                    int roll = random.nextInt(1000);
                    if (ceilingAbove && !floorBelow) {
                        if (built ? Math.floorMod(x, DenRules.LAMP_SPACING) == 0 && Math.floorMod(z, DenRules.LAMP_SPACING) == 0 : roll < 7) {
                            level.setBlock(p.set(x, y + 1, z), w.ceilingLight, FLAGS);
                        } else if (roll < 14 && w.hanging != null && g.air(x, y - 1, z)) {
                            level.setBlock(p.set(x, y, z), w.hanging, FLAGS);
                        } else if (roll < 22 && (den == null || den == Den.WARHOLD) && g.air(x, y - 1, z) && g.air(x, y - 2, z) && y - 2 > water) {
                            level.setBlock(p.set(x, y, z), Blocks.CHAIN.defaultBlockState(), FLAGS);
                            level.setBlock(p.set(x, y - 1, z), hangingLantern(w), FLAGS);
                        }
                    } else if (floorBelow && !ceilingAbove) {
                        if (roll < 4 && !built) {
                            // A den's lights are let into the floor, so they are nothing to trip over in a fight.
                            boolean sunk = den != null && w.floorLight == w.ceilingLight;
                            level.setBlock(p.set(x, sunk ? y - 1 : y, z), w.floorLight, FLAGS);
                        } else if (roll < 40 && w.flora.length > 0) {
                            BlockState f = w.flora[random.nextInt(w.flora.length)];
                            level.setBlock(p.set(x, y, z), f, FLAGS);
                        }
                    }
                    // Walls: growth (lichen / sculk veins) and crystal seeds.
                    for (Direction d : dirs) {
                        if (d.getAxis() == Direction.Axis.Y) continue;
                        if (!g.solid(x + d.getStepX(), y, z + d.getStepZ())) continue;
                        if (den != null && (built ? Math.floorMod(x + z, DenRules.LAMP_SPACING) == 0 && g.air(x, y - 1, z) && g.air(x, y - 2, z) && g.solid(x, y - 3, z)
                                : random.nextInt(1000) < DenRules.WALL_LIGHTS_PER_MILLE)) {
                            if (den != Den.WARHOLD) level.setBlock(p.set(x + d.getStepX(), y, z + d.getStepZ()), w.ceilingLight, FLAGS);
                            else if (!floorBelow) level.setBlock(p.set(x, y, z), Blocks.WALL_TORCH.defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, d.getOpposite()), FLAGS);
                        }
                        if (w.wallGrowth != null && random.nextInt(1000) < 25) {
                            level.setBlock(p.set(x, y, z),
                                    w.wallGrowth.setValue(MultifaceBlock.getFaceProperty(d), true), FLAGS);
                        }
                        if (random.nextInt(10000) < 22 * w.crystals) crystalSeeds.add(new BlockPos(x, y, z));
                        break;
                    }
                }
            }
        }

        // Mana crystal clusters around each seed: 4-9 crystals on nearby surfaces.
        BlockState crystal = ModBlocks.MANA_CRYSTAL.get().defaultBlockState();
        for (BlockPos seed : crystalSeeds) {
            int n = 4 + random.nextInt(6);
            for (int i = 0; i < n * 3 && n > 0; i++) {
                int x = seed.getX() + random.nextInt(5) - 2, y = seed.getY() + random.nextInt(5) - 2,
                        z = seed.getZ() + random.nextInt(5) - 2;
                if (!g.air(x, y, z)) continue;
                for (Direction d : dirs) {
                    if (!g.solid(x - d.getStepX(), y - d.getStepY(), z - d.getStepZ())) continue;
                    level.setBlock(p.set(x, y, z), crystal.setValue(AmethystClusterBlock.FACING, d)
                            .setValue(AmethystClusterBlock.WATERLOGGED, y <= water), FLAGS);
                    g.set(x, y, z, (byte) 0);   // occupied
                    // The rock it grows from turns to calcite, like a geode lining.
                    level.setBlock(p.set(x - d.getStepX(), y - d.getStepY(), z - d.getStepZ()),
                            Blocks.CALCITE.defaultBlockState(), FLAGS);
                    n--;
                    break;
                }
            }
        }

        if (den != null) DenDecor.passages(level, g, layout, den, random);

        // Ruins and chests per cave.
        for (Cave c : layout.caves) {
            switch (c.kind) {
                case ENTRANCE -> decorateEntrance(level, g, c, w, rank, random);
                case CHAMBER, SIDE -> {
                    int ruins = 1 + random.nextInt(c.kind == Kind.CHAMBER ? 3 : 2);
                    if (den != null) DenDecor.chamber(level, g, c, den, random);
                    else for (int i = 0; i < ruins; i++) ruin(level, g, c, w, random);
                    if (random.nextFloat() < (c.kind == Kind.SIDE ? 0.6F : 0.3F)) chestNearWall(level, g, c, rank, random, water, surges);
                }
                case TREASURE -> {
                    for (int i = 0; i < 2 + random.nextInt(2); i++) chestNearWall(level, g, c, rank, random, water, surges);
                    // A treasure cave glitters: extra crystals ring its walls.
                    for (int i = 0; i < 40; i++) {
                        double a = random.nextDouble() * Math.PI * 2;
                        int x = c.x + (int) Math.round(Math.sin(a) * (c.rx - 1)), z = c.z + (int) Math.round(Math.cos(a) * (c.rz - 1));
                        int y = c.floor + 1 + random.nextInt(4);
                        if (g.air(x, y, z)) {
                            for (Direction d : dirs) {
                                if (g.solid(x - d.getStepX(), y - d.getStepY(), z - d.getStepZ())) {
                                    level.setBlock(p.set(x, y, z), crystal.setValue(AmethystClusterBlock.FACING, d)
                                            .setValue(AmethystClusterBlock.WATERLOGGED, y <= water), FLAGS);
                                    g.set(x, y, z, (byte) 0);
                                    break;
                                }
                            }
                        }
                    }
                }
                case BOSS -> decorateBoss(level, g, c, w, den, rank, random, water, surges);
            }
        }
    }

    private static BlockState hangingLantern(World w) {
        BlockState l = w.floorLight;
        return l.getBlock() instanceof LanternBlock ? l.setValue(LanternBlock.HANGING, true)
                : Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** First air cell above the floor at (x, z), searching up from around {@code fromY}. */
    static int floorAt(Grid g, int x, int z, int fromY) {
        for (int y = fromY - 3; y <= fromY + 8; y++) {
            if (g.air(x, y, z) && g.solid(x, y - 1, z)) return y;
        }
        return Integer.MIN_VALUE;
    }

    /** Broken remnants of whoever lived in this world: a pillar, an arch stub or a wall piece. */
    private static void ruin(ServerLevel level, Grid g, Cave c, World w, RandomSource random) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double a = random.nextDouble() * Math.PI * 2;
        double rr = 0.35 + random.nextDouble() * 0.4;
        int x = c.x + (int) Math.round(Math.sin(a) * c.rx * rr), z = c.z + (int) Math.round(Math.cos(a) * c.rz * rr);
        int y = floorAt(g, x, z, c.floor + 1);
        if (y == Integer.MIN_VALUE) return;
        int type = random.nextInt(3);
        if (type == 0) {
            // Pillar, snapped off; rubble at its foot.
            int h = 3 + random.nextInt(Math.max(1, c.h - 4));
            for (int dy = 0; dy < h && g.air(x, y + dy, z); dy++) {
                level.setBlock(p.set(x, y + dy, z), w.ruin[dy == 0 ? 0 : random.nextInt(w.ruin.length)], FLAGS);
            }
            for (int i = 0; i < 3; i++) {
                int rx = x + random.nextInt(5) - 2, rz = z + random.nextInt(5) - 2;
                int ry = floorAt(g, rx, rz, y);
                if (ry != Integer.MIN_VALUE && (rx != x || rz != z)) level.setBlock(p.set(rx, ry, rz), w.ruin[random.nextInt(w.ruin.length)], FLAGS);
            }
        } else if (type == 1) {
            // Half an arch: two legs, a lintel that breaks off.
            boolean alongX = random.nextBoolean();
            int span = 4 + random.nextInt(3), h = 4 + random.nextInt(2);
            for (int s = 0; s <= span; s++) {
                int ax = alongX ? x + s : x, az = alongX ? z : z + s;
                boolean leg = s == 0 || s == span;
                for (int dy = 0; dy <= h; dy++) {
                    if (!leg && dy < h) continue;
                    if (s == span && dy > h - 2 - random.nextInt(2)) continue;   // broken end
                    if (g.air(ax, y + dy, az)) level.setBlock(p.set(ax, y + dy, az), w.ruin[random.nextInt(w.ruin.length)], FLAGS);
                }
            }
        } else {
            // A wall fragment with a gap.
            boolean alongX = random.nextBoolean();
            int len = 4 + random.nextInt(4), h = 2 + random.nextInt(3);
            int gap = 1 + random.nextInt(Math.max(1, len - 2));
            for (int s = 0; s < len; s++) {
                if (s == gap) continue;
                int ax = alongX ? x + s : x, az = alongX ? z : z + s;
                int top = h - (s > gap ? random.nextInt(2) : 0);
                for (int dy = 0; dy < top; dy++) {
                    if (g.air(ax, y + dy, az)) level.setBlock(p.set(ax, y + dy, az), w.ruin[random.nextInt(w.ruin.length)], FLAGS);
                }
            }
        }
    }

    private static void chestNearWall(ServerLevel level, Grid g, Cave c, GateRank rank, RandomSource random, int water, int surges) {
        for (int attempt = 0; attempt < 20; attempt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double rr = 0.55 + random.nextDouble() * 0.35;
            int x = c.x + (int) Math.round(Math.sin(a) * c.rx * rr), z = c.z + (int) Math.round(Math.cos(a) * c.rz * rr);
            int y = floorAt(g, x, z, c.floor + 1);
            if (y == Integer.MIN_VALUE || !g.air(x, y + 1, z)) continue;
            Direction facing = Direction.fromYRot(Math.toDegrees(Math.atan2(x - c.x, c.z - z)));   // toward the centre
            placeChest(level, new BlockPos(x, y, z), facing, rank, random, y <= water, surges);
            g.set(x, y, z, (byte) 0);
            return;
        }
    }

    private static void placeChest(ServerLevel level, BlockPos pos, Direction facing, GateRank rank, RandomSource random,
                                   boolean wet, int surges) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing)
                .setValue(ChestBlock.WATERLOGGED, wet), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.withDefaultNamespace(rank.ordinal() >= GateRank.B.ordinal()
                            ? "chests/stronghold_corridor" : "chests/simple_dungeon"));
            chest.setLootTable(table, random.nextLong());
            Container box = chest;
            float surgeBonus = (float) (Math.max(0, surges) * GateRules.AGING_SURGE_LOOT_BONUS);
            if (random.nextFloat() < 0.40F + surgeBonus) {
                box.setItem(4, EquipmentRules.rollItem(random, EquipmentRules.randomDroppableSlot(random),
                        EquipmentRules.rollStandardRarity(random, false), rank));
            }
            if (random.nextFloat() < 0.08F + rank.ordinal() * 0.03F + surgeBonus) {
                box.setItem(13, new ItemStack(ModItems.AWAKENING_SHARD.get()));
            }
            box.setItem(22, new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 1 + random.nextInt(3 + rank.ordinal())));
            com.projectzero.magic.MagicLessons.fillGateChest(box, rank, random);
        }
    }

    private static void decorateEntrance(ServerLevel level, Grid g, Cave c, World w, GateRank rank, RandomSource random) {
        if (rank == GateRank.S) return;   // red gates: no way back until the boss falls
        // Return rift at the back of the entrance cavern, facing into it.
        BlockPos base = new BlockPos(c.x, c.floor + 2, c.z - c.rz + 4);
        BlockState portal = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank).setValue(GateBlock.EXIT, true);
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                BlockPos p = base.offset(dx, dy, 0);
                level.setBlock(p, portal, Block.UPDATE_ALL);
                g.set(p.getX(), p.getY(), p.getZ(), (byte) 0);
                if (level.getBlockEntity(p) instanceof GateBlockEntity be) {
                    be.configure(rank, GateSize.SMALL, level.getGameTime(), -1, base);
                }
            }
        }
    }

    private static void decorateBoss(ServerLevel level, Grid g, Cave c, World w, @Nullable Den den, GateRank rank, RandomSource random, int water, int surges) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // Rank-colored ring in the floor around the centre.
        BlockState glow = rankGlass(rank);
        for (int k = 0; k < 72; k++) {
            double a = k * Math.PI * 2 / 72;
            for (int r : new int[]{7, 8}) {
                level.setBlock(p.set(c.x + (int) Math.round(Math.cos(a) * r), c.floor, c.z + (int) Math.round(Math.sin(a) * r)), glow, FLAGS);
            }
        }
        // Ring of tall broken pillars.
        for (int k = 0; den == null && k < 10; k++) {
            double a = k * Math.PI * 2 / 10;
            int x = c.x + (int) Math.round(Math.cos(a) * (c.rx - 6)), z = c.z + (int) Math.round(Math.sin(a) * (c.rz - 6));
            int top = 6 + random.nextInt(c.h - 8);
            for (int dy = 1; dy <= top; dy++) {
                if (g.air(x, c.floor + dy, z)) level.setBlock(p.set(x, c.floor + dy, z), w.ruin[dy == 1 ? 0 : random.nextInt(w.ruin.length)], FLAGS);
            }
        }
        // Dais where the exit rift will open. In a sea dungeon it is an island rising out of the water.
        boolean sea = water != Integer.MIN_VALUE;
        int daisTop = sea ? water : c.floor + 1;
        BlockPos exit = new BlockPos(c.x, daisTop + 1, c.z + c.rz - 7);
        for (int x = exit.getX() - 3; x <= exit.getX() + 4; x++)
            for (int z = exit.getZ() - 3; z <= exit.getZ() + 3; z++)
                for (int y = c.floor + 1; y <= daisTop; y++)
                    if (g.air(x, y, z)) { level.setBlock(p.set(x, y, z), w.ruin[0], FLAGS); g.set(x, y, z, (byte) 2); }
        // Reward chest behind the rift.
        placeChest(level, new BlockPos(exit.getX(), daisTop + 1, exit.getZ() + 3), Direction.NORTH, rank, random, false, surges);
        if (den != null) {
            // Keep the rift's own space clear of whatever the den hangs up.
            for (int x = exit.getX() - 3; x <= exit.getX() + 4; x++) for (int z = exit.getZ() - 3; z <= exit.getZ() + 3; z++)
                for (int y = daisTop + 1; y <= daisTop + 6; y++) g.set(x, y, z, (byte) 0);
            DenDecor.bossRoom(level, g, c, den, rank, random);
        }
    }

    private static BlockState rankGlass(GateRank rank) {
        return switch (rank) {
            case E -> Blocks.BLUE_STAINED_GLASS.defaultBlockState();
            case D -> Blocks.LIME_STAINED_GLASS.defaultBlockState();
            case C -> Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
            case B -> Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
            case A -> Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
            case S -> Blocks.RED_STAINED_GLASS.defaultBlockState();
        };
    }

    // ---------------------------------------------------------------- mobs

    public static int surgedMobLevel(GateRank rank, int surges, RandomSource random) {
        return Math.min(rank.maxLevel(), rank.randomLevel(random) + Math.max(0, surges) * GateRules.AGING_SURGE_MOB_LEVELS);
    }

    /** Creates and scales one monster from this gate's pool at {@code pos} (not yet added to level). */
    public static @Nullable Mob createGateMonster(ServerLevel level, int slot, GateRank rank, int surges,
                                                  boolean sea, Vec3 pos, RandomSource random) {
        return createGateMonster(level, slot, worldOf(level.getServer(), slot, rank, sea), rank, surges, sea, pos, random);
    }

    /** The same for a given world, for places that borrow a gate's theme without having a dungeon of their own. */
    public static @Nullable Mob createGateMonster(ServerLevel level, int slot, int world, GateRank rank, int surges,
                                                  boolean sea, Vec3 pos, RandomSource random) {
        EntityType<?>[] mobs = sea
                ? new EntityType<?>[]{EntityType.DROWNED, EntityType.DROWNED, EntityType.GUARDIAN}
                : mobsFor(rank, world);
        EntityType<?> type = mobs[random.nextInt(mobs.length)];
        return createGateMonsterOfType(level, slot, rank, surges, type, pos, random);
    }

    /** Creates and scales one gate monster of a given type (packmates, summons). */
    public static @Nullable Mob createGateMonsterOfType(ServerLevel level, int slot, GateRank rank, int surges,
                                                        EntityType<?> type, Vec3 pos, RandomSource random) {
        if (!(type.create(level) instanceof Mob mob)) return null;
        mob.moveTo(pos.x, pos.y, pos.z, random.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
        mob.setPersistenceRequired();
        mob.getPersistentData().putBoolean(MobScaling.GATE_MONSTER_KEY, true);
        mob.getPersistentData().putInt(DUNGEON_SLOT_KEY, slot);
        MobScaling.apply(mob, rank, surgedMobLevel(rank, surges, random));
        return mob;
    }

    /** Creates and scales the gate's boss at {@code pos} (not yet added to level). */
    public static @Nullable Mob createGateBoss(ServerLevel level, int slot, GateRank rank, boolean sea, Vec3 pos) {
        return createGateBoss(level, slot, worldOf(level.getServer(), slot, rank, sea), rank, sea, pos);
    }

    public static @Nullable Mob createGateBoss(ServerLevel level, int slot, int world, GateRank rank, boolean sea, Vec3 pos) {
        Den den = sea ? null : Den.byWorld(world);
        EntityType<? extends Mob> bossType = den != null ? den.boss() : sea
                ? (rank.ordinal() >= GateRank.A.ordinal() ? EntityType.ELDER_GUARDIAN : EntityType.DROWNED)
                : switch (rank) {
                    case B -> level.random.nextFloat() < com.projectzero.magic.MagicRules.MAGUS_GATE_BOSS_CHANCE
                            ? com.projectzero.registry.ModEntities.RIFT_MAGUS.get()
                            : com.projectzero.registry.ModEntities.RIFTBOUND_SENTINEL.get();
                    case E, D, C -> com.projectzero.registry.ModEntities.RIFTBOUND_SENTINEL.get();
                    case A, S -> world == 5
                            && level.random.nextFloat() < com.projectzero.myth.MythRules.THRICEMAW_GATE_BOSS_CHANCE
                            ? com.projectzero.myth.MythEntities.THRICEMAW.get()
                            : com.projectzero.registry.ModEntities.RUINHORN.get();
                };
        Mob boss = bossType.create(level);
        if (boss == null) return null;
        if (boss instanceof com.projectzero.mobs.magus.RiftMagusEntity magus) magus.dress();
        boss.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.EVENT, null);
        boss.setPersistenceRequired();
        boss.getPersistentData().putBoolean(MobScaling.GATE_MONSTER_KEY, true);
        boss.getPersistentData().putBoolean(MobScaling.GATE_BOSS_KEY, true);
        boss.getPersistentData().putInt(DUNGEON_SLOT_KEY, slot);
        applyBossRankScaling(boss, rank);
        return boss;
    }

    public static void applyBossRankScaling(Mob boss, GateRank rank) {
        ResourceLocation bossHpId = ProjectZero.id("gate_boss_hp");
        AttributeInstance hpBefore = boss.getAttribute(Attributes.MAX_HEALTH);
        if (hpBefore != null) hpBefore.removeModifier(bossHpId);

        MobScaling.apply(boss, rank, rank.maxLevel());

        AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.addPermanentModifier(new AttributeModifier(
                    bossHpId,
                    GateRules.BOSS_EXTRA_HEALTH_MULT - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            boss.setHealth(boss.getMaxHealth());
        }
        boss.setCustomName(Component.literal("[" + rank.name() + " · BOSS · Lv " + rank.maxLevel() + "] ")
                .withStyle(rank.chatColor(), ChatFormatting.BOLD)
                .append(boss.getType().getDescription().copy().withStyle(ChatFormatting.GOLD)));
        boss.setCustomNameVisible(true);
    }

    private static void populate(ServerLevel level, int slot, Layout layout, Grid g, GateRank rank,
                                 GateSize size, RandomSource random, boolean sea, int surges) {
        List<Cave> fights = new ArrayList<>();
        for (Cave c : layout.caves) if (c.kind == Kind.CHAMBER || c.kind == Kind.SIDE) fights.add(c);
        int total = size.mobCount() + fights.size() * 3;
        for (int i = 0; i < total && !fights.isEmpty(); i++) {
            Cave c = fights.get(i % fights.size());
            BlockPos spot = spawnSpot(g, c, random);
            if (spot == null) continue;
            Vec3 center = new Vec3(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            Mob mob = createGateMonster(level, slot, rank, surges, sea, center, random);
            if (mob == null) continue;
            boolean ants = mob.getType() == DenEntities.AMBERJAW_WORKER.get();

            if (mob instanceof com.projectzero.mobs.goblin.AbstractGoblinEntity) {
                int packSize = Math.min(3 + random.nextInt(3), Math.max(3, total - i));
                var pack = com.projectzero.mobs.goblin.GoblinPack.spawnRandomPack(
                        level, center, packSize, rank, surgedMobLevel(rank, surges, random), MobSpawnType.EVENT);
                for (var gMob : pack) {
                    gMob.setPersistenceRequired();
                    gMob.getPersistentData().putBoolean(MobScaling.GATE_MONSTER_KEY, true);
                    gMob.getPersistentData().putInt(DUNGEON_SLOT_KEY, slot);
                }
                i += Math.max(0, pack.size() - 1);
            } else if (mob instanceof com.projectzero.mobs.hobgoblin.AbstractHobgoblinEntity) {
                int squadSize = Math.min(3 + random.nextInt(2), Math.max(3, total - i));
                boolean withCaptain = size != GateSize.SMALL;
                var squad = com.projectzero.mobs.hobgoblin.HobgoblinPack.spawnGateSquad(
                        level, center, squadSize, withCaptain, rank, surgedMobLevel(rank, surges, random), MobSpawnType.EVENT);
                for (var hMob : squad) {
                    hMob.setPersistenceRequired();
                    hMob.getPersistentData().putBoolean(MobScaling.GATE_MONSTER_KEY, true);
                    hMob.getPersistentData().putInt(DUNGEON_SLOT_KEY, slot);
                }
                i += Math.max(0, squad.size() - 1);
            } else if (mob instanceof com.projectzero.mobs.beast.CrystalGnawerEntity gnawer) {
                // Gnawers come as a swarm of 5-8 sharing one pack id (they flee once two fall).
                int extra = com.projectzero.mobs.beast.BeastPacks.swarmSize(random) - 1;
                int pack = com.projectzero.mobs.beast.BeastPacks.newPackId(random);
                gnawer.setPackId(pack);
                level.addFreshEntity(gnawer);
                for (int k = 0; k < extra; k++) {
                    Vec3 at = center.add(random.nextDouble() * 3 - 1.5, 0, random.nextDouble() * 3 - 1.5);
                    if (createGateMonsterOfType(level, slot, rank, surges, gnawer.getType(), at, random)
                            instanceof com.projectzero.mobs.beast.CrystalGnawerEntity mate) {
                        mate.setPackId(pack);
                        level.addFreshEntity(mate);
                    }
                }
                i += Math.max(0, extra / 2);   // a swarm counts as about half its size against the room budget
            } else if (ants || DenEntities.comesInCrowds(mob.getType())) {
                // Workers come as a column, puppets as a cast, cells as a clot and passengers as a crowd; like the gnawers, a group counts as half its size.
                level.addFreshEntity(mob);
                int extra = (ants ? DenRules.SWARM_BASE + random.nextInt(DenRules.SWARM_EXTRA + 1) : DenRules.CAST_BASE + random.nextInt(DenRules.CAST_EXTRA + 1)) - 1;
                for (int k = 0; k < extra; k++) {
                    Vec3 at = center.add(random.nextDouble() * 3 - 1.5, 0, random.nextDouble() * 3 - 1.5);
                    Mob mate = createGateMonsterOfType(level, slot, rank, surges, mob.getType(), at, random);
                    if (mate != null) level.addFreshEntity(mate);
                }
                i += extra / 2;
            } else {
                level.addFreshEntity(mob);
            }
        }

        // Rare treasure encounter: Hoardmaw (§33e, 2% chance per gate).
        if (!fights.isEmpty() && random.nextFloat() < com.projectzero.myth.MythRules.HOARDMAW_GATE_CHANCE) {
            Cave hoardCave = fights.get(random.nextInt(fights.size()));
            BlockPos hoardSpot = spawnSpot(g, hoardCave, random);
            if (hoardSpot != null) {
                var hoardmaw = com.projectzero.myth.MythEntities.HOARDMAW.get().create(level);
                if (hoardmaw != null) {
                    hoardmaw.moveTo(hoardSpot.getX() + 0.5, hoardSpot.getY(), hoardSpot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                    hoardmaw.setPersistenceRequired();
                    hoardmaw.getPersistentData().putInt(DUNGEON_SLOT_KEY, slot);
                    MobScaling.apply(hoardmaw, rank, surgedMobLevel(rank, surges, random));
                    level.addFreshEntity(hoardmaw);
                }
            }
        }

        Cave bossCave = layout.boss();
        Mob boss = createGateBoss(level, slot, rank, sea,
                new Vec3(bossCave.x + 0.5, bossCave.floor + 1.0, bossCave.z + 0.5));
        if (boss != null) level.addFreshEntity(boss);
    }

    /** Bounding box enclosing all caves of {@code slot}. */
    public static AABB dungeonBounds(int slot, GateSize size, boolean sea) {
        Layout layout = layout(slot, size, sea);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Cave c : layout.caves) {
            minX = Math.min(minX, c.x - c.rx - 16);
            maxX = Math.max(maxX, c.x + c.rx + 16);
            minY = Math.min(minY, c.floor - 12);
            maxY = Math.max(maxY, c.floor + c.h + 12);
            minZ = Math.min(minZ, c.z - c.rz - 16);
            maxZ = Math.max(maxZ, c.z + c.rz + 16);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static void touchCaveChunks(ServerLevel level, Layout layout) {
        for (Cave c : layout.caves) {
            level.getChunk(c.x >> 4, c.z >> 4);
        }
    }

    /**
     * Rescales living gate monsters in an already-built dungeon to {@code rank} and {@code surges}.
     * Safe to call both on rank-up/surge and when a player re-enters (catching newly loaded entity sections).
     */
    public static void syncMonstersInSlot(ServerLevel dungeonLevel, int slot, GateRank rank, GateSize size,
                                          boolean sea, int surges) {
        Layout layout = layout(slot, size, sea);
        touchCaveChunks(dungeonLevel, layout);
        AABB box = dungeonBounds(slot, size, sea);
        RandomSource random = dungeonLevel.getRandom();
        String surgeTag = ProjectZero.MOD_ID + ":applied_surges";

        List<Mob> mobs = dungeonLevel.getEntitiesOfClass(Mob.class, box,
                m -> m.isAlive()
                        && m.getPersistentData().getBoolean(MobScaling.GATE_MONSTER_KEY)
                        && m.getPersistentData().getInt(DUNGEON_SLOT_KEY) == slot);

        for (Mob mob : mobs) {
            boolean isBoss = mob.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY);
            GateRank curRank = MobScaling.getRank(mob);
            int prevSurges = mob.getPersistentData().getInt(surgeTag);
            if (isBoss) {
                if (curRank != rank) {
                    applyBossRankScaling(mob, rank);
                }
            } else if (curRank != rank) {
                MobScaling.apply(mob, rank, surgedMobLevel(rank, surges, random));
                mob.getPersistentData().putInt(surgeTag, surges);
            } else if (surges > prevSurges) {
                int delta = (surges - prevSurges) * GateRules.AGING_SURGE_MOB_LEVELS;
                int nextLvl = Math.min(rank.maxLevel(), MobScaling.effectiveLevel(mob) + delta);
                MobScaling.apply(mob, rank, nextLvl);
                mob.getPersistentData().putInt(surgeTag, surges);
            }
        }
    }

    /** Spawns {@link GateRules#AGING_RANKUP_EXTRA_MOBS} (+25%) extra monsters into an already-built dungeon's chambers. */
    public static int spawnRankUpReinforcements(ServerLevel dungeonLevel, int slot, GateRank rank, GateSize size,
                                                boolean sea, int surges) {
        Layout layout = layout(slot, size, sea);
        touchCaveChunks(dungeonLevel, layout);
        List<Cave> fights = new ArrayList<>();
        for (Cave c : layout.caves) if (c.kind == Kind.CHAMBER || c.kind == Kind.SIDE) fights.add(c);
        if (fights.isEmpty()) return 0;

        int baseTotal = size.mobCount() + fights.size() * 3;
        int extra = Math.max(1, (int) Math.round(baseTotal * GateRules.AGING_RANKUP_EXTRA_MOBS));
        RandomSource random = dungeonLevel.getRandom();
        int spawned = 0;

        for (int i = 0; i < extra; i++) {
            Cave c = fights.get(i % fights.size());
            BlockPos spot = liveCaveSpot(dungeonLevel, c, sea, random);
            if (spot == null) continue;
            Mob mob = createGateMonster(dungeonLevel, slot, rank, surges, sea,
                    new Vec3(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5), random);
            if (mob != null) {
                mob.getPersistentData().putInt(ProjectZero.MOD_ID + ":applied_surges", surges);
                dungeonLevel.addFreshEntity(mob);
                spawned++;
            }
        }
        return spawned;
    }

    private static @Nullable BlockPos liveCaveSpot(ServerLevel level, Cave c, boolean sea, RandomSource random) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < 20; attempt++) {
            double a = random.nextDouble() * Math.PI * 2, rr = random.nextDouble() * 0.65;
            int x = c.x + (int) Math.round(Math.sin(a) * c.rx * rr);
            int z = c.z + (int) Math.round(Math.cos(a) * c.rz * rr);
            for (int y = c.floor - 3; y <= c.floor + 6; y++) {
                BlockState floor = level.getBlockState(p.set(x, y - 1, z));
                if (!floor.blocksMotion()) continue;
                BlockState s1 = level.getBlockState(p.set(x, y, z));
                BlockState s2 = level.getBlockState(p.set(x, y + 1, z));
                boolean open1 = s1.isAir() || (sea && s1.is(Blocks.WATER));
                boolean open2 = s2.isAir() || (sea && s2.is(Blocks.WATER));
                if (open1 && open2) return new BlockPos(x, y, z);
            }
        }
        return null;
    }

    /** Removes all living gate monsters in {@code slot} when a Dungeon Break pulls them outside. */
    public static int clearDungeonMonsters(ServerLevel dungeonLevel, int slot, GateSize size, boolean sea) {
        Layout layout = layout(slot, size, sea);
        touchCaveChunks(dungeonLevel, layout);
        List<Mob> mobs = dungeonLevel.getEntitiesOfClass(Mob.class, dungeonBounds(slot, size, sea),
                m -> m.isAlive()
                        && m.getPersistentData().getBoolean(MobScaling.GATE_MONSTER_KEY)
                        && m.getPersistentData().getInt(DUNGEON_SLOT_KEY) == slot);
        for (Mob m : mobs) m.discard();
        return mobs.size();
    }

    /** Removes only the interior gate boss of {@code slot} when Wave 5 walks the boss outside. */
    public static void clearDungeonBossOnly(ServerLevel dungeonLevel, int slot, GateSize size, boolean sea) {
        Layout layout = layout(slot, size, sea);
        touchCaveChunks(dungeonLevel, layout);
        List<Mob> bosses = dungeonLevel.getEntitiesOfClass(Mob.class, dungeonBounds(slot, size, sea),
                m -> m.isAlive()
                        && m.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY)
                        && m.getPersistentData().getInt(DUNGEON_SLOT_KEY) == slot);
        for (Mob b : bosses) b.discard();
    }

    private static BlockPos spawnSpot(Grid g, Cave c, RandomSource random) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double a = random.nextDouble() * Math.PI * 2, rr = random.nextDouble() * 0.7;
            int x = c.x + (int) Math.round(Math.sin(a) * c.rx * rr), z = c.z + (int) Math.round(Math.cos(a) * c.rz * rr);
            int y = floorAt(g, x, z, c.floor + 1);
            if (y != Integer.MIN_VALUE && g.air(x, y + 1, z)) return new BlockPos(x, y, z);
        }
        return null;
    }

    public static void openExitPortal(ServerLevel level, int slot, GateSize size, GateRank rank) {
        openExitPortal(level, slot, size, rank, false);
    }

    public static void openExitPortal(ServerLevel level, int slot, GateSize size, GateRank rank, boolean sea) {
        BlockPos exitBase = exitPortalCenter(slot, size, sea);
        if (!sea && com.projectzero.gates.hidden.HiddenDungeonSavedData.get(level).get(slot) != null) {
            // Leave the center approach to the Great Stone Door unobstructed.
            exitBase = exitBase.offset(-7, 0, 0);
        }
        BlockState portal = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank)
                .setValue(GateBlock.EXIT, true);
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                BlockPos p = exitBase.offset(dx, dy, 0);
                level.setBlock(p, portal, Block.UPDATE_ALL);
                if (level.getBlockEntity(p) instanceof GateBlockEntity be) {
                    be.configure(rank, size, level.getGameTime(), slot, exitBase);
                }
            }
        }
    }
}
