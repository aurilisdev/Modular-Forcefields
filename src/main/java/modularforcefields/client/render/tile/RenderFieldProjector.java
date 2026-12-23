package modularforcefields.client.render.tile;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
// MC 26.1: BakedQuad moved to client.resources.model.geometry; BlockModelPart became
// BlockStateModelPart in the dispatch package; SimpleModelWrapper moved to
// client.resources.model (import dropped - it is not referenced in this class).
import com.mojang.blaze3d.vertex.QuadInstance;

import modularforcefields.client.MFFSClientRegister;
import modularforcefields.common.tile.TileFortronFieldProjector;
import modularforcefields.common.tile.projection.ProjectionType;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import voltaic.client.render.AbstractTileRenderer;
// MC 26.2: MultiBufferSource is gone; the Voltaic tile pipeline hands out GeometryBufferSource.
import voltaic.client.render.GeometryBufferSource;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentTickable;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderFieldProjector extends AbstractTileRenderer<TileFortronFieldProjector> {

    // TODO(1.21.8-open-question): RenderType.translucent() returned the static
    // TRANSLUCENT field
    // (terrain pipeline + mipmapped block sheet + TRANSLUCENT_TARGET), and that
    // field is gone in
    // 1.21.8 - there is no static translucent RenderType at all and Sheets exposes
    // no translucent
    // *block* sheet. Using the same replacement Electrodynamics and Nuclear Science
    // settled on:
    // vanilla's SkullBlockRenderer draws a translucent block-entity buffer with
    // exactly this type,
    // so it is proven to work during the BER pass. Differences from 1.21.5: entity
    // pipeline instead
    // of terrain, no mipmapping on the block sheet, MAIN_TARGET output. Visual
    // parity NOT verified.
    private static final RenderType TRANSLUCENT_LAYER = RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);

    public RenderFieldProjector(BlockEntityRendererProvider.Context context) {
	super(context);
    }

    @Override
    public void render(TileFortronFieldProjector tile, float partialTicks, PoseStack poseStack,
	    GeometryBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn, Vec3 cameraPos) {
	Level level = tile.getLevel();
	if (level == null)
	    return;

	double ticks = tile.<ComponentTickable>requireComponent(IComponentType.Tickable).getTicks();
	float base = (float) ((ticks + partialTicks) * 1 % 360);
	float rotX = base;
	float rotY = base;
	float rotZ = base;

	DyeColor dyeColor = tile.getFieldColor();

	// MC 26.4: DyeColor.getFireworkColor() is gone; the default per-dye map colour
	// keeps this in sync
	// with the value TileFortronFieldProjector sends in PacketFortronBeam.
	Color color = new Color(MapColor.DYE_TO_DEFAULT_COLOR.pick(dyeColor).col);

	BlockStateModelPart ibakedmodel = null;
	if (tile.fortron.getValue() > 0) {

	    BlockStateModelPart shape = Minecraft.getInstance().getModelManager()
		    .getStandaloneModel(MFFSClientRegister.MODEL_FIELDFORTRON);

	    if (Minecraft.getInstance().options.graphicsPreset().get() == GraphicsPreset.FABULOUS) {
		// TODO(1.21.8-behaviour-change): RenderSystem.setShaderColor(float, float,
		// float, float) was
		// removed from blaze3d in 1.21.8 with no replacement - RenderSystem keeps only
		// setShaderTexture,
		// setShaderFog and setShaderLights. The FABULOUS extra pass therefore no longer
		// tints the dye
		// colour; it draws in the model's own texture colours. The per-quad path below
		// is unaffected
		// because putBulkData already receives r/g/b explicitly, so the visible field
		// colour survives.
		poseStack.pushPose();
		poseStack.translate(0.5, 0.5, 0.5);
		RenderingUtils.renderModel(shape, ChunkSectionLayer.TRANSLUCENT, poseStack, bufferIn, combinedLightIn,
			combinedOverlayIn);
	    } else {
		poseStack.pushPose();
	    }
	    // MC 26.1: VertexConsumer#putBulkData is gone; quads go through
	    // putBakedQuad(Pose, BakedQuad, QuadInstance), where the instance carries the
	    // per-quad colour/light/overlay overrides. The standalone model has no baked
	    // vertex colours, so the implementation's multiply against white reproduces the
	    // old explicit-colour override exactly (ARGB round-trip of the dye floats).
	    QuadInstance quadInstance = new QuadInstance();
	    quadInstance.setColor(ARGB.colorFromFloat(1.0F, color.rFloat(), color.gFloat(), color.bFloat()));
	    quadInstance.setLightCoords(combinedLightIn);
	    quadInstance.setOverlayCoords(combinedOverlayIn);

	    if (shape != null) {
		for (BakedQuad quad : shape.getQuads(null)) {
		    bufferIn.getBuffer(TRANSLUCENT_LAYER).putBakedQuad(poseStack.last(), quad, quadInstance);
		}
	    }

	    poseStack.popPose();
	    switch (ProjectionType.values()[tile.typeOrdinal.getValue()]) {
	    case HEMISPHERE:
		ibakedmodel = Minecraft.getInstance().getModelManager()
			.getStandaloneModel(MFFSClientRegister.MODEL_PREVIEWHALFSPHERE);
		break;
	    case PYRAMID:
		ibakedmodel = Minecraft.getInstance().getModelManager()
			.getStandaloneModel(MFFSClientRegister.MODEL_PREVIEWPYRAMID);
		break;
	    case SPHERE:
		ibakedmodel = Minecraft.getInstance().getModelManager()
			.getStandaloneModel(MFFSClientRegister.MODEL_PREVIEWSPHERE);
		break;
	    case CUBE:
		ibakedmodel = Minecraft.getInstance().getModelManager()
			.getStandaloneModel(MFFSClientRegister.MODEL_PREVIEWCUBE);
		break;
	    default:
	    case NONE:
		break;
	    }
	    if (ibakedmodel != null) {
		poseStack.translate(0.5, 1.25, 0.5);
		poseStack.scale(0.25f, 0.25f, 0.25f);
		poseStack.mulPose(new Matrix4f().set(MathUtils.rotQuaternionDeg(rotX, rotY, rotZ)));
		if (Minecraft.getInstance().options.graphicsPreset().get() == GraphicsPreset.FABULOUS) {
		    RenderingUtils.renderModel(ibakedmodel, ChunkSectionLayer.TRANSLUCENT, poseStack, bufferIn,
			    combinedLightIn, combinedOverlayIn);
		}
		for (BakedQuad quad : ibakedmodel.getQuads(null)) {
		    // Same QuadInstance as the field loop above - same override values.
		    bufferIn.getBuffer(TRANSLUCENT_LAYER).putBakedQuad(poseStack.last(), quad, quadInstance);
		}
	    }

	}
	// The matching RenderSystem.setShaderColor(1, 1, 1, 1) reset is gone - see the
	// TODO above; there is
	// no global shader-colour state left to reset.
    }
}
