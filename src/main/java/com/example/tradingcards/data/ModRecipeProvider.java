package com.example.tradingcards.data;

import java.util.concurrent.CompletableFuture;

import com.example.tradingcards.registry.ModItems;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Items;

/** Generates the mod's crafting recipes. */
public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        // A book dyed blue becomes a binder to file cards in.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.CARD_BINDER.get())
                .requires(Items.BOOK)
                .requires(Items.BLUE_DYE)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .save(recipeOutput);
    }
}
