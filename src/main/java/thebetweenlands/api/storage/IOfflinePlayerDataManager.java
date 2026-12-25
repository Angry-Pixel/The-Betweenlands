package thebetweenlands.api.storage;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.IOUtilities;

/**
 * Persistent data storage for players even when they aren't logged in.
 * Not to be confused with: handling data for players on an offline mode server.
 */
public interface IOfflinePlayerDataManager {
	void updateCache();
	
	/**
	 * Returns offline data specific to the player with the specified UUID.
	 * This data is always available, regardless of whether the player is on- or offline.
	 * Use {@link #setOfflinePlayerData(UUID, CompoundTag)} after changing data to make sure it
	 * is saved.
	 * @param playerUuid
	 * @return
	 */
	@Nullable
	CompoundTag getOfflinePlayerData(UUID playerUuid);
	
	/**
	 * Sets the offline data of the player with the specified UUID.
	 * @param playerUuid
	 * @param tag
	 */
	void setOfflinePlayerData(UUID playerUuid, CompoundTag tag);
	
	/**
	 * Sets the offline data associated with a player to be persistent.
	 * While persistent, the offline data will remain loaded.
	 * @param playerUuid
	 * @param persistent
	 */
	void setPersistent(UUID playerUuid, boolean persistent);
	
	/**
	 * (Re)loads the offline data associated with a player from disk.
	 * @param playerUuid
	 */
	void loadOfflinePlayerData(UUID playerUuid);
	
	/**
	 * Saves the offline data associated with a player to disk.
	 * @param playerUuid
	 * @param withIOWorker should an {@link IOUtilities#withIOWorker(Runnable) I/O Worker} be used?
	 */
	void saveOfflinePlayerData(UUID playerUuid, boolean withIOWorker);
	
	/**
	 * Saves all offline player data to disk.
	 * @param withIOWorker should an {@link IOUtilities#withIOWorker(Runnable) I/O Worker} be used?
	 */
	void saveAllOfflinePlayerData(boolean withIOWorker);
	
	/**
	 * Sets the UUID of the player that will read and write from {@code local.dat}.
	 * Setting it to {@code null} means no player will use {@code local.dat}.
	 * 
	 * <p>
	 * In singleplayer, the host's playerdata is read and stored in {@code level.dat},
	 * so this is set to make a player read from {@code local.dat} and write to 
	 * {@code local.dat} (in addition to their default {@code <uuid>.dat}).
	 * </p>
	 * 
	 * @param playerUuid
	 */
	public void setLocalPlayer(@Nullable UUID playerUuid);
	
}
