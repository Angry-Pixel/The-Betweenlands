package thebetweenlands.common.world.storage.offlinedata;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.IOUtilities;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.TheBetweenlands;

public class OfflinePlayerManagerImpl implements IOfflinePlayerDataManager {
	private static class OfflinePlayerData {
		protected static final Function<UUID, OfflinePlayerData> FACTORY = (x) -> new OfflinePlayerData();
		
		private CompoundTag nbt;
		private boolean persistent;
		private boolean dirty;
		private long timestamp;
		
		protected void setData(CompoundTag nbt) {
			this.nbt = nbt;
			this.refreshUseTimestamp();
		}

		@Nullable
		protected CompoundTag getData() {
			return this.nbt;
		}

		@Nonnull
		protected CompoundTag getSavedData() {
			// Non-null copy of the existing data
			final CompoundTag nbt = this.nbt;
			return nbt != null ? nbt.copy() : new CompoundTag(0);
		}

		protected void refreshUseTimestamp() {
			this.timestamp = System.currentTimeMillis();
		}

		protected boolean isExpired() {
			return System.currentTimeMillis() - this.timestamp > 30000;
		}

		protected boolean isDirty() {
			return this.dirty;
		}
		
		protected void markDirty() {
			this.dirty = true;
		}

		protected void resetDirty() {
			this.dirty = false;
		}
	}

	// The minecraft server we're attached to
	private final MinecraftServer server;
	// The offline player data cache
	private final Object2ObjectOpenHashMap<UUID, OfflinePlayerData> offlinePlayerDataCache;

	// The UUID of the singleplayer host player
	@Nullable
	private UUID localPlayerUuid;

	public OfflinePlayerManagerImpl(MinecraftServer server) {
		this.server = server;
		this.offlinePlayerDataCache = new Object2ObjectOpenHashMap<>();
		this.localPlayerUuid = null;
	}

