package modularforcefields.datagen.client;

import modularforcefields.ModularForcefields;
import modularforcefields.registers.ModularForcefieldsItems;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import voltaic.datagen.utils.client.BaseItemModelsProvider;

public class MFFSItemModelsProvider extends BaseItemModelsProvider {

    // 1.21.4: the ExistingFileHelper constructor parameter is gone along with the
    // helper,
    // and BaseModelProvider declares getName() abstract so every provider supplies
    // one.
    public MFFSItemModelsProvider(PackOutput output) {
	super(output, ModularForcefields.ID);
    }

    @Override
    public String getName() {
	return "Item Models: " + modID;
    }

    @Override
    protected void registerModels() {

	layeredItem(ModularForcefieldsItems.ITEM_IDENTIFICATIONCARD, Parent.GENERATED, itemLoc("identificationcard"));
	layeredItem(ModularForcefieldsItems.ITEM_FREQUENCYCARD, Parent.GENERATED, itemLoc("frequencycard"));
	layeredItem(ModularForcefieldsItems.ITEM_FOCUSMATRIX, Parent.GENERATED, itemLoc("focusmatrix"));

	for (Item item : ModularForcefieldsItems.ITEMS_MODULE.getAllValues()) {
	    layeredItem(item, Parent.GENERATED, itemLoc("module/" + name(item)));
	}

    }

}
