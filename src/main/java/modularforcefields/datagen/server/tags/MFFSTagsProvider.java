package modularforcefields.datagen.server.tags;

import java.util.concurrent.CompletableFuture;

import modularforcefields.datagen.server.tags.types.MFFSBlockTagsProvider;
import modularforcefields.datagen.server.tags.types.MFFSItemTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public class MFFSTagsProvider {

    // 1.21.4: must go through the event's addProvider(T). DataGenerator.addProvider
    // still
    // requires the leading boolean and is not what GatherDataEvent exposes. The
    // ExistingFileHelper parameter is gone along with the helper itself.
    public static void addTagProviders(GatherDataEvent.Client event, PackOutput output,
	    CompletableFuture<HolderLookup.Provider> lookupProvider) {
	MFFSBlockTagsProvider blockProvider = new MFFSBlockTagsProvider(output, lookupProvider);
	event.addProvider(blockProvider);
	// 1.21.8: NeoForge's ItemTagsProvider resolves the block-tag side on its own,
	// so the block
	// provider is no longer threaded into the item provider. Registering it first
	// keeps the historical
	// ordering.
	event.addProvider(new MFFSItemTagsProvider(output, lookupProvider));
    }

}