	// #region I/O operations
	private static File getOfflinePlayerDataFolder(MinecraftServer server) {
		return new File(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).toFile(), "offline_player_data");
	}

	@Nullable
	private Optional<CompoundTag> readOfflinePlayerDataSafely(UUID playerUuid) {
		try {
			// Check if this is the local player (i.e. the singleplayer host)
			if (Objects.equals(playerUuid, this.localPlayerUuid)) {
				// Read the local player data from local.dat, if it exists
				CompoundTag tag = this.readOfflinePlayerData("local");
				if (tag != null) {
					return Optional.of(tag);
				}
			}
			
			// Read the player's offline data from <uuid>.dat
			return Optional.of(this.readOfflinePlayerData(playerUuid.toString()));
		} catch (IOException ex) {
			TheBetweenlands.LOGGER.error("Failed loading offline player data for UUID {}", playerUuid, ex);
			return Optional.empty();
		}
	}

	@Nullable
	private CompoundTag readOfflinePlayerData(String fileName) throws IOException {
		File playerDataDir = getOfflinePlayerDataFolder(this.server);
		playerDataDir.mkdirs();
		
		File file = new File(playerDataDir, fileName + ".dat");
		
		if (file.exists()) {
			return NbtIo.readCompressed(file.toPath(), NbtAccounter.unlimitedHeap());
		} else {
			return null;
		}
	}
	// #endregion
	
	private OfflinePlayerData getOrLoadOfflinePlayerData(UUID playerUuid) {
		// Get the player data instance
		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
		
		// If the data is already loaded, return it
		if (data != null) {
			// Data exists!
			return data;
		}
		
		// The data needs to be loaded
		data = new OfflinePlayerData();
		
		// Read data from a file
		Optional<CompoundTag> tag = this.readOfflinePlayerDataSafely(playerUuid);
		
		if (tag.isPresent()) {
			data.setData(tag.get());
			// Not dirty because this data is up-to-date with what we read from the file
		}
		
		return data;
	}
	
	@Override
	public void updateCache() {
		// TODO Auto-generated method stub
		
	}
	
	@Override
	public CompoundTag getOfflinePlayerData(UUID playerUuid) {
		// Get (or load) the player data instance
		OfflinePlayerData data = this.getOrLoadOfflinePlayerData(playerUuid);

		// Refresh the use timestamp on the data
		data.refreshUseTimestamp();
		
		return data.getData();
	}

	@Override
	public void setOfflinePlayerData(UUID playerUuid, CompoundTag tag) {
		// Get an existing player data instance
		// Create a new blank playerdata instance if this is the first time this uuid has loaded
		OfflinePlayerData data = this.offlinePlayerDataCache.computeIfAbsent(playerUuid, OfflinePlayerData.FACTORY);
		
		// Update the stored data and mark dirty
		data.setData(tag);
		data.markDirty();
	}

	@Override
	public void setPersistent(UUID playerUuid, boolean persistent) {
		if (persistent) {
			// Get (or load) the player data instance
			OfflinePlayerData data = this.getOrLoadOfflinePlayerData(playerUuid);
			
			data.persistent = true;
		} else {
			// Get the player data instance
			// Do not load the data if it is not already loaded
			OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);

			if (data != null && data.persistent) {
				data.persistent = false;
				// Refresh use timestamp
				data.refreshUseTimestamp();
			}
		}
	}

	@Override
	public void loadOfflinePlayerData(UUID playerUuid) {
		// Get an existing player data instance
		// Create a new blank playerdata instance if this is the first time this uuid has loaded
		OfflinePlayerData data = this.offlinePlayerDataCache.computeIfAbsent(playerUuid, OfflinePlayerData.FACTORY);
		
		Optional<CompoundTag> tag = this.readOfflinePlayerDataSafely(playerUuid);
		
		if (tag.isPresent()) {
			data.setData(tag.get());
			data.resetDirty();
			// No resetDirty() because this data is up-to-date with what we read from the file
		}
		
		// Refresh use timestamp after load
		data.refreshUseTimestamp();
	}

	private static void runSaveTask(Runnable saveTask, boolean withIOWorker) {
		if (withIOWorker) {
			IOUtilities.withIOWorker(saveTask);
		} else {
			saveTask.run();
		}
	}
	
	@Override
	public void saveOfflinePlayerData(UUID playerUuid, boolean withIOWorker) {
		// Get an existing player data instance
		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
		
		if (data == null) {
			return; // Nothing to save
		}
		
		// This method ignores isDirty()
		
		// Get a safe copy of the data
		CompoundTag nbt = data.getSavedData();
		
		// Reset dirty because we are going to write a safe copy of the data now
		data.resetDirty();
		
		// Get parent dir
		File parentDir = getOfflinePlayerDataFolder(this.server);
		
		// Save to normal offline data location
		runSaveTask(new SaveNbtTask(playerUuid, parentDir, playerUuid.toString(), nbt), withIOWorker);
		
		// If it's the local player, also save to local.dat
		if (Objects.equals(this.localPlayerUuid, playerUuid)) {
			runSaveTask(new SaveNbtTask(playerUuid, parentDir, "local", nbt), withIOWorker);
		}
	}

	@Override
	public void saveAllOfflinePlayerData(boolean withIOWorker) {
		// This method does not ignore isDirty()
		
		final Object2ObjectOpenHashMap<UUID, OfflinePlayerData> offlinePlayerDataCache = this.offlinePlayerDataCache;
		
		if (offlinePlayerDataCache.isEmpty()) {
			return;
		}

		final UUID localUuid = this.localPlayerUuid;
		
		final int maxSize = offlinePlayerDataCache.size();

		List<UUID> uuidList = new ArrayList<>(maxSize);
		List<CompoundTag> dataList = new ArrayList<>(maxSize);

		var iterator = offlinePlayerDataCache.object2ObjectEntrySet().fastIterator();
		
		while (iterator.hasNext()) {
			var entry = iterator.next();
			final UUID uuid = entry.getKey();
			final OfflinePlayerData data = entry.getValue();
			
			if (data.isDirty()) {
				// Add to list
				uuidList.add(uuid);
				dataList.add(data.getSavedData());
				
				// Reset dirty because we are going to write a safe copy of the data now
				data.resetDirty();
			}
		}
		
		assert uuidList.size() == dataList.size();

		if (uuidList.isEmpty()) {
			// There was nothing dirty to write
			return;
		}
		
		// Get parent dir
		File parentDir = getOfflinePlayerDataFolder(this.server);

		// Get data for save task
		final UUID[] uuids = uuidList.toArray(UUID[]::new);
		final CompoundTag[] data = dataList.toArray(CompoundTag[]::new);
		
		// Save the data to files
		runSaveTask(new SaveAllNbtTask(localUuid, parentDir, uuids, data), withIOWorker);
	}

	@Override
	public void setLocalPlayer(UUID playerUuid) {
		// Update the local player uuid
		this.localPlayerUuid = playerUuid;
		
		// TODO if the local player uuid changed, and the new local player has loaded data, then refresh from local.dat
//		// Get the local player data if it is loaded
//		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
	}
	
	// Task to save the nbt for exactly one player
	private static record SaveNbtTask(UUID uuid, File parentDir, String fileName, CompoundTag nbt) implements Runnable {

		@Override
		public void run() {
			final File parentDir  = this.parentDir; 
			final String fileName = this.fileName;
			final CompoundTag nbt = this.nbt;

			// Create parent directories if they don't already exist
			parentDir.mkdirs();
			
			// The file we'll be writing to
			File file = new File(parentDir, fileName + ".dat");

			try {
				// Write our NBT to storage
				IOUtilities.writeNbtCompressed(nbt, file.toPath());
			} catch (IOException ioexception) {
				TheBetweenlands.LOGGER.error("Failed saving offline player data for UUID {} to {}", this.uuid, file, ioexception);
			}
		}
	}

	// Task to save the nbt for multiple files
	private static record SaveAllNbtTask(@Nullable UUID localUuid, File parentDir, UUID[] uuids, CompoundTag[] data) implements Runnable {

		public SaveAllNbtTask {
			assert uuids.length == data.length;
		}
		
		private static void saveTo(final File parentDir, final UUID uuid, final CompoundTag nbt, final String fileName) {
			// The file we'll be writing to
			File file = new File(parentDir, fileName + ".dat");

			try {
				// Write our NBT to storage
				IOUtilities.writeNbtCompressed(nbt, file.toPath());
			} catch (IOException ioexception) {
				TheBetweenlands.LOGGER.error("Failed saving offline player data for UUID {} to {}", uuid, file, ioexception);
			}
		}
		
		@Override
		public void run() { 
			final UUID localUuid     = this.localUuid;
			final File parentDir     = this.parentDir;
			final UUID[] uuids       = this.uuids;
			final CompoundTag[] data = this.data;
			
			// Create parent directories if they don't already exist
			parentDir.mkdirs();

			assert uuids.length == data.length;
			
			final int length = uuids.length;
			
			for (int i = 0; i < length; ++i) {
				final UUID uuid = uuids[i];
				final CompoundTag nbt = data[i];
				final String fileName = uuid.toString();
				
				saveTo(parentDir, uuid, nbt, fileName);
				
				if (Objects.equals(localUuid, uuid)) {
					saveTo(parentDir, uuid, nbt, "local");
				}
			}
		}
	}

