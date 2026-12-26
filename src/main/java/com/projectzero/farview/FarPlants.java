package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModNature;
import com.projectzero.worldgen.TreeLinePlacementFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomBooleanFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleRandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.MegaPineFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.PineFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.SpruceFoliagePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What stands on the land of each biome, for the far view (DESIGN-DOCUMENT §43): trees, giant mushrooms and the rock
 * towers our features build. It is read from the biome's own feature lists, so a changed biome changes here by itself:
 * how many there are to a chunk, how tall and wide, and the colour of their leaves. Where each stands is made up, and
 * the real ones take their place when the chunk is there.
 */
public final class FarPlants {
    private FarPlants() {}

    enum Shape {
        /** A round crown on a trunk, a crown pointed at the top, a flat one, or solid rock from the ground up. */
        DOME, CONE, FLAT, ROCK,
        /** Solid ground hanging in the sky. */
        FLOAT
    }

    /**
     * @param many   how many stand in a chunk, on average
     * @param fromSea measured from the sea's surface, and standing in it too
     * @param green  overgrown on top
     * @param bark   what a tree's trunk is made of
     * @param layers rock in bands of several kinds
     */
    record Kind(double many, Shape shape, BlockState block, double low, double high, double thin, double wide,
                boolean fromSea, boolean green, int lineFrom, int lineTo, BlockState bark, boolean layers) {
        double height() { return (low + high) / 2; }
        double radius() { return (thin + wide) / 2; }
        /** Share of the ground these cover. */
        double cover() { return Math.min(1.0, many * Math.PI * (radius() + 0.5) * (radius() + 0.5) / 256.0); }
        Kind times(double k) { return new Kind(many * k, shape, block, low, high, thin, wide, fromSea, green, lineFrom, lineTo, bark, layers); }
        Kind line(int from, int to) { return new Kind(many, shape, block, low, high, thin, wide, fromSea, green, from, to, bark, layers); }
        Kind bark(BlockState b) { return new Kind(many, shape, block, low, high, thin, wide, fromSea, green, lineFrom, lineTo, b, layers); }
        Kind layered() { return new Kind(many, shape, block, low, high, thin, wide, fromSea, green, lineFrom, lineTo, bark, true); }
    }

    private static final Map<Biome, List<Kind>> KINDS = new ConcurrentHashMap<>();

    static List<Kind> of(Holder<Biome> biome) {
        List<Kind> known = KINDS.get(biome.value());
        if (known != null) return known;
        List<Kind> out = new ArrayList<>();
        try {
            for (var step : biome.value().getGenerationSettings().features()) {
                for (Holder<PlacedFeature> f : step) placed(f.value(), 1.0, out, 0);
            }
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Far view: can't tell what grows in {}", biome.unwrapKey().orElse(null), e);
        }
        out.removeIf(k -> k.many < 0.004 || k.shape != Shape.FLOAT && k.height() < 3.5);
        KINDS.put(biome.value(), List.copyOf(out));
        return KINDS.get(biome.value());
    }

    static void forget() { KINDS.clear(); }

    private static void placed(PlacedFeature f, double times, List<Kind> out, int deep) {
        if (deep > 4) return;
        int from = out.size();
        feature(f.feature().value(), times, out, deep);
        if (out.size() == from) return;
        double many = 1;
        int lineFrom = Integer.MAX_VALUE, lineTo = Integer.MAX_VALUE;
        for (PlacementModifier m : f.placement()) {
            if (m instanceof RepeatingPlacement || m instanceof RarityFilter) many *= average(m);
            else if (m instanceof TreeLinePlacementFilter t) {
                if (t.onlyAbove()) many = 0;           // the low scrub near the tree line
                lineFrom = t.startY();
                lineTo = t.stopY();
            }
        }
        for (int i = from; i < out.size(); i++) {
            Kind k = out.get(i).times(many);
            out.set(i, lineTo == Integer.MAX_VALUE ? k : k.line(lineFrom, lineTo));
        }
    }

