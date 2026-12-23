package com.projectzero.compat.jei;

import com.projectzero.ProjectZero;
import com.projectzero.awakening.ShardVesselService;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.RuneItem;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * JEI support (DESIGN-DOCUMENT §14). JEI finds this class by its annotation; nothing else in the mod may refer to this
 * package, so the mod runs the same without JEI. Crafting, smelting and stonecutting recipes need no code: JEI reads
 * them from the recipe manager.
 */
@JeiPlugin
public final class ProjectZeroJeiPlugin implements IModPlugin {
    private static final RecipeType<StationRecipe> RUNELOOM = station("runeloom");
    private static final RecipeType<StationRecipe> SKILL_WORKBENCH = station("skill_workbench");
    private static final RecipeType<StationRecipe> SHARD_VESSEL = station("shard_vessel");

    private static RecipeType<StationRecipe> station(String name) {
        return RecipeType.create(ProjectZero.MOD_ID, name, StationRecipe.class);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ProjectZero.id("jei");
    }

    /** Items whose kind lives in a data component: without this JEI would treat every rune or skillbook as one item. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        subtype(registration, ModItems.SCHOOL_RUNE.get(), RuneItem::element);
        subtype(registration, ModItems.SCHOOL_STITCH.get(), RuneItem::element);
        subtype(registration, ModItems.SKILLBOOK.get(), s -> s.get(ModDataComponents.SKILL_ID.get()));
        subtype(registration, ModItems.AWAKENING_SHARD.get(), ShardVesselService::getShardTier);
        for (Item piece : MageArmor.allItems()) {
            subtype(registration, piece, s -> MageArmor.set(s).id() + (MageArmor.ascendant(s) ? "+ascendant" : ""));
        }
    }

    private static void subtype(ISubtypeRegistration registration, Item item, Function<ItemStack, Object> kind) {
        registration.registerSubtypeInterpreter(item, new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack stack, UidContext context) {
                return kind.apply(stack);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return String.valueOf(kind.apply(stack));
            }
        });
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        registration.addExtraItemStacks(StationRecipes.extraItems());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new StationCategory(RUNELOOM, ModItems.RUNELOOM.get(), gui),
                new StationCategory(SKILL_WORKBENCH, ModItems.SKILL_WORKBENCH.get(), gui),
                new StationCategory(SHARD_VESSEL, ModItems.SHARD_VESSEL.get(), gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(RUNELOOM, StationRecipes.runeloom());
        registration.addRecipes(SKILL_WORKBENCH, StationRecipes.skillWorkbench());
        registration.addRecipes(SHARD_VESSEL, StationRecipes.shardVessel());
        for (ItemLike item : List.of(ModItems.GUILD_CHEST.get(), ModItems.MANA_CRYSTAL_SHARD.get(),
                ModItems.AWAKENING_SHARD.get(), ModItems.BOUNTY_SLIP.get(), ModItems.HUNTER_LICENSE.get())) {
            registration.addIngredientInfo(item, Component.translatable(item.asItem().getDescriptionId() + ".jei"));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.RUNELOOM.get(), RUNELOOM);
        registration.addRecipeCatalyst(ModItems.SKILL_WORKBENCH.get(), SKILL_WORKBENCH);
        registration.addRecipeCatalyst(ModItems.SHARD_VESSEL.get(), SHARD_VESSEL);
    }
}
