package modularforcefields.common.block;

import java.util.List;

import modularforcefields.common.item.subtype.SubtypeModule;
import modularforcefields.common.tile.TileFortronFieldProjector;
import modularforcefields.common.world.FortronFieldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockFortronField extends Block {
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    // 1.21.4: NeoForge consumes the registry key inside BlockBehaviour.<init>, so a
    // block constructed without an id throws "Block id not set" at registration
    // time
    // rather than failing to compile. The id therefore has to be available before
    // the
    // super call, which means taking it as a constructor parameter (the Voltaic
    // convention - see GenericMachineBlock/BlockMultiSubnode).
    public BlockFortronField(Identifier id) {
	super(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)).mapColor(MapColor.STONE)
		.instrument(NoteBlockInstrument.BASEDRUM).strength(-1.0F, 3600000.0F).noOcclusion());
	registerDefaultState(stateDefinition.any().setValue(COLOR, DyeColor.LIGHT_BLUE));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
	super.createBlockStateDefinition(builder);
	builder.add(COLOR);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
	return 8;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
	if (getter instanceof Level level) {
	    float bound = level.isClientSide() ? 0.01f : 0.0625F;
	    List<Player> players = level.getEntities(
		    EntityTypeTest.forClass(Player.class), new AABB(pos.getX() - bound, pos.getY() - bound,
			    pos.getZ() - bound, pos.getX() + 1 + bound, pos.getY() + 1 + bound, pos.getZ() + 1 + bound),
		    t -> true);
	    for (Player player : players) {
		if (player.isCreative() || isPermitted(level, pos, player)) {
		    return Shapes.empty();
		}
	    }
	    return Shapes.box(bound, bound, bound, 1 - bound, 1 - bound, 1 - bound);
	}
	return super.getCollisionShape(state, getter, pos, context);
    }

    private static boolean isPermitted(Level level, BlockPos pos, Player player) {
	if (!(level instanceof ServerLevel serverLevel)) {
	    return false;
	}
	FortronFieldData data = FortronFieldData.get(serverLevel);
	for (long owner : data.getOwners(pos)) {
	    TileFortronFieldProjector projector = data.getLoadedProjector(serverLevel, owner);
	    if (projector != null && projector.isPlayerPermitted(player.getUUID())) {
		return true;
	    }
	}
	return false;
    }

    @Override
    // 1.21.5 added an InsideBlockEffectApplier parameter and a later release added
    // a
    // trailing boolean intersects flag; this field only hurts living entities
    // directly,
    // so both are
    // unused (same as Volt's GenericEntityBlock and ED's BlockRawOre).
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
	    InsideBlockEffectApplier effectApplier, boolean intersects) {
	if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living))
	    return;

	FortronFieldData data = FortronFieldData.get(serverLevel);
	int shock = 0;
	for (long owner : data.getOwners(pos)) {
	    TileFortronFieldProjector projector = data.getLoadedProjector(serverLevel, owner);
	    if (projector != null) {
		shock = Math.max(shock, projector.countModules(SubtypeModule.upgradeshock));
	    }
	}

	if (shock > 0 && (!(living instanceof Player p) || (!p.isCreative() && !isPermitted(level, pos, p)))) {
	    living.hurt(living.damageSources().magic(), shock);
	}
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack toolStack,
	    boolean willHarvest, FluidState fluid) {
	if (level instanceof ServerLevel serverLevel && FortronFieldData.get(serverLevel).hasOwners(pos))
	    return false;

	return super.onDestroyedByPlayer(state, level, pos, player, toolStack, willHarvest, fluid);
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter reader, BlockPos pos, CollisionContext context) {
	return Shapes.empty();
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
	return adjacentBlockState.is(this) || super.skipRendering(state, adjacentBlockState, side);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter worldIn, BlockPos pos) {
	return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state) {
	return true;
    }

}
