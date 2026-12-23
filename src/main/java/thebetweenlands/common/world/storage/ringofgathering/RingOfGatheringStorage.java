package thebetweenlands.common.world.storage.ringofgathering;

import java.util.UUID;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import thebetweenlands.common.world.storage.ringofgathering.instance.RingOfGatheringData;

public class RingOfGatheringStorage extends SavedData {

	// In the past, there was a time that offline playerdata was stored in a separate directory to normal playerdata
	// However, now everything is all stored in the same directory (in the hope there won't be any collisions)
	// As such, we will also store this data in a single directory
	public static final String ID_PREFIX = "thebetweenlands/ringofgathering/";
	
	// Currently this is mostly just a wrapper around a RingOfGatheringData
	// but these are player pets we're dealing with, so it doesn't hurt to futureproof a little
	public static final int RING_OF_GATHERING_DATA_VERSION = 0;
	
	/**
	 * Creates a factory for {@link RingOfGatheringStorage} with a specific {@link UUID}
	 * @param uuid the UUID of the player this storage refers to
	 * @return a factory for ring of gathering data with the target uuid
	 */
	public static SavedData.Factory<RingOfGatheringStorage> factory(UUID uuid) {
		return new SavedData.Factory<RingOfGatheringStorage>(
				() -> new RingOfGatheringStorage(uuid),
				(tag, provider) -> RingOfGatheringStorage.load(uuid, tag, provider)
			);
	}

	private final RingOfGatheringData userData;
	
	public RingOfGatheringStorage(UUID uuid) {
		this.userData = new RingOfGatheringData(uuid);
	}
	
	public RingOfGatheringData getUserData() {
		return this.userData;
	}
	
	public static RingOfGatheringStorage load(UUID uuid, CompoundTag tag, Provider registries) {
		RingOfGatheringStorage storage = new RingOfGatheringStorage(uuid);
		
		storage.load(tag, registries);
		
		return storage;
	}
	
	public void load(CompoundTag tag, Provider registries) {
		// No older data versions just yet
		
		this.userData.deserializeNBT(registries, tag.getCompound("data"));
	}
	
	@Override
	public CompoundTag save(CompoundTag tag, Provider registries) {
		tag.putInt("DataVersion", RING_OF_GATHERING_DATA_VERSION);
		
		tag.put("data", this.userData.serializeNBT(registries));
		
		return tag;
	}
	
}
