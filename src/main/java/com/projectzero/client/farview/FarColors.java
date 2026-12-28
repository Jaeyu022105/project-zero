package com.projectzero.client.farview;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.sea.swell.SeaCover;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What a block looks like from so far off that its texture is one colour: the average of its own pixels, tinted by the
 * biome (§43). The top byte says which of {@link FarPictures} goes with it.
 */
final class FarColors {
    static final int SNOW = 0xF4F9FB;
    private int snow;

    private final Map<Long, Integer> tops = new ConcurrentHashMap<>(), sides = new ConcurrentHashMap<>();
    private final Registry<Biome> biomes;
    private final BlockAndTintGetter light;
    /** The top block of the sea. */
    final int seaY;

    FarColors(BlockAndTintGetter level, Registry<Biome> biomes, int seaY) {
        this.seaY = seaY;
        this.light = level;
        this.biomes = biomes;
    }

    static FarColors of(net.minecraft.client.multiplayer.ClientLevel level) {
        return new FarColors(level, level.registryAccess().registryOrThrow(Registries.BIOME), level.getSeaLevel() - 1);
    }

    int top(int block, int biome) {
        return tops.computeIfAbsent((long) block << 32 | biome, k -> look(block, biome, Direction.UP));
    }

    int side(int block, int biome) {
        return sides.computeIfAbsent((long) block << 32 | biome, k -> look(block, biome, Direction.NORTH));
    }

    int snow() {
        if (snow == 0) snow = SNOW | top(Block.getId(Blocks.SNOW_BLOCK.defaultBlockState()), 0) & 0xFF000000;
        return snow;
    }

    private final byte[] leaves = new byte[1 << 17];

    boolean leaves(int block) {
        if (block < 0 || block >= leaves.length) return false;
        if (leaves[block] == 0) leaves[block] = (byte) (Block.stateById(block).getBlock() instanceof net.minecraft.world.level.block.LeavesBlock ? 1 : 2);
        return leaves[block] == 1;
    }

    boolean vines(int block) {
        var b = Block.stateById(block).getBlock();
        return b instanceof net.minecraft.world.level.block.VineBlock || b instanceof net.minecraft.world.level.block.CaveVines;
    }

