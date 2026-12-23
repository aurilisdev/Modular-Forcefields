package modularforcefields.common.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import modularforcefields.ModularForcefields;
import modularforcefields.common.packet.PacketFortronBeam;
import modularforcefields.common.tile.TileFortronFieldProjector;
import modularforcefields.registers.ModularForcefieldsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

public final class FortronFieldData extends SavedData {

    private static final String DATA_NAME = "fortron_fields";

    private long nextProjectorId = 1;

    /*
     * Persistent:
     *
     * projector ID -> projector + all positions it currently owns
     */
    private final Long2ObjectOpenHashMap<ProjectorData> projectors = new Long2ObjectOpenHashMap<>();

    /*
     * Persistent:
     *
     * Fields that have zero owners but whose physical block has not yet been
     * removed. Grouped by chunk so unloaded chunks are trivial to deal with.
     */
    private final Long2ObjectOpenHashMap<LongOpenHashSet> pendingRemovals = new Long2ObjectOpenHashMap<>();

    /*
     * Runtime only:
     *
     * chunk -> field position -> projector IDs
     *
     * This can always be rebuilt from "projectors", so there is no reason to save
     * it twice.
     */
    private final Long2ObjectOpenHashMap<Long2ObjectOpenHashMap<LongOpenHashSet>> ownersByChunk = new Long2ObjectOpenHashMap<>();

    /*
     * Runtime cleanup queue.
     */
    private final LongArrayList cleanupPositions = new LongArrayList();
    private final LongOpenHashSet queuedPositions = new LongOpenHashSet();

