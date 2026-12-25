package thebetweenlands.api.storage;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;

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
	 * Saves the offline data associated with a player to disk.
	 * @param playerUuid
	 */
	void saveOfflinePlayerData(UUID playerUuid);
	
	/**
	 * Saves all offline player data to disk.
	 */
	void saveAllOfflinePlayerData();
}
