package thebetweenlands.common.handler;

import java.util.Objects;

import javax.annotation.Nonnull;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import thebetweenlands.api.capability.minion.IRingOfGatheringMinion;
import thebetweenlands.api.minion.entry.MinionStatus;
import thebetweenlands.api.minion.entry.data.IMinionPosition;
import thebetweenlands.api.minion.entry.data.IMinionState;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.entity.minion.MinionHelper;
import thebetweenlands.common.component.entity.minion.RingOfGatheringMinionData;
import thebetweenlands.common.item.equipment.RingOfGatheringItem;
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.RingOfGatheringData;

public class RingOfGatheringHandler {

	public static void init() {
		// TODO need to make sure hasRingEquipped is being respected
		
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onServerTick);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onWorldSave);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onDataReload);
		
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityLoad);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityRemoved);
		// LOW: After NORMAL where it might be cancelled, but before LOWEST where things like resurrection simulacra take effect
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RingOfGatheringHandler::onEntityKilled);
		
		// Note: ChunkEvent.Load is called after that chunk's entities have been added to the world, so it's not super useful

		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerSave);
		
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
	
	/**
	 * Causes the storage manager to reload the data in all loaded entries.
	 * Triggered on server reload (e.g. datapack reload)
	 * @param event
	 */
	public static void onDataReload(AddReloadListenerEvent event) {
		// TODO I don't think the event includes the server initiating the reload
		//      So we have to use ServerLifecycleHooks instead
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		
		if (server != null) {
			RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(server);
			
			// Okay so how this goes down is simple:
			// 1. This event is called at some point on one of the worker threads
			// 2. You create a reload listener and add it via event.addListener(...)
			// 3. The listener is called *once* on the main thread, post-reload
			// 4. The listener is never called again
			
			// "All built-in and dynamic registries are loaded and frozen by this point."
			final RegistryAccess registryAccess = event.getRegistryAccess();
			
			event.addListener(storageManager.createReloadListener(registryAccess));
		}
	}
	// #endregion world/server storage events
	
	
	// #region helper methods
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
		minionHolder.initialize(minionInstance, entity);
		