    public static FortronFieldData get(ServerLevel level) {

	return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /**
     * Registers a projector and returns its permanent ID.
     *
     * Zero means "this projector has never received an ID".
     */
    public long registerProjector(long requestedId, BlockPos projectorPos) {

	long packedPos = projectorPos.asLong();

	if (requestedId > 0) {

	    ProjectorData existing = projectors.get(requestedId);

	    if (existing == null) {

		projectors.put(requestedId, new ProjectorData(packedPos));

		nextProjectorId = Math.max(nextProjectorId, requestedId + 1);

		setDirty();

		return requestedId;
	    }

	    /*
	     * Same projector loading normally.
	     */
	    if (existing.projectorPos == packedPos) {
		return requestedId;
	    }

	    /*
	     * Same ID occurring at a different position means something copied the
	     * projector NBT. Give this projector a new identity.
	     */
	}

	long id = nextProjectorId++;

	projectors.put(id, new ProjectorData(packedPos));

	setDirty();

	return id;
    }

    /**
     * Claims a physical forcefield position for a projector.
     */
    public void claim(long projectorId, BlockPos projectorPos, BlockPos fieldPos) {

	if (projectorId <= 0) {
	    return;
	}

	ProjectorData projector = projectors.get(projectorId);

	if (projector == null) {

	    projector = new ProjectorData(projectorPos.asLong());

	    projectors.put(projectorId, projector);

	    nextProjectorId = Math.max(nextProjectorId, projectorId + 1);
	}

	// MC 26.1: ChunkPos is a record now - containing() replaces the BlockPos
	// constructor and pack() replaces toLong() (identical bit layout, so saved
	// keys stay compatible).
	long chunkKey = ChunkPos.containing(fieldPos).pack();
	long packedPos = fieldPos.asLong();

	LongOpenHashSet projectorFields = projector.fieldsByChunk.computeIfAbsent(chunkKey,
		key -> new LongOpenHashSet());

	boolean changed = projectorFields.add(packedPos);

	Long2ObjectOpenHashMap<LongOpenHashSet> chunkOwners = ownersByChunk.computeIfAbsent(chunkKey,
		key -> new Long2ObjectOpenHashMap<>());

	LongOpenHashSet owners = chunkOwners.computeIfAbsent(packedPos, key -> new LongOpenHashSet());

	changed |= owners.add(projectorId);

	/*
	 * A field may have been scheduled for deletion and then become useful again
	 * before cleanup reached it.
	 */
	LongOpenHashSet pending = pendingRemovals.get(chunkKey);

	if (pending != null && pending.remove(packedPos)) {

	    changed = true;

	    if (pending.isEmpty()) {
		pendingRemovals.remove(chunkKey);
	    }
	}

	if (changed) {
	    setDirty();
	}
    }

    /**
     * Releases every field currently owned by this projector.
     *
     * Ownership disappears immediately. Physical blocks can disappear gradually.
     */
    public void releaseAllFields(ServerLevel level, long projectorId) {

	ProjectorData projector = projectors.get(projectorId);

	if (projector == null || projector.fieldsByChunk.isEmpty()) {
	    return;
	}

	for (Long2ObjectMap.Entry<LongOpenHashSet> chunkEntry : projector.fieldsByChunk.long2ObjectEntrySet()) {

	    long chunkKey = chunkEntry.getLongKey();

	    /*
	     * Copy because the ownership structures change during release.
	     */
	    long[] positions = chunkEntry.getValue().toLongArray();

	    for (long packedPos : positions) {
		releaseOwnership(level, projectorId, chunkKey, packedPos);
		// MC 26.1: Level.random is private; the accessor is getRandom().
		if (level.getRandom().nextInt(16) == 0) {
		    PacketFortronBeam.send(level, Vec3.atCenterOf(BlockPos.of(projector.projectorPos)),
			    Vec3.atCenterOf(BlockPos.of(packedPos)), PacketFortronBeam.BREAK_COLOR, 20);
		}
	    }
	}

	projector.fieldsByChunk.clear();

	setDirty();
    }

    /**
     * Permanently removes a projector from the manager.
     */
    public void removeProjector(ServerLevel level, long projectorId) {

	releaseAllFields(level, projectorId);

	if (projectors.remove(projectorId) != null) {
	    setDirty();
	}
    }

    private void releaseOwnership(ServerLevel level, long projectorId, long chunkKey, long packedPos) {
	Long2ObjectOpenHashMap<LongOpenHashSet> chunkOwners = ownersByChunk.get(chunkKey);

	boolean hasRemainingOwners = false;

	if (chunkOwners != null) {

	    LongOpenHashSet owners = chunkOwners.get(packedPos);

	    if (owners != null) {

		owners.remove(projectorId);

		hasRemainingOwners = !owners.isEmpty();

		if (!hasRemainingOwners) {
		    chunkOwners.remove(packedPos);
		}
	    }

	    if (chunkOwners.isEmpty()) {
		ownersByChunk.remove(chunkKey);
	    }
	}

	/*
	 * Another projector still owns this physical block.
	 */
	if (hasRemainingOwners) {
	    return;
	}

	BlockPos pos = BlockPos.of(packedPos);

	LongOpenHashSet pending = pendingRemovals.computeIfAbsent(chunkKey, key -> new LongOpenHashSet());

	pending.add(packedPos);

	if (level.hasChunkAt(pos)) {
	    queuePosition(packedPos);
	}
    }

    private void queuePosition(long packedPos) {
	if (queuedPositions.add(packedPos)) {
	    cleanupPositions.add(packedPos);
	}
    }

    public boolean hasFields(long projectorId) {
	ProjectorData projector = projectors.get(projectorId);
	return projector != null && !projector.fieldsByChunk.isEmpty();
    }

    public int getFieldCount(long projectorId) {
	ProjectorData projector = projectors.get(projectorId);
	if (projector == null) {
	    return 0;
	}
	int count = 0;
	for (LongOpenHashSet positions : projector.fieldsByChunk.values()) {
	    count += positions.size();
	}
	return count;
    }

    public boolean hasOwners(BlockPos pos) {
	// MC 26.1: record ChunkPos - see the constructor note above.
	long chunkKey = ChunkPos.containing(pos).pack();
	Long2ObjectOpenHashMap<LongOpenHashSet> chunkOwners = ownersByChunk.get(chunkKey);
	if (chunkOwners == null) {
	    return false;
	}
	LongOpenHashSet owners = chunkOwners.get(pos.asLong());
	return owners != null && !owners.isEmpty();
    }

    /**
     * Returns a copy so callers cannot mutate manager ownership.
     */
    public long[] getOwners(BlockPos pos) {

	// MC 26.1: record ChunkPos - see the constructor note above.
	long chunkKey = ChunkPos.containing(pos).pack();

	Long2ObjectOpenHashMap<LongOpenHashSet> chunkOwners = ownersByChunk.get(chunkKey);

	if (chunkOwners == null) {
	    return new long[0];
	}

	LongOpenHashSet owners = chunkOwners.get(pos.asLong());

	return owners == null ? new long[0] : owners.toLongArray();
    }

    public @Nullable TileFortronFieldProjector getLoadedProjector(ServerLevel level, long projectorId) {

	ProjectorData projector = projectors.get(projectorId);

	if (projector == null) {
	    return null;
	}

	BlockPos pos = BlockPos.of(projector.projectorPos);

	/*
	 * Never force-load the owner chunk.
	 */
	if (!level.hasChunkAt(pos)) {
	    return null;
	}

	BlockEntity blockEntity = level.getBlockEntity(pos);

	if (blockEntity instanceof TileFortronFieldProjector fieldProjector
		&& fieldProjector.getProjectorId() == projectorId) {

	    return fieldProjector;
	}

	return null;
    }

    /**
     * Called from ChunkEvent.Load.
     *
     * Do NOT modify the level here; simply enqueue the chunk.
     */
    public void onChunkLoad(ChunkPos chunkPos) {

	// MC 26.1: record ChunkPos - toLong() became the pack() instance method.
	LongOpenHashSet pending = pendingRemovals.get(chunkPos.pack());

	if (pending == null) {
	    return;
	}

	for (long packedPos : pending) {

	    if (queuedPositions.add(packedPos)) {
		cleanupPositions.add(packedPos);
	    }
	}
    }

    /**
     * Removes up to {@code budget} orphaned physical field blocks.
     */
    public void tickCleanup(ServerLevel level, int budget) {
	boolean changed = false;
	while (budget-- > 0 && !cleanupPositions.isEmpty()) {

	    // MC 26.1: Level.random is private; the accessor is getRandom().
	    int index = level.getRandom().nextInt(cleanupPositions.size());

	    long packedPos = cleanupPositions.getLong(index);

	    // swap-remove: O(1), unlike removing from the middle of an ArrayList
	    int lastIndex = cleanupPositions.size() - 1;
	    long last = cleanupPositions.removeLong(lastIndex);

	    if (index < cleanupPositions.size()) {
		cleanupPositions.set(index, last);
	    }

	    queuedPositions.remove(packedPos);

	    BlockPos pos = BlockPos.of(packedPos);
	    // MC 26.1: record ChunkPos - the static asLong(x, z) became pack(x, z).
	    long chunkKey = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);

	    /*
	     * Chunk may have unloaded since the position entered the runtime queue. Leave
	     * it persisted in pendingRemovals.
	     *
	     * When the chunk loads again, onChunkLoad() requeues it.
	     */
	    if (!level.hasChunkAt(pos)) {
		continue;
	    }

	    LongOpenHashSet pending = pendingRemovals.get(chunkKey);

	    if (pending == null || !pending.remove(packedPos)) {
		continue;
	    }

	    /*
	     * Normally claim() already removes the position from pending, but keep this
	     * defensive ownership check.
	     */
	    if (!hasOwners(chunkKey, packedPos)) {
		removePhysicalField(level, pos);
	    }

	    if (pending.isEmpty()) {
		pendingRemovals.remove(chunkKey);
	    }

	    changed = true;
	}

	if (changed) {
	    setDirty();
	}
    }

