package com.projectzero.worldgen.landmark;

import com.projectzero.gates.hidden.HiddenDungeonRules;
import com.projectzero.gates.hidden.HiddenSealBlockEntity;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Draws a {@link LandmarkTemplate} chunk by chunk (only inside the box it is given, per AGENTS.md's worldgen rule).
 * Per column of the footprint: clear whatever nature grew above the build, place the cells (solid blocks first,
 * then the blocks that hang on or stand on something), and carry pier columns down to the ground. Around the
 * footprint, the ground is eased toward the build's base so it sits in the land instead of on a plinth.
 */
public class LandmarkPiece extends StructurePiece {
    static final int CLEAR_ABOVE = 64;   // ground and nature removed up to this far above the build's top
    private static final int PIER_DEPTH = 48;    // deepest a pier is carried down to find ground

    private final String templateId;
    private final BlockPos origin;
    private final Rotation rot;
    private final int blend;

    public LandmarkPiece(String templateId, BlockPos origin, Rotation rot, int blend) {
        super(ModStructures.LANDMARK_PIECE.get(), 0, box(templateId, origin, rot, blend));
        this.templateId = templateId;
        this.origin = origin;
        this.rot = rot;
        this.blend = blend;
    }

    public LandmarkPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.LANDMARK_PIECE.get(), tag);
        this.templateId = tag.getString("tpl");
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        this.rot = Rotation.values()[Math.floorMod(tag.getInt("rot"), 4)];
        this.blend = tag.getInt("blend");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("tpl", templateId);
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
        tag.putInt("rot", rot.ordinal());
        tag.putInt("blend", blend);
    }

    // ------------------------------------------------------------------ geometry

    /** World x/z offset of a template-local x/z under a rotation (clockwise like a blockstate rotation). */
    static int[] rotate(Rotation rot, int lx, int lz) {
        return switch (rot) {
            case CLOCKWISE_90 -> new int[]{-lz, lx};
            case CLOCKWISE_180 -> new int[]{-lx, -lz};
            case COUNTERCLOCKWISE_90 -> new int[]{lz, -lx};
            default -> new int[]{lx, lz};
        };
    }

    /** Template-local x/z of a world offset from the origin (inverse of {@link #rotate}). */
    static int[] unrotate(Rotation rot, int dx, int dz) {
        return switch (rot) {
            case CLOCKWISE_90 -> new int[]{dz, -dx};
            case CLOCKWISE_180 -> new int[]{-dx, -dz};
            case COUNTERCLOCKWISE_90 -> new int[]{-dz, dx};
            default -> new int[]{dx, dz};
        };
    }

    static int[] toWorld(int[] origin, Rotation rot, int lx, int lz) {
        int[] r = rotate(rot, lx, lz);
        return new int[]{origin[0] + r[0], origin[1] + r[1]};
    }

    /** World x/z of template (0, 0) so that the template's middle lands on (cx, cz). */
    static int[] originFor(int cx, int cz, LandmarkTemplate t, Rotation rot) {
        int[] mid = rotate(rot, t.width / 2, t.depth / 2);
        return new int[]{cx - mid[0], cz - mid[1]};
    }

    private static BoundingBox box(String id, BlockPos origin, Rotation rot, int blend) {
        LandmarkTemplate t = LandmarkTemplate.get(id);
        int w = t != null ? t.width : 1, d = t != null ? t.depth : 1;
        int yMin = t != null ? t.yMin : 0, h = t != null ? t.height : 1;
        int[] o = {origin.getX(), origin.getZ()};
        int[] a = toWorld(o, rot, 0, 0), b = toWorld(o, rot, w - 1, d - 1);
        return new BoundingBox(Math.min(a[0], b[0]) - blend, origin.getY() + yMin - PIER_DEPTH, Math.min(a[1], b[1]) - blend,
                Math.max(a[0], b[0]) + blend, origin.getY() + yMin + h + CLEAR_ABOVE, Math.max(a[1], b[1]) + blend);
    }

    // ------------------------------------------------------------------ building

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        LandmarkTemplate t = LandmarkTemplate.get(templateId);
        if (t == null) return;
        int x0 = Math.max(box.minX(), boundingBox.minX()), x1 = Math.min(box.maxX(), boundingBox.maxX());
        int z0 = Math.max(box.minZ(), boundingBox.minZ()), z1 = Math.min(box.maxZ(), boundingBox.maxZ());
        if (x0 > x1 || z0 > z1) return;
        int baseY = origin.getY();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        // Pass 0: clear + solid blocks + piers; ground easing outside the footprint.
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int[] l = unrotate(rot, x - origin.getX(), z - origin.getZ());
            int lx = l[0], lz = l[1];
            int dist = t.blendDistance(lx, lz);
            if (dist < 0) continue;
            if (dist == 0) {
                int top = t.columnTop(lx, lz);
                // up to the surface, so a crag the site sampling stepped over is cut away too (never past the box)
                int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                for (int y = baseY + top + 1; y <= Math.min(surf, baseY + t.yMin + t.height + CLEAR_ABOVE) && y <= box.maxY(); y++) {
                    p.set(x, y, z);
                    BlockState cur = level.getBlockState(p);
                    if (!cur.isAir() && !cur.is(Blocks.BEDROCK)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
                for (int ly = t.columnBottom(lx, lz); ly <= top; ly++) {
                    BlockState s = t.state(lx, ly, lz);
                    if (s == null || attached(s)) continue;
                    set(level, box, p.set(x, baseY + ly, z), s.rotate(rot));
                }
                if (t.isPier(lx, lz)) pier(level, box, p, x, baseY + t.yMin, z, t.state(lx, t.yMin, lz));
            } else if (dist <= blend) {
                ease(level, box, p, x, z, baseY - 1, dist);
            }
        }
        // Pass 1: everything that hangs on or stands on something.
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int[] l = unrotate(rot, x - origin.getX(), z - origin.getZ());
            int lx = l[0], lz = l[1];
            if (!t.inFootprint(lx, lz)) continue;
            for (int ly = t.columnBottom(lx, lz); ly <= t.columnTop(lx, lz); ly++) {
                BlockState s = t.state(lx, ly, lz);
                if (s == null || !attached(s)) continue;
                set(level, box, p.set(x, baseY + ly, z), s.rotate(rot));
            }
        }
        // Loot.
        for (LandmarkTemplate.Chest c : t.chests) {
            int[] w = toWorld(new int[]{origin.getX(), origin.getZ()}, rot, c.x(), c.z());
            BlockPos at = new BlockPos(w[0], baseY + c.y(), w[1]);
            if (!box.isInside(at)) continue;
            ResourceLocation id = ResourceLocation.tryParse(c.lootTable());
            if (id != null) {
                RandomizableContainer.setBlockEntityLootTable(level, random, at, ResourceKey.create(Registries.LOOT_TABLE, id));
            }
        }
        for (LandmarkTemplate.Seal s : t.seals) {
            int[] w = toWorld(new int[]{origin.getX(), origin.getZ()}, rot, s.x(), s.z());
            BlockPos at = new BlockPos(w[0], baseY + s.y(), w[1]);
            if (box.isInside(at) && level.getBlockEntity(at) instanceof HiddenSealBlockEntity seal) {
                seal.configure(HiddenDungeonRules.ruinSealRank(random), HiddenDungeonRules.OVERWORLD_SEAL_SHARD_COST, false);
            }
        }
    }

    private static boolean attached(BlockState s) {
        return !s.isAir() && !s.canOcclude() && s.getFluidState().isEmpty();
    }

    private static void set(WorldGenLevel level, BoundingBox box, BlockPos p, BlockState s) {
        if (!box.isInside(p)) return;
        if (level.getBlockState(p).is(Blocks.BEDROCK)) return;
        level.setBlock(p, s, 2);
    }

    /** Carries a pier's lowest block down through air, water, plants and leaves until it meets the ground. */
    private static void pier(WorldGenLevel level, BoundingBox box, BlockPos.MutableBlockPos p, int x, int fromY, int z, BlockState s) {
        if (s == null || s.isAir() || !s.canOcclude()) return;
        for (int y = fromY - 1; y >= fromY - PIER_DEPTH && y >= box.minY(); y--) {
            p.set(x, y, z);
            BlockState cur = level.getBlockState(p);
            boolean open = cur.isAir() || cur.canBeReplaced() || !cur.getFluidState().isEmpty()
                    || cur.is(BlockTags.LEAVES) || cur.is(BlockTags.LOGS);
            if (!open) return;
            level.setBlock(p, s, 2);
        }
    }

    /**
     * Eases one column around the footprint toward the build's ground level: lowers a bump or fills a dip,
     * keeping the column's own top block (grass, snow, sand), fading out with distance.
     */
    private void ease(WorldGenLevel level, BoundingBox box, BlockPos.MutableBlockPos p, int x, int z, int groundY, int dist) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        // Look through plants, leaves and logs for the real ground.
        for (int k = 0; k < 32; k++) {
            p.set(x, top, z);
            BlockState cur = level.getBlockState(p);
            if (!(cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.LEAVES) || cur.is(BlockTags.LOGS))) break;
            top--;
        }
        p.set(x, top, z);
        BlockState surface = level.getBlockState(p);
        if (!surface.getFluidState().isEmpty()) return;   // leave lakes and rivers alone
        double f = dist / (double) (blend + 1);
        f = f * f * (3 - 2 * f);   // smoothstep
        int target = (int) Math.round(groundY + (top - groundY) * f);
        if (Math.abs(target - top) > 12) target = top + Integer.signum(target - top) * 12;
        if (target == top) return;
        BlockState under = surface.is(BlockTags.DIRT) || surface.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState()
                : surface.is(BlockTags.SAND) ? surface : surface.is(Blocks.SNOW_BLOCK) ? Blocks.DIRT.defaultBlockState()
                : surface;
        if (target < top) {
            for (int y = top; y > target; y--) {
                p.set(x, y, z);
                if (box.isInside(p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            // Anything standing on the old top (grass, flowers) went with it; clear one more for a plant above.
            p.set(x, top + 1, z);
            if (box.isInside(p) && level.getBlockState(p).canBeReplaced()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        } else {
            for (int y = top; y < target; y++) {
                p.set(x, y, z);
                if (box.isInside(p)) level.setBlock(p, under, 2);
            }
        }
        p.set(x, target, z);
        if (box.isInside(p)) level.setBlock(p, surface, 2);
    }
}
