package modularforcefields.client.render;

import java.util.ArrayList;
import java.util.List;

import modularforcefields.ModularForcefields;
import modularforcefields.common.packet.PacketFortronBeam;
import modularforcefields.common.settings.MFFSConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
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
	event.register(PacketFortronBeam.TYPE,
		(packet, context) -> addBeam(new Vec3(packet.fromX(), packet.fromY(), packet.fromZ()),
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

    // Submit once before LevelRenderer drains its gizmos, independent of
    // transparency mode.
    @SubscribeEvent
    public static void onRenderLevel(SubmitCustomGeometryEvent event) {
	if (BEAMS.isEmpty())
	    return;
	Minecraft mc = Minecraft.getInstance();
	float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
	try (TemporaryCollection _ = mc.levelRenderer.collectPerFrameRenderThreadGizmos()) {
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