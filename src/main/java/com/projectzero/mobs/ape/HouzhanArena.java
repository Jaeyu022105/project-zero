package com.projectzero.mobs.ape;

import com.projectzero.ProjectZero;
import com.projectzero.nature.BridgeBoardBlock;
import com.projectzero.nature.RopeRailBlock;
import com.projectzero.registry.ModNature;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.lairs.LairSealMarkerBlock;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-encounter staging state and Mistfall Cave geometry for Houzhan, the Cloudstep Ape
 * (DESIGN-DOCUMENT.md §22c, §23a).
 *
 * <p>Manages leap-pillar coordinates, non-griefing cracked-floor decals that fade back to
 * original stone, falling-rock visual debris during the 50% transition, knee-height valley mist,
 * and the perched Mist Macaque troop that scatters screeching on the entrance beat.
 */
public final class HouzhanArena {
    /** Relative leap-pillar tops inside Mistfall Cave (x, y, z from cave floor centre). */
    public static final int[][] PILLAR_OFFSETS = {
            {-11, 8, -7},
            { 11, 9, -7},
            {-12, 9,  6},
            { 12, 8,  6}
    };
    /**
     * 12 wall and pillar-side cling anchors inside Mistfall Cave (§22i Ledge Relay):
     * {clingDx, clingDy, clingDz, rockDx, rockDz, isPillarSide (0/1)}.
     * Spread 6 to 14 blocks high around the cave wall (avoiding the north mouth) plus the four pillars.
     */
    public static final int[][] WALL_ANCHOR_OFFSETS = {
            // 8 cave-wall anchors (6 to 13 blocks up, ringed around west, south, east, and north flanks)
            {-16,  8, -10, -19, -12, 0},
            { 16,  9, -10,  19, -12, 0},
            {-17, 11,   0, -20,   0, 0},
            { 17, 10,   0,  20,   0, 0},
            {-15, 13,  10, -18,  12, 0},
            { 15, 12,  10,  18,  12, 0},
            { -8, 10,  16, -10,  19, 0},
            {  8, 13,  16,  10,  19, 0},
            // 4 leap-pillar sides (facing inward toward the cave centre)
            { -9,  6,  -5, -11,  -7, 1},
            {  9,  7,  -5,  11,  -7, 1},
            {-10,  7,   4, -12,   6, 1},
            { 10,  6,   4,  12,   6, 1}
    };

    /** One resolved Mistfall Cave wall or pillar anchor for Houzhan's Ledge Relay. */
    public record WallAnchor(int index, Vec3 perchPos, BlockPos rockPos, Vec3 inwardNormal, boolean pillarSide) {}
    /** Throne dais sits at the south rear of Mistfall Cave. */
    public static final int THRONE_OFFSET_Z = 11;
    public static final int THRONE_OFFSET_Y = 2;
    /** Cave mouth faces north (-Z), opening onto the Pillar Way static bridge. */
    public static final int MOUTH_OFFSET_Z = -ApeRules.CAVE_RADIUS;
    /** Neighbouring pillar top across the static Pillar Way bridge. */
    public static final int OUTER_PILLAR_OFFSET_Z = -(ApeRules.CAVE_RADIUS + 20);

    private record DecayingBlock(BlockState original, long restoreTick) {}

    private BlockPos origin;
    private final Map<BlockPos, DecayingBlock> crackedFloor = new HashMap<>();
    private final List<UUID> fallingDebris = new ArrayList<>();
    private final List<UUID> caveMacaques = new ArrayList<>();
    private boolean mistFlooded = false;

    public HouzhanArena(BlockPos origin) {
        this.origin = origin.immutable();
    }

    public BlockPos origin() {
        return origin;
    }

    public void setOrigin(BlockPos origin) {
        this.origin = origin.immutable();
    }

    public boolean isMistFlooded() {
        return mistFlooded;
    }

    public void setMistFlooded(boolean mistFlooded) {
        this.mistFlooded = mistFlooded;
    }

    public Vec3 throneSpot() {
        return new Vec3(origin.getX() + 0.5, origin.getY() + THRONE_OFFSET_Y, origin.getZ() + THRONE_OFFSET_Z + 0.5);
    }

