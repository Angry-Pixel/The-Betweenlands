package thebetweenlands.common.component.entity.minion;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.common.util.FakePlayer;
import thebetweenlands.common.registries.AttachmentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionEntityData;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionState;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionStatus;
import thebetweenlands.common.world.storage.ringofgathering.v2.RingOfGatheringData;

public class MinionHelper {

	// #region minion checks
	/**
	 * Is the entity valid as a minion?
	 * @param entity
	 * @return
	 */
	public static boolean isValidMinion(Entity entity) {
		return entity != null && !(entity instanceof Player);
	}
	
	/**
	 * Can the entity {@code entity} have Ring of Recruitment minions?
	 * @param entity
	 * @return
	 * 
	 * @ensures \result ==>  (entity instanceof ServerPlayer)
	 * @ensures \result ==> !(entity instanceof FakePlayer)
	 */
	public static boolean isValidMinionOwner(Entity entity) {
		return entity instanceof ServerPlayer && !(entity instanceof FakePlayer);
	}
	
	/**
	 * Returns whether the entity with minion data {@code minionData} is outdated on minion holder {@code minionHolder}
	 * @param minionHolder
	 * @param minionData
	 * @return
	 */
	public static boolean isOutdatedMinion(MinionHolder minionHolder, RingOfGatheringMinionData minionData) {
		if (minionHolder.isInitialized()) {
			return minionData.minionGeneration() < minionHolder.getInstance().getMinionState().getGeneration();
		}
		return false;
	}
	// #endregion minion checks
	

	// #region minion data helpers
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
	// #endregion minion data helpers


	// #region player data helpers
	/**
	 * Gets the minion data associated with the {@code player}.
	 * Returns {@code null} if there is no minion data associated with {@code player},
	 * or if {@code player} is not a server player.
	 * @param entity
	 * @return
	 * 
	 * @ensures (\result != null) ==> !level.isClientSide()
	 * @ensures (\result != null) ==> isValidMinionOwner(player)
	 */
	public static RingOfGatheringData getPlayerData(Level level, Entity player) {
		if (level.isClientSide() || !isValidMinionOwner(player)) {
			// Only runs on the server
			// Only runs when equipped by a player
			return null;
		}

		// Get the player's Ring of Gathering data
		return RingOfGatheringStorageManager.getPlayerData(level, player.getUUID());
	}
	
	/**
	 * Gets a player's owner data from their UUID,
	 * or {@code null} if they do not have any existing saved minion data.
	 * @param level
	 * @param uuid  the uuid of the player to get the data for
	 * @return {@code null} if the level is a client level, or there is no
	 *         existing data associated with this uuid; otherwise, returns the
	 *         {@link RingOfGatheringData} instance associated with this uuid on this server.
	 * @throws NullPointerException if a server level has a {@code null} {@link LevelAccessor#getServer()}
	 * 
	 * @ensures  level.isClientSide() ==> \result == null
	 */
	@Nullable
	public static RingOfGatheringData getExistingPlayerData(Level level, UUID uuid) {
		final RingOfGatheringStorageManager manager = RingOfGatheringStorageManager.getStorageManager(level);
		
		if (manager == null) {
			return null;
		} else {
			return manager.getExistingOwnerData(uuid);
		}
	}
	// #endregion player data helpers
	
	
	// #region adding/removing a minion
	
	/**
	 * Makes a minion no longer a minion
	 * @param level  a server level belonging to the minion
	 * @param minion the minion
	 * @return the previous existing minion holder
	 * 
	 * @requires !level.isClientSide()
	 */
	@Nullable
	public static MinionHolder removeMinion(Level level, Entity minion) {
		if (level.isClientSide() || !minion.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA)) {
			// Only run on the server
			// Only run if they're a Ring of Gathering minion
			return null;
		}
		
		// Existing minion holder
		MinionHolder minionHolder = null;
		
		// Get valid minion data
		final RingOfGatheringMinionData minionData = MinionHelper.getMinionData(minion);
		
		if (minionData != null) {
			// Get the owner's ring of gathering data
			RingOfGatheringData ownerData = getExistingPlayerData(level, minionData.ownerUuid());
			
			// Remove the minion holder from this owner, if it exists
			if (
				ownerData != null &&
				(minionHolder = ownerData.removeMinionHolder(minionData.minionUuid())) != null
			) {
				// We removed something that existed
				ownerData.markDirty();
			}
		}
		
		// Remove the minion data from the minion entity
		minion.removeData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
		