    /** How many places a counting step makes of one: it needs no world, only dice and a spot. */
    private static double average(PlacementModifier m) {
        RandomSource r = RandomSource.create(7);
        long n = 0;
        for (int i = 0; i < 400; i++) n += m.getPositions(null, r, new BlockPos(i * 1637 % 40000, 0, i * 7717 % 40000)).count();
        return n / 400.0;
    }

    private static void feature(ConfiguredFeature<?, ?> f, double times, List<Kind> out, int deep) {
        var c = f.config();
        if (c instanceof TreeConfiguration tree) {
            Kind k = tree(tree);
            if (k != null) out.add(k.times(times));
        } else if (c instanceof RandomFeatureConfiguration pick) {
            double left = 1;
            for (var w : pick.features) {
                placed(w.feature.value(), times * left * w.chance, out, deep + 1);
                left *= 1 - w.chance;
            }
            placed(pick.defaultFeature.value(), times * left, out, deep + 1);
        } else if (c instanceof SimpleRandomFeatureConfiguration pick) {
            for (Holder<PlacedFeature> h : pick.features) placed(h.value(), times / pick.features.size(), out, deep + 1);
        } else if (c instanceof RandomBooleanFeatureConfiguration pick) {
            placed(pick.featureTrue.value(), times / 2, out, deep + 1);
            placed(pick.featureFalse.value(), times / 2, out, deep + 1);
        } else if (c instanceof HugeMushroomFeatureConfiguration m) {
            BlockState cap = m.capProvider.getState(RandomSource.create(1), BlockPos.ZERO);
            out.add(kind(times, Shape.FLAT, cap, 5, 8, m.foliageRadius, m.foliageRadius));
        } else {
            ResourceLocation id = BuiltInRegistries.FEATURE.getKey(f.feature());
            if (id != null && id.getNamespace().equals(ProjectZero.MOD_ID)) ours(id.getPath(), times, out);
        }
    }

    private static @Nullable Kind tree(TreeConfiguration t) {
        RandomSource r = RandomSource.create(11);
        int low = 999, high = 0;
        double radius = 0;
        for (int i = 0; i < 24; i++) {
            int h = t.trunkPlacer.getTreeHeight(r);
            low = Math.min(low, h);
            high = Math.max(high, h);
            radius += t.foliagePlacer.foliageRadius(r, h) / 24.0;
        }
        String trunk = t.trunkPlacer.getClass().getSimpleName();
        // branches carry their leaves out from the trunk
        if (trunk.contains("Fancy")) radius += 2.5;
        else if (trunk.contains("MegaJungle") || trunk.contains("DarkOak")) radius += 2.5;
        else if (trunk.contains("Forking") || trunk.contains("Upwards") || trunk.contains("Bending")) radius += 1.5;
        else if (trunk.contains("Cherry")) radius += 3;
        var p = t.foliagePlacer;
        Shape shape = p instanceof SpruceFoliagePlacer || p instanceof PineFoliagePlacer || p instanceof MegaPineFoliagePlacer ? Shape.CONE
                : trunk.contains("Forking") ? Shape.FLAT : Shape.DOME;
        if (p instanceof MegaPineFoliagePlacer) radius = Math.max(radius, 3.5);
        BlockState leaves = t.foliageProvider.getState(r, BlockPos.ZERO);
        if (leaves.isAir()) return null;
        return kind(1, shape, leaves, low + 1, high + 2, Math.max(1.5, radius - 0.5), Math.max(1.5, radius + 0.5)).bark(t.trunkProvider.getState(r, BlockPos.ZERO));
    }

    private static Kind kind(double many, Shape s, BlockState b, double low, double high, double thin, double wide) {
        return new Kind(many, s, b, low, high, thin, wide, false, false, 10000, 10001, bark(b), false);
    }

    private static Kind rock(double many, Block b, double low, double high, double thin, double wide, boolean fromSea, boolean green) {
        return new Kind(many, Shape.ROCK, b.defaultBlockState(), low, high, thin, wide, fromSea, green, 10000, 10001, b.defaultBlockState(), false);
    }

