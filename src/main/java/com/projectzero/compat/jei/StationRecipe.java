package com.projectzero.compat.jei;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * One job at a Project Zero work station, as JEI shows it. The stations work on held items in code, not through
 * vanilla recipes, so these are built from the same rule constants in {@link StationRecipes}.
 *
 * <p>When {@code inputs.get(0)} and {@code output} list the same number of variants (the ten robe sets, say), entry
 * {@code i} of one becomes entry {@code i} of the other and JEI cycles them together.
 */
public record StationRecipe(ResourceLocation id, List<List<ItemStack>> inputs, List<ItemStack> output, Component note) {
    public boolean variantsLinked() {
        return output.size() > 1 && inputs.get(0).size() == output.size();
    }
}
