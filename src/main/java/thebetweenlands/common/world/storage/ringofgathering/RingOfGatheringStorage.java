package thebetweenlands.common.world.storage.ringofgathering;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.saveddata.SavedData;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.world.storage.ringofgathering.instance.RingOfGatheringData;

public class RingOfGatheringStorage extends SavedData {

	// In the past, there was a time that offline playerdata was stored in a separate directory to normal playerdata
	// However, now everything is all stored in the same directory (in the hope there won't be any collisions)
	// As such, we will also store this data in a single directory
	public static final String ID_PREFIX = "thebetweenlands/minions/";
	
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
	
	@Override
	public boolean isDirty() {
		return super.isDirty() || this.userData.isDirty();
	}
	
	@Override
	public void setDirty(boolean dirty) {
		super.setDirty(dirty);
		this.userData.setDirty(dirty);
	}
	
	public void load(CompoundTag tag, Provider registries) {
		// No older data versions just yet
		
		this.userData.deserializeNBT(registries, tag.getCompound("data"));
	}
	
	@Override
	public void save(File file, Provider registries) {
		// Copy of vanilla method with extra code for creating parent directories
		if (this.isDirty()) {
			CompoundTag compoundtag = new CompoundTag();
			compoundtag.put("data", this.save(new CompoundTag(), registries));
			NbtUtils.addCurrentDataVersion(compoundtag);
			
			//copy the contents to handle mods that just append an existing Tag to the Compound
			CompoundTag copied = compoundtag.copy();
			
			net.neoforged.neoforge.common.IOUtilities.withIOWorker(()->{
				try {
					// Create parent directories if they don't already exist
					Path parentDir = file.toPath().getParent();
					if (parentDir != null) {
						Files.createDirectories(parentDir);
					}
					// Write our NBT to storage
					net.neoforged.neoforge.common.IOUtilities.writeNbtCompressed(copied, file.toPath());
				} catch (IOException ioexception) {
					TheBetweenlands.LOGGER.error("Could not save data {}", this, ioexception);
				}
			});
			
			this.setDirty(false);
		}
	}
	
	@Override
	public CompoundTag save(CompoundTag tag, Provider registries) {
		tag.putInt("minion_data_version", RING_OF_GATHERING_DATA_VERSION);
		
		tag.put("data", this.userData.serializeNBT(registries));
		
		return tag;
	}
	
}
