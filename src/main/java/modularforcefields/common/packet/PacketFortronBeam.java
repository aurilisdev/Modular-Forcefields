package modularforcefields.common.packet;

import java.util.function.Supplier;

import modularforcefields.client.render.FortronBeamRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

/**
 * Tells nearby clients to render a short-lived fortron ray between two points.
 */
public class PacketFortronBeam {

    public static final int DEFAULT_COLOR = 0x4FA8FF;
    public static final int BREAK_COLOR = 0xFF3030;
    private static final double RANGE = 64.0;

    private final double fromX;
    private final double fromY;
    private final double fromZ;
    private final double toX;
    private final double toY;
    private final double toZ;
    private final int color;
    private final int duration;

    public PacketFortronBeam(double fromX, double fromY, double fromZ, double toX, double toY, double toZ, int color,
	    int duration) {
	this.fromX = fromX;
	this.fromY = fromY;
	this.fromZ = fromZ;
	this.toX = toX;
	this.toY = toY;
	this.toZ = toZ;
	this.color = color;
	this.duration = duration;
    }

    public static void send(ServerLevel level, Vec3 from, Vec3 to, int color, int duration) {
	NetworkHandler.CHANNEL.send(
		PacketDistributor.NEAR.with(() -> new TargetPoint(from.x, from.y, from.z, RANGE, level.dimension())),
		new PacketFortronBeam(from.x, from.y, from.z, to.x, to.y, to.z, color, duration));
    }

    public static void handle(PacketFortronBeam packet, Supplier<Context> context) {
	Context ctx = context.get();
	ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
		() -> () -> FortronBeamRenderer.addBeam(new Vec3(packet.fromX, packet.fromY, packet.fromZ),
			new Vec3(packet.toX, packet.toY, packet.toZ), packet.color, packet.duration)));
	ctx.setPacketHandled(true);
    }

    public static void encode(PacketFortronBeam packet, FriendlyByteBuf buf) {
	buf.writeDouble(packet.fromX);
	buf.writeDouble(packet.fromY);
	buf.writeDouble(packet.fromZ);
	buf.writeDouble(packet.toX);
	buf.writeDouble(packet.toY);
	buf.writeDouble(packet.toZ);
	buf.writeInt(packet.color);
	buf.writeVarInt(packet.duration);
    }

    public static PacketFortronBeam decode(FriendlyByteBuf buf) {
	return new PacketFortronBeam(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
		buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readVarInt());
    }
}
