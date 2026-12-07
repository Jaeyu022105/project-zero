package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * MagicTerrain: spell block destruction (owner, 2026-12-06: "block destruction like in Mahou Tsukai").
 * Big spells blow real, permanent craters and bore tunnels, block by block from the centre out over a
 * few ticks so the hole grows. Some broken blocks are flung out as falling blocks that land as rubble,
 * and more tumble as client-only debris.
 * <ul>
 *   <li>Gamerules: {@code projectzero:magicTerrain} (master, on), {@code projectzero:magicTerrain.<spell>}
 *       (per spell, on), {@code projectzero:magicTerrainHeal} (off; on = the ground heals after 1-2 min
 *       through {@link TerrainScars}).</li>
 *   <li>Never touched: villages, Association buildings and the mage tower (anything near their staff),
 *       protected and sealed zones, spawn protection, block entities (chests, furnaces), fluids,
 *       unbreakable or very hard blocks, Project Zero's own blocks.</li>
 *   <li>Our own dimensions (gate dungeons) always heal. Nothing drops, so blasting is never a mining
 *       tool. A cap per cast and per tick keeps it cheap.</li>
 * </ul>
 */
public final class BlockBlast {
    private BlockBlast() {}

    public static final GameRules.Key<GameRules.BooleanValue> RULE_TERRAIN =
            GameRules.register("projectzero:magicTerrain", GameRules.Category.PLAYER, GameRules.BooleanValue.create(true));
    public static final GameRules.Key<GameRules.BooleanValue> RULE_TERRAIN_HEAL =
            GameRules.register("projectzero:magicTerrainHeal", GameRules.Category.PLAYER, GameRules.BooleanValue.create(false));

    /** Spells that break blocks; each gets {@code projectzero:magicTerrain.<name>}. */
    public static final String[] SPELLS = {"piercingRay", "spellBursts", "skyfall", "dawnbreak",
            "condensedStaff", "spiralDrill", "collapseStar", "terrakinesis", "erasure", "push", "bladeRain",
            "thousandBlades", "pyreArrow", "zeroPoint", "legendary",
            "armoryBow", "drownedBlade", "titansFist", "graveFall",
            "starheartNova", "watchersGate", "stoneCrown", "hangingArmory"};
    private static final java.util.Map<String, GameRules.Key<GameRules.BooleanValue>> SPELL_RULES = new java.util.HashMap<>();

    static {
        for (String s : SPELLS) {
            SPELL_RULES.put(s, GameRules.register("projectzero:magicTerrain." + s, GameRules.Category.PLAYER,
                    GameRules.BooleanValue.create(true)));
        }
    }

    /** Forces the gamerules to register at mod construction. */
    public static void init() {}

    private static final class Job {
        final ServerLevel level;
        final ServerPlayer caster;
        final List<BlockPos> queue;
        final Vec3 center;
        final float maxHardness;
        final MagicElement element;
        final double rimRadius;
        /** Staff NPCs of Association buildings and the mage tower near the blast: nothing near them breaks. */
        final List<Vec3> keepers;
        /** Debris flies in toward the centre (a black hole) instead of out. */
        boolean implode;
        int next, debris, flung, broken;
        /** Crater built shell by shell (big blasts): radius, shells still to make, block cap and noise seed. */
        double shellR;
        int shell = -1, lastShell, cap = Integer.MAX_VALUE, flungCap = MagicRules.BLAST_FLUNG_CAP, debrisCap = MagicRules.BLAST_DEBRIS_CAP;
        long seed;
        BlockPos origin;

        Job(ServerLevel level, ServerPlayer caster, List<BlockPos> queue, Vec3 center, float maxHardness,
            MagicElement element, double rimRadius) {
            this(level, caster, queue, center, maxHardness, element, rimRadius, 0);
        }

