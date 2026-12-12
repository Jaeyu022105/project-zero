package com.projectzero.gates.red.world;

import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * Populates rank-scaled loot caches inside Red Gate Worlds (§9).
 * Food is kept deliberately scarce (a little bread or dried kelp at most) so survival pressure holds.
 */
public final class RedGateLoot {
    private RedGateLoot() {}

    public static void placeCache(ServerLevel level, BlockPos pos, GateRank rank, boolean highTier, RandomSource rng) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;

        int rolls = highTier ? 6 : 4;
        Item crystal = crystalFor(rank);
        chest.setItem(0, new ItemStack(crystal, highTier ? 3 + rng.nextInt(4) : 2 + rng.nextInt(3)));
        if (highTier && rng.nextInt(3) == 0) {
            chest.setItem(1, new ItemStack(ModItems.AWAKENING_SHARD.get(), 1));
        }

        int slot = chest.getItem(1).isEmpty() ? 1 : 2;
        for (int i = 0; i < rolls && slot < chest.getContainerSize(); i++) {
            ItemStack reward = rollItem(rank, highTier, rng);
            if (!reward.isEmpty()) {
                chest.setItem(slot++, reward);
            }
        }
    }

    private static Item crystalFor(GateRank rank) {
        return switch (rank) {
            case E -> ModMaterials.MONSTER_CRYSTAL_E.get();
            case D -> ModMaterials.MONSTER_CRYSTAL_D.get();
            case C -> ModMaterials.MONSTER_CRYSTAL_C.get();
            case B -> ModMaterials.MONSTER_CRYSTAL_B.get();
            case A -> ModMaterials.MONSTER_CRYSTAL_A.get();
            case S -> ModMaterials.MONSTER_CRYSTAL_S.get();
        };
    }

    private static ItemStack rollItem(GateRank rank, boolean highTier, RandomSource rng) {
        int pick = rng.nextInt(12);
        return switch (pick) {
            case 0 -> new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 3 + rank.ordinal() * 2);
            // Scarce rations only (bread or dried kelp at most; never golden apples)
            case 1 -> rng.nextBoolean() ? new ItemStack(Items.BREAD, 1 + rng.nextInt(2))
                    : new ItemStack(Items.DRIED_KELP, 2 + rng.nextInt(2));
            case 2 -> new ItemStack(Items.DIAMOND, highTier ? 2 + rng.nextInt(3) : 1 + rng.nextInt(2));
            case 3 -> new ItemStack(Items.PRISMARINE_CRYSTALS, 4 + rng.nextInt(6));
            case 4 -> new ItemStack(ModItems.SUN_OIL.get(), 1);
            case 5 -> new ItemStack(ModItems.FROST_OIL.get(), 1);
            case 6 -> new ItemStack(ModItems.CLEAR_BREATH_PILL.get(), 1 + rng.nextInt(2));
            case 7 -> new ItemStack(ModItems.LIGHT_BODY_PILL.get(), 1 + rng.nextInt(2));
            case 8 -> new ItemStack(Items.EMERALD, 3 + rank.ordinal());
            case 9 -> new ItemStack(Items.COAL, 3 + rng.nextInt(5)); // Campfire fuel for cold lagoon nights
            case 10 -> new ItemStack(Items.STICK, 4 + rng.nextInt(5));
            default -> new ItemStack(Items.AMETHYST_SHARD, 4 + rng.nextInt(5));
        };
    }
}