    int grass(int biome) {
        return top(Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()), biome);
    }

    /** The open sea, which the game draws as moving waves of its own colour (client/sea/swell). */
    boolean sea(int biome) {
        return biomes.getHolder(biome).map(h -> h.is(SeaCover.SEA)).orElse(false);
    }

    /** That sea's colour over a bed this deep, not yet lit (SeaSheet.colours and swell.fsh). */
    int seaColor(int biome, int depth) {
        Biome b = biomes.byId(biome);
        int c = b == null ? 0x3F76E4 : b.getWaterColor();
        double r = (c >> 16 & 255) / 255.0, g = (c >> 8 & 255) / 255.0, u = (c & 255) / 255.0, murk = 1 - Math.exp(-Math.min(depth, 40) / 9.0);
        // a few steps of depth, so that the open sea stays one large face
        murk = Math.round(murk * 12) / 12.0;
        return rgb(255 * mid(murk, 0.05 + r * 0.40, 0.02 + r * 0.10), 255 * mid(murk, 0.42 + g * 0.68, 0.09 + g * 0.42),
                255 * mid(murk, 0.34 + u * 0.52, 0.12 + u * 0.36));
    }

    private static double mid(double t, double a, double b) { return Math.min(1, a + (b - a) * t); }

    private int look(int id, int biome, Direction face) {
        BlockState s = Block.stateById(id);
        Biome b = biomes.byId(biome);
        try {
            if (s.getBlock() == Blocks.WATER) return water(b);
            return average(s, b, face, id);
        } catch (RuntimeException e) {
            // the textures are being loaded again, or a model that can't be asked: the colour maps show will do
            return 0xFF000000 | s.getMapColor(light, BlockPos.ZERO).col;
        }
    }

    private int water(@Nullable Biome b) {
        int tint = b == null ? 0x3F76E4 : b.getWaterColor();
        // drawn over a dark bed, as the real one is
        TextureAtlasSprite still = Minecraft.getInstance().getModelManager().getAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
                .getSprite(IClientFluidTypeExtensions.of(Fluids.WATER).getStillTexture());
        double[] p = pixels(still);
        return rgb(p[0] * (tint >> 16 & 255) / 255 * 0.86, p[1] * (tint >> 8 & 255) / 255 * 0.88, p[2] * (tint & 255) / 255 * 0.9);
    }

    private int average(BlockState s, @Nullable Biome biome, Direction face, int id) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(s);
        RandomSource r = RandomSource.create(42);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(s, face, r, ModelData.EMPTY, null));
        if (quads.isEmpty()) {
            for (BakedQuad q : model.getQuads(s, null, r, ModelData.EMPTY, null)) if (q.getDirection() == face) quads.add(q);
        }
        double[][] face16 = null;
        for (BakedQuad q : quads) face16 = over(face16, FarPictures.look(q.getSprite()), s, biome, q.isTinted() ? q.getTintIndex() : -1);
        if (face16 == null) face16 = over(null, FarPictures.look(model.getParticleIcon(ModelData.EMPTY)), s, biome, 0);
        double r0 = 0, g0 = 0, b0 = 0, n = 0;
        for (double[] p : face16) {
            r0 += p[0] * p[3];
            g0 += p[1] * p[3];
            b0 += p[2] * p[3];
            n += p[3];
        }
        if (n > 0) {
            r0 /= n;
            g0 /= n;
            b0 /= n;
        }
        // the holes between leaves show the dark inside
        double dim = s.getBlock() instanceof LeavesBlock ? 0.8 : 1;
        for (double[] p : face16) {
            double[] mean = {r0, g0, b0};
            for (int i = 0; i < 3; i++) p[i] = Mth.lerp(p[3], mean[i] * 0.55, p[i]);
        }
        return FarPictures.index(id, face == Direction.UP, face16) << 24 | rgb(r0 * dim, g0 * dim, b0 * dim);
    }

    /** Lays a picture over what is there; it covers that only where it has pixels. */
    private double[][] over(double[] @Nullable [] under, double[][] p, BlockState s, @Nullable Biome biome, int tint) {
        for (int i = 0; i < p.length; i++) {
            tint(p[i], s, biome, tint);
            if (under == null) continue;
            double[] u = under[i];
            for (int k = 0; k < 3; k++) p[i][k] = Mth.lerp(p[i][3], u[k], p[i][k]);
            p[i][3] = Math.max(p[i][3], u[3]);
        }
        return p;
    }

    private void tint(double[] p, BlockState s, @Nullable Biome biome, int index) {
        if (index < 0) return;
        int c = Minecraft.getInstance().getBlockColors().getColor(s, new Here(biome), BlockPos.ZERO, index);
        if (c == -1) return;
        p[0] *= (c >> 16 & 255) / 255.0;
        p[1] *= (c >> 8 & 255) / 255.0;
        p[2] *= (c & 255) / 255.0;
    }

    /** Red, green and blue from 0 to 255 over the pixels there are, and the share of them. */
    private static double[] pixels(TextureAtlasSprite sprite) {
        NativeImage img = sprite.contents().getOriginalImage();
        int w = sprite.contents().width(), h = sprite.contents().height();
        double r = 0, g = 0, b = 0, n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = img.getPixelRGBA(x, y);
                double a = (c >>> 24) / 255.0;
                r += (c & 255) * a;
                g += (c >> 8 & 255) * a;
                b += (c >> 16 & 255) * a;
                n += a;
            }
        }
        return n == 0 ? new double[]{128, 128, 128, 0} : new double[]{r / n, g / n, b / n, n / (w * h)};
    }

    private static int rgb(double r, double g, double b) {
        return (int) r << 16 | (int) g << 8 | (int) b;
    }

    static int mix(int a, int b, double t) {
        int out = a & 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return out;
    }

    /** A place that is nothing but its biome, for the blocks that ask for its colour. */
    private final class Here implements BlockAndTintGetter {
        private final @Nullable Biome biome;

        Here(@Nullable Biome biome) { this.biome = biome; }

        @Override public float getShade(Direction d, boolean shade) { return 1F; }
        @Override public LevelLightEngine getLightEngine() { return light.getLightEngine(); }
        @Override public int getBlockTint(BlockPos p, ColorResolver c) { return biome == null ? -1 : c.getColor(biome, p.getX(), p.getZ()); }
        @Override public @Nullable BlockEntity getBlockEntity(BlockPos p) { return null; }
        @Override public BlockState getBlockState(BlockPos p) { return Blocks.AIR.defaultBlockState(); }
        @Override public FluidState getFluidState(BlockPos p) { return Fluids.EMPTY.defaultFluidState(); }
        @Override public int getHeight() { return light.getHeight(); }
        @Override public int getMinBuildHeight() { return light.getMinBuildHeight(); }
    }
}
