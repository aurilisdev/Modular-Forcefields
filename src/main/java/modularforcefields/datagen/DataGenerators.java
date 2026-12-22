package modularforcefields.datagen;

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
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import voltaic.datagen.utils.client.BaseLangKeyProvider;

/**
 * MC 26.3 port (mirrors nuclearscience.datagen.DataGenerators and electrodynamics): the
 * block loot tables and the recipe provider are no longer DataProviders wired through
 * GatherDataEvent.Client - they ride the shared registry-entries pipeline via
 * GatherDataRegistryEntriesEvent (lootTable(...)/recipe(...) hooks). MFFS contributes no
 * worldgen or damage-type registries of its own, so there is no .add(...) here. Client
 * assets and the tag providers still run from GatherDataEvent.Client in one clientData
 * run, as before; getLookupProvider() is gone and the reloadable lookup chain now covers
 * the tag providers.
 */
@EventBusSubscriber(modid = ModularForcefields.ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherDataRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.lootTable(new LootTableProvider.SubProviderEntry(MFFSLootTablesProvider::new,
            LootContextParamSets.BLOCK))
            .recipe(MFFSRecipeProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {

        DataGenerator generator = event.getGenerator();

        PackOutput output = generator.getPackOutput();

        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getReloadableLookupProvider();

        MFFSTagsProvider.addTagProviders(event, output, lookupProvider);

        // --- client assets ---

        event.addProvider(new MFFSBlockStateProvider(output));
        event.addProvider(new MFFSItemModelsProvider(output));
        event.addProvider(new MFFSLangKeyProvider(output, BaseLangKeyProvider.Locale.EN_US));
        event.addProvider(new MFFSSoundProvider(output));

    }

}