    /** The trunk that goes with leaves whose tree isn't made of the game's own parts. */
    private static BlockState bark(BlockState leaves) {
        Block b = leaves.getBlock();
        if (b == ModNature.SPIRIT_BAMBOO_LEAVES.get()) return Blocks.BAMBOO_BLOCK.defaultBlockState();
        if (b == Blocks.RED_MUSHROOM_BLOCK || b == Blocks.BROWN_MUSHROOM_BLOCK || b == ModNature.VIOLET_CAP.get()) return Blocks.MUSHROOM_STEM.defaultBlockState();
        return (b == Blocks.JUNGLE_LEAVES ? Blocks.JUNGLE_LOG : b == Blocks.SPRUCE_LEAVES ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG).defaultBlockState();
    }

    /** Our own features, whose sizes only stand in their code. Those too small to see from afar are left out. */
    private static void ours(String id, double n, List<Kind> out) {
        switch (id) {
            case "mountain_pine" -> out.add(kind(n, Shape.DOME, Blocks.SPRUCE_LEAVES.defaultBlockState(), 9, 16, 2.5, 3.5));
            case "giant_bamboo" -> out.add(kind(n * 3, Shape.DOME, ModNature.SPIRIT_BAMBOO_LEAVES.get().defaultBlockState(), 20, 34, 3, 5));
            case "mega_mushroom" -> {
                out.add(kind(n / 3, Shape.FLAT, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState(), 28, 49, 8, 11));
                out.add(kind(n / 3, Shape.FLAT, Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState(), 28, 49, 11, 13.5));
                out.add(kind(n / 3, Shape.FLAT, ModNature.VIOLET_CAP.get().defaultBlockState(), 28, 49, 8, 11));
            }
            case "elder_tree" -> out.add(kind(n, Shape.DOME, Blocks.JUNGLE_LEAVES.defaultBlockState(), 28, 42, 8, 11));
            case "baobab" -> out.add(kind(n, Shape.FLAT, ModNature.BAOBAB_LEAVES.get().defaultBlockState(), 14, 25, 5, 8));
            case "thornwood" -> out.add(kind(n, Shape.DOME, ModNature.THORNWOOD_LEAVES.get().defaultBlockState(), 9, 15, 3, 5));
            case "tree_fern" -> out.add(kind(n, Shape.FLAT, Blocks.JUNGLE_LEAVES.defaultBlockState(), 5, 9, 3, 4.5));
            case "kopje" -> out.add(rock(n, Blocks.STONE, 5, 10, 4, 6, false, false));
            case "karst_tower" -> out.add(rock(n, ModNature.LIMESTONE.get(), 18, 58, 4.5, 11, true, true));
            case "karst_islet" -> out.add(rock(n, ModNature.LIMESTONE.get(), 2, 9, 4, 8, true, true));
            case "sea_stack" -> {
                out.add(rock(n, Blocks.ANDESITE, 14, 36, 3.5, 6, true, true).layered());
                out.add(rock(n * 1.5, Blocks.ANDESITE, 3, 15, 1.4, 3, true, false).layered());
            }
            case "stone_spire" -> out.add(rock(n, Blocks.STONE, 40, 120, 2.5, 8, false, true));
            case "tsingy" -> out.add(rock(n * 14, ModNature.LIMESTONE.get(), 10, 34, 1, 2.5, false, false));
            case "ice_shard" -> out.add(rock(n, Blocks.PACKED_ICE, 6, 14, 2.5, 4, false, false));
            case "crystal_outcrop" -> out.add(rock(n, ModNature.MANA_CRYSTAL_BLOCK.get(), 6, 10, 2, 3, false, false));
            case "floating_island" -> out.add(new Kind(n, Shape.FLOAT, Blocks.STONE.defaultBlockState(), 35, 110, 5, 13, false, true, 10000, 10001, Blocks.STONE.defaultBlockState(), false));
            default -> { }
        }
    }
}
