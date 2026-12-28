package thebetweenlands.common.handler;

import java.util.Objects;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.entity.RingOfGatheringMinionData;
import thebetweenlands.common.registries.AttachmentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.instance.RingOfGatheringData;

public class RingOfGatheringHandler {

	public static void init() {
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onServerTick);
		
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onWorldSave);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityLoad);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityRemoval);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onChunkSave);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerSave);
		
		// Note: ChunkEvent.Load is called after that chunk's entities have been added to the world, so it's not super useful
		
		// Player login / logout events
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerJoin);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerLeave);
	}
	
	/**
	 * Calls {@link RingOfGatheringStorageManager#onServerTick(java.util.function.BooleanSupplier)} at the start of every server tick
	 * @param event
	 */
	public static void onServerTick(ServerTickEvent.Pre event) {
		RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(event.getServer());
		
		if (storageManager != null) {
			storageManager.onServerTick(event::hasTime);
		}
	}
	
	/**
	 * Is the entity valid as a minion?
	 * @param entity
	 * @return
	 */
	public static boolean isValidMinion(Entity entity) {
		return entity != null && !(entity instanceof Player);
	}

	/**
	 * Is the entity a minion?
	 * @param entity
	 * @return
	 * 
	 * @ensures \result ==> isValidMinion(entity)
	 * @ensures \result ==> entity.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA)
	 * @ensures \result ==> entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA).isValid()
	 */
	public static boolean isMinion(Entity entity) {
		return isValidMinion(entity) && entity.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA) && entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA).isValid();
	}
	
	/**
	 * Returns whether the entity with minion data {@code minionData} is outdated on minion holder {@code minionHolder}
	 * @param minionHolder
	 * @param minionData
	 * @return
	 */
	private static boolean isOutdatedMinion(MinionHolder minionHolder, RingOfGatheringMinionData minionData) {
		return minionData.minionGeneration() < minionHolder.getActiveInstance().getMinionGeneration();
	}

	/**
	 * Gets the minion data associated with the {@code player}.
	 * Returns {@code null} if there is no minion data associated with {@code player},
	 * or if {@code player} is not a server player.
	 * @param entity
	 * @return
	 * 
	 * @ensures (\result != null) ==> (player instanceof ServerPlayer)
	 */
	public static RingOfGatheringData getPlayerData(Level level, Entity player) {
		if (level.isClientSide() || !(player instanceof ServerPlayer)) {
			// Only runs on the server
			// Only runs when equipped by a player
			return null;
		}

		// Get the player's Ring of Gathering data
		RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(level);
		RingOfGatheringData ownerData = storageManager.getOwnerData(player.getUUID());
		
		return ownerData;
	}
	
	public static void onWorldSave(LevelEvent.Save event) {
		final LevelAccessor level = event.getLevel();
		if (level.isClientSide()) {
			// Only run on the server
			return;
		}

		// This event is called after SavedData instances get their save() method called
		// So, this is after our data has been written
		// Therefore, now is the time to cleanup our storage

		RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(level);
		
		if (storageManager.isStorageLevel(level)) {
			storageManager.cleanupStorage();
		}
		
	}
	
