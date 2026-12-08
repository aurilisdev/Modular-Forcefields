package modularforcefields.registers;

import java.util.ArrayList;
import java.util.List;

import modularforcefields.ModularForcefields;
import modularforcefields.common.block.SubtypeMFFSMachine;
import modularforcefields.common.item.ItemFortronFrequencyCard;
import modularforcefields.common.item.ItemIdentificationCard;
import modularforcefields.common.item.ItemModule;
import modularforcefields.common.item.subtype.SubtypeModule;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import voltaic.api.creativetab.CreativeTabSupplier;
import voltaic.api.registration.BulkDeferredHolder;
import voltaic.common.blockitem.BlockItemDescriptable;
import voltaic.common.item.ItemVoltaic;

public class ModularForcefieldsItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ModularForcefields.ID);

    /*
     * 1.21.4: every Item now requires Properties.setId(...) - NeoForge consumes the
     * registry key inside Item.<init>, so a missing id throws "Item id not set" at
     * registration time rather than failing to compile. DeferredRegister's
     * Function<ResourceLocation, ...> overloads inject the namespace-prefixed id,
     * and this helper puts it on the properties. Block items are exempt: Volt's
     * BlockItemVoltaic derives the item id from the block key itself.
     */
    private static Item.Properties itemProps(ResourceLocation id) {
	return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    public static final BulkDeferredHolder<Item, BlockItemDescriptable, SubtypeMFFSMachine> ITEMS_MFFSMACHINE = new BulkDeferredHolder<>(
	    SubtypeMFFSMachine.values(),
	    subtype -> ITEMS.register(subtype.tag(),
		    () -> new BlockItemDescriptable(ModularForcefieldsBlocks.BLOCKS_MFFSMACHINE.getValue(subtype),
			    new Item.Properties(), ModularForcefieldsCreativeTabs.MAIN)));
    public static final BulkDeferredHolder<Item, ItemModule, SubtypeModule> ITEMS_MODULE = new BulkDeferredHolder<>(
	    SubtypeModule.values(), subtype -> ITEMS.register(subtype.tag(),
		    id -> new ItemModule(subtype, itemProps(id), ModularForcefieldsCreativeTabs.MAIN)));
    public static final DeferredHolder<Item, Item> ITEM_FOCUSMATRIX = ITEMS.register("focusmatrix",
	    id -> new ItemVoltaic(itemProps(id), ModularForcefieldsCreativeTabs.MAIN));
    public static final DeferredHolder<Item, Item> ITEM_IDENTIFICATIONCARD = ITEMS.register("identificationcard",
	    id -> new ItemIdentificationCard(itemProps(id).stacksTo(1)));
    public static final DeferredHolder<Item, Item> ITEM_FREQUENCYCARD = ITEMS.register("frequencycard",
	    id -> new ItemFortronFrequencyCard(itemProps(id).stacksTo(1)));

    @EventBusSubscriber(value = Dist.CLIENT, modid = ModularForcefields.ID)
    private static class MFFSCreativeRegistry {

	@SubscribeEvent
	public static void registerItems(BuildCreativeModeTabContentsEvent event) {

	    ITEMS.getEntries().forEach(reg -> {

		CreativeTabSupplier supplier = (CreativeTabSupplier) reg.get();

		if (supplier.hasCreativeTab() && supplier.isAllowedInCreativeTab(event.getTab())) {
		    List<ItemStack> toAdd = new ArrayList<>();
		    supplier.addCreativeModeItems(event.getTab(), toAdd);
		    event.acceptAll(toAdd);
		}

	    });

	}

    }
}