//		TheBetweenlands.LOGGER.info("Initialized minion entry for minion data {}, with entity {}", minionData, entity);
		
		assert minionHolder.isInitialized() : "postcondition";
		assert minionHolder.isValid() : "postcondition";
	}

	public static void onEntityLoad(EntityJoinLevelEvent event) {
		final Level level = event.getLevel();
		final Entity entity = event.getEntity();
		final RingOfGatheringMinionData minionData;
		
		if (level.isClientSide() || (minionData = MinionHelper.getMinionData(entity)) == null) {
			// Only run on the server
			// Only run with valid minions
			return;
		}
		
		assert minionData.isValid() : "getMinionData postcondition";
		
		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getOwnerData(level, minionData);
		
		if (event.isCanceled() || entity.isRemoved()) {
			// Minion is not going to be added to the dimension
			MinionHolder minionHolder = ownerData.getMinionHolderOrNull(minionData.minionUuid());
			
			if (minionHolder != null && minionHolder.isInitialized()) {
				// TODO mark UNLOADED if ALIVE and <entity> was the active entity
			}

			// Do not run for entities that are already removed or are not being added
			return;
		}
		
		MinionHolder minionHolder = ownerData.getOrCreateMinionHolder(minionData);
		
		if (!minionHolder.isInitialized()) {
			// We are adding the minion to the owner's minion list for the first time
			initializeMinionData(level, entity, minionData, minionHolder);
			ownerData.markDirty();
			return;
		}

		assert minionHolder.isValid() : "precondition";
		
		IMinionInstance instance = minionHolder.getInstance();

		// We need to:
		// 1. Prevent any minions with an outdated generation from spawning
		// 2. Update the status of any minions to ALIVE
		
		if (MinionHelper.isOutdatedMinion(minionHolder, minionData)) {
			if (event.loadedFromDisk()) {
				// Prevent any minions with an outdated generation from spawning
				event.setCanceled(true);
				
				TheBetweenlands.LOGGER.info("Prevented minion {} with identifier {} from spawning, as it has outdated generation {} (current generation: {})", entity, minionData, minionData.minionGeneration(), minionHolder.getInstance().getMinionState().getGeneration());
			}
			// Ignore other entities
			return;
		} else {
			// event.loadedFromDisk() ==> The entity is being loaded and we need to mark it ALIVE
			// The entity is probably changing dimensions or respawning through other means

			// Entity is either ALIVE or DEAD, never UNLOADED

			// Update entity data if:
			// 1. Entity is alive
			// 2. Entity is dead, but the minion entry says it's not dead
			
			final boolean isAlive = entity.isAlive();
			final MinionStatus status = isAlive ? MinionStatus.ALIVE : MinionStatus.DEAD;
			
			if (entity.isAlive()) {
				instance.setAlive(entity);
			}
			// TODO rework
			
			if (isAlive) {
				// Set the active entity in the minion holder
				minionHolder.setActiveEntity(entity);
			} else if (instance.getMinionState().getStatus() == MinionStatus.DEAD) {
				// The minion is dead, and the minion entry already says it's dead
				// (Do not update the entry: the existing data was probably taken immediately before the entity died)
				return;
			} else if (minionHolder.isAlive() && minionHolder.getActiveEntity() != entity) {
				// An already alive entity exists, do a warning
				TheBetweenlands.LOGGER.warn(
					"Minion Entry {} tracks an alive entity {}, but a dead entity {} was loaded with the same minion uuid",
					minionHolder.getUUID(), minionHolder.getActiveEntity(), entity
				);
				return;
			}
			
			// Update the minion data
			instance.setStatus(status, minionData.minionGeneration());
			instance.setEntityData(entity);
			instance.setPosition(level.dimension(), entity.chunkPosition());
			
			if (!isAlive) {
				// Remove the active entity in the minion holder
				minionHolder.removeActiveEntity();
			}
			
			// Mark the owner data dirty
			ownerData.markDirty();
		}
		
		
		assert minionHolder.isValid() : "postcondition";
	}
	
	private static void onEntitySentToRing(Level level, Entity entity, RingOfGatheringData ownerData) {
		// Send "sent to your ring" not-death message
		if (ownerData.isOwnerLoggedIn() && level.getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES)) {
			ServerPlayer player = ownerData.getOwnerPlayer();
			player.sendSystemMessage(Component.translatable("equipment.thebetweenlands.minion.prevent_death", entity.getDisplayName()));
		}
		
		// Log entity death to console like vanilla
		if (entity instanceof LivingEntity livingEntity) {
			TheBetweenlands.LOGGER.info("Recruited entity {} sent to ring: {}", entity, livingEntity.getCombatTracker().getDeathMessage().getString());
		} else {
			TheBetweenlands.LOGGER.info("Recruited entity {} sent to ring: non-living (no death message)", entity);
		}
	}
	
	private static void onLivingEntitySentToRing(Level level, LivingEntity entity, DamageSource damageSource, RingOfGatheringData ownerData) {
		// Send "sent to your ring" not-death message
		// + log entity death to console
		onEntitySentToRing(level, entity, ownerData);
		
		if (!entity.isRemoved()) {
			Entity killer = damageSource.getEntity();
//			LivingEntity creditedKiller = entity.getKillCredit();
			// TODO award deathScore to creditedKiller
			
			if (entity.isSleeping()) {
				entity.stopSleeping();
			}

			if (level instanceof ServerLevel serverlevel) {
				if (killer == null || killer.killedEntity(serverlevel, entity)) {
					// Sculk death game event
					entity.gameEvent(GameEvent.ENTITY_DIE);
					
					// TODO create wither rose
//					entity.createWitherRose(creditedKiller);
				}
				
				// Broadcast death event
				level.broadcastEntityEvent(entity, (byte)3);
			}
		}
	}
	
	public static void onEntityRemoved(EntityLeaveLevelEvent event) {
		// Update minion data (e.g. mark minion as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
		// TODO need to make sure hasRingEquipped is being respected
		
		final Level level = event.getLevel();
		final Entity entity = event.getEntity();
		final RingOfGatheringMinionData minionData;
		
		if (level.isClientSide() || (minionData = MinionHelper.getMinionData(entity)) == null) {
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
		if (MinionHelper.isOutdatedMinion(minionHolder, minionData)) {
			return;
		}

		assert minionHolder.isValid() : "precondition";
		
		// Get the loaded minion instance
		IMinionInstance instance = minionHolder.getInstance();
		
		final IMinionState minionState = instance.getMinionState();
		
		final MinionStatus oldMinionStatus = minionState.getStatus();
		
		switch (removalReason) {
			case KILLED -> {
				boolean hasRingEquipped = ownerData.checkHasRingEquipped(level.getServer());
				
				if (oldMinionStatus != MinionStatus.DEAD) {
					if (entity instanceof LivingEntity) {
						TheBetweenlands.LOGGER.warn("Living entity {} in level {} (marked as a generation {} minion {} of player {}) was removed due to death, but it has a minion status of {} (expected {})",
							entity, level, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), oldMinionStatus, MinionStatus.DEAD);
					} else {
						if (oldMinionStatus != MinionStatus.ALIVE) {
							TheBetweenlands.LOGGER.warn("Non-living entity {} in level {} (marked as a generation {} minion {} of player {}) was removed due to death, but it has a minion status of {} (expected {})",
								entity, level, minionData.minionGeneration(), minionData.minionUuid(), minionData.ownerUuid(), oldMinionStatus, MinionStatus.ALIVE);
						} else if (minionHolder.getActiveEntity() != entity) {
							// An alive entity still exists, do a warning
							TheBetweenlands.LOGGER.warn(
								"Minion Entry {} tracks an alive entity {}, but a different entity {} with the same minion uuid was killed",
								minionHolder.getUUID(), minionHolder.getActiveEntity(), entity
							);
						}
						
						
						// Non-living entities don't usually trigger LivingDeathEvent
						instance.setStatus(MinionStatus.DEAD, minionData.minionGeneration());
						instance.setPosition(level.dimension(), entity.chunkPosition());
						instance.setEntityData(entity);
						
						// Remove the tracked entity
						minionHolder.removeActiveEntity();
						
						// Mark owner data as dirty
						ownerData.markDirty();
					}
				}
			}
			case DISCARDED -> {
				boolean hasRingEquipped = ownerData.checkHasRingEquipped(level.getServer());
				
				// When DISCARDED, the typical death event isn't usually called
				// DISCARDED is caused by things like a creeper exploding or a warden digging away
				if (oldMinionStatus != MinionStatus.DEAD) {
					if (minionHolder.isAlive() && minionHolder.getActiveEntity() != entity) {
						// An alive entity still exists, do a warning
						TheBetweenlands.LOGGER.warn(
							"Minion Entry {} tracks an alive entity {}, but a different entity {} with the same minion uuid was discarded",
							minionHolder.getUUID(), minionHolder.getActiveEntity(), entity
						);
					}
					
					instance.setStatus(MinionStatus.DEAD, minionData.minionGeneration());
					instance.setPosition(level.dimension(), entity.chunkPosition());
					instance.setEntityData(entity);
					
					// Remove the tracked entity
					minionHolder.removeActiveEntity();
					
					// Mark owner data as dirty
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
				
				// Remove the tracked entity
				minionHolder.removeActiveEntity();
				
				// Mark owner data as dirty
				ownerData.markDirty();
			}
			// null, UNLOADED_TO_CHUNK, UNLOADED_WITH_PLAYER
			// null comes up when the entire world is closed (e.g. Save and Quit in Singleplayer)
			case null, default -> {
				instance.setStatus(MinionStatus.UNLOADED, minionData.minionGeneration());
				instance.setPosition(level.dimension(), entity.chunkPosition());
				instance.setEntityData(entity);
				
				// Remove the tracked entity
				minionHolder.removeActiveEntity();
				
				// Mark owner data as dirty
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
		
		final LivingEntity entity = event.getEntity();
		final Level level = entity.level();
		final RingOfGatheringMinionData minionData;
		
		if (level.isClientSide() || (minionData = MinionHelper.getMinionData(entity)) == null) {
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
		if (MinionHelper.isOutdatedMinion(minionHolder, minionData)) {
			return;
		}

		assert minionHolder.isValid() : "precondition";

		boolean hasRingEquipped = ownerData.checkHasRingEquipped(level.getServer());
		
		// TODO need to make sure hasRingEquipped is being respected
		
		if (minionHolder.isAlive() && minionHolder.getActiveEntity() != entity) {
			// An alive entity still exists, do a warning
			TheBetweenlands.LOGGER.warn(
				"Minion Entry {} tracks an alive entity {}, but a different entity {} with the same minion uuid was killed",
				minionHolder.getUUID(), minionHolder.getActiveEntity(), entity
			);
		}

		@Nonnull
		IRingOfGatheringMinion minionCap = MinionHelper.getMinionCapability(level, entity);
		
		// Get the loaded minion instance
		IMinionInstance instance = minionHolder.getInstance();
		
		// Update the minion entry
		instance.setDead(minionCap);
		instance.setGeneration(minionData.minionGeneration());
		instance.setPosition(level.dimension(), entity.chunkPosition());
		instance.setEntityData(entity);
		
		// Remove the tracked entity
		minionHolder.removeActiveEntity();
		
		// Mark owner data as dirty
		ownerData.markDirty();
		
		// Send "<Minion> was sent to your Ring of Gathering" to the player (if they're logged in)
		onLivingEntitySentToRing(level, entity, event.getSource(), ownerData);
		
		// Discard entity and prevent further event actions
		event.setCanceled(true);
		entity.discard();
		
		assert minionHolder.isValid() : "postcondition";
	}
	
	public static void onPlayerSave(PlayerEvent.SaveToFile event) {
		// Updates hasRingEquipped
		
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the player's Ring of Gathering data
		RingOfGatheringData ownerData = MinionHelper.getPlayerData(level, player);
		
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
		RingOfGatheringData ownerData = MinionHelper.getPlayerData(level, player);
		
		if (ownerData != null) {
			assert player instanceof ServerPlayer : "getPlayerData() postcondition";
			
			// Set the owner player to the newly added player entity
			ownerData.setOwnerPlayer((ServerPlayer) player);
			// No markDirty because this isn't serialized
			
			// Update offline playerdata too
			RingOfGatheringItem.setRingEquippedOffline(player, RingOfGatheringData.hasRingEquipped(player));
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
		RingOfGatheringData ownerData = MinionHelper.getPlayerData(level, player);
		
		if (ownerData != null) {
			// Remove owner player
			ownerData.removeOwnerPlayer();
			// No markDirty because this isn't serialized

			// Update offline playerdata too
			RingOfGatheringItem.setRingEquippedOffline(player, RingOfGatheringData.hasRingEquipped(player));
		}
	}
}
