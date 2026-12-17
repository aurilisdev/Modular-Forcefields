package modularforcefields.common.world;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import modularforcefields.common.tile.projection.ProjectionType;
import net.minecraft.core.BlockPos;

public final class FortronProtectionRegion {

    private final long projectorId;
    private final ProjectionType type;

    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;

    private final int centerX;
    private final int centerY;
    private final int centerZ;
    private final int radius;

    private FortronProtectionRegion(long projectorId, ProjectionType type, int minX, int minY, int minZ, int maxX,
	    int maxY, int maxZ, int centerX, int centerY, int centerZ, int radius) {
	this.projectorId = projectorId;
	this.type = type;
	this.minX = minX;
	this.minY = minY;
	this.minZ = minZ;
	this.maxX = maxX;
	this.maxY = maxY;
	this.maxZ = maxZ;
	this.centerX = centerX;
	this.centerY = centerY;
	this.centerZ = centerZ;
	this.radius = radius;
    }

    public static FortronProtectionRegion cube(long projectorId, int minX, int minY, int minZ, int maxX, int maxY,
	    int maxZ) {

	return new FortronProtectionRegion(projectorId, ProjectionType.CUBE, minX, minY, minZ, maxX, maxY, maxZ, 0, 0,
		0, 0);
    }

    public static FortronProtectionRegion sphere(long projectorId, BlockPos center, int radius) {
	return centered(projectorId, ProjectionType.SPHERE, center, radius);
    }

    public static FortronProtectionRegion hemisphere(long projectorId, BlockPos center, int radius) {
	return centered(projectorId, ProjectionType.HEMISPHERE, center, radius);
    }

    public static FortronProtectionRegion pyramid(long projectorId, BlockPos center, int radius) {
	return centered(projectorId, ProjectionType.PYRAMID, center, radius);
    }

    private static FortronProtectionRegion centered(long projectorId, ProjectionType type, BlockPos center,
	    int radius) {

	return new FortronProtectionRegion(projectorId, type, 0, 0, 0, 0, 0, 0, center.getX(), center.getY(),
		center.getZ(), radius);
    }

    public long getProjectorId() {
	return projectorId;
    }

    public ProjectionType getType() {
	return type;
    }

    public boolean contains(BlockPos pos) {
	return contains(pos.getX(), pos.getY(), pos.getZ());
    }

    public boolean contains(int x, int y, int z) {
	switch (type) {
	case CUBE:
	    return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;

	case SPHERE: {
	    long dx = (long) x - centerX;
	    long dy = (long) y - centerY;
	    long dz = (long) z - centerZ;
	    long outerRadius = radius + 1L;

	    return dx * dx + dy * dy + dz * dz < outerRadius * outerRadius;
	}

	case HEMISPHERE: {
	    if (y < centerY - 1) {
		return false;
	    }

	    long dx = (long) x - centerX;
	    long dz = (long) z - centerZ;
	    long outerRadius = radius + 1L;

	    /*
	     * The new floor is a full disk one block below the hemisphere.
	     */
	    if (y == centerY - 1) {
		return dx * dx + dz * dz < outerRadius * outerRadius;
	    }

	    long dy = (long) y - centerY;

	    return dx * dx + dy * dy + dz * dz < outerRadius * outerRadius;
	}

	case PYRAMID: {
	    if (y < centerY - 1) {
		return false;
	    }

	    long dx = Math.abs((long) x - centerX);
	    long dz = Math.abs((long) z - centerZ);

	    /*
	     * At centerY - 1 this gives the complete bottom diamond. Above centerY it
	     * follows the existing pyramid equation.
	     */
	    long dy = Math.max(0L, (long) y - centerY);

	    return dx + dy + dz <= radius;
	}

	default:
	    return false;
	}
    }

    /*
     * A closed forcefield blocks an explosion exactly when the source and target
     * are on opposite sides of its boundary.
     */
    public boolean separates(BlockPos source, BlockPos target) {
	return contains(source) != contains(target);
    }

