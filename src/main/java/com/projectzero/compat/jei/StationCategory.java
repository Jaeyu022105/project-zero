package com.projectzero.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** JEI page of one work station: the held items in a row, an arrow, the result, and how to do it underneath. */
final class StationCategory implements IRecipeCategory<StationRecipe> {
    private static final int WIDTH = 160;
    private static final int HEIGHT = 74;
    private static final int SLOT = 20;
    private static final int TOP = 5;
    private static final int ARROW_X = 74;
    private static final int OUTPUT_X = 112;
    private static final int NOTE_Y = 30;
    private static final int NOTE_COLOR = 0xFF404040;

    private final RecipeType<StationRecipe> type;
    private final Component title;
    private final IDrawable icon;

    StationCategory(RecipeType<StationRecipe> type, ItemLike station, IGuiHelper gui) {
        this.type = type;
        this.title = new ItemStack(station).getHoverName();
        this.icon = gui.createDrawableItemLike(station);
    }

    @Override
    public RecipeType<StationRecipe> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public ResourceLocation getRegistryName(StationRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, StationRecipe recipe, IFocusGroup focuses) {
        IRecipeSlotBuilder first = null;
        List<List<ItemStack>> inputs = recipe.inputs();
        int x = ARROW_X - 8 - inputs.size() * SLOT;
        for (List<ItemStack> choices : inputs) {
            IRecipeSlotBuilder slot = builder.addInputSlot(x, TOP).setStandardSlotBackground().addItemStacks(choices);
            if (first == null) first = slot;
            x += SLOT;
        }
        IRecipeSlotBuilder output = builder.addOutputSlot(OUTPUT_X, TOP).setOutputSlotBackground().addItemStacks(recipe.output());
        if (recipe.variantsLinked()) builder.createFocusLink(first, output);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, StationRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(ARROW_X, TOP);
        builder.addText(recipe.note(), WIDTH - 4, HEIGHT - NOTE_Y).setPosition(2, NOTE_Y).setColor(NOTE_COLOR);
    }
}
