package modularforcefields.client.render;

import javax.annotation.Nullable;

import modularforcefields.common.block.BlockFortronField;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tint resolver for the Fortron field block.
 * 
 * <p>
 * Lives in the client package on purpose: it implements {@link BlockColor}, a
 * client-only Minecraft type. 1.21.8 no longer strips {@code @OnlyIn} members
 * at runtime, so a dedicated server that reflects over a common class reaching
 * this type fails to load the mod outright with
 * {@code NoClassDefFoundError: net/minecraft/client/color/block/BlockColor}.
 * Everything that touches it has to stay behind {@code Dist.CLIENT}.
 */
public class BlockColorFortronField implements BlockColor {

    @Override
    public int getColor(BlockState state, @Nullable BlockAndTintGetter getter, @Nullable BlockPos pos, int tint) {
	return state.getValue(BlockFortronField.COLOR).getMapColor().col;
    }
}