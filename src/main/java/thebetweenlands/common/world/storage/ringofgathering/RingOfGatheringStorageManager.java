package thebetweenlands.common.world.storage.ringofgathering;

import java.util.Objects;
import java.util.UUID;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import thebetweenlands.common.component.entity.RingOfGatheringMinionData;
import thebetweenlands.common.registries.AttachmentRegistry;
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
	private final Object2ObjectMap<UUID, RingOfGatheringStorage> loadedStorage;
	
	private RingOfGatheringStorageManager(ServerLevel level) {
		this.level  = Objects.requireNonNull(level);
		this.server = Objects.requireNonNull(level.getServer());
		
		this.loadedStorage = new Object2ObjectOpenHashMap<UUID, RingOfGatheringStorage>();
		
		assert this.isValid();
	}
	
	// #region attachment creation
	/**
	 * Creates a new Ring of Gathering Storage Manager for the target, if and only if it's the {@link MinecraftServer#overworld primary level} of a {@link MinecraftServer}
	 * @param level
	 * @return
	 */
	public static RingOfGatheringStorageManager create(IAttachmentHolder attachmentHolder) {
		// "If the holder is of the wrong type, the constructor should throw an exception."
		if (!(attachmentHolder instanceof ServerLevel level) || level != getPrimaryLevel(level)) {
			throw new IllegalArgumentException("The Ring of Gathering Storage Manager may only be attached to the primary world of a server");
		}
		
		return new RingOfGatheringStorageManager(level);
	}

	/**
	 * Gets the Storage Manager associated with this level's MinecraftServer
	 * @param level
	 * @return
	 * @throws IllegalArgumentException if the level is a client-side level
	 * 
	 * @requires !level.isClientSide()
	 */
	public static RingOfGatheringStorageManager getStorageManager(LevelAccessor level) {
		if (level.isClientSide()) {
			throw new IllegalArgumentException("The Ring of Gathering Storage Manager only exists on server levels");
		}
		
		ServerLevel primaryLevel = getPrimaryLevel(level);
		
		return primaryLevel.getData(AttachmentRegistry.RING_OF_GATHERING_MANAGER);
	}

	/**
	 * Gets the Storage Manager associated with this level's MinecraftServer,
	 * and then the owner data for the minion identified by {@code minionData}
	 * @param level
	 * @param minionData the minion data to get the owner for
	 * @return
	 * @throws IllegalArgumentException if the level is a client-side level
	 * 
	 * @requires !level.isClientSide()
	 */
	public static RingOfGatheringData getOwnerData(LevelAccessor level, RingOfGatheringMinionData minionData) {
		return getPlayerData(level, minionData.ownerUuid());
	}

	/**
	 * Gets the Storage Manager associated with this level's MinecraftServer,
	 * and then the data for the player with uuid {@code uuid}
	 * @param level
	 * @param uuid the player uuid to get the data for
	 * @return
	 * @throws IllegalArgumentException if the level is a client-side level
	 * 
	 * @requires !level.isClientSide()
	 */
	public static RingOfGatheringData getPlayerData(LevelAccessor level, UUID uuid) {
		return getStorageManager(level).getOwnerData(uuid);
	}
	
	/**
	 * Gets the server's primary level from a regular server level
	 * @param level
	 * @return
	 * 
	 * @requires !level.isClientSide()
	 */
	private static ServerLevel getPrimaryLevel(LevelAccessor level) {
		return level.getServer().overworld();
	}
	// #endregion attachment creation
	
	private boolean isValid() {
		assert !this.level.isClientSide();
		assert this.level == this.server.overworld();
		assert this.level == getPrimaryLevel(this.level);
		
		return (
			!this.level.isClientSide() &&
			this.level == this.server.overworld() &&
			this.level == getPrimaryLevel(this.level)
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
	 * Gets the associated minion instance for a minion's data
	 * @param minion
	 * @return
	 */
	public MinionInstance getOrCreateMinionInstance(RingOfGatheringMinionData minion) {
		if (!minion.isValid()) {
			return null;
		}
		
		RingOfGatheringData ownerData = this.getOwnerData(minion.ownerUuid());
		
		// TODO once adding / getting minions is set up
		
		return null;
	}
}
