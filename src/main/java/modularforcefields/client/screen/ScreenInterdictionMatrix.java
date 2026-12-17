package modularforcefields.client.screen;

import modularforcefields.common.inventory.container.ContainerInterdictionMatrix;
import modularforcefields.common.tile.TileInterdictionMatrix;
import modularforcefields.prefab.utils.MFFSTextUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.types.ScreenComponentMultiLabel;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentFluidGauge;

public class ScreenInterdictionMatrix extends GenericScreen<ContainerInterdictionMatrix> {
    public ScreenInterdictionMatrix(ContainerInterdictionMatrix container, Inventory playerInventory, Component title) {
	// MC 26.1: imageWidth/imageHeight are final constructor parameters of
	// AbstractContainerScreen now - the +51 resize goes through the 5-arg super
	// instead of field assignment (inventoryLabelY derives as imageHeight - 94).
	super(container, playerInventory, title, 176, 166 + 51);
	addComponent(new ScreenComponentFluidGauge(() -> {
	    TileInterdictionMatrix matrix = container.getSafeHost().orElse(null);
	    return matrix != null ? matrix.fortronTank : null;
	}, 8, 60));
	addComponent(new ScreenComponentMultiLabel(0, 0, matrixStack -> {
	    if (container.getSafeHost().orElse(null) instanceof TileInterdictionMatrix matrix) {
		matrixStack.text(font,
			MFFSTextUtils.gui("fortrondevice.transfer", ChatFormatter
				.getChatDisplayShort((int) (matrix.getFortronUse() / 1000.0 * 20), DisplayUnits.BUCKETS)
				.append(" / s")),
			25, 105, 0xFF404040, false);
		matrixStack.text(font, MFFSTextUtils.gui("fortrondevice.linked", matrix.getConnections()), 25, 95,
			0xFF404040, false);
		matrixStack.text(font, MFFSTextUtils.gui("fortrondevice.frequency", matrix.getFrequency()), 25,
			85, 0xFF404040, false);
	    }
	}));
    }
}