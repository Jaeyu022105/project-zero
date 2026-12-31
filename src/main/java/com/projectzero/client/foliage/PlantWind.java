package com.projectzero.client.foliage;

import com.projectzero.ProjectZero;
import com.projectzero.client.sky.SkyState;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wind in the blocks' own plants, leaves and hanging lanterns (§48). They stay in the land's mesh and cost nothing per
 * frame: when a section is built, their corners get a short normal that says how far each is from where it is held, and the
 * mod's version of the game's two cutout shaders moves them by it ({@code shaders/include/wind.glsl}).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlantWind {
    private PlantWind() {}

    // ------------------------------------------------------------------ the wind itself

    private static double seconds, before;
    private static float strength = 1F;
    private static Vec3 camera = Vec3.ZERO;

    static void tick(ClientLevel level) {
        before = seconds;
        float want = 0.75F + level.getRainLevel(1F) * 0.55F + level.getThunderLevel(1F) * 0.9F;
        strength += (want - strength) * 0.02F;
        seconds += 0.05 * (0.85 + 0.35 * strength);
    }

    /** Before anything of a frame is drawn. */
    static void prepare(Vec3 cam) {
        camera = cam;
        apply(GameRenderer.getRendertypeCutoutShader());
        apply(GameRenderer.getRendertypeCutoutMippedShader());
    }

    static void apply(@Nullable ShaderInstance s) {
        if (s == null || Foliage.shaderMod()) return;
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        boolean on = ClientConfig.PLANT_WIND.get();
        s.safeGetUniform("Wind").set(SkyState.windDirX, SkyState.windDirZ, on ? strength : 0F, (float) Mth.lerp(partial, before, seconds));
        s.safeGetUniform("CamAt").set((float) Mth.positiveModulo(camera.x, 1024), (float) Mth.positiveModulo(camera.y, 256), (float) Mth.positiveModulo(camera.z, 1024));
        s.setSampler("Pressed", Pressed.id());
    }

    // ------------------------------------------------------------------ the marked models

    /** What the block is held by: see the constants; from {@link #HANGS} on, how many chains it hangs under. */
    private static final ModelProperty<Integer> HELD = new ModelProperty<>();
    private static final int ROOT = 0, UPPER = 1, LEAF = 2, HANGS = 3, LONGEST = 12;

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBaked(ModelEvent.ModifyBakingResult event) {
        Map<BakedModel, Swaying> made = new java.util.IdentityHashMap<>();
        for (Block b : BuiltInRegistries.BLOCK) {
            if (!(b instanceof BushBlock && !(b instanceof WaterlilyBlock) || b instanceof LeavesBlock || b instanceof LanternBlock || b instanceof ChainBlock)) continue;
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                ModelResourceLocation at = BlockModelShaper.stateToModelLocation(s);
                BakedModel was = event.getModels().get(at);
                if (was != null && !(was instanceof Swaying)) event.getModels().put(at, made.computeIfAbsent(was, Swaying::new));
            }
        }
    }

    private static int held(BlockAndTintGetter level, BlockPos pos, BlockState s) {
        Block b = s.getBlock();
        if (b instanceof LeavesBlock) return LEAF;
        if (b instanceof BushBlock) return s.hasProperty(DoublePlantBlock.HALF) && s.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? UPPER : ROOT;
        BlockPos.MutableBlockPos p = pos.mutable();
        if (b instanceof LanternBlock) {
            if (!s.getValue(LanternBlock.HANGING)) return -1;
        } else {
            // a chain swings only with its lower end free or with a lantern on it
            if (s.getValue(ChainBlock.AXIS) != Direction.Axis.Y) return -1;
            BlockState low = s;
            for (int i = 0; i <= LONGEST && chain(low); i++) low = level.getBlockState(p.move(Direction.DOWN));
            if (!low.isAir() && !(low.getBlock() instanceof LanternBlock && low.getValue(LanternBlock.HANGING))) return -1;
            p.set(pos);
        }
        int n = 0;
        while (n < LONGEST && chain(level.getBlockState(p.move(Direction.UP)))) n++;
        return HANGS + n;
    }

    private static boolean chain(BlockState s) {
        return s.getBlock() instanceof ChainBlock && s.getValue(ChainBlock.AXIS) == Direction.Axis.Y;
    }

    private static final class Swaying extends BakedModelWrapper<BakedModel> {
        private record Key(BakedQuad quad, int held) {
            @Override public int hashCode() { return System.identityHashCode(quad) * 31 + held; }
            @Override public boolean equals(Object o) { return o instanceof Key k && k.quad == quad && k.held == held; }
        }
        private final Map<Key, BakedQuad> marked = new ConcurrentHashMap<>();

        Swaying(BakedModel plain) { super(plain); }

        @Override
        public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ModelData data) {
            ModelData d = super.getModelData(level, pos, state, data);
            if (!ClientConfig.PLANT_WIND.get() || Foliage.shaderMod()) return d;
            int held = held(level, pos, state);
            return held < 0 ? d : d.derive().with(HELD, held).build();
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                                 @NotNull ModelData data, @Nullable RenderType type) {
            List<BakedQuad> plain = super.getQuads(state, side, rand, data, type);
            Integer held = data.get(HELD);
            if (held == null || plain.isEmpty()) return plain;
            List<BakedQuad> out = new ArrayList<>(plain.size());
            for (BakedQuad q : plain) out.add(marked.size() > 4096 ? mark(q, held) : marked.computeIfAbsent(new Key(q, held), k -> mark(k.quad, k.held)));
            return out;
        }

        private static BakedQuad mark(BakedQuad q, int held) {
            int[] v = q.getVertices().clone();
            int size = v.length / 4;
            for (int i = 0; i < 4; i++) {
                float y = Float.intBitsToFloat(v[i * size + 1]);
                float nx = 0, ny = 0;
                if (held == LEAF) ny = -0.5F;
                else if (held == ROOT || held == UPPER) ny = Mth.clamp(y + held, 0F, 2F) * 0.3F;
                else nx = Mth.clamp(1 - y + held - HANGS, 0F, 13F) * 0.045F;
                int x8 = Math.round(nx * 127) & 255, y8 = Math.round(ny * 127) & 255;
                if ((x8 | y8) != 0) v[i * size + 7] = y8 << 8 | x8;
            }
            return new BakedQuad(v, q.getTintIndex(), q.getDirection(), q.getSprite(), q.isShade(), q.hasAmbientOcclusion());
        }
    }
}
