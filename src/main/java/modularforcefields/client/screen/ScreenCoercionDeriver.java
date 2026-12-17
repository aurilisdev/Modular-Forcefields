package modularforcefields.client.screen;

import modularforcefields.common.inventory.container.ContainerCoercionDeriver;
import modularforcefields.common.tile.TileCoercionDeriver;
import modularforcefields.prefab.utils.MFFSTextUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.types.ScreenComponentMultiLabel;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentFluidGauge;
import voltaic.prefab.screen.component.types.guitab.ScreenComponentElectricInfo;
import voltaic.prefab.screen.component.utils.AbstractScreenComponentInfo;

public class ScreenCoercionDeriver extends GenericScreen<ContainerCoercionDeriver> {
    public ScreenCoercionDeriver(ContainerCoercionDeriver container, Inventory playerInventory, Component title) {
	// MC 26.1: imageWidth/imageHeight are final constructor parameters of
	// AbstractContainerScreen now - the +40 resize goes through the 5-arg super
	// instead of field assignment. inventoryLabelY is derived as imageHeight - 94,
	// which reproduces the old "default + 40" position exactly.
	super(container, playerInventory, title, 176, 166 + 40);
	addComponent(new ScreenComponentFluidGauge(() -> {
	    TileCoercionDeriver deriver = container.getSafeHost().orElse(null);
	    return deriver != null ? deriver.fortronTank : null;
	}, 8, 27));
	addComponent(new ScreenComponentElectricInfo(-AbstractScreenComponentInfo.SIZE + 1, 2)
		.wattage(electro -> electro.getHolder() instanceof TileCoercionDeriver deriver
			? (double) deriver.fortron.getValue()
			: 0));
	addComponent(new ScreenComponentMultiLabel(0, 0, matrixStack -> {
	    if (container.getSafeHost().orElse(null) instanceof TileCoercionDeriver deriver) {
		matrixStack.text(font,
			MFFSTextUtils.gui("fortrondevice.transfer", ChatFormatter
				.getChatDisplayShort((int) (deriver.getTransfer() / 1000.0 * 20), DisplayUnits.BUCKETS)
				.append(" / s")),
			25, 65, 0xFF404040, false);
		matrixStack.text(font, MFFSTextUtils.gui("fortrondevice.linked", deriver.getConnections()), 25,
			55, 0xFF404040, false);
		matrixStack.text(font,
			MFFSTextUtils.gui("fortrondevice.usage",
				ChatFormatter.getChatDisplayShort(deriver.getTransfer() * 20, DisplayUnits.WATT)),
			25, 45, 0xFF404040, false);
		matrixStack.text(font, MFFSTextUtils.gui("fortrondevice.frequency", deriver.getFrequency()), 25,
			35, 0xFF404040, false);
	    }
	}));
    }
}