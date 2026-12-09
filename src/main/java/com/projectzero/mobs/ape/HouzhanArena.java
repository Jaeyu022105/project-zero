package com.projectzero.mobs.ape;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.lairs.LairSealMarkerBlock;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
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

        // 6. Static Pillar Way bridge from the cave mouth to a neighbouring pillar top (for <20% stretch phase).
        // TODO(physics-bridge): upgrade this static bridge deck to the §15 swaying physics bridge & bridge-cut event.
        int bridgeStart = MOUTH_OFFSET_Z - 1;
        int bridgeEnd = OUTER_PILLAR_OFFSET_Z + 7;
        int span = Math.max(1, bridgeStart - bridgeEnd);
        for (int z = bridgeEnd; z <= bridgeStart; z++) {
            float t = (z - bridgeEnd) / (float) span;
            int sag = -Math.round(Mth.sin(t * Mth.PI) * 1.6F);
            for (int dx = -2; dx <= 2; dx++) {
                BlockState deck = Math.abs(dx) == 2 ? Blocks.OAK_SLAB.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
                level.setBlock(center.offset(dx, -1 + sag, z), deck, flags);
                for (int dy = 0; dy <= 6; dy++) {
                    level.setBlock(center.offset(dx, dy + sag, z), Blocks.AIR.defaultBlockState(), flags);
                }
            }
            if (Math.floorMod(z, 3) == 0) {
                level.setBlock(center.offset(-2, sag, z), Blocks.OAK_FENCE.defaultBlockState(), flags);
                level.setBlock(center.offset(2, sag, z), Blocks.OAK_FENCE.defaultBlockState(), flags);
            }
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