    public Vec3 mouthSpot() {
        return new Vec3(origin.getX() + 0.5, origin.getY() + 1.0, origin.getZ() + MOUTH_OFFSET_Z + 0.5);
    }

    public Vec3 outerPillarSpot() {
        return new Vec3(origin.getX() + 0.5, origin.getY() + 1.0, origin.getZ() + OUTER_PILLAR_OFFSET_Z + 0.5);
    }

    /** Picks a leap pillar top inside the cave (or an offset high point if fought in open terrain). */
    public Vec3 pickLeapPillarTop(RandomSource random) {
        int[] off = PILLAR_OFFSETS[random.nextInt(PILLAR_OFFSETS.length)];
        return new Vec3(origin.getX() + off[0] + 0.5, origin.getY() + off[1] + 0.5, origin.getZ() + off[2] + 0.5);
    }

    /** Returns all 12 Mistfall Cave wall & pillar-side anchors resolved into world coordinates. */
    public List<WallAnchor> wallAnchors() {
        List<WallAnchor> out = new ArrayList<>(WALL_ANCHOR_OFFSETS.length);
        for (int i = 0; i < WALL_ANCHOR_OFFSETS.length; i++) {
            int[] a = WALL_ANCHOR_OFFSETS[i];
            Vec3 perch = new Vec3(origin.getX() + a[0] + 0.5, origin.getY() + a[1], origin.getZ() + a[2] + 0.5);
            BlockPos rock = origin.offset(a[3], a[1], a[4]);
            double nx = a[0] - a[3];
            double nz = a[2] - a[4];
            double len = Math.hypot(nx, nz);
            Vec3 inward = len > 1.0E-4 ? new Vec3(nx / len, 0.0, nz / len) : new Vec3(0.0, 0.0, -1.0);
            out.add(new WallAnchor(i, perch, rock, inward, a[5] != 0));
        }
        return out;
    }

    /**
     * True only when Mistfall Cave's stone walls and pillars actually exist around {@link #origin}
     * (at least 4 anchors backed by solid rock). Returns false for {@code /pz mob spawn},
     * {@code /pz lair test}, and open terrain so Ledge Relay falls back to Vaulting Drop.
     */
    public boolean hasWallAnchors(ServerLevel level) {
        int valid = 0;
        for (WallAnchor anchor : wallAnchors()) {
            if (isAnchorRockValid(level, anchor)) {
                valid++;
                if (valid >= 4) return true;
            }
        }
        return false;
    }

    private static boolean isAnchorRockValid(ServerLevel level, WallAnchor anchor) {
        if (!level.isLoaded(anchor.rockPos())) return false;
        BlockPos rp = anchor.rockPos();
        if (level.getBlockState(rp).isSolid()
                || level.getBlockState(rp.above()).isSolid()
                || level.getBlockState(rp.below()).isSolid()) {
            BlockPos pp = BlockPos.containing(anchor.perchPos().x, anchor.perchPos().y + 1.0, anchor.perchPos().z);
            return !level.getBlockState(pp).isSolid();
        }
        return false;
    }

    /** True if {@code pos} lies directly behind the player's horizontal view cone. */
    public static boolean isBehindPlayerView(Vec3 pos, Vec3 playerPos, Vec3 playerLook) {
        Vec3 toAnchor = new Vec3(pos.x - playerPos.x, 0.0, pos.z - playerPos.z);
        Vec3 look = new Vec3(playerLook.x, 0.0, playerLook.z);
        if (toAnchor.lengthSqr() < 1.0E-4 || look.lengthSqr() < 1.0E-4) return false;
        return toAnchor.normalize().dot(look.normalize()) < -0.5;
    }