    private boolean hasOwners(long chunkKey, long packedPos) {
	Long2ObjectOpenHashMap<LongOpenHashSet> chunkOwners = ownersByChunk.get(chunkKey);

	if (chunkOwners == null) {
	    return false;
	}

	LongOpenHashSet owners = chunkOwners.get(packedPos);

	return owners != null && !owners.isEmpty();
    }

    private static void removePhysicalField(ServerLevel level, BlockPos pos) {
	if (level.getBlockState(pos).is(ModularForcefieldsBlocks.BLOCK_FORTRONFIELD)) {
	    level.removeBlock(pos, false);
	}
    }

    private void rebuildOwners() {
	ownersByChunk.clear();
	for (Long2ObjectMap.Entry<ProjectorData> projectorEntry : projectors.long2ObjectEntrySet()) {
	    long projectorId = projectorEntry.getLongKey();
	    for (Long2ObjectMap.Entry<LongOpenHashSet> chunkEntry : projectorEntry.getValue().fieldsByChunk
		    .long2ObjectEntrySet()) {
		long chunkKey = chunkEntry.getLongKey();

		Long2ObjectOpenHashMap<LongOpenHashSet> chunkOwners = ownersByChunk.computeIfAbsent(chunkKey,
			key -> new Long2ObjectOpenHashMap<>());
		for (long packedPos : chunkEntry.getValue()) {

		    chunkOwners.computeIfAbsent(packedPos, key -> new LongOpenHashSet()).add(projectorId);
		}
	    }
	}
    }