    public boolean intersects(BlockPos center, int range) {
	int queryMinX = center.getX() - range;
	int queryMinY = center.getY() - range;
	int queryMinZ = center.getZ() - range;
	int queryMaxX = center.getX() + range;
	int queryMaxY = center.getY() + range;
	int queryMaxZ = center.getZ() + range;

	int regionMinX;
	int regionMinY;
	int regionMinZ;
	int regionMaxX;
	int regionMaxY;
	int regionMaxZ;

	if (type == ProjectionType.CUBE) {
	    regionMinX = minX;
	    regionMinY = minY;
	    regionMinZ = minZ;
	    regionMaxX = maxX;
	    regionMaxY = maxY;
	    regionMaxZ = maxZ;
	} else {
	    regionMinX = centerX - radius;
	    regionMaxX = centerX + radius;
	    regionMinZ = centerZ - radius;
	    regionMaxZ = centerZ + radius;

	    if (type == ProjectionType.SPHERE) {
		regionMinY = centerY - radius;
	    } else {
		regionMinY = centerY - 1;
	    }

	    regionMaxY = centerY + radius;
	}

	return queryMaxX >= regionMinX && queryMinX <= regionMaxX && queryMaxY >= regionMinY && queryMinY <= regionMaxY
		&& queryMaxZ >= regionMinZ && queryMinZ <= regionMaxZ;
    }

    /**
     * Serialisable snapshot of a region. 1.21.5 persists saved data through codecs
     * rather than the removed
     * {@code SavedData#save(CompoundTag, HolderLookup.Provider)}, so the
     * hand-rolled tag is replaced by this record.
     * <p>
     * Every coordinate is an optional field defaulting to zero: a CUBE region in an
     * existing world carries {@code minX..maxZ} and no centre keys, a centred
     * region carries the other four, so requiring either set would make old files
     * fail to load. Newly written files therefore carry both sets, with the unused
     * half at zero - an internal shape change only, invisible in game and harmless
     * on read.
     */
    record Data(ProjectionType type, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int centerX,
	    int centerY, int centerZ, int radius) {

	/*
	 * An unrecognised type decodes to NONE instead of failing the whole file,
	 * matching what the old valueOf/switch pair did by returning a null region.
	 */
	private static final Codec<ProjectionType> TYPE_CODEC = Codec.STRING.comapFlatMap(value -> {
	    try {
		return DataResult.success(ProjectionType.valueOf(value));
	    } catch (IllegalArgumentException exception) {
		return DataResult.success(ProjectionType.NONE);
	    }
	}, ProjectionType::name);

	static final Codec<Data> CODEC = RecordCodecBuilder
		.create(instance -> instance
			.group(TYPE_CODEC.fieldOf("type").forGetter(Data::type),
				Codec.INT.optionalFieldOf("minX", 0).forGetter(Data::minX),
				Codec.INT.optionalFieldOf("minY", 0).forGetter(Data::minY),
				Codec.INT.optionalFieldOf("minZ", 0).forGetter(Data::minZ),
				Codec.INT.optionalFieldOf("maxX", 0).forGetter(Data::maxX),
				Codec.INT.optionalFieldOf("maxY", 0).forGetter(Data::maxY),
				Codec.INT.optionalFieldOf("maxZ", 0).forGetter(Data::maxZ),
				Codec.INT.optionalFieldOf("centerX", 0).forGetter(Data::centerX),
				Codec.INT.optionalFieldOf("centerY", 0).forGetter(Data::centerY),
				Codec.INT.optionalFieldOf("centerZ", 0).forGetter(Data::centerZ),
				Codec.INT.optionalFieldOf("radius", 0).forGetter(Data::radius))
			.apply(instance, Data::new));
    }

    public Data toData() {
	return new Data(type, minX, minY, minZ, maxX, maxY, maxZ, centerX, centerY, centerZ, radius);
    }

    public static @Nullable FortronProtectionRegion fromData(long projectorId, @Nullable Data data) {
	if (data == null)
	    return null;

	BlockPos center = new BlockPos(data.centerX(), data.centerY(), data.centerZ());

	return switch (data.type()) {
	case CUBE -> cube(projectorId, data.minX(), data.minY(), data.minZ(), data.maxX(), data.maxY(), data.maxZ());
	case SPHERE -> sphere(projectorId, center, data.radius());
	case HEMISPHERE -> hemisphere(projectorId, center, data.radius());
	case PYRAMID -> pyramid(projectorId, center, data.radius());
	default -> null;
	};
    }
}