    /**
     * Picks the next wall anchor at least {@link ApeRules#LEDGE_MIN_HOP_DIST} blocks from {@code previous}
     * and never picks an anchor behind the player's view twice in a row.
     */
    public @Nullable WallAnchor pickNextWallAnchor(ServerLevel level, RandomSource random,
                                                   @Nullable WallAnchor previous,
                                                   @Nullable Vec3 playerPos, @Nullable Vec3 playerLook,
                                                   boolean lastWasBehindPlayer) {
        double minSq = ApeRules.LEDGE_MIN_HOP_DIST * ApeRules.LEDGE_MIN_HOP_DIST;
        List<WallAnchor> primary = new ArrayList<>();
        List<WallAnchor> fallback = new ArrayList<>();
        for (WallAnchor anchor : wallAnchors()) {
            if (!isAnchorRockValid(level, anchor)) continue;
            if (previous != null) {
                if (anchor.index() == previous.index()) continue;
                if (anchor.perchPos().distanceToSqr(previous.perchPos()) < minSq) {
                    fallback.add(anchor);
                    continue;
                }
            }
            boolean behind = playerPos != null && playerLook != null
                    && isBehindPlayerView(anchor.perchPos(), playerPos, playerLook);
            if (lastWasBehindPlayer && behind) {
                fallback.add(anchor);
                continue;
            }
            primary.add(anchor);
        }
        List<WallAnchor> pool = !primary.isEmpty() ? primary : fallback;
        if (pool.isEmpty()) return null;
        return pool.get(random.nextInt(pool.size()));
    }

    /**
     * Positional rock-grip sound, falling stone dust & small debris shower, and a brief restoring
     * scuff decal at {@code anchor} so players track Houzhan by ear and dust (no marker/glow).
     */
    public void applyWallScuff(ServerLevel level, WallAnchor anchor) {
        Vec3 p = anchor.perchPos();
        RandomSource r = level.getRandom();
        // Heavy positional rock-grip sound right at the wall anchor.
        level.playSound(null, p.x, p.y + 1.5, p.z,
                ModSounds.HOUZHAN_LEDGE_GRIP.get(), SoundSource.HOSTILE, 1.65F, 0.85F + r.nextFloat() * 0.25F);
        level.playSound(null, p.x, p.y + 1.5, p.z,
                SoundEvents.STONE_HIT, SoundSource.HOSTILE, 1.3F, 0.55F + r.nextFloat() * 0.15F);

        // Burst of rock dust and a falling curtain of loose gravel/debris beneath the anchor.
        BlockParticleOption stoneDust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        BlockParticleOption tuffDust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
        level.sendParticles(stoneDust, p.x, p.y + 1.4, p.z, 22, 0.65, 0.75, 0.65, 0.14);
        level.sendParticles(tuffDust, p.x, p.y + 0.4, p.z, 16, 0.55, 1.4, 0.55, 0.08);
        level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.0, p.z, 6, 0.45, 0.4, 0.45, 0.02);

