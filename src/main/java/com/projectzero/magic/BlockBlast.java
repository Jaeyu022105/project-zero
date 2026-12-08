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
            "starheartNova", "watchersGate", "stoneCrown", "hangingArmory",
            // Every original spell carves too (owner 2026-12-07): bolts, holds, full-casts, ultimates, weather.
            "clickBolts", "prismLance", "boltStream", "emberLance", "searingBeam", "rimeShards", "glacialSpire",
            "arcLash", "staticSnare", "ballLightning", "curseBrand", "hexChains", "soulSiphon", "wispLanterns",
            "spiritHand", "thornbind", "sporeBurst", "stoneBullet", "stoneCannon", "spectralBlade",
            "starfallLattice", "stormcall", "requiemBell", "wintersVerdict",
            "conjureTempest", "whiteout", "heatwave", "miasma", "eclipse", "spiritTide", "condensedRuin"};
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
        /** Carved spots with ground under them: the floor, lined with the element when the blast ends. */
        final List<BlockPos> floor = new ArrayList<>();
        /** Hex and Soul erase: blocks vanish in dark wisps, nothing is thrown. */
        boolean erase;
        /** A stream (Erasure's travelling sphere): stays running while open, its caller keeps feeding it. */
        boolean open, drain, bare;
        /** A far crater keeps its chunks loaded while it is carved, and waits (up to a cap) for them to load. */
        net.minecraft.world.level.ChunkPos ticket;
        int ticketRadius, waited;
        /** Load report for big blasts: when carving began, ticks carved, and the server's tick times meanwhile. */
        long started = -1;
        int carveTicks;
        double msptSum, msptMax;
        boolean ready = true;
        /** Blocks this job never breaks (the Ruin Beam's spared list). */
        java.util.Set<net.minecraft.world.level.block.Block> spare = java.util.Set.of();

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
            this.erase = element == MagicElement.HEX || element == MagicElement.SOUL;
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
        // The staff's own server options sit on top of its gamerule.
        if ("condensedRuin".equals(spell) && !com.projectzero.config.ServerConfig.get(com.projectzero.config.ServerConfig.RUIN_WORLD_DAMAGE, true)) return false;
        if ("condensedRuinBeam".equals(spell)) {
            if (!com.projectzero.config.ServerConfig.get(com.projectzero.config.ServerConfig.RUIN_BEAM_BREAKS, true)) return false;
            spell = "condensedRuin";
        }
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
        double cap = Math.min(com.projectzero.config.ServerConfig.maxCraterRadius(),
                ultimate ? MagicRules.BLAST_ULT_MAX_RADIUS : MagicRules.BLAST_MAX_RADIUS);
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
        job.debrisCap = Math.min(com.projectzero.config.ServerConfig.maxDebris(),
                MagicRules.BLAST_DEBRIS_CAP + (int) (r * MagicRules.BLAST_DEBRIS_PER_RADIUS));
        if ("condensedRuinBeam".equals(spell)) job.spare = com.projectzero.config.ServerConfig.ruinBeamSpared();
        holdChunks(job, r * MagicRules.BLAST_EDGE_MAX + 2);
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
        Job job = new Job(level, caster, list.size() > cap ? list.subList(0, cap) : list, to, maxHardness, el, 0);
        if ("condensedRuinBeam".equals(spell)) job.spare = com.projectzero.config.ServerConfig.ruinBeamSpared();
        add(job);
    }

    /**
     * A carve fed as it goes (Erasure's travelling sphere): the caller adds the blocks each step and closes it at
     * the end. Erases (nothing thrown, no drops, no lining), drains water, keeps every protection. Null when the
     * spell may not break blocks here.
     */
    public static @org.jetbrains.annotations.Nullable Stream stream(ServerPlayer caster, String spell, Vec3 center, MagicElement el,
                                                                    float maxHardness, int cap) {
        ServerLevel level = caster.serverLevel();
        if (!enabled(level, spell)) return null;
        Job job = new Job(level, caster, List.of(), center, maxHardness, el, 0, MagicRules.BLAST_KEEPER_RADIUS * 20);
        job.open = true;
        job.erase = true;
        job.drain = true;
        job.bare = true;
        job.cap = cap;
        if (JOBS.size() >= MagicRules.BLAST_MAX_JOBS) releaseChunks(JOBS.remove(0));
        JOBS.add(job);
        return new Stream(job);
    }

    /** Handle on a {@link #stream} carve. */
    public static final class Stream {
        private final Job job;

        private Stream(Job job) {
            this.job = job;
        }

        /** Queues these blocks (air and unloaded spots are skipped when they come up). */
        public void add(java.util.Collection<BlockPos> blocks) {
            if (job.next > 8192) {
                job.queue.subList(0, job.next).clear();
                job.next = 0;
            }
            job.queue.addAll(blocks);
        }

        /** Keeps the chunks round {@code at} loaded for a while (the sphere is heading there). */
        public void load(Vec3 at, int chunkRadius) {
            var cp = new net.minecraft.world.level.ChunkPos(BlockPos.containing(at));
            job.level.getChunkSource().addRegionTicket(BLAST_TICKET, cp, chunkRadius, cp);
        }

        /** Blocks still waiting. */
        public int pending() {
            return job.queue.size() - job.next;
        }

        public int broken() {
            return job.broken;
        }

        /** No more blocks will come: the job ends once the queue is done. */
        public void close() {
            job.open = false;
        }
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> BLAST_TICKET =
            net.minecraft.server.level.TicketType.create("projectzero_blast", java.util.Comparator.comparingLong(
                    net.minecraft.world.level.ChunkPos::toLong), 300);

    /** Loads the crater's chunks (a far target) and keeps them loaded while it is carved. */
    private static void holdChunks(Job j, double reach) {
        int cr = Math.max(1, (int) Math.ceil(reach / 16.0));
        j.ticket = new net.minecraft.world.level.ChunkPos(j.origin);
        j.ticketRadius = cr;
        renewTicket(j);
        j.ready = chunksReady(j);
    }

    private static void renewTicket(Job j) {
        if (j.ticket != null) j.level.getChunkSource().addRegionTicket(BLAST_TICKET, j.ticket, j.ticketRadius, j.ticket);
    }

    private static boolean chunksReady(Job j) {
        for (int dx = -j.ticketRadius; dx <= j.ticketRadius; dx++) {
            for (int dz = -j.ticketRadius; dz <= j.ticketRadius; dz++) {
                if (!j.level.hasChunk(j.ticket.x + dx, j.ticket.z + dz)) return false;
            }
        }
        return true;
    }

    private static void releaseChunks(Job j) {
        if (j.ticket != null) j.level.getChunkSource().removeRegionTicket(BLAST_TICKET, j.ticket, j.ticketRadius, j.ticket);
    }

    private static void add(Job job) {
        if (job.queue.isEmpty() && job.shell < 0) return;
        if (JOBS.size() >= MagicRules.BLAST_MAX_JOBS) releaseChunks(JOBS.remove(0));
        JOBS.add(job);
    }

    /** Breaks the next blocks of every running blast (each server tick). */
    public static void tick() {
        if (JOBS.isEmpty()) return;
        int budget = com.projectzero.config.ServerConfig.blocksPerTick();
        // Back off when the server is already slow, so a huge crater never turns into a freeze.
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            double mspt = server.getAverageTickTimeNanos() / 1.0E6;
            if (mspt > MagicRules.BLAST_SLOW_MSPT) budget = Math.max(MagicRules.BLAST_MIN_BLOCKS_PER_TICK,
                    (int) (budget * MagicRules.BLAST_SLOW_MSPT / mspt / 2));
        }
        double msptNow = server != null ? server.getAverageTickTimeNanos() / 1.0E6 : 0;
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext() && budget > 0; ) {
            Job j = it.next();
            if (j.caster.isRemoved() && j.caster.getServer() == null) {
                it.remove();
                releaseChunks(j);
                continue;
            }
            if (j.ticket != null && j.level.getGameTime() % 100 == 0) renewTicket(j);
            if (!j.ready) {
                j.ready = chunksReady(j) || ++j.waited > MagicRules.BLAST_CHUNK_WAIT_TICKS;
                if (!j.ready) continue;
            }
            if (j.started < 0) j.started = j.level.getGameTime();
            j.carveTicks++;
            j.msptSum += msptNow;
            j.msptMax = Math.max(j.msptMax, msptNow);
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
            if (j.broken >= j.cap || (!j.open && j.next >= j.queue.size() && !shellsLeft)) {
                it.remove();
                if (j.broken > 0) finish(j);
                releaseChunks(j);
                if (j.broken >= MagicRules.BLAST_REPORT_BLOCKS) {
                    ProjectZero.LOGGER.info("[MagicTerrain] crater r={} broke {} blocks in {} ticks; server mspt avg {} max {} (TPS ~{})",
                            String.format("%.1f", j.shellR), j.broken, j.carveTicks, String.format("%.1f", j.msptSum / Math.max(1, j.carveTicks)),
                            String.format("%.1f", j.msptMax), String.format("%.1f", Math.min(20.0, 1000.0 / Math.max(1.0, j.msptSum / Math.max(1, j.carveTicks)))));
                }
            }
        }
    }

    private static boolean breakable(Job j, BlockPos pos, BlockState st) {
        ServerLevel level = j.level;
        if (st.isAir()) return false;
        // A crater drains the water inside it (lakes and rivers otherwise hang over the hole as columns).
        if (!st.getFluidState().isEmpty()) return (j.shellR > 0 || j.drain) && st.is(Blocks.WATER) && level.isLoaded(pos) && level.mayInteract(j.caster, pos)
                && !com.projectzero.gates.SealedZoneService.isProtected(level, pos, 0) && !level.isVillage(pos);
        if (j.spare.contains(st.getBlock())) return false;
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
        if (key == null || !ProjectZero.MOD_ID.equals(key.getNamespace())) return true;
        // Our own blocks are spared, except the natural ones (our biomes' trees, plants, stone and soil),
        // which otherwise float over the crater.
        return st.is(net.minecraft.tags.BlockTags.LEAVES) || st.is(net.minecraft.tags.BlockTags.LOGS)
                || st.is(net.minecraft.tags.BlockTags.SAPLINGS) || st.is(net.minecraft.tags.BlockTags.FLOWERS)
                || st.is(net.minecraft.tags.BlockTags.REPLACEABLE) || st.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || st.is(net.minecraft.tags.BlockTags.DIRT) || st.is(net.minecraft.tags.BlockTags.SAND)
                || st.is(net.minecraft.tags.BlockTags.BAMBOO_BLOCKS) || st.is(net.minecraft.tags.BlockTags.WART_BLOCKS);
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
            if (!j.implode && !j.erase && j.flung < j.flungCap && level.getRandom().nextInt(MagicRules.BLAST_FLUNG_CHANCE) == 0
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
        if (j.floor.size() < MagicRules.BLAST_LINING_CAP && !level.getBlockState(pos.below()).isAir()) j.floor.add(pos);
        // Break dust and sound on some blocks; tumbling chunks on a few. Erasure leaves only dark wisps.
        if (j.erase) {
            if (j.broken % (MagicRules.BLAST_DUST_EVERY * 2) == 1) {
                level.sendParticles(j.element == MagicElement.SOUL ? net.minecraft.core.particles.ParticleTypes.SCULK_SOUL
                        : net.minecraft.core.particles.ParticleTypes.SQUID_INK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        1, 0.3, 0.3, 0.3, 0.02);
            }
            return true;
        }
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

    /**
     * The blast is over: the floor takes on the element (Sun glasses and burns it, Frost ices it and
     * freezes the water round it, Storm leaves fulgurite glass, Hex and Soul blacken it, Blight rots it,
     * Geomancy throws up spikes round the rim), then the rim.
     */
    private static void finish(Job j) {
        try {
            line(j);
            if (j.element == MagicElement.FROST) freezeWater(j);
            if (j.rimRadius > 0) {
                rim(j);
                if (j.element == MagicElement.GEOMANCY && !heals(j.level)) spikes(j);
            }
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Blast finish failed", e);
        }
    }

    private static void line(Job j) {
        ServerLevel level = j.level;
        RandomSource rnd = level.getRandom();
        List<BlockPos> floors = new ArrayList<>();
        for (BlockPos pos : j.floor) {
            if (j.bare) return;
            if (!level.getBlockState(pos).isAir()) continue;
            BlockPos b = pos.below();
            BlockState st = level.getBlockState(b);
            if (st.isAir() || !st.isSolidRender(level, b) || rnd.nextFloat() > MagicRules.BLAST_LINING_CHANCE || !breakable(j, b, st)) continue;
            floors.add(b);
        }
        if (floors.isEmpty()) return;
        if (heals(level)) {
            long at = level.getGameTime() + MagicRules.BLAST_HEAL_MIN_TICKS
                    + rnd.nextInt(MagicRules.BLAST_HEAL_MAX_TICKS - MagicRules.BLAST_HEAL_MIN_TICKS);
            TerrainScars.scar(level, j.caster, floors, s -> floorBlock(j.element, rnd), floors.size(), at, null);
            return;
        }
        for (BlockPos b : floors) {
            BlockState to = floorBlock(j.element, rnd);
            level.setBlock(b, to, Block.UPDATE_CLIENTS);
            BlockPos up = b.above();
            BlockState deco = decoration(j.element, to, rnd);
            if (deco != null && level.getBlockState(up).isAir() && deco.canSurvive(level, up)) level.setBlock(up, deco, Block.UPDATE_ALL);
        }
    }

    private static BlockState floorBlock(MagicElement el, RandomSource r) {
        int n = r.nextInt(20);
        Block b = switch (el) {
            case SUN -> n < 7 ? Blocks.GLASS : n < 11 ? Blocks.MAGMA_BLOCK : n < 16 ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT;
            case FROST -> n < 8 ? Blocks.PACKED_ICE : n < 16 ? Blocks.SNOW_BLOCK : n < 18 ? Blocks.BLUE_ICE : Blocks.ICE;
            case STORM -> n < 6 ? Blocks.GLASS : n < 12 ? Blocks.TUFF : n < 17 ? Blocks.SMOOTH_BASALT : Blocks.COBBLED_DEEPSLATE;
            case HEX -> n < 9 ? Blocks.BLACKSTONE : n < 13 ? Blocks.POLISHED_BLACKSTONE : n < 15 ? Blocks.CRYING_OBSIDIAN : Blocks.DEEPSLATE;
            case SOUL -> n < 10 ? Blocks.SOUL_SOIL : n < 17 ? Blocks.SOUL_SAND : Blocks.BONE_BLOCK;
            case BLIGHT -> n < 6 ? Blocks.PODZOL : n < 11 ? Blocks.MYCELIUM : n < 16 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT;
            case GEOMANCY -> n < 7 ? Blocks.COBBLESTONE : n < 12 ? Blocks.TUFF : n < 17 ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAVEL;
            default -> n < 8 ? Blocks.CALCITE : n < 11 ? Blocks.AMETHYST_BLOCK : n < 16 ? Blocks.TUFF : Blocks.SMOOTH_STONE;
        };
        return b.defaultBlockState();
    }

    /** What grows or burns on a lined floor block (fire, snow, soul fire, dead brush), or null. */
    private static @org.jetbrains.annotations.Nullable BlockState decoration(MagicElement el, BlockState floor, RandomSource r) {
        return switch (el) {
            case SUN -> !floor.is(Blocks.GLASS) && r.nextInt(10) < 3 ? Blocks.FIRE.defaultBlockState() : null;
            case FROST -> floor.is(Blocks.SNOW_BLOCK) && r.nextBoolean() ? Blocks.SNOW.defaultBlockState() : null;
            case SOUL -> r.nextInt(9) == 0 ? Blocks.SOUL_FIRE.defaultBlockState() : null;
            case BLIGHT -> r.nextInt(12) == 0 ? Blocks.DEAD_BUSH.defaultBlockState()
                    : r.nextInt(16) == 0 ? Blocks.BROWN_MUSHROOM.defaultBlockState() : null;
            default -> null;
        };
    }

    /** Frost craters freeze the still water round them. */
    private static void freezeWater(Job j) {
        ServerLevel level = j.level;
        double reach = Math.max(4.0, (j.rimRadius > 0 ? j.rimRadius : 3.0) * MagicRules.BLAST_FREEZE_REACH);
        BlockPos c = BlockPos.containing(j.center);
        int r = (int) Math.ceil(reach);
        List<BlockPos> water = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > reach * reach) continue;
                int x = c.getX() + dx, z = c.getZ() + dz;
                BlockPos top = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (Math.abs(top.getY() - c.getY()) > 10 || !level.isLoaded(top)) continue;
                BlockState st = level.getBlockState(top);
                if (st.is(Blocks.WATER) && st.getFluidState().isSource() && level.mayInteract(j.caster, top)
                        && !level.isVillage(top) && !com.projectzero.gates.SealedZoneService.isProtected(level, top, 0)) water.add(top);
            }
        }
        if (water.isEmpty()) return;
        if (heals(level)) {
            long at = level.getGameTime() + MagicRules.BLAST_HEAL_MIN_TICKS
                    + level.getRandom().nextInt(MagicRules.BLAST_HEAL_MAX_TICKS - MagicRules.BLAST_HEAL_MIN_TICKS);
            TerrainScars.scar(level, j.caster, water, s -> Blocks.ICE.defaultBlockState(), water.size(), at, null);
        } else {
            for (BlockPos p : water) level.setBlock(p, Blocks.ICE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Geomancy: jagged stone spikes thrust up round the crater's rim. */
    private static void spikes(Job j) {
        ServerLevel level = j.level;
        RandomSource rnd = level.getRandom();
        int count = Math.max(3, (int) (j.rimRadius * MagicRules.BLAST_SPIKES_PER_RADIUS));
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double d = j.rimRadius * (0.85 + rnd.nextDouble() * 0.4);
            int x = (int) Math.floor(j.center.x + Math.cos(a) * d), z = (int) Math.floor(j.center.z + Math.sin(a) * d);
            BlockPos base = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            if (Math.abs(base.getY() - j.center.y) > j.rimRadius || !level.isLoaded(base)) continue;
            BlockState under = level.getBlockState(base);
            if (!under.isSolidRender(level, base) || !breakable(j, base, under)) continue;
            int h = 2 + rnd.nextInt(Math.max(1, Math.min(MagicRules.BLAST_SPIKE_MAX_HEIGHT, (int) (j.rimRadius / 2.5))));
            Block mat = switch (rnd.nextInt(4)) {
                case 0 -> Blocks.TUFF;
                case 1 -> Blocks.COBBLED_DEEPSLATE;
                case 2 -> Blocks.DRIPSTONE_BLOCK;
                default -> Blocks.STONE;
            };
            for (int y = 1; y <= h; y++) {
                BlockPos p = base.above(y);
                if (!level.getBlockState(p).isAir()) break;
                level.setBlock(p, mat.defaultBlockState(), Block.UPDATE_CLIENTS);
                // Thick at the foot, a point at the top.
                if (h >= 5 && y <= h / 3) {
                    for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        BlockPos s = p.relative(dir);
                        if (level.getBlockState(s).isAir()) level.setBlock(s, mat.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            level.levelEvent(2001, base.above(), Block.getId(mat.defaultBlockState()));
        }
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
        for (Job j : JOBS) releaseChunks(j);
        JOBS.clear();
    }
}
