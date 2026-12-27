package com.projectzero.registry;

import com.projectzero.city.NeonTubeBlock;
import com.projectzero.city.RoadMarkingBlock;
import com.projectzero.city.ScreenBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Tier 4 modern capital blocks (DESIGN-DOCUMENT §16j): curtain-wall glass, brushed steel, steel beams, neon tubes,
 * LED screens, runway paint and terrazzo. Owner rule (Russell, 2026-12-19): they behave like vanilla blocks close
 * to the real material. Art: {@code tools/textures/skyline_blocks.py}.
 */
public final class ModSkyline {
    private ModSkyline() {}

    public static void init() {}

    private static BlockBehaviour.Properties metal(MapColor color) {
        // Like an iron block: hardness 5, blast 6, stone pickaxe or better.
        return BlockBehaviour.Properties.of().mapColor(color).strength(5.0F, 6.0F)
                .requiresCorrectToolForDrops().sound(SoundType.METAL).instrument(NoteBlockInstrument.IRON_XYLOPHONE);
    }

    private static BlockBehaviour.Properties stone(MapColor color, float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hardness, resistance)
                .requiresCorrectToolForDrops().sound(SoundType.STONE).instrument(NoteBlockInstrument.BASEDRUM);
    }

    public static final RegistryObject<Block> CURTAIN_GLASS = block("curtain_glass",
            () -> new TransparentBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).mapColor(MapColor.COLOR_LIGHT_BLUE)));
    public static final RegistryObject<Block> CURTAIN_GLASS_PANE = block("curtain_glass_pane",
            () -> new IronBarsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE).mapColor(MapColor.COLOR_LIGHT_BLUE)));
    /** Thick clear glazing of the railway's undersea tubes: hardly a line on it, and slower to break than a window. */
    public static final RegistryObject<Block> DEEP_GLASS = block("deep_glass",
            () -> new TransparentBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(1.5F, 6.0F)));
    public static final RegistryObject<Block> BRUSHED_STEEL = block("brushed_steel",
            () -> new Block(metal(MapColor.METAL)));
    public static final RegistryObject<Block> STEEL_BEAM = block("steel_beam",
            () -> new RotatedPillarBlock(metal(MapColor.COLOR_GRAY)));
    public static final RegistryObject<Block> LED_SCREEN = block("led_screen",
            () -> new ScreenBlock(metal(MapColor.COLOR_BLACK).strength(3.0F, 6.0F).lightLevel(s -> 10)));
    public static final RegistryObject<Block> RUNWAY_MARKING = block("runway_marking",
            () -> new RoadMarkingBlock(stone(MapColor.COLOR_GRAY, 1.2F, 4.0F)));
    public static final RegistryObject<Block> TERRAZZO = block("terrazzo",
            () -> new Block(stone(MapColor.QUARTZ, 1.5F, 6.0F)));
    public static final RegistryObject<Block> TERRAZZO_SLAB = block("terrazzo_slab",
            () -> new SlabBlock(stone(MapColor.QUARTZ, 1.5F, 6.0F)));

    /** Neon colours, in creative tab order. */
    public static final String[] NEON_COLORS = {"red", "pink", "cyan", "amber", "violet"};
    private static final MapColor[] NEON_MAP = {MapColor.COLOR_RED, MapColor.COLOR_PINK, MapColor.COLOR_CYAN,
            MapColor.COLOR_ORANGE, MapColor.COLOR_PURPLE};
    public static final List<RegistryObject<Block>> NEON = neon();

    private static List<RegistryObject<Block>> neon() {
        List<RegistryObject<Block>> out = new ArrayList<>();
        for (int i = 0; i < NEON_COLORS.length; i++) {
            MapColor c = NEON_MAP[i];
            out.add(block("neon_tube_" + NEON_COLORS[i], () -> new NeonTubeBlock(BlockBehaviour.Properties.of()
                    .mapColor(c).strength(0.3F).sound(SoundType.GLASS).instrument(NoteBlockInstrument.HAT)
                    .lightLevel(s -> 12).noOcclusion())));
        }
        return out;
    }

    public static Block neon(int i) {
        return NEON.get(Math.floorMod(i, NEON.size())).get();
    }

    /** Creative tab order. */
    public static List<RegistryObject<Block>> all() {
        List<RegistryObject<Block>> all = new ArrayList<>(List.of(CURTAIN_GLASS, CURTAIN_GLASS_PANE, DEEP_GLASS, BRUSHED_STEEL,
                STEEL_BEAM, LED_SCREEN, RUNWAY_MARKING, TERRAZZO, TERRAZZO_SLAB));
        all.addAll(NEON);
        return all;
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
