package modularforcefields.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import modularforcefields.ModularForcefields;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

public class MFFSItemTagsProvider extends ItemTagsProvider {

    // 1.21.4: the trailing ExistingFileHelper constructor argument is gone along
    // with the
    // helper itself.
    //
    // 1.21.8: net.minecraft.data.tags.ItemTagsProvider no longer exists -
    // NeoForge's own
    // net.neoforged.neoforge.common.data.ItemTagsProvider replaces it and reads the
    // block-tag side
    // itself, so the BlockTagsProvider/contentsGetter argument is gone too (same as
    // Nuclear Science).
    // This provider intentionally adds no tags; it exists so the item-tag file is
    // still written.
    public MFFSItemTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
	super(output, lookupProvider, ModularForcefields.ID);
    }

    @Override
    protected void addTags(Provider provider) {

    }

}
