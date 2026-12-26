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

/** What a block looks like from so far off that its texture is one colour: the average of its own pixels, tinted by the biome (§43). */
final class FarColors {
    static final int SNOW = 0xF4F9FB;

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
            return average(s, b, face);
        } catch (RuntimeException e) {
            // the textures are being loaded again, or a model that can't be asked: the colour maps show will do
            return s.getMapColor(light, BlockPos.ZERO).col;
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

    private int average(BlockState s, @Nullable Biome biome, Direction face) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(s);
        RandomSource r = RandomSource.create(42);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(s, face, r, ModelData.EMPTY, null));
        if (quads.isEmpty()) {
            for (BakedQuad q : model.getQuads(s, null, r, ModelData.EMPTY, null)) if (q.getDirection() == face) quads.add(q);
        }
        double cr = 0, cg = 0, cb = 0;
        boolean any = false;
        for (BakedQuad q : quads) {
            double[] p = pixels(q.getSprite());
            tint(p, s, biome, q.isTinted() ? q.getTintIndex() : -1);
            // what lies over another picture covers it only where it has pixels
            double cover = any ? p[3] : 1;
            cr += (p[0] - cr) * cover;
            cg += (p[1] - cg) * cover;
            cb += (p[2] - cb) * cover;
            any = true;
        }
        if (!any) {
            double[] p = pixels(model.getParticleIcon(ModelData.EMPTY));
            tint(p, s, biome, 0);
            cr = p[0];
            cg = p[1];
            cb = p[2];
        }
        // the holes between leaves show the dark inside
        double dim = s.getBlock() instanceof LeavesBlock ? 0.8 : 1;
        return rgb(cr * dim, cg * dim, cb * dim);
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
        int out = 0;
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
