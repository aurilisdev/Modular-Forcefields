package modularforcefields.client.render;

import java.util.Set;

import modularforcefields.common.block.BlockFortronField;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;

/**
 * Tint resolver for the Fortron field block.
 * 
 * <p>
 * Lives in the client package on purpose: it implements
 * {@link BlockTintSource}, a client-only Minecraft type. 1.21.8 no longer
 * strips {@code @OnlyIn} members at runtime, so a dedicated server that
 * reflects over a common class reaching this type fails to load the mod
 * outright with
 * {@code NoClassDefFoundError: net/minecraft/client/color/block/BlockTintSource}.
 * Everything that touches it has to stay behind {@code Dist.CLIENT}.
 *
 * <p>
 * MC 26.1: BlockColor is gone; block tints are BlockTintSource implementations
 * registered per tint layer (RegisterColorHandlersEvent.BlockTintSources). The
 * old handler ignored getter/pos/tint, so the default colorInWorld delegates
 * here.
 */
public class BlockColorFortronField implements BlockTintSource {

    @Override
    public int color(BlockState state) {
	// MapColor stores RGB. Keep the tint opaque so the field texture supplies the
	// alpha.
	return ARGB.opaque(MapColor.DYE_TO_DEFAULT_COLOR.pick(state.getValue(BlockFortronField.COLOR)).col);
    }

    @Override
    public Set<Property<?>> relevantProperties() {
	return Set.of(BlockFortronField.COLOR);
    }
}