//	@Override
//	public void updateCache() {
//		Iterator<Entry<UUID, OfflinePlayerData>> playerDataIT = this.offlinePlayerDataCache.entrySet().iterator();
//		while (playerDataIT.hasNext()) {
//			Entry<UUID, OfflinePlayerData> entry = playerDataIT.next();
//
//			OfflinePlayerData data = entry.getValue();
//
//			if (data.isExpired()) {
//				if (data.isDirty()) {
//					this.saveOfflinePlayerDataSafely(entry.getKey(), data.getData());
//				}
//
//				playerDataIT.remove();
//			}
//		}
//	}
//
//	@Nullable
//	@Override
//	public CompoundTag getOfflinePlayerData(UUID playerUuid) {
//		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
//		if (data != null) {
//			data.refreshUseTimestamp();
//			return data.nbt;
//		}
//
//		CompoundTag nbt = this.loadOfflinePlayerDataSafely(playerUuid);
//		if (nbt != null) {
//			data = new OfflinePlayerData();
//			data.setData(nbt);
//			this.offlinePlayerDataCache.put(playerUuid, data);
//			return nbt;
//		}
//
//		return null;
//	}
//
//	private File getOfflinePlayerDataFolder(ServerLevel level) {
//		File file = new File(level.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).toFile(), "offline_player_data");
//		file.mkdirs();
//		return file;
//	}
//
//	@Nullable
//	private CompoundTag loadOfflinePlayerDataSafely(UUID playerUuid) {
//		try {
//			return this.loadOfflinePlayerData(playerUuid);
//		} catch (IOException ex) {
//			TheBetweenlands.LOGGER.error("Failed loading offline player data for UUID {}", playerUuid, ex);
//		}
//		return null;
//	}
//
//	@Nullable
//	private CompoundTag loadOfflinePlayerData(UUID playerUuid) throws IOException {
//		String fileName = playerUuid.toString();
//
//		File file = new File(this.getOfflinePlayerDataFolder(this.level), fileName + ".dat");
//
//		if (file.exists()) {
//			return NbtIo.readCompressed(new FileInputStream(file), NbtAccounter.unlimitedHeap());
//		}
//
//		return null;
//	}
//
//	@Override
//	public void setOfflinePlayerData(UUID playerUuid, CompoundTag nbt) {
//		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
//		if (data != null) {
//			data.setData(nbt);
//		} else {
//			data = new OfflinePlayerData();
//			data.setData(nbt);
//			this.offlinePlayerDataCache.put(playerUuid, data);
//		}
//	}
//
//	private boolean saveOfflinePlayerDataSafely(UUID playerUuid, CompoundTag nbt) {
//		try {
//			this.saveOfflinePlayerData(playerUuid, nbt);
//			return true;
//		} catch (IOException ex) {
//			TheBetweenlands.LOGGER.error("Failed saving offline player data for UUID {}", playerUuid, ex);
//		}
//		return false;
//	}
//
//	private void saveOfflinePlayerData(UUID playerUuid, CompoundTag nbt) throws IOException {
//		String fileName = playerUuid.toString();
//
//		File folder = this.getOfflinePlayerDataFolder(this.level);
//
//		File tempFile = new File(folder, fileName + ".dat.tmp");
//		File currentFile = new File(folder, fileName + ".dat");
//
//		NbtIo.writeCompressed(nbt, new FileOutputStream(tempFile));
//
//		if (currentFile.exists()) {
//			currentFile.delete();
//		}
//
//		if (!tempFile.renameTo(currentFile)) {
//			throw new IOException(String.format("Failed renaming %s to %s", tempFile, currentFile));
//		}
//	}
//	
//	@Override
//	public void setPersistent(UUID playerUuid, boolean persistent) {
//		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
//	}
//
//	@Override
//	public void saveOfflinePlayerData(UUID playerUuid) {
//		// TODO Auto-generated method stub
//		
//	}
//
//	@Override
//	public void saveAllOfflinePlayerData() {
//		for (Entry<UUID, OfflinePlayerData> entry : this.offlinePlayerDataCache.entrySet()) {
//			if (entry.getValue().isDirty()) {
//				this.saveOfflinePlayerDataSafely(entry.getKey(), entry.getValue().getData());
//			}
//		}
//	}
//
//	@Nullable
//	private static OfflinePlayerManagerImpl handler = null;
//
//	@Nullable
//	private static ServerLevel getMainWorld(LevelAccessor level) {
//		if (level instanceof ServerLevel server && level == server.getLevel()) {
//			return server;
//		}
//		return null;
//	}
//
//	//TODO hook up events to game bus
//	public static void onWorldLoad(LevelEvent.Load event) {
//		ServerLevel level = getMainWorld(event.getLevel());
//		if (level != null) {
//			if (handler != null) {
//				handler.saveAllOfflinePlayerData();
//			}
//			handler = new OfflinePlayerManagerImpl(level);
//		}
//	}
//
//	public static void onWorldUnload(LevelEvent.Unload event) {
//		ServerLevel world = getMainWorld(event.getLevel());
//		if (world != null) {
//			if (handler != null) {
//				handler.saveAllOfflinePlayerData();
//			}
//			handler = null;
//		}
//	}
//
//	public static void onWorldSave(LevelEvent.Save event) {
//		ServerLevel world = getMainWorld(event.getLevel());
//		if (world != null && handler != null) {
//			handler.saveAllOfflinePlayerData();
//		}
//	}
//
//	public static void onServerTick(ServerTickEvent.Post event) {
//		if (handler != null) {
//			handler.updateCache();
//		}
//	}
}
