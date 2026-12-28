package thebetweenlands.common.world.storage.ringofgathering;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.DimensionDataStorage;
import thebetweenlands.common.component.entity.RingOfGatheringMinionData;
import thebetweenlands.common.component.level.BetweenlandsServer;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.instance.RingOfGatheringData;

/**
 * Helper for managing the persistent player storage for the Ring of Gathering.
 * 
 * Exactly one instance is associated with a {@link MinecraftServer}, via a data attachment to
 */
public class RingOfGatheringStorageManager {
	private final ServerLevel level;
	private final MinecraftServer server;
	/**
	 * All of the loaded storage instances
	 */
	private final Object2ObjectMap<UUID, RingOfGatheringStorage> loadedStorage;
	/**
	 * Flag that is set when our world is saved.
	 * On the next server tick, all alive minions are checked (in case they somehow unloaded without telling us).
	 */
	private boolean recheckAlive = false;
	
	/**
	 * Creatres a new Ring of Gathering Storage Manager for the target server and its primary world.
	 */
	public RingOfGatheringStorageManager(ServerLevel level, MinecraftServer server) {
		this.level  = Objects.requireNonNull(level);
		this.server = Objects.requireNonNull(server);
		
		this.loadedStorage = new Object2ObjectOpenHashMap<UUID, RingOfGatheringStorage>();
		
		assert this.isValid();
	}
	
	// #region static accessors
	/**
	 * Gets the Ring of Gathering Storage Manager associated with this level's MinecraftServer
	 * @param level
	 * @return {@code null} if the level is a client level; otherwise, returns the
	 *         {@link RingOfGatheringStorageManager} instance attached to the server.
	 * @throws NullPointerException if a server level has a {@code null} {@link LevelAccessor#getServer() server}
	 * 
	 * @ensures  level.isClientSide() ==> \result == null
	 * @ensures !level.isClientSide() ==> \result != null
	 */
	public static RingOfGatheringStorageManager getStorageManager(LevelAccessor level) {
		if (level.isClientSide()) {
			return null;
		}
		
		return BetweenlandsServer.getServer(level).getRingOfGatheringStorageManager();
	}

	/**
	 * Gets the Ring of Gathering Storage Manager associated with this MinecraftServer
	 * @param server
	 * @return the {@link RingOfGatheringStorageManager} instance attached to {@code server}
	 * @throws NullPointerException if {@code server} is {@code null}
	 */
	public static RingOfGatheringStorageManager getStorageManager(MinecraftServer server) {
		return BetweenlandsServer.getServer(server).getRingOfGatheringStorageManager();
	}

	/**
	 * Gets the RoG data associated with the minion's owner,
	 * from the Storage Manager attached to this level's server.
	 * 
	 * <p>
	 * If the minion data is not {@link RingOfGatheringMinionData#isValid()} valid,
	 * then this method will return {@code null}
	 * </p>
	 * 
	 * @param level
	 * @param minionData the minion data to get the owner for
	 * @return {@code null} if the level is a client level or the minion data is invalid;
	 *         otherwise, returns the {@link RingOfGatheringData} instance associated 
	 *         with this minion's owner.
	 * @throws NullPointerException if a server level has a {@code null} {@link LevelAccessor#getServer() server}
	 * @throws NullPointerException if {@code minionData} is {@code null}
	 * 
	 * @ensures  level.isClientSide() ==> \result == null
	 * @ensures !level.isClientSide() ==> \result != null
	 */
	public static RingOfGatheringData getOwnerData(LevelAccessor level, RingOfGatheringMinionData minionData) {
		if (minionData.isValid()) {
			return getPlayerData(level, minionData.ownerUuid());
		} else {
			return null;
		}
	}