        Job(ServerLevel level, ServerPlayer caster, List<BlockPos> queue, Vec3 center, float maxHardness,
            MagicElement element, double rimRadius, double extraReach) {
            this.level = level;
            this.caster = caster;
            this.queue = new ArrayList<>(queue);
            this.center = center;
            this.maxHardness = maxHardness;
            this.element = element;
            this.rimRadius = rimRadius;
            double reach = MagicRules.BLAST_KEEPER_RADIUS + extraReach
                    + (queue.isEmpty() ? 0 : Math.sqrt(queue.get(queue.size() - 1).distToCenterSqr(center)));
            this.keepers = level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,
                    new net.minecraft.world.phys.AABB(center, center).inflate(reach),
                    e -> e instanceof com.projectzero.association.npc.AssociationStaffEntity
                            || e instanceof com.projectzero.magic.tower.SpireMageEntity).stream().map(net.minecraft.world.entity.Entity::position).toList();
        }
    }

    private static final List<Job> JOBS = new ArrayList<>();

    /** Whether {@code spell} may break blocks here (master and per-spell gamerules). */
    public static boolean enabled(ServerLevel level, String spell) {
        if (!level.getGameRules().getBoolean(RULE_TERRAIN)) return false;
        GameRules.Key<GameRules.BooleanValue> key = SPELL_RULES.get(spell);
        return key == null || level.getGameRules().getBoolean(key);
    }

    private static boolean heals(ServerLevel level) {
        return level.getGameRules().getBoolean(RULE_TERRAIN_HEAL) || ProjectZero.MOD_ID.equals(level.dimension().location().getNamespace());
    }

    /**
     * A bowl-shaped crater at {@code center}: the full radius above, flatter below, with a ragged edge.
     * The rim takes on the element (scorch, frost, rot...).
     */
    public static void crater(ServerPlayer caster, String spell, Vec3 center, double radius, MagicElement el, float maxHardness) {
        crater(caster, spell, center, radius, el, maxHardness, MagicRules.BLAST_MAX_RADIUS, MagicRules.BLAST_MAX_BLOCKS, false);
    }

    /**
     * As {@link #crater(ServerPlayer, String, Vec3, double, MagicElement, float)} with its own size cap and
     * block cap (ultimates), and {@code implode}: the debris is sucked in instead of thrown out.
     */
    public static void crater(ServerPlayer caster, String spell, Vec3 center, double radius, MagicElement el, float maxHardness,
                              double maxRadius, int maxBlocks, boolean implode) {
        ServerLevel level = caster.serverLevel();
        if (!enabled(level, spell)) return;
        // Mahou Tsukai scale (owner, 2026-12-07): each spell's crater grows by its size factor; caps scale too.
        double scale = MagicRules.blastScale(spell);
        boolean ultimate = maxRadius > MagicRules.BLAST_MAX_RADIUS || maxHardness >= MagicRules.BLAST_HARDNESS_ULTIMATE;
        double cap = ultimate ? MagicRules.BLAST_ULT_MAX_RADIUS : MagicRules.BLAST_MAX_RADIUS;
        double r = Math.min(radius * scale, cap);
        if (r < 0.8) return;
        int blocks = ultimate ? MagicRules.BLAST_ULT_MAX_BLOCKS : MagicRules.BLAST_MAX_BLOCKS;
        Job job = new Job(level, caster, List.of(), center, maxHardness, el, r, r * 1.3);
        job.implode = implode;
        job.shellR = r;
        job.shell = 0;
        job.lastShell = (int) Math.ceil(r * MagicRules.BLAST_EDGE_MAX) + 1;
        job.cap = blocks;
        job.seed = level.getRandom().nextLong();
        job.origin = BlockPos.containing(center);
        job.flungCap = MagicRules.BLAST_FLUNG_CAP + (int) (r * MagicRules.BLAST_FLUNG_PER_RADIUS);
        job.debrisCap = MagicRules.BLAST_DEBRIS_CAP + (int) (r * MagicRules.BLAST_DEBRIS_PER_RADIUS);
        add(job);
    }

    /**
     * The next shell(s) of a big crater, nearest first: positions whose stretched distance from the centre
     * falls in [k, k+1). The edge is pushed in and out by smooth noise so the crater is ragged, not a ball,
     * and spikes of it reach further, like an explosion.
     */
    private static void nextShells(Job j, int want) {
        j.queue.clear();
        j.next = 0;
        double r = j.shellR;
        while (j.queue.size() < want && j.shell <= j.lastShell) {
            int k = j.shell++;
            int ri = k + 1;
            double f = MagicRules.BLAST_DEPTH_FACTOR;
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    int h = dx * dx + dz * dz;
                    if (h >= (k + 1) * (k + 1)) continue;
                    // Solve the column's band instead of scanning it: k <= dist < k+1.
                    double ylo = k * k > h ? Math.sqrt(k * k - h) : 0, yhi = Math.sqrt((k + 1) * (k + 1) - h);
                    for (int dy = (int) Math.ceil(ylo); dy < yhi; dy++) shellPos(j, r, k, dx, dy, dz);
                    for (int a = Math.max(1, (int) Math.ceil(ylo * f)); a < yhi * f; a++) shellPos(j, r, k, dx, -a, dz);
                }
            }
        }
    }

    private static void shellPos(Job j, double r, int k, int dx, int dy, int dz) {
        double y = dy < 0 ? dy / MagicRules.BLAST_DEPTH_FACTOR : dy;
        double d = Math.sqrt(dx * dx + y * y + dz * dz);
        if (d < k || d >= k + 1) return;
        double len = Math.max(1.0E-3, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double edge = r * (MagicRules.BLAST_EDGE_MIN + (MagicRules.BLAST_EDGE_MAX - MagicRules.BLAST_EDGE_MIN)
                * noise(dx / len * 2.2, dy / len * 2.2, dz / len * 2.2, j.seed));
        if (d > edge) return;
        BlockPos p = j.origin.offset(dx, dy, dz);
        if (!j.level.isLoaded(p) || j.level.getBlockState(p).isAir()) return;
        j.queue.add(p);
    }

    /** Smooth value noise in [0, 1] (trilinear over a hashed lattice). */
    static double noise(double x, double y, double z, long seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
        double v = 0;
        for (int i = 0; i < 8; i++) {
            int ox = i & 1, oy = (i >> 1) & 1, oz = (i >> 2) & 1;
            double w = (ox == 1 ? fx : 1 - fx) * (oy == 1 ? fy : 1 - fy) * (oz == 1 ? fz : 1 - fz);
            v += w * hash(x0 + ox, y0 + oy, z0 + oz, seed);
        }
        return v;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double hash(int x, int y, int z, long seed) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * Tears one block out for a spell that throws it (Terrakinesis): the same rules and modes as a blast.
     * Returns the block's state, or null if it may not be taken.
     */
    public static @org.jetbrains.annotations.Nullable BlockState take(ServerPlayer caster, String spell, BlockPos pos) {
        ServerLevel level = caster.serverLevel();
        if (!enabled(level, spell)) return null;
        Job j = new Job(level, caster, List.of(pos), Vec3.atCenterOf(pos), MagicRules.BLAST_HARDNESS, MagicElement.GEOMANCY, 0);
        BlockState st = level.getBlockState(pos);
        if (!breakable(j, pos, st) || !st.isCollisionShapeFullBlock(level, pos)) return null;
        if (heals(level)) {
            long at = level.getGameTime() + MagicRules.BLAST_HEAL_MIN_TICKS
                    + level.getRandom().nextInt(MagicRules.BLAST_HEAL_MAX_TICKS - MagicRules.BLAST_HEAL_MIN_TICKS);
            if (TerrainScars.scar(level, caster, List.of(pos), s -> Blocks.AIR.defaultBlockState(), 1, at, null) == 0) return null;
        } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.levelEvent(2001, pos, Block.getId(st));
        return st;
    }

    /** A round tunnel bored along {@code dir} from {@code from}, {@code length} long, nearest blocks first. */
    public static void tunnel(ServerPlayer caster, String spell, Vec3 from, Vec3 dir, double length, double radius,
                              MagicElement el, float maxHardness) {
        ServerLevel level = caster.serverLevel();
        if (!enabled(level, spell)) return;
        length = Math.min(length * MagicRules.tunnelLengthScale(spell), MagicRules.BLAST_TUNNEL_MAX_LENGTH);
        radius = Math.min(radius * MagicRules.tunnelRadiusScale(spell), MagicRules.BLAST_TUNNEL_MAX_RADIUS);
        if (radius < 0.5 || length < 1) return;
        Vec3 d = dir.normalize();
        Vec3 to = from.add(d.scale(length));
        int ri = (int) Math.ceil(radius * 1.2) + 1;
        long seed = level.getRandom().nextLong();
        java.util.LinkedHashSet<BlockPos> set = new java.util.LinkedHashSet<>();
        // Walk the line a block at a time and take the ring around each step: cheap for long, slanted bores.
        for (double s = 0; s <= length; s += 1.0) {
            BlockPos at = BlockPos.containing(from.add(d.scale(s)));
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dy = -ri; dy <= ri; dy++) {
                    for (int dz = -ri; dz <= ri; dz++) {
                        BlockPos p = at.offset(dx, dy, dz);
                        Vec3 v = Vec3.atCenterOf(p).subtract(from);
                        double along = v.dot(d);
                        if (along < -0.5 || along > length) continue;
                        double off = v.subtract(d.scale(along)).length();
                        // Wider at the far end, like the blast spent itself there; ragged along its walls.
                        double wall = radius * (0.8 + 0.3 * along / length) * (0.85 + 0.3 * noise(p.getX() * 0.25, p.getY() * 0.25, p.getZ() * 0.25, seed));
                        if (off > wall) continue;
                        set.add(p.immutable());
                    }
                }
            }
        }
        List<BlockPos> list = new ArrayList<>(set);
        list.removeIf(p -> !level.isLoaded(p) || level.getBlockState(p).isAir());
        int cap = MagicRules.BLAST_MAX_BLOCKS;
        add(new Job(level, caster, list.size() > cap ? list.subList(0, cap) : list, to, maxHardness, el, 0));
    }

    private static void add(Job job) {
        if (job.queue.isEmpty()) return;
        if (JOBS.size() >= MagicRules.BLAST_MAX_JOBS) JOBS.remove(0);
        JOBS.add(job);
    }

    /** Breaks the next blocks of every running blast (each server tick). */
    public static void tick() {
        if (JOBS.isEmpty()) return;
        int budget = MagicRules.BLAST_BLOCKS_PER_TICK;
        // Back off when the server is already slow, so a huge crater never turns into a freeze.
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            double mspt = server.getAverageTickTimeNanos() / 1.0E6;
            if (mspt > MagicRules.BLAST_SLOW_MSPT) budget = Math.max(MagicRules.BLAST_MIN_BLOCKS_PER_TICK,
                    (int) (budget * MagicRules.BLAST_SLOW_MSPT / mspt / 2));
        }
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext() && budget > 0; ) {
            Job j = it.next();
            if (j.caster.isRemoved() && j.caster.getServer() == null) {
                it.remove();
                continue;
            }
            int share = Math.max(8, budget / Math.max(1, JOBS.size()));
            int scans = share * 4; // positions that turn out unbreakable cost little
            while (share > 0 && scans-- > 0 && j.broken < j.cap) {
                if (j.next >= j.queue.size()) {
                    if (j.shell < 0 || j.shell > j.lastShell) break;
                    nextShells(j, share * 2);
                    if (j.queue.isEmpty()) continue;
                }
                if (breakOne(j, j.queue.get(j.next++))) {
                    share--;
                    budget--;
                }
            }
            boolean shellsLeft = j.shell >= 0 && j.shell <= j.lastShell;
            if (j.broken >= j.cap || (j.next >= j.queue.size() && !shellsLeft)) {
                it.remove();
                if (j.rimRadius > 0 && j.broken > 0) rim(j);
            }
        }
    }

    private static boolean breakable(Job j, BlockPos pos, BlockState st) {
        ServerLevel level = j.level;
        if (st.isAir() || !st.getFluidState().isEmpty()) return false;
        if (!level.isLoaded(pos)) return false;
        float hard = st.getDestroySpeed(level, pos);
        if (hard < 0 || hard > j.maxHardness) return false;
        if (level.getBlockEntity(pos) != null) return false;
        if (!level.mayInteract(j.caster, pos)) return false;
        if (com.projectzero.gates.SealedZoneService.isProtected(level, pos, 0)) return false;
        if (level.isVillage(pos)) return false;
        Vec3 at = Vec3.atCenterOf(pos);
        for (Vec3 k : j.keepers) if (k.distanceToSqr(at) < MagicRules.BLAST_KEEPER_RADIUS * MagicRules.BLAST_KEEPER_RADIUS) return false;
        var key = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        return key == null || !ProjectZero.MOD_ID.equals(key.getNamespace());
    }

    private static boolean breakOne(Job j, BlockPos pos) {
        ServerLevel level = j.level;
        BlockState st = level.getBlockState(pos);
        if (!breakable(j, pos, st)) return false;
        boolean heal = heals(level);
        if (heal) {
            long at = level.getGameTime() + MagicRules.BLAST_HEAL_MIN_TICKS
                    + level.getRandom().nextInt(MagicRules.BLAST_HEAL_MAX_TICKS - MagicRules.BLAST_HEAL_MIN_TICKS);
            if (TerrainScars.scar(level, j.caster, List.of(pos), s -> Blocks.AIR.defaultBlockState(), 1, at, null) == 0) return false;
        } else {
            // Some blocks near the surface are flung out whole and land as rubble.
            if (!j.implode && j.flung < j.flungCap && level.getRandom().nextInt(MagicRules.BLAST_FLUNG_CHANCE) == 0
                    && level.getBlockState(pos.above()).isAir() && st.isCollisionShapeFullBlock(level, pos)) {
                j.flung++;
                fling(level, pos, st, j.center);
            } else {
                // Deep inside a big crater nothing is left to react: skip neighbour updates there (much cheaper).
                boolean inner = j.shellR > 0 && Math.sqrt(pos.distToCenterSqr(j.center)) < j.shellR * MagicRules.BLAST_INNER_FRACTION;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), inner ? Block.UPDATE_CLIENTS : Block.UPDATE_ALL);
            }
        }
        j.broken++;
        // Break dust and sound on some blocks; tumbling chunks on a few.
        if (j.broken % MagicRules.BLAST_DUST_EVERY == 1) level.levelEvent(2001, pos, Block.getId(st));
        if (j.debris < j.debrisCap && level.getRandom().nextInt(MagicRules.BLAST_DEBRIS_CHANCE) == 0) {
            j.debris++;
            debris(level, pos, st, j.center, j.implode);
        }
        return true;
    }

    /** A real falling block thrown out of the crater; it lands as rubble and never drops an item. */
    private static void fling(ServerLevel level, BlockPos pos, BlockState st, Vec3 center) {
        RandomSource r = level.getRandom();
        net.minecraft.world.entity.item.FallingBlockEntity fb = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, pos, st);
        fb.disableDrop();
        Vec3 out = Vec3.atCenterOf(pos).subtract(center);
        out = new Vec3(out.x, 0, out.z);
        out = out.lengthSqr() < 1.0E-3 ? new Vec3(r.nextDouble() - 0.5, 0, r.nextDouble() - 0.5).normalize() : out.normalize();
        fb.setDeltaMovement(out.scale(0.3 + 0.4 * r.nextDouble()).add(0, 0.55 + 0.4 * r.nextDouble(), 0));
        fb.hurtMarked = true;
    }

    /** One tumbling chunk thrown out from the blast (drawn by the client, never placed). */
    private static void debris(ServerLevel level, BlockPos pos, BlockState st, Vec3 center, boolean implode) {
        RandomSource r = level.getRandom();
        Vec3 at = Vec3.atCenterOf(pos);
        Vec3 out = at.subtract(center);
        out = new Vec3(out.x, 0, out.z);
        out = out.lengthSqr() < 1.0E-3 ? new Vec3(r.nextDouble() - 0.5, 0, r.nextDouble() - 0.5).normalize() : out.normalize();
        double speed = 0.25 + 0.35 * r.nextDouble();
        Vec3 v = implode ? center.subtract(at).scale(0.07).add(0, 0.2, 0) : out.scale(speed).add(0, 0.45 + 0.45 * r.nextDouble(), 0);
        float size = 0.35F + 0.4F * r.nextFloat();
        int life = 28 + r.nextInt(18);
        SpellFxPacket m = new SpellFxPacket(SpellFxPacket.KIND_DEBRIS, at.x, at.y, at.z, v.x, v.y, v.z, size, 0, life, Block.getId(st));
        ModNetwork.sendNear(level, pos, m);
    }

    /** The crater's rim takes on the element. Heals like the crater. */
    private static void rim(Job j) {
        ServerLevel level = j.level;
        BlockPos c = BlockPos.containing(j.center.x, j.center.y - 1, j.center.z);
        List<BlockPos> ring = new ArrayList<>();
        double rIn = j.rimRadius * 0.7, rOut = j.rimRadius * 1.35;
        for (BlockPos p : TerrainScars.surfaceDisc(level, c, rOut)) {
            double dx = p.getX() + 0.5 - j.center.x, dz = p.getZ() + 0.5 - j.center.z;
            if (dx * dx + dz * dz >= rIn * rIn) ring.add(p);
        }
        RandomSource rnd = level.getRandom();
        if (!heals(level)) {
            for (BlockPos p : ring) {
                BlockState st = level.getBlockState(p);
                if (rnd.nextInt(3) == 0 || !st.isSolidRender(level, p) || !breakable(j, p, st) || level.isVillage(p)) continue;
                level.setBlock(p, rimBlock(j.element, rnd), Block.UPDATE_ALL);
            }
            return;
        }
        long at = level.getGameTime() + MagicRules.BLAST_HEAL_MIN_TICKS
                + rnd.nextInt(MagicRules.BLAST_HEAL_MAX_TICKS - MagicRules.BLAST_HEAL_MIN_TICKS);
        TerrainScars.scar(level, j.caster, ring, st -> {
            if (!st.isSolidRender(level, c) || rnd.nextInt(3) == 0 || st.getDestroySpeed(level, c) > j.maxHardness) return null;
            return rimBlock(j.element, rnd);
        }, MagicRules.BLAST_MAX_BLOCKS / 4, at, null);
    }

    private static BlockState rimBlock(MagicElement el, RandomSource r) {
        Block b = switch (el) {
            case SUN -> r.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE;
            case FROST -> r.nextBoolean() ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK;
            case STORM -> r.nextBoolean() ? Blocks.SMOOTH_BASALT : Blocks.TUFF;
            case HEX -> r.nextBoolean() ? Blocks.BLACKSTONE : Blocks.CRYING_OBSIDIAN;
            case SOUL -> r.nextBoolean() ? Blocks.SOUL_SOIL : Blocks.SOUL_SAND;
            case BLIGHT -> r.nextBoolean() ? Blocks.PODZOL : Blocks.MYCELIUM;
            case GEOMANCY -> r.nextBoolean() ? Blocks.GRAVEL : Blocks.COBBLESTONE;
            default -> r.nextBoolean() ? Blocks.CALCITE : Blocks.TUFF;
        };
        return b.defaultBlockState();
    }

    /** Drops running blasts (server stop). */
    public static void clear() {
        JOBS.clear();
    }
}
