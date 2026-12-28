package thebetweenlands.common.handler;

import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.EventPriority;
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
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionPosition;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionState;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionStatus;
import thebetweenlands.common.world.storage.ringofgathering.v2.RingOfGatheringData;

public class RingOfGatheringHandler {

	public static void init() {
		// TODO need to make sure hasRingEquipped is being respected
		
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onServerTick);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onWorldSave);
		
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityLoad);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityRemoved);
		// LOW: After NORMAL where it might be cancelled, but before LOWEST where things like resurrection simulacra take effect
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RingOfGatheringHandler::onEntityKilled);
		
//		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onChunkSave);
//		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerSave);
		
		// Note: ChunkEvent.Load is called after that chunk's entities have been added to the world, so it's not super useful
		
		// Player login / logout events
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerJoin);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerLeave);
	}
	
	// #region world/server storage events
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
	 * Notifies the storage manager that its data has been saved to file.
	 * @param event
	 */
	public static void onWorldSave(LevelEvent.Save event) {
		// This event is called after SavedData instances get their save() method called
		// So, this is after our data has been written
		// Therefore, now is the time to cleanup our storage

		final LevelAccessor level = event.getLevel();
		RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(level);
		
		if (storageManager != null && storageManager.isStorageLevel(level)) {
			storageManager.cleanupStorage();
		}
	}
	// #endregion world/server storage events
	
	
	// #region helper methods
	/**
	 * Is the entity valid as a minion?
	 * @param entity
	 * @return
	 */
	public static boolean isValidMinion(Entity entity) {
		return entity != null && !(entity instanceof Player);
	}
	
	/**
	 * If {@code entity} is a valid minion, gets the minion data attachment
	 * on {@code entity}; otherwise, returns {@code null}
	 * @param entity
	 * @return
	 * 
	 * @ensures (\result != null) ==> isValidMinion(entity)
	 * @ensures (\result != null) ==> \old(entity.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA))
	 * @ensures (\result != null) ==> (\result == \old(entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA)))
	 * @ensures (\result != null) ==> \result.isValid()
	 */
	@Nullable
	public static RingOfGatheringMinionData getMinionData(Entity entity) {
		if (isValidMinion(entity)) {
			@Nullable
			RingOfGatheringMinionData minionData = entity.getExistingDataOrNull(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
			
			if (minionData != null && minionData.isValid()) {
				return minionData;
			}
		}
		
		return null;
	}
	
	/**
	 * Returns whether the entity with minion data {@code minionData} is outdated on minion holder {@code minionHolder}
	 * @param minionHolder
	 * @param minionData
	 * @return
	 */
	private static boolean isOutdatedMinion(MinionHolder minionHolder, RingOfGatheringMinionData minionData) {
		if (minionHolder.isInitialized()) {
			return minionData.minionGeneration() < minionHolder.getInstance().getMinionState().getGeneration();
		}
		return false;
	}

	/**
	 * Gets the minion data associated with the {@code player}.
	 * Returns {@code null} if there is no minion data associated with {@code player},
	 * or if {@code player} is not a server player.
	 * @param entity
	 * @return
	 * 
	 * @ensures (\result != null) ==> !level.isClientSide()
	 * @ensures (\result != null) ==> (player instanceof ServerPlayer)
	 */
	public static RingOfGatheringData getPlayerData(Level level, Entity player) {
		if (level.isClientSide() || !(player instanceof ServerPlayer)) {
			// Only runs on the server
			// Only runs when equipped by a player
			return null;
		}

		// Get the player's Ring of Gathering data
		return RingOfGatheringStorageManager.getPlayerData(level, player.getUUID());
	}
	// #endregion helper methods
	
	private static MinionStatus getStatus(Entity entity) {
		final boolean isRemoved = entity.isRemoved();
		final boolean isAlive   = entity.isAlive();
		if (!isRemoved && !isAlive) {
			// Not removed, not alive: dying
			return MinionStatus.DEAD;
		} else if (!isRemoved && isAlive) {
			// Not removed, still alive: alive
			return MinionStatus.ALIVE;
		} else if (isRemoved && isAlive) {
			// This usually doesn't come up because being removed from the level usually makes isAlive return false
			return MinionStatus.UNLOADED;
		} else {
			switch (entity.getRemovalReason()) {
				case KILLED, DISCARDED -> {
					// LivingEntity does on-death effects when DISCARDED
					return MinionStatus.DEAD;
				}
				case CHANGED_DIMENSION, UNLOADED_TO_CHUNK, UNLOADED_WITH_PLAYER -> {
					// UNLOADED
					return MinionStatus.UNLOADED;
				}
				default -> {
					// Going to assume UNLOADED is the default
					return MinionStatus.UNLOADED;
				}
			}
		}
	}
	
	/**
	 * Initializes a minion holder
	 * @param level
	 * @param entity
	 * @param minionHolder
	 * 
	 * @requires level != null && entity != null
	 * @requires minionData != null && minionHolder != null
	 * @requires !minionHolder.isInitialized()
	 * @requires getMinionData(entity) == minionData
	 * 
	 * @ensures  minionHolder.isInitialized()
	 * @ensures  minionHolder.isValid()
	 */
	private static void initializeMinionData(Level level, Entity entity, RingOfGatheringMinionData minionData, MinionHolder minionHolder) {
		assert !minionHolder.isInitialized() && minionHolder.isValid() : "precondition";
		assert Objects.equals(minionData.minionUuid(), minionHolder.getUUID()) : "precondition";
		
		MinionStatus status = getStatus(entity);
		
		// Create a new minion instance
		MinionInstance minionInstance = MinionInstance.builder(status, minionData.minionUuid(), minionData.minionGeneration())
		                                  .setEntityData(entity)
		                                  .setPosition(level.dimension(), entity.chunkPosition())
		                                  .build();
		
		// Initialize the minion holder
		minionHolder.initialize(minionInstance);
		
//		TheBetweenlands.LOGGER.info("Initialized minion entry for minion data {}, with entity {}", minionData, entity);
		
		assert minionHolder.isInitialized() : "postcondition";
		assert minionHolder.isValid() : "postcondition";
	}

	public static void onEntityLoad(EntityJoinLevelEvent event) {
		if (event.isCanceled()) return;
		
		final Level level = event.getLevel();
		final Entity entity = event.getEntity();
		final RingOfGatheringMinionData minionData;
		
		if (level.isClientSide() || entity.isRemoved() || (minionData = getMinionData(entity)) == null) {
			// Only run on the server
			// Do not run for entities that are already removed
			// Only run with valid minions
			return;
		}
		
		assert minionData.isValid() : "getMinionData postcondition";
		
		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getOwnerData(level, minionData);
		MinionHolder minionHolder = ownerData.getOrCreateMinionHolder(minionData);
		
		if (!minionHolder.isInitialized()) {
			// We are adding the minion to the owner's minion list for the first time
			initializeMinionData(level, entity, minionData, minionHolder);
			ownerData.markDirty();
			return;
		}

		assert minionHolder.isValid() : "precondition";
		
		IMinionInstance instance = minionHolder.getInstance();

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
				final MinionStatus newStatus = entity.isAlive() ? MinionStatus.ALIVE : MinionStatus.DEAD;
				final MinionStatus oldStatus = instance.getMinionState().getStatus();
				
				if (entity.isAlive() || oldStatus != MinionStatus.DEAD) {
					// Update entity data if:
					// 1. Entity is alive
					// 2. Entity is dead, but the minion entry says it's not dead
					instance.setStatus(newStatus, minionData.minionGeneration());
					instance.setEntityData(entity);
				}

				instance.setPosition(level.dimension(), entity.chunkPosition());
				
				ownerData.markDirty();
			}
		} else {
			// The entity is probably changing dimensions or respawning through other means

			// Update minion data
			final MinionStatus newStatus = entity.isAlive() ? MinionStatus.ALIVE : MinionStatus.DEAD;
			final MinionStatus oldStatus = instance.getMinionState().getStatus();
			
			if (entity.isAlive() || oldStatus != MinionStatus.DEAD) {
				// Update entity data if:
				// 1. Entity is alive
				// 2. Entity is dead, but the minion entry says it's not dead
				instance.setStatus(newStatus, minionData.minionGeneration());
				instance.setEntityData(entity);
			}

			instance.setPosition(level.dimension(), entity.chunkPosition());
			
			ownerData.markDirty();
		}
		
		assert minionHolder.isValid() : "postcondition";
	}
	
	public static void onEntityRemoved(EntityLeaveLevelEvent event) {
		// Update minion data (e.g. mark minion as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
		// TODO need to make sure hasRingEquipped is being respected
		
		final Level level = event.getLevel();
		final Entity entity = event.getEntity();
		final RingOfGatheringMinionData minionData;
		
		if (level.isClientSide() || (minionData = getMinionData(entity)) == null) {
			// Only run on the server
			// Only run with valid minions
			return;
		}
		
		assert minionData.isValid() : "getMinionData postcondition";
		
		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getOwnerData(level, minionData);
		MinionHolder minionHolder = ownerData.getMinionHolderOrNull(minionData.minionUuid());
		
		final Entity.RemovalReason removalReason = entity.getRemovalReason();
		
		if (minionHolder == null) {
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

		assert minionHolder.isValid() : "precondition";
		
		// Get the loaded minion instance
		IMinionInstance instance = minionHolder.getInstance();
		
		final IMinionState minionState = instance.getMinionState();
		
		final MinionStatus oldMinionStatus = minionState.getStatus();
		
		switch (removalReason) {
			case KILLED -> {
				if (oldMinionStatus != MinionStatus.DEAD) {
					if (entity instanceof LivingEntity) {
						TheBetweenlands.LOGGER.warn("Living entity {} in level {} (marked as a generation {} minion {} of player {}) was removed due to death, but it has a minion status of {} (expected {})",
							entity, level, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), oldMinionStatus, MinionStatus.DEAD);
					} else {
						if (oldMinionStatus != MinionStatus.ALIVE) {
							TheBetweenlands.LOGGER.warn("Non-living entity {} in level {} (marked as a generation {} minion {} of player {}) was removed due to death, but it has a minion status of {} (expected {})",
								entity, level, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), oldMinionStatus, MinionStatus.ALIVE);
						}
						
						// Non-living entities don't usually trigger LivingDeathEvent
						instance.setStatus(MinionStatus.DEAD, minionData.minionGeneration());
						instance.setPosition(level.dimension(), entity.chunkPosition());
						instance.setEntityData(entity);
						ownerData.markDirty();
					}
				}
			}
			case DISCARDED -> {
				// When DISCARDED, the typical death event isn't usually called
				// DISCARDED is caused by things like a creeper exploding or a warden digging away
				if (oldMinionStatus != MinionStatus.DEAD) {
					instance.setStatus(MinionStatus.DEAD, minionData.minionGeneration());
					instance.setPosition(level.dimension(), entity.chunkPosition());
					instance.setEntityData(entity);
					ownerData.markDirty();
				}
			}
			case CHANGED_DIMENSION -> {
				if (oldMinionStatus == MinionStatus.ALIVE && instance.hasPosition()) {
					IMinionPosition position = instance.getPosition();
					if (position.getDimensionKey() != level.dimension()) {
						// The minion is marked as ALIVE, it has a position, and that position is in a different dimension
						// I'm choosing to read this as the minion having already been added to the other dimension
						break;
					}
				}

				// Minion has changed dimension and unloaded from this one
				instance.setStatus(MinionStatus.UNLOADED, minionData.minionGeneration());
				instance.setPosition(level.dimension(), entity.chunkPosition());
				instance.setEntityData(entity);
				ownerData.markDirty();
			}
			// null, UNLOADED_TO_CHUNK, UNLOADED_WITH_PLAYER
			// null comes up when the entire world is closed (e.g. Save and Quit in Singleplayer)
			case null, default -> {
				instance.setStatus(MinionStatus.UNLOADED, minionData.minionGeneration());
				instance.setPosition(level.dimension(), entity.chunkPosition());
				instance.setEntityData(entity);
				ownerData.markDirty();
			}
		}
		
		assert minionHolder.isValid() : "postcondition";
	}
	
	/**
	 * Handles removing dead minions and sending them to the ring
	 * @param event
	 */
	public static void onEntityKilled(LivingDeathEvent event) {
		if (event.isCanceled()) return;
		
		final Entity entity = event.getEntity();
		final Level level = entity.level();
		final RingOfGatheringMinionData minionData;
		
		if (level.isClientSide() || (minionData = getMinionData(entity)) == null) {
			// Only run on the server
			// Only run with valid minions
			return;
		}
		
		assert minionData.isValid() : "getMinionData postcondition";

		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getOwnerData(level, minionData);
		MinionHolder minionHolder = ownerData.getMinionHolderOrNull(minionData.minionUuid());
		
		if (minionHolder == null) {
			TheBetweenlands.LOGGER.warn("Entity {} (marked as a generation {} minion {} of player {}) was killed in level {}, without ever having a minion entry created",
				entity, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), level);
			return;
		}

		if (!minionHolder.isInitialized()) {
			TheBetweenlands.LOGGER.warn("Entity {} (marked as a generation {} minion {} of player {}) was killed in level {}, without ever having its minion entry initialized",
				entity, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), level);
			return;
		}
		
		// If the minion is outdated, ignore
		if (isOutdatedMinion(minionHolder, minionData)) {
			return;
		}

		assert minionHolder.isValid() : "precondition";
		
		// TODO need to make sure hasRingEquipped is being respected
		
		// Get the loaded minion instance
		IMinionInstance instance = minionHolder.getInstance();
		
		// Update the minion entry
		instance.setStatus(MinionStatus.DEAD, minionData.minionGeneration());
		instance.setPosition(level.dimension(), entity.chunkPosition());
		instance.setEntityData(entity);
		ownerData.markDirty();
		
		// Discard entity and prevent further event actions
		event.setCanceled(true);
		entity.discard();
		
		assert minionHolder.isValid() : "postcondition";
	}
	
	public static void onChunkUnload(ChunkEvent.Unload event) {
		// Update minion data (e.g. mark minions that were in this chunk as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
	}
	
	public static void onChunkSave(ChunkEvent.Save event) {
		// Update minion data
		
	}

	public static void onPlayerSave(PlayerEvent.SaveToFile event) {
		// Updates hasRingEquipped
		
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the player's Ring of Gathering data
		RingOfGatheringData ownerData = getPlayerData(level, player);
		
		if (ownerData != null) {
			ownerData.setHasRingEquipped(RingOfGatheringData.hasRingEquipped(player));
		}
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
