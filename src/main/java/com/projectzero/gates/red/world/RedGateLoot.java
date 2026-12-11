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
 * Populates rank-scaled loot caches and the Sealed Vault chests inside Red Gate Worlds (§9).
 */
public final class RedGateLoot {
    private RedGateLoot() {}

    public static void placeCache(ServerLevel level, BlockPos pos, GateRank rank, boolean vaultChest, RandomSource rng) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;

        int rolls = vaultChest ? 7 : 4;
        Item crystal = crystalFor(rank);
        chest.setItem(0, new ItemStack(crystal, vaultChest ? 4 + rng.nextInt(4) : 2 + rng.nextInt(3)));
        if (vaultChest) {
            chest.setItem(1, new ItemStack(ModItems.AWAKENING_SHARD.get(), 1 + rng.nextInt(2)));
        }

        int slot = vaultChest ? 2 : 1;
        for (int i = 0; i < rolls && slot < chest.getContainerSize(); i++) {
            ItemStack reward = rollItem(rank, vaultChest, rng);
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

    private static ItemStack rollItem(GateRank rank, boolean vault, RandomSource rng) {
        int pick = rng.nextInt(10);
        return switch (pick) {
            case 0 -> new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 3 + rank.ordinal() * 2);
            case 1 -> new ItemStack(Items.GOLDEN_APPLE, vault ? 3 : 1);
            case 2 -> new ItemStack(Items.DIAMOND, vault ? 3 + rng.nextInt(3) : 1 + rng.nextInt(2));
            case 3 -> new ItemStack(Items.PRISMARINE_CRYSTALS, 4 + rng.nextInt(6));
            case 4 -> new ItemStack(ModItems.SUN_OIL.get(), 1);
            case 5 -> new ItemStack(ModItems.FROST_OIL.get(), 1);
            case 6 -> new ItemStack(ModItems.CLEAR_BREATH_PILL.get(), 2);
            case 7 -> new ItemStack(ModItems.LIGHT_BODY_PILL.get(), 2);
            case 8 -> new ItemStack(Items.EMERALD, 3 + rank.ordinal());
            default -> new ItemStack(Items.AMETHYST_SHARD, 4 + rng.nextInt(5));
        };
    }
}
