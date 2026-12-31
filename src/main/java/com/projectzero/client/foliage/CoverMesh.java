package com.projectzero.client.foliage;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

/** The ground cover of one 16-block section: what the ground is like there, and the mesh made from it (§48). */
final class CoverMesh implements AutoCloseable {

    /** The ground as it was looked at, on the drawing thread. The mesh is made from this beside it. */
    static final class Ground {
        final int x, y, z;
        int count;
        long mark = 1469598103934665603L;
        short[] cell = new short[64];
        int[] color = new int[64], light = new int[64];
        float[] room = new float[64];
        GroundCover[] cover = new GroundCover[64];

        Ground(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private void add(int at, int color, int light, float room, GroundCover cover) {
            if (count == cell.length) {
                int n = count * 2;
                cell = java.util.Arrays.copyOf(cell, n);
                this.color = java.util.Arrays.copyOf(this.color, n);
                this.light = java.util.Arrays.copyOf(this.light, n);
                this.room = java.util.Arrays.copyOf(this.room, n);
                this.cover = java.util.Arrays.copyOf(this.cover, n);
            }
            cell[count] = (short) at;
            this.color[count] = color;
            this.light[count] = light;
            this.room[count] = room;
            this.cover[count++] = cover;
            for (int v : new int[]{at, color, light, (int) (room * 8)}) mark = (mark ^ v) * 1099511628211L;
        }
    }

    private static boolean soil(BlockState s) {
        Block b = s.getBlock();
        return b == Blocks.GRASS_BLOCK && !s.getValue(BlockStateProperties.SNOWY) || b == Blocks.MOSS_BLOCK || b == Blocks.PODZOL && !s.getValue(BlockStateProperties.SNOWY);
    }

    static boolean any(LevelChunkSection section) {
        return !section.hasOnlyAir() && section.maybeHas(CoverMesh::soil);
    }

