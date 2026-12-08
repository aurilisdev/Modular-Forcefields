package modularforcefields.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import modularforcefields.ModularForcefields;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

public class MFFSItemTagsProvider extends ItemTagsProvider {

    // 1.21.4: the trailing ExistingFileHelper constructor argument is gone along
    // with the
    // helper itself.
    public MFFSItemTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider,
	    BlockTagsProvider provider) {
	super(output, lookupProvider, provider.contentsGetter(), ModularForcefields.ID);
    }

    @Override
    protected void addTags(Provider provider) {

    }

}
