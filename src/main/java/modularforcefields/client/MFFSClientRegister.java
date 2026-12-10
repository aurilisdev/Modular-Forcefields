package modularforcefields.client;

import modularforcefields.ModularForcefields;
import modularforcefields.client.guidebook.ModuleMFFS;
import modularforcefields.client.render.tile.RenderFieldProjector;
import modularforcefields.client.screen.ScreenBiometricIdentifier;
import modularforcefields.client.screen.ScreenCoercionDeriver;
import modularforcefields.client.screen.ScreenFortronCapacitor;
import modularforcefields.client.screen.ScreenFortronFieldProjector;
import modularforcefields.client.screen.ScreenInterdictionMatrix;
import modularforcefields.registers.ModularForcefieldsFluids;
import modularforcefields.registers.ModularForcefieldsMenuTypes;
import modularforcefields.registers.ModularForcefieldsTiles;
import net.minecraft.client.renderer.block.model.SimpleModelWrapper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelBaker;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.client.misc.SWBFClientExtensions;
import voltaic.common.fluid.SimpleWaterBasedFluidType;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = ModularForcefields.ID, value = { Dist.CLIENT })
public class MFFSClientRegister {
    // 1.21.5: standalone models are declared as identity-compared
    // StandaloneModelKey<T>
    // instances and baked by a StandaloneModelBaker registered in
    // ModelEvent.RegisterStandalone
    // (ModelEvent.RegisterAdditional no longer exists). Renderers must look the
    // model up with
    // the very same key instance - see ModelManager.getStandaloneModel(...).
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_PREVIEWCUBE = new StandaloneModelKey<>(
	    ModularForcefields.rl("block/previewcube"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_PREVIEWSPHERE = new StandaloneModelKey<>(
	    ModularForcefields.rl("block/previewsphere"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_PREVIEWHALFSPHERE = new StandaloneModelKey<>(
	    ModularForcefields.rl("block/previewhalfsphere"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_PREVIEWPYRAMID = new StandaloneModelKey<>(
	    ModularForcefields.rl("block/previewpyramid"));
    public static final StandaloneModelKey<SimpleModelWrapper> MODEL_FIELDFORTRON = new StandaloneModelKey<>(
	    ModularForcefields.rl("block/fortronfieldprojector_fortron"));

    @SubscribeEvent
    public static void onModelEvent(RegisterStandalone event) {
	event.register(MODEL_PREVIEWCUBE, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_PREVIEWSPHERE, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_PREVIEWHALFSPHERE, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_PREVIEWPYRAMID, StandaloneModelBaker.simpleModelWrapper());
	event.register(MODEL_FIELDFORTRON, StandaloneModelBaker.simpleModelWrapper());
    }

    @SubscribeEvent
    public static void registerEntities(EntityRenderersEvent.RegisterRenderers event) {
	event.registerBlockEntityRenderer(ModularForcefieldsTiles.TILE_FORTRONFIELDPROJECTOR.get(),
		RenderFieldProjector::new);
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