    static Ground look(ClientLevel level, LevelChunkSection section, int sx, int sy, int sz) {
        Ground g = new Ground(sx << 4, sy << 4, sz << 4);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState s = section.getBlockState(x, y, z);
                    if (!soil(s)) continue;
                    p.set(g.x + x, g.y + y + 1, g.z + z);
                    BlockState over = y < 15 ? section.getBlockState(x, y + 1, z) : level.getBlockState(p);
                    if (!over.isAir() && !(over.getBlock() instanceof BushBlock && over.getFluidState().isEmpty())) continue;
                    int light = LevelRenderer.getLightColor(level, p), color = BiomeColors.getAverageGrassColor(level, p);
                    // beside walls and trunks it grows lower
                    float room = 1F;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        p.set(g.x + x + d.getStepX(), g.y + y + 1, g.z + z + d.getStepZ());
                        BlockState side = level.getBlockState(p);
                        if (!side.isAir() && !side.is(BlockTags.LEAVES) && side.isSolidRender(level, p)) room = 0.62F;
                    }
                    p.set(g.x + x, g.y + y + 1, g.z + z);
                    GroundCover cover = s.is(Blocks.MOSS_BLOCK) ? GroundCover.MOSS : s.is(Blocks.PODZOL) ? GroundCover.PODZOL : GroundCover.of(level.getBiome(p));
                    g.add(x | z << 4 | y << 8, color, light, room, cover);
                }
            }
        }
        return g;
    }

    // ------------------------------------------------------------------ the mesh

    /** A mesh that waits to go to the graphics card. {@code ends[i]}: how many of its indices the first i + 1 layers take. */
    record Built(@Nullable MeshData data, ByteBufferBuilder bytes, int[] ends) {}

    static Built build(Ground g, int layers) {
        ByteBufferBuilder bytes = new ByteBufferBuilder(Math.max(4096, g.count * layers * 8 * 32));
        BufferBuilder buf = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        int[] ends = new int[layers];
        Pen pen = new Pen(buf);
        for (int layer = 0; layer < layers; layer++) {
            // alpha: the first layers are drawn as far as there is any, the last only close by
            pen.alpha = layers == 1 ? 1F : 1F - layer / (layers - 1F);
            for (int i = 0; i < g.count; i++) plant(pen, g, i, layer, layers);
            ends[layer] = pen.quads * 6;
        }
        return new Built(buf.build(), bytes, ends);
    }

    private static void plant(Pen pen, Ground g, int i, int layer, int layers) {
        int c = g.cell[i], lx = c & 15, lz = c >> 4 & 15, ly = (c >> 8 & 15) + 1;
        int wx = g.x + lx, wz = g.z + lz;
        GroundCover cover = g.cover[i];
        Random r = pen.random;
        r.setSeed(GroundCover.hash(wx, wz, 91 + layer * 17 + ly * 131) * 0x9E3779B97F4A7C15L);
        r.nextInt();
        pen.light = g.light[i];
        float room = g.room[i];

        if (layer == 0 && cover.litter() >= 0 && r.nextFloat() < 0.42F && GroundCover.noise(wx, wz, 7, 40) > 0.42F) {
            pen.color(0xFFFFFF, 0.95F);
            pen.flat(lx + r.nextFloat(), ly + 0.012F + r.nextFloat() * 0.02F, lz + r.nextFloat(), r.nextFloat() * Mth.TWO_PI, cover.litter());
        }
        // what grows in drifts stands in the first two layers, so it is seen from afar
        if (layer < 2) {
            for (GroundCover.Patch p : cover.patches()) {
                float n = GroundCover.noise(wx, wz, 9, 50 + p.salt());
                if (n < p.from()) continue;
                if (r.nextFloat() > p.chance() * Math.min(1F, (n - p.from()) * 9F) * (layer == 0 ? 1F : 0.7F)) continue;
                pen.color(g.color[i], 0.88F + r.nextFloat() * 0.24F);
                int picture = p.pictures()[r.nextInt(p.pictures().length)];
                float x = lx + 0.2F + r.nextFloat() * 0.6F, z = lz + 0.2F + r.nextFloat() * 0.6F, turn = r.nextFloat() * Mth.PI;
                float h = p.height() * (0.68F + r.nextFloat() * 0.3F) * room;
                // leaves lean out all round their root, a flower stands as a cross
                boolean leaves = picture >= GroundCover.FERN && picture <= GroundCover.NETTLE;
                int n1 = leaves ? 4 : 2;
                for (int k = 0; k < n1; k++) {
                    float a = turn + k * Mth.PI * 0.5F;
                    pen.stand(x, ly, z, a, 0.31F * p.width(), h, leaves ? 0.40F + r.nextFloat() * 0.25F : 0.06F, picture);
                }
                return;
            }
        }
        float thick = cover.density() * Mth.clamp(0.55F + GroundCover.noise(wx, wz, 13, 41) * 0.9F, 0F, 1.15F);
        if (r.nextFloat() > thick) return;
        // high grass and low grass lie in wide patches, with single tufts of either in the other
        float tall = GroundCover.noise(wx, wz, 17, 42) * 0.65F + GroundCover.noise(wx, wz, 4, 43) * 0.35F;
        float h = cover.height() * room * (0.42F + tall * 0.58F) * (0.78F + r.nextFloat() * 0.44F);   // never so high that a small foe is lost in it
        float dryness = GroundCover.noise(wx, wz, 23, 44) - 0.5F;
        pen.color(g.color[i], 0.90F + r.nextFloat() * 0.22F);
        pen.red *= 1F + dryness * 0.22F;
        pen.blue *= 1F - Math.max(0F, dryness) * 0.4F;
        int picture = cover.grass()[r.nextInt(cover.grass().length)];
        pen.stand(lx + r.nextFloat(), ly, lz + r.nextFloat(), r.nextFloat() * Mth.TWO_PI, 0.27F + r.nextFloat() * 0.13F, h, 0.12F + r.nextFloat() * 0.42F, picture);
    }

    /** Puts pictures into the mesh. */
    private static final class Pen {
        final BufferBuilder buf;
        final Random random = new Random();
        int quads, light;
        float red, green, blue, alpha;

        Pen(BufferBuilder buf) { this.buf = buf; }

        void color(int rgb, float bright) {
            red = (rgb >> 16 & 255) / 255F * bright;
            green = (rgb >> 8 & 255) / 255F * bright;
            blue = (rgb & 255) / 255F * bright;
        }

        /** Stands from (x, y, z), {@code half} blocks to either side along {@code turn}, and leans over sideways to that, ever more. */
        void stand(float x, float y, float z, float turn, float half, float h, float lean, int picture) {
            float ax = Mth.cos(turn) * half, az = Mth.sin(turn) * half, ox = -Mth.sin(turn) * lean * h, oz = Mth.cos(turn) * lean * h;
            float u0 = (picture & 7) / 8F, u1 = u0 + 1 / 8F, v1 = ((picture >> 3) + 1) / 4F, vm = v1 - 0.125F, v0 = v1 - 0.25F;
            float mid = 0.27F, top = (float) Math.sqrt(Math.max(0.2F, 1 - lean * lean)) * h;
            row(x, y, z, ax, az, 0, 0, u0, u1, v1, 0F, x + ox * mid, y + top * 0.5F, z + oz * mid, vm, 0.5F);
            row(x + ox * mid, y + top * 0.5F, z + oz * mid, ax, az, 0, 0, u0, u1, vm, 0.5F, x + ox, y + top, z + oz, v0, 1F);
        }

        private void row(float x, float y, float z, float ax, float az, float a, float b, float u0, float u1, float v, float up,
                         float x2, float y2, float z2, float v2, float up2) {
            corner(x - ax, y, z - az, u0, v, up);
            corner(x + ax, y, z + az, u1, v, up);
            corner(x2 + ax, y2, z2 + az, u1, v2, up2);
            corner(x2 - ax, y2, z2 - az, u0, v2, up2);
            quads++;
        }

        void flat(float x, float y, float z, float turn, int picture) {
            float c = Mth.cos(turn), s = Mth.sin(turn), u0 = (picture & 7) / 8F, u1 = u0 + 1 / 8F, v0 = (picture >> 3) / 4F, v1 = v0 + 0.25F;
            float ax = c * 0.25F, az = s * 0.25F, bx = -s * 0.5F, bz = c * 0.5F;
            corner(x - ax - bx, y, z - az - bz, u0, v1, 0);
            corner(x + ax - bx, y, z + az - bz, u1, v1, 0);
            corner(x + ax + bx, y, z + az + bz, u1, v0, 0);
            corner(x - ax + bx, y, z - az + bz, u0, v0, 0);
            quads++;
        }

        private void corner(float x, float y, float z, float u, float v, float up) {
            buf.addVertex(x, y, z).setColor(Mth.clamp(red, 0, 1), Mth.clamp(green, 0, 1), Mth.clamp(blue, 0, 1), alpha).setUv(u, v).setLight(light).setNormal(0, up, 0);
        }
    }

    // ------------------------------------------------------------------ on the graphics card

    final Ground ground;
    final int[] ends;
    private final @Nullable VertexBuffer buffer;

    CoverMesh(Ground ground, Built built) {
        this.ground = ground;
        this.ends = built.ends();
        if (built.data() == null) {
            buffer = null;
        } else {
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(built.data());
        }
        built.bytes().close();
    }

    boolean empty() { return buffer == null; }

    void draw(int layers) {
        int n = ends[Math.min(layers, ends.length) - 1];
        if (buffer == null || n == 0) return;
        buffer.bind();
        com.mojang.blaze3d.systems.RenderSystem.drawElements(VertexFormat.Mode.QUADS.asGLMode, n,
                com.mojang.blaze3d.systems.RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).type().asGLType);
    }

    @Override
    public void close() { if (buffer != null) buffer.close(); }
}