//	private static void createNewMinionEntry(Level level, Entity entity, RingOfGatheringMinionData minionData) {
//		
//	}
	
	/**
	 * Initializes a minion holder
	 * @param level
	 * @param entity
	 * @param minionHolder
	 * @requires level != null && entity != null
	 * @requires minionData != null && minionHolder != null
	 * @requires !minionHolder.isInitialized()
	 * @requires isMinion(entity)
	 * @reqyures 
	 * @ensures  minionHolder.isInitialized()
	 * @ensures  minionHolder.isValid()
	 */
	private static void initializeMinionData(Level level, Entity entity, RingOfGatheringMinionData minionData, MinionHolder minionHolder) {
		assert !minionHolder.isInitialized() && minionHolder.isValid() : "precondition";
		assert isMinion(entity) : "precondition";
		assert Objects.equals(minionData.minionUuid(), minionHolder.getUUID()) : "precondition";
		
		// Get the uninitialized loaded minion instance
		MinionInstance minionInstance = minionHolder.getLoadedData();
		
		// TODO handling for if a dead mob?
		
		// Initialize minion instance
		minionInstance.initializeEntityData(level.registryAccess(), entity);
		minionInstance.initializePosition(level.dimension(), entity.chunkPosition());
		minionInstance.setMinionGeneration(minionData.minionGeneration());
		minionInstance.finalizeInitialization(MinionStatus.ALIVE);
		
		// Update the saved data according to the requirements of MinionHolder
		minionHolder.updateSavedData();
		
//		TheBetweenlands.LOGGER.info("Initialized minion entry for minion data {}, with entity {}", minionData, entity);
		
		assert minionHolder.isValid();
	}
	

	/**
	 * Updates the values of a minion instance
	 * @param level
	 * @param entity
	 * @param minionInstance
	 * @requires level != null && entity != null
	 * @requires minionData != null && minionInstance != null
	 * @requires minionInstance.isInitialized() && minionInstance.isValid()
	 * @requires isMinion(entity)
	 * @requires minionInstance.getMinionGeneration() <= minionData.minionGeneration()
	 * @ensures minionInstance.getMinionGeneration() == \old(minionData.minionGeneration())
	 * @ensures minionInstance.isInitialized() && minionInstance.isValid()
	 */
	private static void updateMinionData(Level level, Entity entity, RingOfGatheringMinionData minionData, MinionInstance minionInstance) {
		assert minionInstance.isInitialized() && minionInstance.isValid() : "precondition";
		assert isMinion(entity) : "precondition";
		assert Objects.equals(minionData.minionUuid(), minionInstance.getMinionUUID()) : "precondition";
		assert minionData.minionGeneration() >= minionInstance.getMinionGeneration() : "precondition";

		minionInstance.updateFrom(level, entity);
		minionInstance.setMinionGeneration(minionData.minionGeneration());

		// Postconditions
		assert minionData.minionGeneration() == minionInstance.getMinionGeneration() : "postcondition";
		assert minionInstance.isInitialized() && minionInstance.isValid() : "postcondition";
	}

	public static void onEntityLoad(EntityJoinLevelEvent event) {
		final Level level = event.getLevel();
		final Entity entity = event.getEntity();
		
		if (level.isClientSide() || !isMinion(entity)) {
			// Only run on the server
			// Only run with valid minions
			return;
		}
		
		RingOfGatheringMinionData minionData = entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
		
		assert minionData.isValid() : "isMinion postcondition";
		
		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getOwnerData(level, minionData);
		MinionHolder minionHolder = ownerData.getOrCreateMinionHolder(minionData);
		
		if (!minionHolder.isInitialized()) {
			// We are adding the minion to the owner's minion list for the first time
			initializeMinionData(level, entity, minionData, minionHolder);
			ownerData.markDirty();
			return;
		}

		if (event.loadedFromDisk()) {
			// Only run when an entity is set to be loaded from file
			// We need to:
			// 1. Prevent any minions with an outdated generation from spawning
			// 2. Update the status of any minions to ALIVE

			if (isOutdatedMinion(minionHolder, minionData)) {
				// Prevent any minions with an outdated generation from spawning
				event.setCanceled(true);
			} else {
				// Update minion data
				MinionInstance instance = minionHolder.getOrLoad(level.registryAccess());
				updateMinionData(level, entity, minionData, instance);
				ownerData.markDirty();
			}
		} else {
			// The entity is probably changing dimensions
			
		}
		
		assert minionHolder.isValid();
	}
	
	public static void onEntityRemoval(EntityLeaveLevelEvent event) {
		// Update minion data (e.g. mark minion as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
		final Level level = event.getLevel();
		final Entity entity = event.getEntity();

		if (level.isClientSide() || !isMinion(entity)) {
			// Only run on the server
			// Only run with valid minions
			return;
		}
		
		final Entity.RemovalReason removalReason = entity.getRemovalReason();
		
		RingOfGatheringMinionData minionData = entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
		
		assert minionData.isValid() : "isMinion postcondition";
		
		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getOwnerData(level, minionData);
		MinionHolder minionHolder = ownerData.getMinionHolderOrNull(minionData.minionUuid());

		if (minionHolder == null ) {
			TheBetweenlands.LOGGER.warn("Entity {} (marked as a generation {} minion {} of player {}) was removed from level {} with removal reason {}, without ever having a minion entry created",
				entity, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), level, removalReason);
			return;
		}

		if (!minionHolder.isInitialized()) {
			TheBetweenlands.LOGGER.warn("Entity {} (marked as a generation {} minion {} of player {}) was removed from level {} with removal reason {}, without ever having its minion entry initialized",
				entity, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), level, removalReason);
			return;
		}
		
		// If the minion is outdated, ignore
		if (isOutdatedMinion(minionHolder, minionData)) {
			return;
		}
		
		// Get the loaded minion instance
		MinionInstance minionInstance = minionHolder.getOrLoad(level.registryAccess());
		
		final MinionStatus currentMinionStatus = minionInstance.getStatus();
		
		switch (removalReason) {
			case KILLED -> {
				if (currentMinionStatus != MinionStatus.DEAD) {
					if (entity instanceof LivingEntity) {
						TheBetweenlands.LOGGER.warn("Living entity {} in level {} (marked as a generation {} minion {} of player {}) was removed due to death, but it has a minion status of {} (expected {})",
							entity, level, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), currentMinionStatus, MinionStatus.DEAD);
					} else {
						if (currentMinionStatus != MinionStatus.ALIVE) {
							TheBetweenlands.LOGGER.warn("Non-living entity {} in level {} (marked as a generation {} minion {} of player {}) was removed due to death, but it has a minion status of {} (expected {})",
								entity, level, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), currentMinionStatus, MinionStatus.ALIVE);
						}
						// Non-living entities wouldn't trigger LivingDeathEvent
						minionInstance.updateFrom(level, entity);
						minionInstance.setStatus(MinionStatus.DEAD);
						ownerData.markDirty();
					}
				}
			}
			case CHANGED_DIMENSION -> {
				// TODO special "changing dimensions" status?
			}
			case UNLOADED_TO_CHUNK, UNLOADED_WITH_PLAYER -> {
				if (currentMinionStatus == MinionStatus.ALIVE) {
					minionInstance.updateFrom(level, entity);
					minionInstance.setStatus(MinionStatus.UNLOADED);
					ownerData.markDirty();
				}
			}
			case DISCARDED -> {
				// Should probably assume it was discarded for a good reason
			}
		}

		assert minionData.minionGeneration() >= minionInstance.getMinionGeneration() : "isOutdatedMinion postcondition";

		// Ensure minion generation is up-to-date
		if (minionData.minionGeneration() > minionInstance.getMinionGeneration()) {
			minionInstance.setMinionGeneration(minionData.minionGeneration());
			ownerData.markDirty();
		}
	}
	
	/**
	 * Handles removing dead minions and sending them to the ring
	 * @param event
	 */
	public static void onEntityKilled(LivingDeathEvent event) {
		final Entity entity = event.getEntity();
		final Level level = entity.level();

		if (level.isClientSide() || !isMinion(entity)) {
			// Only run on the server
			// Only run with valid minions
			return;
		}
		
		// Discard entity
//		entity.discard();
	}
	
	public static void onChunkUnload(ChunkEvent.Unload event) {
		// Update minion data (e.g. mark minions that were in this chunk as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
	}
	
	public static void onChunkSave(ChunkEvent.Save event) {
		// Update minion data
		
	}

	public static void onPlayerSave(PlayerEvent.SaveToFile event) {
		// Save minion data to file
		
	}
	
	/**
	 * Loads the player's recruitment data, and marks them as being logged in
	 * @param event
	 */
	public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the player's Ring of Gathering data
		RingOfGatheringData ownerData = getPlayerData(level, player);
		
		if (ownerData != null) {
			assert player instanceof ServerPlayer : "getPlayerData() postcondition";
			
			// Set the owner player to the newly added player entity
			ownerData.setOwnerPlayer((ServerPlayer) player);
			// No markDirty because this isn't serialized
		}
	}
	
	/**
	 * Marks the player as being logged out, and removes the reference to the ServerPlayer from the data
	 * @param event
	 */
	public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the player's Ring of Gathering data
		RingOfGatheringData ownerData = getPlayerData(level, player);
		
		if (ownerData != null) {
			// Remove owner player
			ownerData.removeOwnerPlayer();
			// No markDirty because this isn't serialized
		}
	}
}
