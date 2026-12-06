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

        Job(ServerLevel level, ServerPlayer caster, List<BlockPos> queue, Vec3 center, float maxHardness,
            MagicElement element, double rimRadius) {
            this.level = level;
            this.caster = caster;
            this.queue = queue;
            this.center = center;
            this.maxHardness = maxHardness;
            this.element = element;
            this.rimRadius = rimRadius;
            double reach = MagicRules.BLAST_KEEPER_RADIUS + (queue.isEmpty() ? 0 : Math.sqrt(queue.get(queue.size() - 1).distToCenterSqr(center)));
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
        if (!enabled(level, spell) || radius < 0.8) return;
        double r = Math.min(radius, maxRadius);
        int ri = (int) Math.ceil(r + 1);
        BlockPos c = BlockPos.containing(center);
        RandomSource rnd = level.getRandom();
        List<BlockPos> list = new ArrayList<>();
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dy = -ri; dy <= ri; dy++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    double y = dy < 0 ? dy / MagicRules.BLAST_DEPTH_FACTOR : dy;
                    double d = Math.sqrt(dx * dx + y * y + dz * dz);
                    if (d > r * (0.82 + 0.3 * rnd.nextDouble())) continue;
                    list.add(c.offset(dx, dy, dz));
                }
            }
        }
        list.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(center)));
        // Skip open air up front so the cap counts real blocks.
        list.removeIf(p -> level.getBlockState(p).isAir());
        Job job = new Job(level, caster, list.size() > maxBlocks ? new ArrayList<>(list.subList(0, maxBlocks)) : list,
                center, maxHardness, el, r);
        job.implode = implode;
        add(job);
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
        if (!enabled(level, spell) || radius < 0.5 || length < 1) return;
        Vec3 d = dir.normalize();
        Vec3 to = from.add(d.scale(length));
        int ri = (int) Math.ceil(radius) + 1;
        BlockPos min = BlockPos.containing(Math.min(from.x, to.x) - ri, Math.min(from.y, to.y) - ri, Math.min(from.z, to.z) - ri);
        BlockPos max = BlockPos.containing(Math.max(from.x, to.x) + ri, Math.max(from.y, to.y) + ri, Math.max(from.z, to.z) + ri);
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            Vec3 v = Vec3.atCenterOf(p).subtract(from);
            double along = v.dot(d);
            if (along < -0.5 || along > length) continue;
            double off = v.subtract(d.scale(along)).length();
            // Wider at the far end, like the blast spent itself there.
            if (off > radius * (0.85 + 0.3 * along / length)) continue;
            list.add(p.immutable());
        }
        list.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).subtract(from).dot(d)));
        list.removeIf(p -> level.getBlockState(p).isAir());
        add(new Job(level, caster, cap(list), to, maxHardness, el, 0));
    }

    private static List<BlockPos> cap(List<BlockPos> list) {
        return list.size() > MagicRules.BLAST_MAX_BLOCKS ? new ArrayList<>(list.subList(0, MagicRules.BLAST_MAX_BLOCKS)) : list;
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
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext() && budget > 0; ) {
            Job j = it.next();
            if (j.caster.isRemoved() && j.caster.getServer() == null) {
                it.remove();
                continue;
            }
            int share = Math.max(8, budget / Math.max(1, JOBS.size()));
            int scans = share * 4; // positions that turn out unbreakable cost little
            while (share > 0 && scans-- > 0 && j.next < j.queue.size()) {
                if (breakOne(j, j.queue.get(j.next++))) {
                    share--;
                    budget--;
                }
            }
            if (j.next >= j.queue.size()) {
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
            if (!j.implode && j.flung < MagicRules.BLAST_FLUNG_CAP && level.getRandom().nextInt(MagicRules.BLAST_FLUNG_CHANCE) == 0
                    && level.getBlockState(pos.above()).isAir() && st.isCollisionShapeFullBlock(level, pos)) {
                j.flung++;
                fling(level, pos, st, j.center);
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        j.broken++;
        // Break dust and sound on some blocks; tumbling chunks on a few.
        if (j.broken % MagicRules.BLAST_DUST_EVERY == 1) level.levelEvent(2001, pos, Block.getId(st));
        if (j.debris < MagicRules.BLAST_DEBRIS_CAP && level.getRandom().nextInt(MagicRules.BLAST_DEBRIS_CHANCE) == 0) {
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
