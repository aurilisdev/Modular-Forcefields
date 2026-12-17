package modularforcefields.client;

import modularforcefields.ModularForcefields;
import modularforcefields.client.guidebook.ModuleMFFS;
import modularforcefields.client.render.BlockColorFortronField;
import modularforcefields.client.render.tile.RenderFieldProjector;
import modularforcefields.client.screen.ScreenBiometricIdentifier;
import modularforcefields.client.screen.ScreenCoercionDeriver;
import modularforcefields.client.screen.ScreenFortronCapacitor;
import modularforcefields.client.screen.ScreenFortronFieldProjector;
import modularforcefields.client.screen.ScreenInterdictionMatrix;
import modularforcefields.registers.ModularForcefieldsBlocks;
import modularforcefields.registers.ModularForcefieldsFluids;
import modularforcefields.registers.ModularForcefieldsMenuTypes;
import modularforcefields.registers.ModularForcefieldsTiles;
// MC 26.1: BlockModelPart became BlockStateModelPart in the dispatch package, and
// SimpleModelWrapper moved to client.resources.model (unused here - the unbaker ships
// with NeoForge's SimpleUnbakedStandaloneModel).
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.client.misc.SWBFClientExtensions;
import voltaic.common.fluid.SimpleWaterBasedFluidType;
@EventBusSubscriber(modid = ModularForcefields.ID, value = { Dist.CLIENT })
public class MFFSClientRegister {
    // Decorative models that no blockstate refers to. MC 1.21.8 compares
    // StandaloneModelKey<T>
    // by identity, so these fields have to be the very instances used both for
    // registration and for lookup - rebuilding one at the call site silently
    // resolves to nothing. The key takes a ModelDebugName lambda now (a plain
    // Identifier no longer converts), and NeoForge ships the unbaker, so
    // SimpleUnbakedStandaloneModel.simpleModelWrapper(modelId) replaces the old
    // parameterless StandaloneModelBaker.simpleModelWrapper().
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_PREVIEWCUBE = new StandaloneModelKey<>(
	    () -> ModularForcefields.rl("block/previewcube").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_PREVIEWSPHERE = new StandaloneModelKey<>(
	    () -> ModularForcefields.rl("block/previewsphere").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_PREVIEWHALFSPHERE = new StandaloneModelKey<>(
	    () -> ModularForcefields.rl("block/previewhalfsphere").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_PREVIEWPYRAMID = new StandaloneModelKey<>(
	    () -> ModularForcefields.rl("block/previewpyramid").toString());
    public static final StandaloneModelKey<BlockStateModelPart> MODEL_FIELDFORTRON = new StandaloneModelKey<>(
	    () -> ModularForcefields.rl("block/fortronfieldprojector_fortron").toString());

    @SubscribeEvent
    public static void onModelEvent(RegisterStandalone event) {
	event.register(MODEL_PREVIEWCUBE,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(ModularForcefields.rl("block/previewcube")));
	event.register(MODEL_PREVIEWSPHERE,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(ModularForcefields.rl("block/previewsphere")));
	event.register(MODEL_PREVIEWHALFSPHERE,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(ModularForcefields.rl("block/previewhalfsphere")));
	event.register(MODEL_PREVIEWPYRAMID,
		SimpleUnbakedStandaloneModel.simpleModelWrapper(ModularForcefields.rl("block/previewpyramid")));
	event.register(MODEL_FIELDFORTRON, SimpleUnbakedStandaloneModel
		.simpleModelWrapper(ModularForcefields.rl("block/fortronfieldprojector_fortron")));
    }

    // Moved here from the common ModularForcefields mod class: the tint resolver
    // implements client-only Minecraft types, and 1.21.8 stopped stripping @OnlyIn
    // members at runtime, so a dedicated server reflecting over the mod class would
    // fail to load the whole mod.
    // MC 26.1: RegisterColorHandlersEvent.Block became BlockTintSources - handlers
    // are per-block LISTS of BlockTintSource (indexed by model tint layer); the
    // fortron field model has a single tint layer, so a one-entry list preserves the
    // old always-tinted behaviour.
    @SubscribeEvent
    public static void onColorEvent(RegisterColorHandlersEvent.BlockTintSources event) {
	event.register(java.util.List.of(new BlockColorFortronField()),
		ModularForcefieldsBlocks.BLOCK_FORTRONFIELD.get());
    }

    @SubscribeEvent
    public static void registerEntities(EntityRenderersEvent.RegisterRenderers event) {
	event.registerBlockEntityRenderer(ModularForcefieldsTiles.TILE_FORTRONFIELDPROJECTOR.get(),
		RenderFieldProjector::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
	event.enqueueWork(MFFSClientRegister::setup);
    }

    public static void setup() {
	ScreenGuidebook.addGuidebookModule(new ModuleMFFS());
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
	event.register(ModularForcefieldsMenuTypes.CONTAINER_COERCIONDERIVER.get(), ScreenCoercionDeriver::new);
	event.register(ModularForcefieldsMenuTypes.CONTAINER_FORTRONCAPACITOR.get(), ScreenFortronCapacitor::new);
	event.register(ModularForcefieldsMenuTypes.CONTAINER_FORTRONFIELDPROJECTOR.get(),
		ScreenFortronFieldProjector::new);
	event.register(ModularForcefieldsMenuTypes.CONTAINER_INTERDICTIONMATRIX.get(), ScreenInterdictionMatrix::new);
	event.register(ModularForcefieldsMenuTypes.CONTAINER_BIOMETRICIDENTIFIER.get(), ScreenBiometricIdentifier::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {

	ModularForcefieldsFluids.FLUIDS.getEntries().forEach(fluid -> {
	    event.registerFluidType(new SWBFClientExtensions((SimpleWaterBasedFluidType) fluid.get().getFluidType()),
		    fluid.get().getFluidType());
	});

    }

}
