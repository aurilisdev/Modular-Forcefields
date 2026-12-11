package modularforcefields.client.screen;

import modularforcefields.common.inventory.container.ContainerFortronCapacitor;
import modularforcefields.common.tile.TileFortronCapacitor;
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

public class ScreenFortronCapacitor extends GenericScreen<ContainerFortronCapacitor> {
    public ScreenFortronCapacitor(ContainerFortronCapacitor container, Inventory playerInventory, Component title) {
	super(container, playerInventory, title);
	addComponent(new ScreenComponentFluidGauge(() -> {
	    TileFortronCapacitor capacitor = container.getSafeHost().orElse(null);
	    if (capacitor != null) {
		FluidTank tank = new FluidTank(capacitor.fortronCapacity.getValue().intValue());
		tank.setFluid(new FluidStack(ModularForcefieldsFluids.FLUID_FORTRON,
			capacitor.fortron.getValue().intValue()));
		return tank;
	    }
	    return null;
	}, 8, 27));
	addComponent(new ScreenComponentMultiLabel(0, 0, matrixStack -> {
	    if (container.getSafeHost().orElse(null) instanceof TileFortronCapacitor capacitor) {
		matrixStack.drawString(font, MFFSTextUtils.gui("fortrondevice.transfer", ChatFormatter
			.getChatDisplayShort((int) (capacitor.getTransfer() / 1000.0 * 20), DisplayUnits.BUCKETS)
			.append(" / s")), 25, 45, 0xFF404040, false);
		matrixStack.drawString(font, MFFSTextUtils.gui("fortrondevice.linked", capacitor.getConnections()), 25,
			55, 0xFF404040, false);
		matrixStack.drawString(font, MFFSTextUtils.gui("fortrondevice.frequency", capacitor.getFrequency()), 25,
			35, 0xFF404040, false);
	    }
	}));
	imageHeight += 40;
	inventoryLabelY += 40;
    }
}