    /*
     * Positions stay a long array; {@code Codec.LONG_STREAM} is the codec NBT
     * serialises as a LongArrayTag. This has to be declared before CODEC:
     * RecordCodecBuilder#create runs its builder immediately, so the nested
     * ChunkEntry.CODEC below reads POSITION_SET while FortronFieldData is still
     * initialising.
     */
    private static final Codec<LongOpenHashSet> POSITION_SET = Codec.LONG_STREAM.xmap(stream -> {
	LongOpenHashSet positions = new LongOpenHashSet();
	stream.forEach(positions::add);
	return positions;
    }, LongOpenHashSet::longStream);

    /*
     * 1.21.5 persists saved data through a codec instead of the removed
     * SavedData#save(CompoundTag, Provider) pair. The field names, nesting and
     * value types below reproduce the historical tag exactly - "positions" stays a
     * long array (Codec.LONG_STREAM is what NBT writes as a LongArrayTag) rather
     * than becoming a list of numbers - so worlds written by earlier versions keep
     * loading with no migration step.
     */
    public static final Codec<FortronFieldData> CODEC = RecordCodecBuilder.create(instance -> instance
	    .group(Codec.LONG.optionalFieldOf("nextProjectorId", 1L).forGetter(data -> data.nextProjectorId),
		    Codec.list(ProjectorEntry.CODEC).optionalFieldOf("projectors", List.of())
			    .forGetter(FortronFieldData::writeProjectors),
		    Codec.list(ChunkEntry.CODEC).optionalFieldOf("pendingRemovals", List.of())
			    .forGetter(FortronFieldData::writePendingRemovals))
	    .apply(instance, FortronFieldData::read));

    // MC 26.1: SavedDataType is a record keyed by Identifier; the String name and
    // the
    // diamond no longer infer (same shape as Nuclear Science's
    // QuantumCapacitorData).
    public static final SavedDataType<FortronFieldData> TYPE = new SavedDataType<FortronFieldData>(
	    Identifier.fromNamespaceAndPath(ModularForcefields.ID, DATA_NAME), FortronFieldData::new, CODEC);

    private List<ProjectorEntry> writeProjectors() {
	List<ProjectorEntry> entries = new ArrayList<>();

	for (Long2ObjectMap.Entry<ProjectorData> projectorEntry : projectors.long2ObjectEntrySet()) {

	    ProjectorData projector = projectorEntry.getValue();
	    List<ChunkEntry> chunks = new ArrayList<>();

	    for (Long2ObjectMap.Entry<LongOpenHashSet> chunkEntry : projector.fieldsByChunk.long2ObjectEntrySet()) {
		chunks.add(new ChunkEntry(chunkEntry.getLongKey(), chunkEntry.getValue()));
	    }

	    entries.add(new ProjectorEntry(projectorEntry.getLongKey(), projector.projectorPos,
		    projector.protectionRegion == null ? Optional.empty()
			    : Optional.of(projector.protectionRegion.toData()),
		    chunks));
	}

	return entries;
    }