	/**
	 * Gets the RoG data associated with the player uuid {@code uuid},
	 * from the Storage Manager attached to this level's server.
	 * @param level
	 * @param uuid  the uuid of the player to get the data for
	 * @return {@code null} if the level is a client level; otherwise, returns the
	 *         {@link RingOfGatheringData} instance associated with this uuid on this server.
	 * @throws NullPointerException if a server level has a {@code null} {@link LevelAccessor#getServer()}
	 * 
	 * @ensures  level.isClientSide() ==> \result == null
	 * @ensures !level.isClientSide() ==> \result != null
	 */
	public static RingOfGatheringData getPlayerData(LevelAccessor level, UUID uuid) {
		final RingOfGatheringStorageManager manager = getStorageManager(level);
		
		if (manager == null) {
			return null;
		} else {
			return manager.getOwnerData(uuid);
		}
	}
	// #endregion static accessors
	
	private boolean isValid() {
		assert !this.level.isClientSide();
		
		final BetweenlandsServer blServer = BetweenlandsServer.getServer(this.level);
		final BetweenlandsServer blServer2 = BetweenlandsServer.getServer(this.server);
		
		assert blServer == blServer2;
		assert this.level == blServer.getServerLevel();
		
		return (
			!this.level.isClientSide() &&
			blServer == blServer2 &&
			this.level == blServer.getServerLevel()
		);
	}
	
	private DimensionDataStorage getDataStorage() {
		return this.level.getDataStorage();
	}
	
	/**
	 * Gets the {@link RingOfGatheringStorage} for the player with UUID {@code uuid}
	 * @param level
	 * @param uuid
	 * @return
	 * 
	 * @requires !level.isClientSide()
	 */
	public RingOfGatheringStorage getStorage(UUID uuid) {
		assert this.isValid();
		
		// Get the data storage for this server
		DimensionDataStorage dataStorage = this.getDataStorage();
		
		// Get the name of this player's minion storage
		String storageName = RingOfGatheringStorage.ID_PREFIX + uuid.toString();
		
		// Get and return the storage data associated with this uuid
		RingOfGatheringStorage storage = dataStorage.computeIfAbsent(RingOfGatheringStorage.factory(uuid), storageName);
		this.loadedStorage.put(uuid, storage);
		return storage;
	}
	
	/**
	 * Returns whether a level is the level that this data is stored on
	 * @param level
	 * @return
	 */
	public boolean isStorageLevel(LevelAccessor level) {
		return level == this.level;
	}
	
	/**
	 * Unloads {@link RingOfGatheringStorage} instances that are no longer necessary
	 * (i.e. the owner is offline, all their minions are unloaded, and they have no dirty data to write)
	 */
	public void cleanupStorage() {
		// TODO
	}
	
	/**
	 * Gets the loaded ring of gathering data associated with an owner UUID, or creates/loads the storage for it otherwise
	 * @param ownerUUID
	 * @return
	 */
	public RingOfGatheringData getOwnerData(UUID ownerUUID) {
		RingOfGatheringStorage storage = this.loadedStorage.get(ownerUUID);
		
		if (storage == null) {
			storage = this.getStorage(ownerUUID);
		}
		
		return storage.getUserData();
	}
	
	/**
	 * Gets the associated minion holder for a minion's data.
	 * If {@link RingOfGatheringMinionData#ownerUuid() the owner} has no minion with the
	 * specified {@link RingOfGatheringMinionData#minionUuid() minion uuid}, then a new
	 * uninitialized minion holder is created and added to the owner.
	 * @param minion
	 * @return
	 */
	public MinionHolder getOrCreateMinionHolder(RingOfGatheringMinionData minion) {
		if (!minion.isValid()) {
			return null;
		}

		final UUID minionUUID = minion.minionUuid();
		final UUID ownerUuid = minion.ownerUuid();
		
		RingOfGatheringData ownerData = this.getOwnerData(ownerUuid);
		
		MinionHolder minionHolder = ownerData.getMinionHolderOrNull(minionUUID);
		
		if (minionHolder == null) {
			// Create a new uninitialized minion holder
			minionHolder = MinionHolder.createUninitialized(minionUUID);
			ownerData.setMinionHolder(minionUUID, minionHolder);
		}
		
		return minionHolder;
	}
	
	/**
	 * Called at the start of every server tick
	 */
	public void onServerTick(BooleanSupplier hasIoTime) {
		// TODO recheckAlive
		
	}
}
