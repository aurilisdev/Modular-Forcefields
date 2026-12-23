package modularforcefields.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import modularforcefields.datagen.server.tags.ValueTagAppender;
import modularforcefields.registers.ModularForcefieldsBlocks;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import voltaic.common.block.BlockMachine;

public class MFFSBlockTagsProvider extends BlockTagsProvider {

    // MC 26.4: the modId constructor argument is gone; BlockTagsProvider only takes
    // (output, lookupProvider) now.
    public MFFSBlockTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
	super(output, lookupProvider);
    }

    // MC 26.2: tag datagen adds ResourceKeys, not runtime values. The covariant
    // appender keeps the
    // value-based add(...) call sites below unchanged (same pattern as
    // Electrodynamics/Nuclear-Science).
    @Override
    protected ValueTagAppender<Block> tag(TagKey<Block> tag) {
	return new ValueTagAppender<>(super.tag(tag),
		value -> ResourceKey.create(Registries.BLOCK, BuiltInRegistries.BLOCK.getKey(value)));
    }

    @Override
    protected void addTags(Provider provider) {

	tag(BlockTags.MINEABLE_WITH_PICKAXE)
		.add(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getAllValuesArray(new BlockMachine[0]));

	tag(BlockTags.NEEDS_STONE_TOOL)
		.add(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getAllValuesArray(new BlockMachine[0]));

    }

}
