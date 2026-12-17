package modularforcefields.common.item;

import java.util.function.Consumer;

import modularforcefields.prefab.utils.MFFSTextUtils;
import modularforcefields.registers.ModularForcefieldsCreativeTabs;
import modularforcefields.registers.ModularForcefieldsDataComponentTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import voltaic.common.item.ItemVoltaic;

public class ItemIdentificationCard extends ItemVoltaic {

    public ItemIdentificationCard(Properties pProperties) {
	super(pProperties, ModularForcefieldsCreativeTabs.MAIN);
    }

    public void onUsage(Player player, ItemStack stack) {
	stack.set(ModularForcefieldsDataComponentTypes.UUID, player.getUUID());
	stack.set(ModularForcefieldsDataComponentTypes.NAME, player.getName().getString());
	// MC 26.1: Player#displayClientMessage is gone; sendSystemMessage replaces it
	// (same substitution as Electrodynamics' ItemMultimeter).
	player.sendSystemMessage(MFFSTextUtils.chatMessage("identificationcard.text", player.getName()));
    }

    /*
     * 1.21.4: InteractionResultHolder was deleted - Item.use now returns a plain
     * InteractionResult. Behaviour is unchanged: stamp the card, then defer to
     * super.
     */
    @Override
    public InteractionResult use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
	onUsage(pPlayer, pPlayer.getItemInHand(pUsedHand));
	return super.use(pLevel, pPlayer, pUsedHand);
    }

    @Override
    public InteractionResult useOn(UseOnContext pContext) {
	Player player = pContext.getPlayer();
	if (player != null)
	    onUsage(player, pContext.getItemInHand());
	return super.useOn(pContext);
    }

    /*
     * 1.21.5: the tooltip list was replaced by a Consumer<Component> sink plus a
     * TooltipDisplay, so lines are emitted with accept(...) instead of
     * list.add(...).
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    Consumer<Component> tooltips, TooltipFlag tooltipFlag) {
	super.appendHoverText(stack, context, display, tooltips, tooltipFlag);
	if (stack.has(ModularForcefieldsDataComponentTypes.NAME)) {
	    tooltips.accept(MFFSTextUtils.chatMessage("identificationcard.id",
		    stack.get(ModularForcefieldsDataComponentTypes.NAME)));
	}
    }
}