        // Brief non-griefing scuff decal on the anchor rock block that restores itself automatically.
        long restoreAt = level.getGameTime() + ApeRules.LEDGE_SCUFF_DURATION_TICKS;
        BlockPos rp = anchor.rockPos();
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos target = rp.above(dy);
            if (!level.isLoaded(target)) continue;
            BlockState state = level.getBlockState(target);
            if (isCrackableStone(state)) {
                BlockPos imm = target.immutable();
                BlockState orig = crackedFloor.containsKey(imm) ? crackedFloor.get(imm).original() : state;
                level.setBlock(imm, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 3);
                crackedFloor.put(imm, new DecayingBlock(orig, restoreAt));
            }
        }
    }

    /** Light trickle of falling gravel beneath a wall anchor while Houzhan clings there. */
    public static void emitClingDustTrickle(ServerLevel level, WallAnchor anchor) {
        Vec3 p = anchor.perchPos();
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
        level.sendParticles(dust, p.x, p.y - 0.5, p.z, 5, 0.4, 0.8, 0.4, 0.05);
    }

    /** Temporary cracked-stone decals along a felled-staff line strike (never breaks blocks). */
    public void applyLineCracks(ServerLevel level, Vec3 start, Vec3 dir, double length) {
        long restoreAt = level.getGameTime() + ApeRules.FLOOR_CRACK_DURATION_TICKS;
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
        int steps = Math.max(4, (int) Math.ceil(length));
        for (int i = 1; i <= steps; i++) {
            double dist = (i / (double) steps) * length;
            double px = start.x + dir.x * dist;
            double pz = start.z + dir.z * dist;
            level.sendParticles(dust, px, start.y + 0.25, pz, 6, 0.35, 0.15, 0.35, 0.12);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, start.y + 0.15, pz, 1, 0.15, 0.05, 0.15, 0.02);
            BlockPos floor = BlockPos.containing(px, start.y - 0.5, pz);
            if (!level.isLoaded(floor)) continue;
            BlockState state = level.getBlockState(floor);
            if (isCrackableStone(state) && level.getBlockState(floor.above()).isAir()) {
                BlockPos imm = floor.immutable();
                BlockState orig = crackedFloor.containsKey(imm) ? crackedFloor.get(imm).original() : state;
                level.setBlock(imm, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 3);
                crackedFloor.put(imm, new DecayingBlock(orig, restoreAt));
            }
        }
    }

    /**
     * Ticks decaying cracked-floor blocks, visual falling-rock debris cleanup, and knee-height
     * Phase 2 mist across Mistfall Cave.
     */
    public void tick(ServerLevel level) {
        long now = level.getGameTime();

        // 1. Restore expired cracked-floor decals smoothly.
        if (!crackedFloor.isEmpty()) {
            Iterator<Map.Entry<BlockPos, DecayingBlock>> it = crackedFloor.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<BlockPos, DecayingBlock> e = it.next();
                if (now >= e.getValue().restoreTick()) {
                    BlockPos pos = e.getKey();
                    if (level.isLoaded(pos)) {
                        BlockState cur = level.getBlockState(pos);
                        if (cur.is(Blocks.CRACKED_STONE_BRICKS) || cur.is(Blocks.COBBLESTONE)) {
                            level.setBlock(pos, e.getValue().original(), 3);
                        }
                    }
                    it.remove();
                }
            }
        }

        // 2. Burst visual falling-rock debris into particles before it can land and clutter the arena.
        if (!fallingDebris.isEmpty()) {
            Iterator<UUID> it = fallingDebris.iterator();
            while (it.hasNext()) {
                Entity raw = level.getEntity(it.next());
                if (!(raw instanceof FallingBlockEntity fb) || !fb.isAlive()) {
                    it.remove();
                    continue;
                }
                if (fb.getY() <= origin.getY() + 1.4 || fb.onGround() || fb.tickCount > 60) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, fb.getBlockState()),
                            fb.getX(), fb.getY(), fb.getZ(), 18, 0.5, 0.3, 0.5, 0.14);
                    level.playSound(null, fb.getX(), fb.getY(), fb.getZ(),
                            SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 0.9F, 0.65F);
                    fb.discard();
                    it.remove();
                }
            }
        }

        // 3. Phase 2 knee-height valley mist flooding the cave floor.
        if (mistFlooded && level.getGameTime() % 4 == 0) {
            RandomSource r = level.getRandom();
            for (int i = 0; i < 14; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double dist = Math.sqrt(r.nextDouble()) * (ApeRules.CAVE_RADIUS - 2.0);
                double px = origin.getX() + 0.5 + Math.cos(a) * dist;
                double pz = origin.getZ() + 0.5 + Math.sin(a) * dist;
                double py = origin.getY() + 0.55 + r.nextDouble() * 0.5;
                level.sendParticles(ParticleTypes.CLOUD, px, py, pz, 1, 0.5, 0.08, 0.5, 0.01);
            }
        }
    }

    /** Leaves temporary cracked-stone decals around a Pillar Slam impact that fade back after a few seconds. */
    public void applySlamCracks(ServerLevel level, BlockPos impactCenter, int radius) {
        long restoreAt = level.getGameTime() + ApeRules.FLOOR_CRACK_DURATION_TICKS;
        RandomSource r = level.getRandom();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > radius + 0.4 || d < 1.0) continue;
                if (r.nextFloat() > 0.65F) continue;
                BlockPos p = impactCenter.offset(dx, -1, dz);
                // Keep cracks confined to the arena floor so nothing outside is ever modified.
                if (p.distSqr(origin) > (ApeRules.CAVE_RADIUS + 8) * (ApeRules.CAVE_RADIUS + 8)) continue;
                BlockState state = level.getBlockState(p);
                if (isCrackableStone(state) && level.getBlockState(p.above()).isAir()) {
                    BlockPos imm = p.immutable();
                    BlockState orig = crackedFloor.containsKey(imm) ? crackedFloor.get(imm).original() : state;
                    BlockState decal = d < radius * 0.6 ? Blocks.COBBLESTONE.defaultBlockState()
                            : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                    level.setBlock(imm, decal, 3);
                    crackedFloor.put(imm, new DecayingBlock(orig, restoreAt));
                }
            }
        }
    }

    private static boolean isCrackableStone(BlockState state) {
        return state.is(Blocks.STONE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.DEEPSLATE_BRICKS)
                || state.is(Blocks.POLISHED_ANDESITE)
                || state.is(Blocks.ANDESITE);
    }

    /** Expanding shockwave ring of stone dust and mist for Pillar Slam. */
    public static void emitShockwaveRing(ServerLevel level, Vec3 center, double radius) {
        int points = 36;
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
        for (int i = 0; i < points; i++) {
            double a = (i / (double) points) * Math.PI * 2.0;
            double px = center.x + Math.cos(a) * radius;
            double pz = center.z + Math.sin(a) * radius;
            level.sendParticles(dust, px, center.y + 0.25, pz, 4, 0.25, 0.15, 0.25, 0.12);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, center.y + 0.2, pz, 1, 0.1, 0.05, 0.1, 0.03);
        }
    }

    /** Rock dust puff + audible crunch where Houzhan pushes off or lands from a leap (§22i). */
    public static void emitLeapDust(ServerLevel level, Vec3 pos) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        level.sendParticles(dust, pos.x, pos.y + 0.3, pos.z, 26, 1.0, 0.35, 1.0, 0.15);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.4, pos.z, 10, 0.9, 0.2, 0.9, 0.05);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.2F, 0.65F);
    }

    /** Phase 1 -> 2 transition: overhead banded rockfall (non-griefing visual falling blocks) + mist surge. */
    public void spawnPhaseTwoRockfall(ServerLevel level) {
        mistFlooded = true;
        RandomSource r = level.getRandom();
        BlockState[] bands = {
                Blocks.TUFF.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(),
                Blocks.STONE.defaultBlockState(),
                Blocks.COBBLESTONE.defaultBlockState()
        };
        for (int i = 0; i < 12; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double dist = 4.0 + r.nextDouble() * (ApeRules.CAVE_RADIUS - 6.0);
            double fx = origin.getX() + 0.5 + Math.cos(a) * dist;
            double fz = origin.getZ() + 0.5 + Math.sin(a) * dist;
            double fy = origin.getY() + 13.0 + r.nextDouble() * 6.0;
            BlockState rock = bands[r.nextInt(bands.length)];
            FallingBlockEntity fb = FallingBlockEntity.fall(level, BlockPos.containing(fx, fy, fz), rock);
            fb.dropItem = false;
            fb.disableDrop();
            fb.setDeltaMovement((r.nextDouble() - 0.5) * 0.12, -0.15, (r.nextDouble() - 0.5) * 0.12);
            fallingDebris.add(fb.getUUID());
        }
    }

    /** Death beat: sweeps the valley mist upward and out through the cave mouth so daylight returns. */
    public void emitMistClearing(ServerLevel level) {
        mistFlooded = false;
        RandomSource r = level.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double dist = r.nextDouble() * (ApeRules.CAVE_RADIUS - 2.0);
            double px = origin.getX() + 0.5 + Math.cos(a) * dist;
            double pz = origin.getZ() + 0.5 + Math.sin(a) * dist;
            level.sendParticles(ParticleTypes.CLOUD, px, origin.getY() + 1.0 + r.nextDouble() * 4.0, pz,
                    2, 0.6, 0.8, 0.6, 0.08);
        }
    }

    /** Spawns the Mist Macaque troop perched around Mistfall Cave before the fight begins. */
    public void spawnMacaqueTroop(ServerLevel level) {
        clearMacaqueTroop(level);
        RandomSource r = level.getRandom();
        for (int i = 0; i < ApeRules.CAVE_MACAQUE_COUNT; i++) {
            MistMacaqueEntity macaque = ModEntities.MIST_MACAQUE.get().create(level);
            if (macaque == null) continue;
            double angle = (i / (double) ApeRules.CAVE_MACAQUE_COUNT) * Math.PI * 2.0;
            double dist = 7.0 + r.nextDouble() * 6.0;
            double mx = origin.getX() + 0.5 + Math.cos(angle) * dist;
            double mz = origin.getZ() + 0.5 + Math.sin(angle) * dist;
            macaque.moveTo(mx, origin.getY() + 1.0, mz, (float) (r.nextDouble() * 360.0), 0.0F);
            level.addFreshEntity(macaque);
            caveMacaques.add(macaque.getUUID());
        }
    }

    /** Entrance beat: macaques screech and leap outward toward the cave walls and pillars. */
    public void scatterMacaquesUpWalls(ServerLevel level) {
        for (UUID id : caveMacaques) {
            Entity raw = level.getEntity(id);
            if (!(raw instanceof MistMacaqueEntity m) || !m.isAlive()) continue;
            Vec3 away = m.position().subtract(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
            Vec3 horiz = new Vec3(away.x, 0.0, away.z);
            Vec3 dir = horiz.lengthSqr() > 0.01 ? horiz.normalize() : new Vec3(1.0, 0.0, 0.0);
            m.setDeltaMovement(dir.x * 0.85, 0.65, dir.z * 0.85);
            m.hasImpulse = true;
            level.playSound(null, m.getX(), m.getY(), m.getZ(),
                    SoundEvents.BAT_AMBIENT, SoundSource.HOSTILE, 0.9F, 1.45F);
            level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + 0.4, m.getZ(), 6, 0.25, 0.2, 0.25, 0.04);
        }
    }

    public void clearMacaqueTroop(ServerLevel level) {
        for (UUID id : caveMacaques) {
            Entity raw = level.getEntity(id);
            if (raw != null && raw.isAlive()) {
                raw.discard();
            }
        }
        caveMacaques.clear();
    }

    /** Immediately restores every cracked floor decal, clears visual debris, clears mist, and respawns macaques. */
    public void resetArena(ServerLevel level, boolean respawnMacaques) {
        mistFlooded = false;
        for (Map.Entry<BlockPos, DecayingBlock> e : crackedFloor.entrySet()) {
            if (level.isLoaded(e.getKey())) {
                level.setBlock(e.getKey(), e.getValue().original(), 3);
            }
        }
        crackedFloor.clear();
        for (UUID id : fallingDebris) {
            Entity raw = level.getEntity(id);
            if (raw != null && raw.isAlive()) raw.discard();
        }
        fallingDebris.clear();
        if (respawnMacaques) {
            spawnMacaqueTroop(level);
        }
    }

    /**
     * Builds the full Mistfall Cave arena (~40 across, 24 high), leap pillars, stacked stone throne,
     * mist-plum trees, falling water curtain, mist seal markers, Lair Heart, and static Pillar Way
     * bridge to a neighbouring pillar top (used by {@code /pz lair mistfall}).
     */
    public static BlockPos buildMistfallCave(ServerLevel level, BlockPos center) {
        int r = ApeRules.CAVE_RADIUS;
        int h = ApeRules.CAVE_HEIGHT;
        int flags = 3;

        // 1. Hollow domed cavern shell + banded Sky Pillar exterior (stone / tuff / calcite).
        for (int dx = -r - 3; dx <= r + 3; dx++) {
            for (int dz = -r - 3; dz <= r + 3; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > r + 3.2) continue;
                for (int dy = -2; dy <= h + 3; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    // Cave mouth opening on the north (-Z) side: 14 blocks wide, 14 blocks tall.
                    boolean inMouth = dz < -(r - 4) && Math.abs(dx) <= 7 && dy >= 0 && dy <= 14;
                    double domeNorm = (dx * dx + dz * dz) / (double) (r * r)
                            + Math.max(0, dy - 6) * Math.max(0, dy - 6) / (double) ((h - 6) * (h - 6));
                    if (dy < 0) {
                        if (dist <= r + 2.5) {
                            level.setBlock(p, bandedStone(center.getY() + dy), flags);
                        }
                    } else if (inMouth) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                    } else if (domeNorm <= 1.0) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                    } else if (domeNorm <= 1.38 && dy <= h + 2) {
                        level.setBlock(p, bandedStone(center.getY() + dy), flags);
                    }
                }
            }
        }

        // 2. Banded leap pillars inside the cave.
        for (int[] off : PILLAR_OFFSETS) {
            int px = off[0], py = off[1], pz = off[2];
            for (int dy = 0; dy < py; dy++) {
                for (int ix = -1; ix <= 1; ix++) {
                    for (int iz = -1; iz <= 1; iz++) {
                        if (Math.abs(ix) == 1 && Math.abs(iz) == 1 && dy > 1 && dy < py - 1) continue;
                        level.setBlock(center.offset(px + ix, dy, pz + iz), bandedStone(center.getY() + dy), flags);
                    }
                }
            }
            // Flat mossy stone cap for Houzhan to land on cleanly.
            for (int ix = -2; ix <= 2; ix++) {
                for (int iz = -2; iz <= 2; iz++) {
                    if (Math.abs(ix) == 2 && Math.abs(iz) == 2) continue;
                    level.setBlock(center.offset(px + ix, py - 1, pz + iz),
                            (ix == 0 && iz == 0) ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), flags);
                }
            }
        }

        // 3. Stacked pillar-stone throne on a rear raised dais (+Z).
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = THRONE_OFFSET_Z - 3; dz <= THRONE_OFFSET_Z + 3; dz++) {
                level.setBlock(center.offset(dx, 0, dz), Blocks.POLISHED_ANDESITE.defaultBlockState(), flags);
                if (Math.abs(dx) <= 3 && dz >= THRONE_OFFSET_Z - 2) {
                    level.setBlock(center.offset(dx, 1, dz), Blocks.TUFF_BRICKS.defaultBlockState(), flags);
                }
            }
        }
        // Throne backrest + armrests.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 2; dy <= 7; dy++) {
                if (Math.abs(dx) == 2 && dy > 6) continue;
                level.setBlock(center.offset(dx, dy, THRONE_OFFSET_Z + 2), bandedStone(center.getY() + dy), flags);
            }
        }
        for (int dy = 2; dy <= 4; dy++) {
            level.setBlock(center.offset(-2, dy, THRONE_OFFSET_Z + 1), Blocks.CALCITE.defaultBlockState(), flags);
            level.setBlock(center.offset(2, dy, THRONE_OFFSET_Z + 1), Blocks.CALCITE.defaultBlockState(), flags);
        }

        // 4. Mist-plum trees flanking the cave interior.
        placeMistPlumTree(level, center.offset(-14, 0, 12), flags);
        placeMistPlumTree(level, center.offset(14, 0, 12), flags);
        placeMistPlumTree(level, center.offset(-14, 0, -11), flags);
        placeMistPlumTree(level, center.offset(14, 0, -11), flags);

        // 5. Falling water curtain just outside the cave mouth + LairSealMarker mist wall inside the mouth.
        for (int dx = -7; dx <= 7; dx++) {
            if (Math.abs(dx) >= 4) {
                level.setBlock(center.offset(dx, 14, MOUTH_OFFSET_Z - 1), Blocks.WATER.defaultBlockState(), flags);
            }
        }
        List<BlockPos> seals = new ArrayList<>();
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = 0; dy <= 14; dy++) {
                BlockPos sp = center.offset(dx, dy, MOUTH_OFFSET_Z + 1);
                level.setBlock(sp, ModBlocks.LAIR_SEAL_MARKER.get().defaultBlockState()
                        .setValue(LairSealMarkerBlock.SEALED, false), flags);
                seals.add(sp.immutable());
            }
        }

        // 6. The Pillar Way: a rope bridge from the cave mouth to a neighbouring pillar top (for <20% stretch phase).
        // TODO(bridge-cut): Houzhan cutting the ropes (§22).
        int bridgeStart = MOUTH_OFFSET_Z - 1;
        int bridgeEnd = OUTER_PILLAR_OFFSET_Z + 7;
        for (int z = bridgeEnd; z <= bridgeStart; z++) {
            pillarWayRow(z, bridgeEnd, bridgeStart, center.getY(), (dx, dy, dz, state) -> level.setBlock(center.offset(dx, dy, dz), state, flags));
        }
        // Neighbouring pillar top platform.
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                if (dx * dx + dz * dz > 86) continue;
                for (int dy = -6; dy <= -1; dy++) {
                    level.setBlock(center.offset(dx, dy, OUTER_PILLAR_OFFSET_Z + dz),
                            dy == -1 ? Blocks.MOSS_BLOCK.defaultBlockState() : bandedStone(center.getY() + dy), flags);
                }
                for (int dy = 0; dy <= 10; dy++) {
                    level.setBlock(center.offset(dx, dy, OUTER_PILLAR_OFFSET_Z + dz), Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }

        // 7. Lair heart buried directly under the cave floor center, configured for Houzhan (B-rank).
        BlockPos heartPos = center.below();
        level.setBlock(heartPos, ModBlocks.LAIR_HEART.get().defaultBlockState(), flags);
        if (level.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
            heart.configure(ProjectZero.id("houzhan"), GateRank.B, ApeRules.CAVE_RADIUS + 4.0, seals);
        }
        return heartPos;
    }

    /** Takes one block of the Pillar Way, at offsets from the arena centre. */
    @FunctionalInterface
    public interface BridgeSink {
        void set(int dx, int dy, int z, BlockState state);
    }

    /** One row across the Pillar Way: boards, rope rails (a stake every second row), and the posts the ropes tie to. */
    public static void pillarWayRow(int z, int bridgeEnd, int bridgeStart, int seed, BridgeSink out) {
        int sagHalf = bridgeSagHalf((z - bridgeEnd) / (float) Math.max(1, bridgeStart - bridgeEnd));
        boolean half = (sagHalf & 1) == 1;
        int row = -1 + Math.floorDiv(sagHalf, 2) + (sagHalf & 1);
        int rail = half ? row : row + 1;
        BlockState board = ModNature.BRIDGE_BOARD.get().defaultBlockState()
                .setValue(BridgeBoardBlock.AXIS, net.minecraft.core.Direction.Axis.Z)
                .setValue(BridgeBoardBlock.TOP, !half)
                .setValue(BridgeBoardBlock.TONE, Math.floorMod(Mth.murmurHash3Mixer(z * 31 + seed), 7) * 4 / 7);
        // The neighbouring pillar's rim ends two rows in; its posts stand just past it.
        boolean posts = z == bridgeStart || z == bridgeEnd + 3;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 6; dy++) out.set(dx, row + 1 + dy, z, Blocks.AIR.defaultBlockState());
            boolean edge = Math.abs(dx) == 2;
            if (!edge || !half || posts) out.set(dx, row, z, board);
            if (!edge) continue;
            if (posts) {
                for (int dy = 0; dy <= 2; dy++) out.set(dx, row + dy, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            } else if (z > bridgeEnd + 3) {
                out.set(dx, rail, z, ModNature.ROPE_RAIL.get().defaultBlockState()
                        .setValue(RopeRailBlock.AXIS, net.minecraft.core.Direction.Axis.Z)
                        .setValue(RopeRailBlock.POST, Math.floorMod(z - bridgeStart, 2) == 1 || z == bridgeEnd + 4));
            }
        }
    }

    /** Sag of the Pillar Way deck in half blocks (0 or below); odd rows are half a block down, so it is walked without jumping. */
    public static int bridgeSagHalf(float t) {
        return -Math.round(Mth.sin(t * Mth.PI) * 3.2F);
    }

    public static BlockState bandedStone(int y) {
        int band = Math.floorMod(y, 7);
        if (band == 0) return Blocks.CALCITE.defaultBlockState();
        if (band == 2 || band == 3) return Blocks.TUFF.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    public static void placeMistPlumTree(ServerLevel level, BlockPos base, int flags) {
        for (int dy = 0; dy <= 5; dy++) {
            level.setBlock(base.above(dy), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), flags);
        }
        BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 4; dy <= 6; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 5) <= 3) {
                        BlockPos p = base.offset(dx, dy, dz);
                        if (level.getBlockState(p).isAir()) {
                            level.setBlock(p, leaves, flags);
                        }
                    }
                }
            }
        }
        // Glowing mist-plums hanging under the canopy.
        level.setBlock(base.offset(1, 3, 0), Blocks.SHROOMLIGHT.defaultBlockState(), flags);
        level.setBlock(base.offset(-1, 3, 1), Blocks.SHROOMLIGHT.defaultBlockState(), flags);
    }
}