		return minionHolder;
	}
	
	/**
	 * Registers the entity {@code minion} as a minion of the player {@code player}
	 * @param level  a server level belonging to either the minion or the player
	 * @param minion the entity to become a minion
	 * @param player the player to register
	 * 
	 * @requires !level.isClientSide()
	 */
	public static void becomeMinion(Level level, Entity minion, Player player) {
		if (isValidMinionOwner(player)) {
			becomeMinion(level, minion, player.getUUID());
		}
	}

	/**
	 * Registers the entity {@code minion} as a minion of the player with uuid {@code playerUuid}
	 * @param level
	 * @param minion
	 * @param playerUUID
	 * 
	 * @requires !level.isClientSide()
	 */
	public static void becomeMinion(Level level, Entity minion, UUID playerUUID) {
		Objects.requireNonNull(playerUUID); 
		if (level.isClientSide() || !isValidMinion(minion) || minion.isRemoved() || !minion.isAlive() || !minion.isAddedToLevel()) {
			// Only run on the server
			// Do not make something that is illegal to be a minion into a minion
			// Do not make a dead entity into a minion
			return;
		}
		
		// MinionStatus is ALIVE
		
		// Get the player's ring of gathering data
		RingOfGatheringData ownerData = RingOfGatheringStorageManager.getPlayerData(level, playerUUID);
		
		// Try to use the minion's entity uuid as their minion uuid if possible
		UUID minionUUID = minion.getUUID();
		// Try to start at minion generation 0 if possible
		long minionGeneration = 0;
		
		// Check if the minion already has a minion data attachment
		if (minion.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA)) {
			RingOfGatheringMinionData minionData = minion.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
			if (playerUUID.equals(minionData.ownerUuid())) {
				// If we were going to make this entity a minion of the player it's already a minion to,
				// then don't do anything
				return;
			}

			if (minionData.isValid()) {
				minionUUID = minionData.minionUuid();
				minionGeneration = minionData.minionGeneration();
			}
			
			removeMinion(level, minion);
		}
		
		// #region Create minion entry
		// Check if there already exists a minion holder using this UUID on the new owner
		MinionHolder minionHolder;
		while ((minionHolder = ownerData.getMinionHolderOrNull(minionUUID)) != null && minionHolder.isInitialized()) {
			// Generate a new uuid
			minionUUID = UUID.randomUUID();
		}
		
		assert minionHolder == null || !minionHolder.isInitialized() : "loop postcondition";
		
		if (minionHolder == null) {
			// Create MinionHolder instance
			minionHolder = MinionHolder.uninitialized(minionUUID);
		}
		
		assert Objects.equals(minionUUID, minionHolder.getUUID());
		assert !minionHolder.isInitialized();
		
		// Create MinionInstance
		MinionInstance instance = MinionInstance.builder(MinionStatus.ALIVE, minionUUID, minionGeneration)
			.setEntityData(minion)
			.setPosition(minion.level().dimension(), minion.chunkPosition())
			.build();
		
		// Initialize new minion instance
		minionHolder.initialize(instance, minion);
		// #endregion Create minion entry
		
		
		// The data that will be attached to the minion
		RingOfGatheringMinionData minionData = new RingOfGatheringMinionData(playerUUID, minionUUID, minionGeneration);

		// Mark the entity as a minion
		minion.setData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA, minionData);
		
		
		// Set minion entry and mark dirty
		ownerData.setMinionHolder(minionUUID, minionHolder);
		ownerData.markDirty();
	}
	
	// #endregion adding/removing a minion
	
	// #region reconstruct a minion
	/**
	 * Attempts to reconstruct a minion's entity from its entity data.
	 * Increments the generation of the minion entry and adds the relevant minion data attachment to the reconstructed entity.
	 * If successfully reconstructed, the reconstructed entity is set as the active entity of the minion entry.
	 * The reconstructed entity is not moved from its default position or added to {@code level}.
	 * 
	 * @param level
	 * @param player
	 * @param minionEntry
	 * @return
	 * 
	 * @ensures !minionEntry.isInitialized() ==> \result == null
	 * @ensures !minionEntry.getInstance().hasEntityData() ==> \result == null
	 */
	@Nullable
	public static Entity reconstructEntity(Level level, Player player, MinionHolder minionEntry) {
		final IMinionInstance instance;
		if (!minionEntry.isInitialized() || !(instance = minionEntry.getInstance()).hasEntityData()) {
			return null;
		}
		
		final IMinionState state = instance.getMinionState();
		final IMinionEntityData entityData = instance.getEntityData();
		
		// Get entity type
		final EntityType<?> entityType = entityData.getEntityType();
		final CompoundTag entityNBT = entityData.getEntityNBT();

		// Do passengers need reconstruction?
		// I think maybe not, because we don't track passengers and can't prevent their duplication

		// Construct entity
		Entity entity = entityType.create(level);
		
		if (entity == null) {
			// Entity could not be constructed
			return null;
		}
		
		// Load the entity's data from nbt
		entity.load(entityNBT);
		
		final long generation = state.getGeneration() + 1;
		
		// Set minion id
		entity.setData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA, new RingOfGatheringMinionData(player.getUUID(), minionEntry.getUUID(), generation));

		// Update minion data
		minionEntry.setActiveEntity(entity);
		instance.setStatus(MinionStatus.ALIVE, generation);
		
		return entity;
	}
	// #endregion reconstruct a minion
}
