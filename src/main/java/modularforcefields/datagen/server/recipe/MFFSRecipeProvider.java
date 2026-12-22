package modularforcefields.datagen.server.recipe;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;
import modularforcefields.datagen.server.recipe.vanilla.MFFSCraftingTableRecipes;
import voltaic.datagen.utils.server.recipe.BaseRecipeProvider;

/**
 * MC 26.3 port (mirrors nuclearscience.datagen...NuclearScienceRecipeProvider).
 *
 * RecipeProvider.Runner is gone and providers are no longer DataProviders - the datapack
 * registry gatherer builds this one via .recipe(...) with the recipe and advancement
 * bootstrap contexts, wired in modularforcefields.datagen.DataGenerators. The generator
 * list lives directly in addRecipes(), exactly like Voltaic's, Electrodynamics' and
 * Nuclear Science's ports.
 */
public class MFFSRecipeProvider extends BaseRecipeProvider {

    public MFFSRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements);
    }

    @Override
    public void addRecipes() {
        generators.add(new MFFSCraftingTableRecipes());
    }

}