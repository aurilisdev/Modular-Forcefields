package modularforcefields.common.item;

import java.util.function.Consumer;

import modularforcefields.common.tile.TileFortronConnective;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import voltaic.common.item.ItemVoltaic;

public class ItemFortronFrequencyCard extends ItemVoltaic {

    public ItemFortronFrequencyCard(Properties pProperties) {
	super(pProperties, ModularForcefieldsCreativeTabs.MAIN);
    }

    public void onUsage(Player player, ItemStack stack) {
	if (!player.level().isClientSide()) {
	    int freq = stack.getOrDefault(ModularForcefieldsDataComponentTypes.FREQUENCY, 0);
	    if (player.isShiftKeyDown()) {
		freq--;
	    } else {
		freq++;
	    }
	    if (freq < 0) {
		freq = 20;
	    } else if (freq > 20) {
		freq = 0;
	    }
	    stack.set(ModularForcefieldsDataComponentTypes.FREQUENCY, freq);
	    // MC 26.1: Player#displayClientMessage is gone; sendSystemMessage replaces it
	    // (same substitution as Electrodynamics' ItemMultimeter).
	    player.sendSystemMessage(MFFSTextUtils.chatMessage("frequencycard.text", freq));
	}
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
	BlockEntity entity = context.getLevel().getBlockEntity(context.getClickedPos());
	if (entity instanceof TileFortronConnective connective) {
	    connective.setFrequency(stack.getOrDefault(ModularForcefieldsDataComponentTypes.FREQUENCY, 0));
	}
	return super.onItemUseFirst(stack, context);
    }

    /*
     * 1.21.4: InteractionResultHolder was deleted along with the
     * "use returns a holder" shape - Item.use(Level, Player, InteractionHand) now
     * returns a plain InteractionResult and the consumed stack travels in
     * SynchedEntityData/the caller's hand instead. The behaviour is unchanged: run
     * onUsage, then defer to super.
     */
    @Override
    public InteractionResult use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
	onUsage(pPlayer, pPlayer.getItemInHand(pUsedHand));
	return super.use(pLevel, pPlayer, pUsedHand);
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
	if (stack.has(ModularForcefieldsDataComponentTypes.FREQUENCY)) {
	    tooltips.accept(MFFSTextUtils.chatMessage("frequencycard.freq",
		    stack.get(ModularForcefieldsDataComponentTypes.FREQUENCY)));
	}

    }

}
