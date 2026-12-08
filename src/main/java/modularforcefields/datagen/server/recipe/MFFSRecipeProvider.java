package modularforcefields.datagen.server.recipe;

import java.util.concurrent.CompletableFuture;

import modularforcefields.datagen.server.recipe.vanilla.MFFSCraftingTableRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import voltaic.datagen.utils.server.recipe.BaseRecipeProvider;

/**
 * MC 1.21.4 port.
 *
 * RecipeProvider is no longer a DataProvider, so DataGenerators can no longer
 * hand it to addProvider directly. RecipeProvider.Runner is the DataProvider
 * now: it owns the PackOutput and creates the real provider once the registry
 * lookup future completes. This mirrors NeoForge's own
 * NeoForgeRecipeProvider.Runner and the Voltaic / Electrodynamics / Nuclear
 * Science ports.
 *
 * The generator list moved into the inner provider, because BaseRecipeProvider
 * already owns generators plus the registries/output those
 * AbstractRecipeGenerator instances need.
 */
public class MFFSRecipeProvider extends RecipeProvider.Runner {

    public MFFSRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
	super(output, lookupProvider);
    }

    @Override
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
	return new MFFSRecipes(registries, output);
    }

    @Override
    public String getName() {
	return "Modular Forcefields Recipes";
    }

    private static class MFFSRecipes extends BaseRecipeProvider {

	protected MFFSRecipes(HolderLookup.Provider registries, RecipeOutput output) {
	    super(registries, output);
	}

	@Override
	public void addRecipes() {
	    generators.add(new MFFSCraftingTableRecipes());
	}

    }

}