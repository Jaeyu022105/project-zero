package com.projectzero.client.transit;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModTransit;
import com.projectzero.transport.track.TrackBendBlock;
import com.projectzero.transport.track.TrackBendBlockEntity;
import com.projectzero.transport.track.TrackBlock;
import com.projectzero.transport.track.TrackShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws railway track from its parts ({@link TrackShape}): rails and sleepers at any angle and slope, which block model
 * files cannot do. It is part of the land's own mesh, so it costs nothing per frame.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TrackModel implements IDynamicBakedModel {
    private static final float PX = 1 / 16F;
    private final BakedModel plain;
    /** Straight track by block state: the same few pieces over and over. */
    private final Map<BlockState, List<BakedQuad>> cache = new ConcurrentHashMap<>();

    private TrackModel(BakedModel plain) {
        this.plain = plain;
    }

    @SubscribeEvent
    public static void onBaked(ModelEvent.ModifyBakingResult event) {
        for (Block b : new Block[]{ModTransit.TRACK.get(), ModTransit.TRACK_BEND.get()}) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
            BakedModel was = null;
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                ModelResourceLocation at = net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(id, s);
                if (was == null) was = event.getModels().get(at);
            }
            if (was == null) continue;
            TrackModel m = new TrackModel(was);
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                event.getModels().put(net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(id, s), m);
            }
        }
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id);
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                             @NotNull ModelData data, @Nullable RenderType type) {
        if (side != null || state == null) return List.of();
        int[] light = data.get(LIGHT);
        if (state.getBlock() instanceof TrackBlock) {
            return light != null ? bake(TrackBlock.parts(state), 0, light) : cache.computeIfAbsent(state, s -> bake(TrackBlock.parts(s), 0, null));
        }
        int[] all = data.get(TrackBendBlockEntity.PARTS);
        if (all == null) return List.of();
        List<int[]> parts = new ArrayList<>(all.length / TrackShape.INTS);
        for (int i = 0; i + TrackShape.INTS <= all.length; i += TrackShape.INTS) parts.add(java.util.Arrays.copyOfRange(all, i, i + TrackShape.INTS));
        return bake(parts, state.getValue(TrackBendBlock.ROUTE), light);
    }

    /** How far a block's pieces reach past it, and corners of the light grid from one side of that to the other. */
    private static final int REACH = 3, GRID = 2 * REACH + 2;
    /** Light at the block corners round a piece of track (block, sky: 0-240), where it is not the same all over. */
    private static final ModelProperty<int[]> LIGHT = new ModelProperty<>();

    /**
     * Track reaches past the block that draws it, and the game lights a whole piece by that one block: a lantern beside
     * the line left a hard edge down the middle of the sleepers. So the light is worked out at every corner instead.
     */
    @Override
    public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state,
                                           @NotNull ModelData data) {
        int cells = GRID + 1;
        int[] block = new int[cells * cells], sky = new int[cells * cells];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean same = true;
        for (int i = 0; i < cells * cells; i++) {
            p.set(pos.getX() + i % cells - REACH - 1, pos.getY(), pos.getZ() + i / cells - REACH - 1);
            block[i] = level.getBrightness(LightLayer.BLOCK, p);
            sky[i] = level.getBrightness(LightLayer.SKY, p);
            same &= block[i] == block[0] && sky[i] == sky[0];
        }
        if (same) return data;
        int[] out = new int[GRID * GRID * 2];
        for (int z = 0; z < GRID; z++) {
            for (int x = 0; x < GRID; x++) {
                int a = z * cells + x, c = (z * GRID + x) * 2;
                out[c] = 16 * Math.max(Math.max(block[a], block[a + 1]), Math.max(block[a + cells], block[a + cells + 1]));
                out[c + 1] = 16 * Math.max(Math.max(sky[a], sky[a + 1]), Math.max(sky[a + cells], sky[a + cells + 1]));
            }
        }
        return data.derive().with(LIGHT, out).build();
    }

    private static int lightAt(int[] grid, int which, float x, float z) {
        float gx = Math.max(0, Math.min(GRID - 1.001F, x + REACH)), gz = Math.max(0, Math.min(GRID - 1.001F, z + REACH));
        int ix = (int) gx, iz = (int) gz, a = (iz * GRID + ix) * 2 + which;
        float fx = gx - ix, fz = gz - iz;
        return Math.round((grid[a] * (1 - fx) + grid[a + 2] * fx) * (1 - fz) + (grid[a + 2 * GRID] * (1 - fx) + grid[a + 2 * GRID + 2] * fx) * fz);
    }

    private static List<BakedQuad> bake(List<int[]> parts, int route, int @Nullable [] light) {
        Out out = new Out(light);
        TextureAtlasSprite rail = sprite(ProjectZero.id("block/track_rail")), wood = sprite(ProjectZero.id("block/track_sleeper")),
                concrete = sprite(ProjectZero.id("block/track_sleeper_concrete")), gravel = sprite(ResourceLocation.withDefaultNamespace("block/gravel")),
                dirt = sprite(ResourceLocation.withDefaultNamespace("block/coarse_dirt"));
        int n = 0;
        for (int[] p : parts) {
            if (!TrackShape.shown(p[7], route)) continue;
            float x0 = p[1] / 256F, z0 = p[2] / 256F, x1 = p[3] / 256F, z1 = p[4] / 256F, h0 = p[5] / 256F, h1 = p[6] / 256F;
            // rails that cross lie a hair apart, or their tops flicker
            float hair = (n++ % 7) * 0.0006F;
            switch (p[0]) {
                case TrackShape.RAIL -> {
                    bar(out, rail, x0, z0, x1, z1, h0 + 1.4F * PX, h1 + 1.4F * PX, 2.2F * PX, 0.8F * PX, 9, 12);          // the foot
                    bar(out, rail, x0, z0, x1, z1, h0 + 2.2F * PX, h1 + 2.2F * PX, 1.1F * PX, 1.0F * PX, 5, 8);           // the web
                    bar(out, rail, x0, z0, x1, z1, h0 + 3.2F * PX + hair, h1 + 3.2F * PX + hair, 1.8F * PX, 1.0F * PX, 0, 4);   // the head
                }
                case TrackShape.WOOD -> bar(out, wood, x0, z0, x1, z1, h0 + hair, h1 + hair, 4.2F * PX, 1.6F * PX, 0, 4);
                case TrackShape.CONCRETE -> bar(out, concrete, x0, z0, x1, z1, h0 + hair, h1 + hair, 3.8F * PX, 1.7F * PX, 0, 4);
                default -> wedge(out, p[0] == TrackShape.DIRT ? dirt : gravel, x0, z0, x1, z1, h0, h1);
            }
        }
        return List.copyOf(out);
    }

    /** The pieces so far, and the light they are drawn in. */
    private static final class Out extends ArrayList<BakedQuad> {
        final int @Nullable [] light;

        Out(int @Nullable [] light) {
            this.light = light;
        }
    }

    /** A bar from (x0, y0, z0) to (x1, y1, z1), {@code w} wide, {@code t} thick, wearing rows va..vb of its picture. */
    private static void bar(Out out, TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y0, float y1,
                            float w, float t, float va, float vb) {
        float dx = x1 - x0, dz = z1 - z0, l = (float) Math.hypot(dx, dz);
        if (l < 1e-4F) return;
        float nx = dz / l * w / 2, nz = -dx / l * w / 2;
        // the picture runs on from one length to the next where the track is straight
        boolean ew = Math.abs(dx) >= Math.abs(dz);
        float u0 = (ew ? x0 - (float) Math.floor(x0) : z0 - (float) Math.floor(z0)) * 16;
        float u1 = u0 + l * 16;
        if (u1 > 16) {
            u0 = Math.max(0, 16 - l * 16);
            u1 = 16;
        }
        float side = Math.min(16, vb + t * 16);
        float[] a = {x0 + nx, y0 + t, z0 + nz}, b = {x1 + nx, y1 + t, z1 + nz}, c = {x1 - nx, y1 + t, z1 - nz}, d = {x0 - nx, y0 + t, z0 - nz};
        float[] e = {x0 + nx, y0, z0 + nz}, f = {x1 + nx, y1, z1 + nz}, g = {x1 - nx, y1, z1 - nz}, h = {x0 - nx, y0, z0 - nz};
        quad(out, s, d, c, b, a, u0, va, u1, vb, Direction.UP);
        quad(out, s, a, b, f, e, u0, vb, u1, side, facing(nx, nz));
        quad(out, s, c, d, h, g, u1, vb, u0, side, facing(-nx, -nz));
        quad(out, s, b, c, g, f, 0, vb, Math.min(16, w * 16), side, facing(dx, dz));
        quad(out, s, d, a, e, h, 0, vb, Math.min(16, w * 16), side, facing(-dx, -dz));
    }

    /** The ballast under a slope: the whole block, its top rising from h0 to h1 along (x0, z0) to (x1, z1). */
    private static void wedge(Out out, TextureAtlasSprite s, float x0, float z0, float x1, float z1, float h0, float h1) {
        float dx = x1 - x0, dz = z1 - z0, nx = dz / 2, nz = -dx / 2;
        float[] a = {x0 + nx, h0, z0 + nz}, b = {x1 + nx, h1, z1 + nz}, c = {x1 - nx, h1, z1 - nz}, d = {x0 - nx, h0, z0 - nz};
        float[] e = {a[0], 0, a[2]}, f = {b[0], 0, b[2]}, g = {c[0], 0, c[2]}, h = {d[0], 0, d[2]};
        quad(out, s, d, c, b, a, 0, 0, 16, 16, Direction.UP);
        quad4(out, s, a, b, f, e, new float[]{0, 16 - h0 * 16, 16, 16 - h1 * 16, 16, 16, 0, 16}, facing(nx, nz));
        quad4(out, s, c, d, h, g, new float[]{16, 16 - h1 * 16, 0, 16 - h0 * 16, 0, 16, 16, 16}, facing(-nx, -nz));
        if (h1 > 0) quad4(out, s, b, c, g, f, new float[]{0, 16 - h1 * 16, 16, 16 - h1 * 16, 16, 16, 0, 16}, facing(dx, dz));
        if (h0 > 0) quad4(out, s, d, a, e, h, new float[]{0, 16 - h0 * 16, 16, 16 - h0 * 16, 16, 16, 0, 16}, facing(-dx, -dz));
    }

    private static Direction facing(float x, float z) {
        return Direction.getNearest(x, 0, z);
    }

    private static void quad(Out out, TextureAtlasSprite s, float[] a, float[] b, float[] c, float[] d,
                             float u0, float v0, float u1, float v1, Direction dir) {
        quad4(out, s, a, b, c, d, new float[]{u0, v0, u1, v0, u1, v1, u0, v1}, dir);
    }

    private static void quad4(Out out, TextureAtlasSprite s, float[] a, float[] b, float[] c, float[] d, float[] uv, Direction dir) {
        QuadBakingVertexConsumer q = new QuadBakingVertexConsumer(x -> { });
        q.setSprite(s);
        q.setDirection(dir);
        q.setShade(true);
        q.setHasAmbientOcclusion(false);
        float[][] v = {a, b, c, d};
        // counter-clockwise seen from outside
        float ax = b[0] - a[0], ay = b[1] - a[1], az = b[2] - a[2], bx = d[0] - a[0], by = d[1] - a[1], bz = d[2] - a[2];
        float cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;
        boolean flip = cx * dir.getStepX() + cy * dir.getStepY() + cz * dir.getStepZ() < 0;
        for (int i = 0; i < 4; i++) {
            int k = flip ? 3 - i : i;
            q.addVertex(v[k][0], v[k][1], v[k][2]).setColor(255, 255, 255, 255)
                    .setUv(s.getU(uv[2 * k] / 16F), s.getV(uv[2 * k + 1] / 16F)).setUv1(0, 10)
                    .setUv2(out.light == null ? 0 : lightAt(out.light, 0, v[k][0], v[k][2]), out.light == null ? 0 : lightAt(out.light, 1, v[k][0], v[k][2]))
                    .setNormal(dir.getStepX(), dir.getStepY(), dir.getStepZ());
        }
        out.add(q.build());
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        return ChunkRenderTypeSet.of(RenderType.solid());
    }

    @Override public boolean useAmbientOcclusion() { return false; }
    @Override public boolean isGui3d() { return true; }
    @Override public boolean usesBlockLight() { return true; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public @NotNull TextureAtlasSprite getParticleIcon() { return plain.getParticleIcon(); }
    @Override public @NotNull ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
}