    private List<ChunkEntry> writePendingRemovals() {
	List<ChunkEntry> entries = new ArrayList<>();

	for (Long2ObjectMap.Entry<LongOpenHashSet> entry : pendingRemovals.long2ObjectEntrySet()) {
	    entries.add(new ChunkEntry(entry.getLongKey(), entry.getValue()));
	}

	return entries;
    }

    private static FortronFieldData read(long nextProjectorId, List<ProjectorEntry> projectors,
	    List<ChunkEntry> pendingRemovals) {

	FortronFieldData data = new FortronFieldData();
	data.nextProjectorId = Math.max(1, nextProjectorId);

	for (ProjectorEntry entry : projectors) {

	    ProjectorData projector = new ProjectorData(entry.pos());
	    projector.protectionRegion = FortronProtectionRegion.fromData(entry.id(), entry.protection().orElse(null));

	    for (ChunkEntry chunk : entry.chunks()) {
		if (!chunk.positions().isEmpty()) {
		    projector.fieldsByChunk.put(chunk.chunk(), chunk.positions());
		}
	    }

	    data.projectors.put(entry.id(), projector);
	    data.nextProjectorId = Math.max(data.nextProjectorId, entry.id() + 1);
	}

	for (ChunkEntry entry : pendingRemovals) {
	    if (!entry.positions().isEmpty()) {
		data.pendingRemovals.put(entry.chunk(), entry.positions());
	    }
	}

	data.rebuildOwners();

	return data;
    }

    record ProjectorEntry(long id, long pos, Optional<FortronProtectionRegion.Data> protection,
	    List<ChunkEntry> chunks) {
	static final Codec<ProjectorEntry> CODEC = RecordCodecBuilder.create(instance -> instance
		.group(Codec.LONG.fieldOf("id").forGetter(ProjectorEntry::id),
			Codec.LONG.fieldOf("pos").forGetter(ProjectorEntry::pos),
			FortronProtectionRegion.Data.CODEC.optionalFieldOf("protection")
				.forGetter(ProjectorEntry::protection),
			Codec.list(ChunkEntry.CODEC).fieldOf("chunks").forGetter(ProjectorEntry::chunks))
		.apply(instance, ProjectorEntry::new));
    }

    record ChunkEntry(long chunk, LongOpenHashSet positions) {
	static final Codec<ChunkEntry> CODEC = RecordCodecBuilder.create(instance -> instance
		.group(Codec.LONG.fieldOf("chunk").forGetter(ChunkEntry::chunk),
			POSITION_SET.fieldOf("positions").forGetter(ChunkEntry::positions))
		.apply(instance, ChunkEntry::new));
    }

    public void setProtectionRegion(long projectorId, FortronProtectionRegion region) {
	ProjectorData projector = projectors.get(projectorId);

	if (projector == null) {
	    return;
	}

	projector.protectionRegion = region;
	setDirty();
    }

    public void clearProtectionRegion(long projectorId) {
	ProjectorData projector = projectors.get(projectorId);

	if (projector == null || projector.protectionRegion == null) {
	    return;
	}

	projector.protectionRegion = null;
	setDirty();
    }

    public boolean hasProtectionRegion(long projectorId) {
	ProjectorData projector = projectors.get(projectorId);
	return projector != null && projector.protectionRegion != null;
    }

    public List<FortronProtectionRegion> getProtectionRegions(BlockPos center, int radius) {
	List<FortronProtectionRegion> result = new ArrayList<>();
	for (ProjectorData projector : projectors.values()) {
	    FortronProtectionRegion region = projector.protectionRegion;

	    if (region != null && region.intersects(center, radius)) {
		result.add(region);
	    }
	}

	return result;
    }

    private static final class ProjectorData {

	private final long projectorPos;

	private final Long2ObjectOpenHashMap<LongOpenHashSet> fieldsByChunk = new Long2ObjectOpenHashMap<>();

	private @Nullable FortronProtectionRegion protectionRegion;

	private ProjectorData(long projectorPos) {
	    this.projectorPos = projectorPos;
	}
    }
}