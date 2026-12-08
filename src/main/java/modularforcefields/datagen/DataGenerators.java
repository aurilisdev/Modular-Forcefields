package modularforcefields.datagen;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import modularforcefields.ModularForcefields;
import modularforcefields.datagen.client.MFFSBlockStateProvider;
import modularforcefields.datagen.client.MFFSItemModelsProvider;
import modularforcefields.datagen.client.MFFSLangKeyProvider;
import modularforcefields.datagen.client.MFFSSoundProvider;
import modularforcefields.datagen.server.MFFSLootTablesProvider;
import modularforcefields.datagen.server.recipe.MFFSRecipeProvider;
import modularforcefields.datagen.server.tags.MFFSTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import voltaic.datagen.utils.client.BaseLangKeyProvider;

/**
 * MC 1.21.4 split datagen into GatherDataEvent.Client / GatherDataEvent.Server
 * and replaced the Gradle "data" run with clientData / serverData. Split
 * generation is supported but discouraged (two runs, two output folders), so
 * Modular Forcefields - like Voltaic, Electrodynamics and Nuclear Science -
 * generates BOTH client assets and server data from one clientData run via
 * GatherDataEvent.Client.
 *
 * Consequences of the split applied here: - event.includeClient() /
 * event.includeServer() were removed; the run type alone decides what runs, so
 * the two if-blocks collapsed into one. - event.getExistingFileHelper() was
 * removed together with net.neoforged.neoforge.common.data.ExistingFileHelper;
 * no helper is threaded in. - addProvider no longer takes a leading boolean
 * "enabled" flag, and it hangs off the event rather than the DataGenerator. -
 * the listener is registered on the client dist only, since it hangs off
 * GatherDataEvent.Client.
 */
@EventBusSubscriber(modid = ModularForcefields.ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {

	PackOutput output = event.getGenerator().getPackOutput();

	CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

	// --- server data (now generated from the same clientData run) ---

	event.addProvider(new LootTableProvider(output, Collections.emptySet(), List
		.of(new LootTableProvider.SubProviderEntry(MFFSLootTablesProvider::new, LootContextParamSets.BLOCK)),
		lookupProvider));
	event.addProvider(new MFFSRecipeProvider(output, lookupProvider));
	MFFSTagsProvider.addTagProviders(event, output, lookupProvider);

	// --- client assets ---

	event.addProvider(new MFFSBlockStateProvider(output));
	event.addProvider(new MFFSItemModelsProvider(output));
	event.addProvider(new MFFSLangKeyProvider(output, BaseLangKeyProvider.Locale.EN_US));
	event.addProvider(new MFFSSoundProvider(output));

    }

}