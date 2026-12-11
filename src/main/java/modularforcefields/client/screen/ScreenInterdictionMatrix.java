package modularforcefields.client.screen;

import modularforcefields.common.inventory.container.ContainerInterdictionMatrix;
import modularforcefields.common.tile.TileInterdictionMatrix;
import modularforcefields.prefab.utils.MFFSTextUtils;
import modularforcefields.registers.ModularForcefieldsFluids;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.types.ScreenComponentMultiLabel;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentFluidGauge;

public class ScreenInterdictionMatrix extends GenericScreen<ContainerInterdictionMatrix> {
    public ScreenInterdictionMatrix(ContainerInterdictionMatrix container, Inventory playerInventory, Component title) {
	super(container, playerInventory, title);
	addComponent(new ScreenComponentFluidGauge(() -> {
	    TileInterdictionMatrix matrix = container.getSafeHost().orElse(null);
	    if (matrix != null) {
		FluidTank tank = new FluidTank(matrix.fortronCapacity.getValue());
		tank.setFluid(new FluidStack(ModularForcefieldsFluids.FLUID_FORTRON, matrix.fortron.getValue()));
		return tank;
	    }
	    return null;
	}, 8, 60));
	addComponent(new ScreenComponentMultiLabel(0, 0, matrixStack -> {
	    if (container.getSafeHost().orElse(null) instanceof TileInterdictionMatrix matrix) {
		matrixStack.drawString(font,
			MFFSTextUtils.gui("fortrondevice.transfer", ChatFormatter
				.getChatDisplayShort((int) (matrix.getFortronUse() / 1000.0 * 20), DisplayUnits.BUCKETS)
				.append(" / s")),
			25, 105, 0xFF404040, false);
		matrixStack.drawString(font, MFFSTextUtils.gui("fortrondevice.linked", matrix.getConnections()), 25, 95,
			0xFF404040, false);
		matrixStack.drawString(font, MFFSTextUtils.gui("fortrondevice.frequency", matrix.getFrequency()), 25,
			85, 0xFF404040, false);
	    }
	}));
	imageHeight += 51;
	inventoryLabelY += 51;
    }
}