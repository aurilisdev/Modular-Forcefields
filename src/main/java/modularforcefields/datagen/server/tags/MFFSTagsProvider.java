package modularforcefields.datagen.server.tags;

import java.util.concurrent.CompletableFuture;

import modularforcefields.datagen.server.tags.types.MFFSBlockTagsProvider;
import modularforcefields.datagen.server.tags.types.MFFSItemTagsProvider;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public class MFFSTagsProvider {

    // MC 26.4: addProvider takes a factory lambda that receives the mod-bound
    // PackOutput, so no
    // shared output is held here. Registering the block provider first keeps the
    // historical
    // ordering. The ExistingFileHelper era stays gone.
    public static void addTagProviders(GatherDataEvent.Client event,
	    CompletableFuture<HolderLookup.Provider> lookupProvider) {
	event.addProvider(tagOutput -> new MFFSBlockTagsProvider(tagOutput, lookupProvider));
	// 1.21.8: NeoForge's ItemTagsProvider resolves the block-tag side on its own,
	// so the block
	// provider is no longer threaded into the item provider.
	event.addProvider(tagOutput -> new MFFSItemTagsProvider(tagOutput, lookupProvider));
    }

}
