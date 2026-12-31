package com.projectzero.gates.red.world;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedTimeDilation;
import com.projectzero.gates.red.RedWorld;
import com.projectzero.gates.red.RedWorldDefinition;
import com.projectzero.instance.InstanceProtectionService;
import com.projectzero.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * What every red gate world after the first shares (§9): it is a disc that comes into being chunk by chunk round the
 * hunters, on an unbreakable floor and under an invisible ceiling. An invisible ring at the radius keeps everyone in,
 * and the land goes on {@link #SCENERY} blocks past it, so nobody sees where the world was cut out.
 *
 * <p>A world of its own has to give: {@link #arrival()}, {@link #bossSpot()}, {@link #boss}, {@link #places()},
 * {@link #zones()} and {@link #draw}. All positions are relative to the origin, y 0 being the ground line.
 */
public abstract class ChunkedRedWorld implements RedWorld {
    /** The land goes on this far past the barrier. */
    public static final int SCENERY = 80;

    /** A named place; {@code at} is where {@code /pz redgate tp} sets you down. */
    public record Place(String id, BlockPos at) {}

    /** Monsters that wake when somebody comes near. At most 64 to a world; the index is saved, so only add at the end. */
    public record Zone(BlockPos at, int count, List<Supplier<? extends EntityType<? extends Mob>>> kinds) {}

    private final String id;
    private final ResourceKey<Biome> biome;

    protected ChunkedRedWorld(String id) {
        this.id = id;
        this.biome = ResourceKey.create(Registries.BIOME, ProjectZero.id(id));
    }

    @Override public final String id() { return id; }

    /** Where hunters step out of the gate (feet). */
    protected abstract BlockPos arrival();

    /** The middle of the boss's ground (feet). */
    protected abstract BlockPos bossSpot();

    protected abstract EntityType<? extends Mob> boss();

    protected abstract List<Place> places();

    protected abstract List<Zone> zones();

    /** Draws everything of the world that lies in this chunk, scenery past {@code radius} included. */
    protected abstract void draw(RedCanvas c, int radius, GateRank rank);

    /** Places worth building ahead of time because they are seen from afar. */
    protected List<BlockPos> landmarks() { return List.of(bossSpot()); }

    /** False while the boss should keep away (a world can ask for something first). */
    protected boolean bossMayCome(RedGateSavedData.RedGateRecord rec) { return true; }

    /** How near a hunter must come before the boss is set down. */
    protected double bossWakes() { return 90; }

    /** Your own per-tick life, server side. */
    protected void live(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, List<ServerPlayer> players) {}

    // ----------------------------------------------------------------

    @Override
    public void start(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def) {
        BlockPos o = rec.regionOrigin();
        rec.v2Chunked = true;
        rec.worldRadius = def.radius();
        rec.arrivalPos = o.offset(arrival());
        rec.wardensCampPos = rec.arrivalPos;
        rec.bossHallPos = o.offset(bossSpot()).below();
        rec.builtChunks.clear();
        rec.spawnedMobZonesMask = 0L;
        rec.magistrateSpawned = false;
        InstanceProtectionService.registerRedWorldBounds(level, rec.slot, o, rec.worldRadius, rec.arrivalPos);
        int built = ensureAround(level, rec, def, rec.arrivalPos, RedGateRules.ENTRY_SYNC_CHUNK_RADIUS, 25);
        ProjectZero.LOGGER.info("Red gate world {} (slot {}) opened, {} chunks built", id, rec.slot, built);
    }

    @Override
    public int ensureAround(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, BlockPos focus, int chunkRadius, int max) {
        int ccx = focus.getX() >> 4, ccz = focus.getZ() >> 4, built = 0;
        for (int r = 0; r <= chunkRadius; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
            if (built >= max) return built;
            if (!rec.builtChunks.add(ChunkPos.asLong(ccx + dx, ccz + dz))) continue;
            if (buildChunk(level, rec, ccx + dx, ccz + dz)) built++;
        }
        return built;
    }

    private boolean buildChunk(ServerLevel level, RedGateSavedData.RedGateRecord rec, int cx, int cz) {
        BlockPos o = rec.regionOrigin();
        int radius = rec.worldRadius, outer = radius + SCENERY;
        RedCanvas c = new RedCanvas(o, cx, cz, id.hashCode() * 31L + rec.slot * 9187L);
        double nx = Math.max(c.minX, Math.min(0, c.maxX)), nz = Math.max(c.minZ, Math.min(0, c.maxZ));
        if (nx * nx + nz * nz > (double) outer * outer) return false;

        LevelChunk chunk = level.getChunk(cx, cz);
        Holder<Biome> holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(biome).orElse(null);
        if (holder != null) {
            chunk.fillBiomesFromNoise((x, y, z, sampler) -> holder, level.getChunkSource().randomState().sampler());
            chunk.setUnsaved(true);
            level.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
        }

        draw(c, radius, rec.rank);

        BlockState floor = ModBlocks.BOUND_STONE.get().defaultBlockState(), barrier = Blocks.BARRIER.defaultBlockState();
        for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) {
            double d = Math.sqrt((double) x * x + (double) z * z);
            if (d > outer) {
                for (int y = RedCanvas.MIN_Y; y <= RedCanvas.MAX_Y; y++) c.set(x, y, z, (BlockState) null);
                continue;
            }
            c.set(x, RedCanvas.MIN_Y, z, floor);
            c.set(x, RedCanvas.MAX_Y, z, barrier);
            if (d >= radius - 0.7 && d < radius + 1.3) for (int y = RedCanvas.MIN_Y + 1; y < RedCanvas.MAX_Y; y++) c.fill(x, y, z, barrier);
        }
        c.flush(level);
        return true;
    }

    @Override
    public final void tick(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, List<ServerPlayer> players) {
        if (players.isEmpty()) return;
        int left = RedGateRules.CHUNKS_PER_TICK_BUDGET, all = left;
        for (ServerPlayer p : players) if (left > 0) left -= ensureAround(level, rec, def, p.blockPosition(), RedGateRules.STREAM_CHUNK_RADIUS, left);
        BlockPos o = rec.regionOrigin();
        if (left > 0) {
            List<BlockPos> marks = new ArrayList<>();
            for (BlockPos p : landmarks()) marks.add(o.offset(p));
            marks.sort(Comparator.comparingDouble(p -> p.distSqr(players.get(0).blockPosition())));
            for (BlockPos p : marks) if (left > 0) left -= ensureAround(level, rec, def, p, RedGateRules.LANDMARK_CHUNK_RADIUS, left);
        }
        if (left < all) data.setDirty();
        live(level, data, rec, players);
        if (level.getGameTime() % 20 != 0) return;

        nameplaces(data, rec, players);
        GateRank rank = RedWorld.combatRankFor(rec);
        boolean night = RedTimeDilation.isInsideNight(rec.insideTicks);
        int lv = rank.minLevel() + Math.max(1, (rank.maxLevel() - rank.minLevel()) / 2)
                + Math.min(RedGateRules.MAX_DAY_LEVEL_BONUS, RedTimeDilation.completedInsideDays(rec.insideTicks)) + (night ? 2 : 0);
        List<Zone> zones = zones();
        for (int i = 0; i < Math.min(64, zones.size()); i++) {
            Zone z = zones.get(i);
            BlockPos at = o.offset(z.at);
            if ((rec.spawnedMobZonesMask & 1L << i) != 0 || !near(players, at, RedGateRules.MOB_ZONE_WAKE_RADIUS) || !built(rec, at)) continue;
            rec.spawnedMobZonesMask |= 1L << i;
            data.setDirty();
            for (int n = 0; n < z.count + (night ? 1 : 0); n++) spawn(level, z.kinds.get(n % z.kinds.size()).get(), at, 7, rank, lv, null);
        }

        if (!rec.magistrateSpawned && !rec.bossDefeated && bossMayCome(rec) && near(players, rec.bossHallPos, bossWakes()) && built(rec, rec.bossHallPos)) {
            rec.magistrateSpawned = true;
            data.setDirty();
            bringBoss(level, rec);
        }
        // Whoever left the boss alone finds it whole again.
        if (rec.bossUuid != null && level.getGameTime() % 200 == 0 && level.getEntity(rec.bossUuid) instanceof DenBossEntity b && b.isAlive()
                && b.getHealth() < b.getMaxHealth() && !near(players, b.blockPosition(), 70)) b.resetFight();
    }

    protected void bringBoss(ServerLevel level, RedGateSavedData.RedGateRecord rec) {
        GateRank rank = RedGateRules.bossRankFor(rec.rank);
        BlockPos at = rec.bossHallPos.above();
        Mob b = boss().create(level);
        if (b == null) return;
        b.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0F, 0F);
        b.setPersistenceRequired();
        b.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        MobScaling.apply(b, rank, rank.minLevel() + (rank.maxLevel() - rank.minLevel()) / 2);
        b.getPersistentData().putBoolean(MobScaling.GATE_BOSS_KEY, true);
        level.addFreshEntity(b);
        rec.bossUuid = b.getUUID();
    }

    @Override
    public final List<String> districts() { return places().stream().map(Place::id).toList(); }

    @Override
    public final @Nullable BlockPos districtPos(RedGateSavedData.RedGateRecord rec, String district) {
        for (Place p : places()) if (p.id.equals(district)) return rec.regionOrigin().offset(p.at);
        return null;
    }

    /** The first time a party reaches a place it gets the name of it and one line about it. */
    private void nameplaces(RedGateSavedData data, RedGateSavedData.RedGateRecord rec, List<ServerPlayer> players) {
        CompoundTag seen = rec.world.getCompound("Seen");
        for (Place p : places()) {
            BlockPos at = rec.regionOrigin().offset(p.at);
            if (seen.getBoolean(p.id) || !near(players, at, 18)) continue;
            seen.putBoolean(p.id, true);
            rec.world.put("Seen", seen);
            data.setDirty();
            String key = "red_world.projectzero." + id + ".place." + p.id;
            for (ServerPlayer q : players) if (near(List.of(q), at, 48)) {
                q.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
                q.sendSystemMessage(Component.translatable(key + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            return;
        }
    }

    // ---------------------------------------------------------------- helpers

    protected static boolean near(List<ServerPlayer> players, BlockPos at, double reach) {
        for (ServerPlayer p : players) if (Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) <= reach) return true;
        return false;
    }

    protected static boolean built(RedGateSavedData.RedGateRecord rec, BlockPos at) { return rec.builtChunks.contains(ChunkPos.asLong(at)); }

    /** Sets a monster down on open floor within {@code spread} blocks of a point; null when there is no room. */
    public static @Nullable Mob spawn(ServerLevel level, EntityType<? extends Mob> kind, BlockPos at, int spread, GateRank rank, int lv, @Nullable ServerPlayer prey) {
        Mob m = kind.create(level);
        if (m == null) return null;
        RandomSource r = level.random;
        for (int tries = 0; tries < 12; tries++) {
            int x = at.getX() + r.nextInt(spread * 2 + 1) - spread, z = at.getZ() + r.nextInt(spread * 2 + 1) - spread;
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3, 4}) {
                BlockPos p = new BlockPos(x, at.getY() + dy, z);
                AABB room = kind.getSpawnAABB(x + 0.5, p.getY(), z + 0.5);
                if (level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty() || !level.noCollision(room)) continue;
                m.moveTo(x + 0.5, p.getY(), z + 0.5, r.nextFloat() * 360F, 0F);
                m.setPersistenceRequired();
                m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null);
                MobScaling.apply(m, rank, Math.min(rank.maxLevel() + RedGateRules.MAX_DAY_LEVEL_BONUS, lv));
                if (prey != null) m.setTarget(prey);
                return level.addFreshEntity(m) ? m : null;
            }
        }
        return null;
    }
}
