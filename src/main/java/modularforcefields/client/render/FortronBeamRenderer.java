package modularforcefields.client.render;

import java.util.ArrayList;
import java.util.List;

import modularforcefields.ModularForcefields;
import modularforcefields.common.packet.PacketFortronBeam;
import modularforcefields.common.settings.MFFSConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * Renders fortron beams that remain active while refreshed and fade after their
 * duration expires.
 */
@EventBusSubscriber(modid = ModularForcefields.ID, value = Dist.CLIENT)
public class FortronBeamRenderer {

    private static final int FADE_TICKS = 14;
    private static final float FADE_STEP = 0.15F;
    private static final int BASE_ALPHA = 100;

    private static final List<Beam> BEAMS = new ArrayList<>();

    private static class Beam {
	private final Vec3 from;
	private final Vec3 to;
	private final int color;
	private int duration;
	private int age;
	private float shown;
	private float previousShown;

	private Beam(Vec3 from, Vec3 to, int color, int duration) {
	    this.from = from;
	    this.to = to;
	    this.color = color;
	    this.duration = Math.max(1, duration);
	}

	private boolean matches(Vec3 from, Vec3 to, int color) {
	    return this.color == color && ((this.from.equals(from) && this.to.equals(to))
		    || (this.from.equals(to) && this.to.equals(from)));
	}
    }

    @SubscribeEvent
    public static void registerPayloadHandler(RegisterClientPayloadHandlersEvent event) {
	event.register(PacketFortronBeam.TYPE, (packet, context) -> addBeam(
		new Vec3(packet.fromX(), packet.fromY(), packet.fromZ()),
		new Vec3(packet.toX(), packet.toY(), packet.toZ()), packet.color(), packet.duration()));
    }

    public static void addBeam(Vec3 from, Vec3 to, int color, int duration) {
	Minecraft.getInstance().execute(() -> {
	    for (Beam beam : BEAMS) {
		if (beam.matches(from, to, color)) {
		    beam.age = 0;
		    beam.duration = Math.max(1, duration);
		    return;
		}
	    }
	    if (BEAMS.size() >= MFFSConfig.getInstance().MAX_BEAMS.get()) {
		int oldest = 0;
		for (int i = 1; i < BEAMS.size(); i++) {
		    if (BEAMS.get(i).age > BEAMS.get(oldest).age) {
			oldest = i;
		    }
		}
		BEAMS.remove(oldest);
	    }
	    BEAMS.add(new Beam(from, to, color, duration));
	});
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
	Minecraft mc = Minecraft.getInstance();
	if (mc.level == null) {
	    BEAMS.clear();
	    return;
	}
	if (mc.isPaused())
	    return;
	BEAMS.removeIf(beam -> {
	    beam.previousShown = beam.shown;
	    beam.age++;
	    if (beam.age <= beam.duration) {
		beam.shown = Math.min(1.0F, beam.shown + FADE_STEP);
	    } else {
		beam.shown = Math.max(0.0F, beam.shown - 1.0F / FADE_TICKS);
	    }
	    return beam.age > beam.duration && beam.shown <= 0.0F && beam.previousShown <= 0.0F;
	});
    }

    // 1.21.8: RenderLevelStageEvent is abstract - it has no getStage(), no Stage
    // enum and no
    // getProjectionMatrix(). Each render stage is now its own subclass, so the
    // stage filter becomes
    // the handler parameter type (same dispatch Electrodynamics and Nuclear Science
    // use).
    // MC 26.1: the AFTER_PARTICLES stage no longer exists; AfterTranslucentParticles
    // is the post-particle stage before weather (same substitution Nuclear Science
    // and Electrodynamics use for their late-stage overlays).
    // MC 26.2: Minecraft#renderBuffers()/MultiBufferSource are gone and level-stage
    // events expose no submit collector, so the beams go through the per-frame
    // gizmo pipeline - the sanctioned world-overlay route Electrodynamics uses for
    // its level-stage handlers (HandlerSeismicScanner & co). Gizmos are world-space,
    // which drops the old camera translation; the coloured textured ribbon degrades
    // to a plain coloured line stroke that carries the beam ARGB directly, alpha
    // included, so fade behaviour is preserved. Default gizmo line width (3 px)
    // replaces the 0.07-block ribbon half-width.
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentParticles event) {
	if (BEAMS.isEmpty())
	    return;
	Minecraft mc = Minecraft.getInstance();
	float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
	try (var ignored = mc.levelRenderer.collectPerFrameRenderThreadGizmos()) {
	    int limit = maxRenderedBeams(mc);
	    int rendered = 0;
	    for (Beam beam : BEAMS) {
		if (rendered++ >= limit)
		    break;
		renderBeam(beam, partial);
	    }
	}
    }

    private static int maxRenderedBeams(Minecraft mc) {
	int max = MFFSConfig.getInstance().MAX_BEAMS.get();
	double factor = switch (mc.options.particles().get()) {
	case ALL -> 1.0;
	case DECREASED -> 0.75;
	case MINIMAL -> 0.4;
	};
	return Math.max(1, (int) Math.ceil(max * factor));
    }

    private static void renderBeam(Beam beam, float partial) {
	float opacity = beam.previousShown + (beam.shown - beam.previousShown) * partial;
	int alpha = (int) (BASE_ALPHA * opacity);
	if (alpha <= 0)
	    return;
	Vec3 dir = beam.to.subtract(beam.from);
	if (dir.lengthSqr() < 1.0E-4)
	    return;
	Gizmos.line(beam.from, beam.to, (alpha << 24) | (beam.color & 0xFFFFFF));
    }
}