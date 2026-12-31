package com.projectzero.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraftforge.registries.RegistryObject;

/**
 * Lets fire catch and burn our wood, plants and cloth like the vanilla blocks they stand in for (owner rule §17a).
 * Numbers are vanilla's: (how easily a neighbouring flame catches, how fast the block burns away).
 *
 * <p>Left out on purpose: doors, trapdoors, buttons, pressure plates, saplings and work stations (vanilla's do not
 * burn either) and every den block, because a fight must not burn a dungeon's floor and walls away. Furniture and the
 * silk nest answer for themselves in their own classes.
 */
public final class ModFlammability {
    private ModFlammability() {}

    /** Call once, in common setup, on the main thread. */
    public static void register() {
        logs(ModNature.SKYWOOD_LOG, ModNature.SKYWOOD_WOOD, ModNature.STRIPPED_SKYWOOD_LOG, ModNature.STRIPPED_SKYWOOD_WOOD,
                ModNature.BAOBAB_LOG, ModNature.BAOBAB_WOOD, ModNature.STRIPPED_BAOBAB_LOG, ModNature.STRIPPED_BAOBAB_WOOD,
                ModNature.THORNWOOD_LOG, ModNature.THORNWOOD_WOOD, ModNature.STRIPPED_THORNWOOD_LOG,
                ModNature.STRIPPED_THORNWOOD_WOOD, ModNature.SPIRIT_BAMBOO_BLOCK);
        planks(ModNature.SKYWOOD_PLANKS, ModNature.SKYWOOD_SLAB, ModNature.SKYWOOD_STAIRS, ModNature.SKYWOOD_FENCE,
                ModNature.SKYWOOD_FENCE_GATE,
                ModNature.BAOBAB_PLANKS, ModNature.BAOBAB_SLAB, ModNature.BAOBAB_STAIRS, ModNature.BAOBAB_FENCE,
                ModNature.BAOBAB_FENCE_GATE,
                ModNature.THORNWOOD_PLANKS, ModNature.THORNWOOD_SLAB, ModNature.THORNWOOD_STAIRS, ModNature.THORNWOOD_FENCE,
                ModNature.THORNWOOD_FENCE_GATE,
                ModNature.SPIRIT_BAMBOO_PLANKS, ModNature.SPIRIT_BAMBOO_SLAB, ModNature.SPIRIT_BAMBOO_STAIRS,
                ModNature.SPIRIT_BAMBOO_FENCE, ModNature.SPIRIT_BAMBOO_FENCE_GATE,
                ModNature.REED_BASKET, ModNature.BRIDGE_BOARD, ModNature.ROPE_RAIL,
                ModStreetscape.BOARDWALK_PLANKS, ModStreetscape.BOARDWALK_SLAB, ModStreetscape.BOARDWALK_RAILING,
                ModStreetscape.FLOWER_BOX, ModStreetscape.WAGON_BED, ModStreetscape.WAGON_WHEEL,
                ModStreetscape.SMALL_WAGON_WHEEL, ModStreetscape.WAGON_SHAFT, ModBlocks.COACH_PANEL_TEAK, ModBlocks.COACH_TABLE, ModBlocks.COACH_SEAT);
        leavesAndCloth(ModNature.SKYWOOD_LEAVES, ModNature.BAOBAB_LEAVES, ModNature.THORNWOOD_LEAVES,
                ModNature.SPIRIT_BAMBOO_LEAVES,
                ModStreetscape.RED_AWNING, ModStreetscape.GREEN_AWNING, ModStreetscape.BLUE_AWNING,
                ModStreetscape.GREEN_PARASOL, ModStreetscape.OCHRE_PARASOL, ModStreetscape.GRAIN_SACKS);
        plants(ModNature.BLOOD_GRASS, ModNature.TALL_BLOOD_GRASS, ModNature.THORNWOOD_THORNS, ModNature.FIREFLY_BUSH,
                ModNature.ELFBELL, ModNature.SNOWCOTTON, ModNature.WINDPLUME, ModNature.RICE,
                ModNature.BRACKEN, ModNature.EMBERLEAF, ModNature.DOGROSE, ModNature.MOORBELL,
                ModNature.SILVERBRUSH, ModNature.JUNIPER, ModNature.BROADFAN, ModNature.MIREWILLOW);
    }

    @SafeVarargs
    private static void logs(RegistryObject<Block>... blocks) {
        set(5, 5, blocks);
    }

    @SafeVarargs
    private static void planks(RegistryObject<Block>... blocks) {
        set(5, 20, blocks);
    }

    @SafeVarargs
    private static void leavesAndCloth(RegistryObject<Block>... blocks) {
        set(30, 60, blocks);
    }

    @SafeVarargs
    private static void plants(RegistryObject<Block>... blocks) {
        set(60, 100, blocks);
    }

    private static void set(int catches, int burns, RegistryObject<Block>[] blocks) {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (RegistryObject<Block> block : blocks) fire.setFlammable(block.get(), catches, burns);
    }
}
