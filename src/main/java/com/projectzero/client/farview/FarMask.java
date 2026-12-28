package com.projectzero.client.farview;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Which chunks round the player the game itself is drawing: far land is left out there (§43). */
final class FarMask {
    private FarMask() {}

    static final int SIZE = 128;
    private static @Nullable DynamicTexture texture;
    private static boolean[] ready = new boolean[SIZE * SIZE];
    private static boolean[] hidden = new boolean[SIZE * SIZE];
    /** Chunk of the mask's corner. */
    static int x0, z0;

    static void update(ClientLevel level, Vec3 cam) {
        LevelRenderer r = Minecraft.getInstance().levelRenderer;
        x0 = (Mth.floor(cam.x) >> 4) - SIZE / 2;
        z0 = (Mth.floor(cam.z) >> 4) - SIZE / 2;
        int reach = Math.min(SIZE / 2 - 1, Minecraft.getInstance().options.getEffectiveRenderDistance() + 1);
        java.util.Arrays.fill(ready, false);
        for (int z = SIZE / 2 - reach; z <= SIZE / 2 + reach; z++) {
            for (int x = SIZE / 2 - reach; x <= SIZE / 2 + reach; x++) ready[z * SIZE + x] = drawn(level, r, x0 + x, z0 + z);
        }
        if (texture == null) {
            texture = new DynamicTexture(SIZE, SIZE, false);
            texture.setFilter(false, false);
        }
        NativeImage img = texture.getPixels();
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                // one ring of overlap, so that no gap opens where the two meet
                boolean in = x > 0 && z > 0 && x < SIZE - 1 && z < SIZE - 1;
                for (int k = 0; in && k < 9; k++) in = ready[(z + k / 3 - 1) * SIZE + x + k % 3 - 1];
                hidden[z * SIZE + x] = in;
                img.setPixelRGBA(x, z, in ? -1 : 0);
            }
        }
        texture.upload();
    }

    private static boolean drawn(ClientLevel level, LevelRenderer r, int cx, int cz) {
        if (!(level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk c)) return false;
        int top = Integer.MIN_VALUE;
        for (int i = 0; i < 5; i++) {
            int x = i == 4 ? 8 : (i & 1) * 15, z = i == 4 ? 8 : (i >> 1) * 15;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(cx * 16 + x, c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), cz * 16 + z);
            top = Math.max(top, p.getY());
            if (!r.isSectionCompiled(p)) return false;
            // through water the bed shows: until that is there too, the far land's own water has to close it
            if (i % 4 != 0 || c.getFluidState(p).isEmpty()) continue;
            for (int n = 0; n < 48 && !c.getFluidState(p).isEmpty(); n++) p.move(0, -1, 0);
            if (!r.isSectionCompiled(p)) return false;
        }
        // and all that stands over them: a narrow bridge or a tower runs between those five places, often a section higher.
        // Not what lies lower: the game never draws the inside of a hill, and the far land would stay there for good
        for (int n = Math.max(0, c.getSectionIndex(top)); n < c.getSectionsCount(); n++) {
            if (!c.getSection(n).hasOnlyAir() && !r.isSectionCompiled(new BlockPos(cx * 16 + 8, SectionPos.sectionToBlockCoord(c.getSectionYFromSectionIndex(n)) + 8, cz * 16 + 8))) return false;
        }
        return true;
    }

    static int texture() { return texture == null ? 0 : texture.getId(); }

    /** The whole square is drawn by the game. */
    static boolean hides(double x, double z, int span) {
        if (span > 512) return false;
        int cx = (Mth.floor(x) >> 4) - x0, cz = (Mth.floor(z) >> 4) - z0, n = span >> 4;
        if (cx < 0 || cz < 0 || cx + n > SIZE || cz + n > SIZE) return false;
        for (int j = cz; j < cz + n; j++) for (int i = cx; i < cx + n; i++) if (!hidden[j * SIZE + i]) return false;
        return true;
    }

    /** None of the square, nor of the {@code over} blocks round it, is drawn by the game. */
    static boolean clearOf(double x, double z, int span, int over) {
        int ax = Math.max(0, (Mth.floor(x - over) >> 4) - x0), az = Math.max(0, (Mth.floor(z - over) >> 4) - z0);
        int bx = Math.min(SIZE - 1, (Mth.floor(x + span + over) >> 4) - x0), bz = Math.min(SIZE - 1, (Mth.floor(z + span + over) >> 4) - z0);
        for (int j = az; j <= bz; j++) for (int i = ax; i <= bx; i++) if (hidden[j * SIZE + i]) return false;
        return true;
    }

    static void clear() {
        java.util.Arrays.fill(hidden, false);
        java.util.Arrays.fill(ready, false);
    }
}
