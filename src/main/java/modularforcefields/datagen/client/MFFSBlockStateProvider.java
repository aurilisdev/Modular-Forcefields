package modularforcefields.datagen.client;

import modularforcefields.ModularForcefields;
import modularforcefields.common.block.SubtypeMFFSMachine;
import modularforcefields.registers.ModularForcefieldsBlocks;
import net.minecraft.data.PackOutput;
import voltaic.datagen.utils.client.BaseBlockstateProvider;

public class MFFSBlockStateProvider extends BaseBlockstateProvider {

    // 1.21.4: the ExistingFileHelper constructor parameter is gone along with the
    // helper,
    // the registration hook was renamed from registerStatesAndModels() to
    // registerModels(),
    // and BaseModelProvider declares getName() abstract so every provider supplies
    // one.
    public MFFSBlockStateProvider(PackOutput output) {
	super(output, ModularForcefields.ID);
	models.layeredBlockModels("coercionderiveron", "fortroncapacitoron", "interdictionmatrixon");
    }

    @Override
    public String getName() {
	return "Block States: " + modID;
    }

    @Override
    protected void registerModels() {

	simpleBlock(ModularForcefieldsBlocks.BLOCK_FORTRONFIELD.get(),
		existingBlock(ModularForcefieldsBlocks.BLOCK_FORTRONFIELD), false);

	horrRotatedBlock(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.biometricidentifier),
		existingBlock(
			ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.biometricidentifier)),
		true);
	horrRotatedLitBlock(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.fortroncapacitor),
		existingBlock(
			ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.fortroncapacitor)),
		existingBlock(blockLoc("fortroncapacitoron")), true);
	horrRotatedLitBlock(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.coercionderiver),
		existingBlock(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.coercionderiver)),
		existingBlock(blockLoc("coercionderiveron")), 90, 0, true);
	horrRotatedLitBlock(
		ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.fortronfieldprojector),
		existingBlock(
			ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.fortronfieldprojector)),
		existingBlock(blockLoc("fortronfieldprojector")), true);
	horrRotatedLitBlock(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.interdictionmatrix),
		existingBlock(
			ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(SubtypeMFFSMachine.interdictionmatrix)),
		existingBlock(blockLoc("interdictionmatrixon")), true);

    }

}
