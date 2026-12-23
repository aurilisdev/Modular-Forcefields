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
import modularforcefields.registers.ModularForcefieldsMenuTypes;
import modularforcefields.registers.ModularForcefieldsTiles;
// MC 26.1: BlockModelPart became BlockStateModelPart in the dispatch package, and
// SimpleModelWrapper moved to client.resources.model (unused here - the unbaker ships
// with NeoForge's SimpleUnbakedStandaloneModel).
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import voltaic.client.guidebook.ScreenGuidebook;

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

    // MC 26.4: EntityRenderersEvent.RegisterRenderers and RegisterMenuScreensEvent
    // were removed;
    // these deferred registers replace them and are bound to the mod bus from the
    // ModularForcefields
    // constructor. MFFS has no plain entities or particle providers, so only menus
    // and block-entity
    // renderers are needed.
    private static final DependentDeferredRegister.MenuScreen MENUS = DependentDeferredRegister
	    .createMenuScreens(ModularForcefields.ID);
    private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS = DependentDeferredRegister
	    .createBlockEntityRenderers(ModularForcefields.ID);

    public static void registerClientRegistries(IEventBus bus) {
	MENUS.register(bus);
	BLOCK_ENTITY_RENDERERS.register(bus);

	registerScreens();
	registerBlockEntityRenderers();
    }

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
    // fortron field model has a single tint layer, so a one-entry list preserves
    // the
    // old always-tinted behaviour.
    @SubscribeEvent
    public static void onColorEvent(RegisterColorHandlersEvent.BlockTintSources event) {
	event.register(java.util.List.of(new BlockColorFortronField()),
		ModularForcefieldsBlocks.BLOCK_FORTRONFIELD.get());
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
	event.enqueueWork(MFFSClientRegister::setup);
    }

    public static void setup() {
	ScreenGuidebook.addGuidebookModule(new ModuleMFFS());
    }

    private static void registerScreens() {
	MENUS.registerScreen(ModularForcefieldsMenuTypes.CONTAINER_COERCIONDERIVER, ScreenCoercionDeriver::new);
	MENUS.registerScreen(ModularForcefieldsMenuTypes.CONTAINER_FORTRONCAPACITOR, ScreenFortronCapacitor::new);
	MENUS.registerScreen(ModularForcefieldsMenuTypes.CONTAINER_FORTRONFIELDPROJECTOR,
		ScreenFortronFieldProjector::new);
	MENUS.registerScreen(ModularForcefieldsMenuTypes.CONTAINER_INTERDICTIONMATRIX, ScreenInterdictionMatrix::new);
	MENUS.registerScreen(ModularForcefieldsMenuTypes.CONTAINER_BIOMETRICIDENTIFIER, ScreenBiometricIdentifier::new);
    }

    private static void registerBlockEntityRenderers() {
	BLOCK_ENTITY_RENDERERS.registerRenderer(ModularForcefieldsTiles.TILE_FORTRONFIELDPROJECTOR,
		RenderFieldProjector::new);
    }

}
