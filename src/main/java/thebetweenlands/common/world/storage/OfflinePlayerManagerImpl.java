package thebetweenlands.common.world.storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.level.BetweenlandsServer;

public class OfflinePlayerManagerImpl implements IOfflinePlayerDataManager {
	private static class OfflinePlayerData {
		private CompoundTag nbt;
		private boolean dirty;
		private long timestamp;

		protected void setData(CompoundTag nbt) {
			this.nbt = nbt;
			this.dirty = true;
			this.refreshUseTimestamp();
		}

		protected CompoundTag getData() {
			return this.nbt;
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

		protected void resetDirty() {
			this.dirty = false;
		}
	}

	private final Map<UUID, OfflinePlayerData> offlinePlayerDataCache = new HashMap<>();

	private final ServerLevel level;

	public OfflinePlayerManagerImpl(ServerLevel level) {
		this.level = level;
	}

	@Override
	public void updateCache() {
		Iterator<Entry<UUID, OfflinePlayerData>> playerDataIT = this.offlinePlayerDataCache.entrySet().iterator();
		while (playerDataIT.hasNext()) {
			Entry<UUID, OfflinePlayerData> entry = playerDataIT.next();

			OfflinePlayerData data = entry.getValue();

			if (data.isExpired()) {
				if (data.isDirty()) {
					this.saveOfflinePlayerDataSafely(entry.getKey(), data.getData());
				}

				playerDataIT.remove();
			}
		}
	}

	@Nullable
	@Override
	public CompoundTag getOfflinePlayerData(UUID playerUuid) {
		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
		if (data != null) {
			data.refreshUseTimestamp();
			return data.nbt;
		}

		CompoundTag nbt = this.loadOfflinePlayerDataSafely(playerUuid);
		if (nbt != null) {
			data = new OfflinePlayerData();
			data.setData(nbt);
			this.offlinePlayerDataCache.put(playerUuid, data);
			return nbt;
		}

		return null;
	}

	private File getOfflinePlayerDataFolder(ServerLevel level) {
		File file = new File(level.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).toFile(), "offline_player_data");
		file.mkdirs();
		return file;
	}

	@Nullable
	private CompoundTag loadOfflinePlayerDataSafely(UUID playerUuid) {
		try {
			return this.loadOfflinePlayerData(playerUuid);
		} catch (IOException ex) {
			TheBetweenlands.LOGGER.error("Failed loading offline player data for UUID {}", playerUuid, ex);
		}
		return null;
	}

	@Nullable
	private CompoundTag loadOfflinePlayerData(UUID playerUuid) throws IOException {
		String fileName = playerUuid.toString();

		File file = new File(this.getOfflinePlayerDataFolder(this.level), fileName + ".dat");

		if (file.exists()) {
			return NbtIo.readCompressed(new FileInputStream(file), NbtAccounter.unlimitedHeap());
		}

		return null;
	}

	@Override
	public void setOfflinePlayerData(UUID playerUuid, CompoundTag nbt) {
		OfflinePlayerData data = this.offlinePlayerDataCache.get(playerUuid);
		if (data != null) {
			data.setData(nbt);
		} else {
			data = new OfflinePlayerData();
			data.setData(nbt);
			this.offlinePlayerDataCache.put(playerUuid, data);
		}
	}

	private boolean saveOfflinePlayerDataSafely(UUID playerUuid, CompoundTag nbt) {
		try {
			this.saveOfflinePlayerData(playerUuid, nbt);
			return true;
		} catch (IOException ex) {
			TheBetweenlands.LOGGER.error("Failed saving offline player data for UUID {}", playerUuid, ex);
		}
		return false;
	}

	private void saveOfflinePlayerData(UUID playerUuid, CompoundTag nbt) throws IOException {
		String fileName = playerUuid.toString();

		File folder = this.getOfflinePlayerDataFolder(this.level);

		File tempFile = new File(folder, fileName + ".dat.tmp");
		File currentFile = new File(folder, fileName + ".dat");

		NbtIo.writeCompressed(nbt, new FileOutputStream(tempFile));

		if (currentFile.exists()) {
			currentFile.delete();
		}

		if (!tempFile.renameTo(currentFile)) {
			throw new IOException(String.format("Failed renaming %s to %s", tempFile, currentFile));
		}
	}

	@Override
	public void saveOfflinePlayerData(UUID playerUuid) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void saveAllOfflinePlayerData() {
		for (Entry<UUID, OfflinePlayerData> entry : this.offlinePlayerDataCache.entrySet()) {
			if (entry.getValue().isDirty()) {
				this.saveOfflinePlayerDataSafely(entry.getKey(), entry.getValue().getData());
			}
		}
	}

	@Nullable
	private static OfflinePlayerManagerImpl handler = null;

	@Nullable
	private static ServerLevel getMainWorld(LevelAccessor level) {
		if (level instanceof ServerLevel server && level == server.getLevel()) {
			return server;
		}
		return null;
	}

	//TODO hook up events to game bus
	public static void onWorldLoad(LevelEvent.Load event) {
		ServerLevel level = getMainWorld(event.getLevel());
		if (level != null) {
			if (handler != null) {
				handler.saveAllOfflinePlayerData();
			}
			handler = new OfflinePlayerManagerImpl(level);
		}
	}

	public static void onWorldUnload(LevelEvent.Unload event) {
		ServerLevel world = getMainWorld(event.getLevel());
		if (world != null) {
			if (handler != null) {
				handler.saveAllOfflinePlayerData();
			}
			handler = null;
		}
	}

	public static void onWorldSave(LevelEvent.Save event) {
		ServerLevel world = getMainWorld(event.getLevel());
		if (world != null && handler != null) {
			handler.saveAllOfflinePlayerData();
		}
	}

	public static void onServerTick(ServerTickEvent.Post event) {
		if (handler != null) {
			handler.updateCache();
		}
	}
}
