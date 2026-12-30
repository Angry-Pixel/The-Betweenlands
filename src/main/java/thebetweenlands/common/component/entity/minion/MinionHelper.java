package thebetweenlands.common.component.entity.minion;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import thebetweenlands.common.component.entity.RingOfGatheringMinionData;
import thebetweenlands.common.registries.AttachmentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionHolder;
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
	 * 
	 * @requires !level.isClientSide()
	 */
	public static void removeMinion(Level level, Entity minion) {
		if (level.isClientSide() || !minion.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA)) {
			// Only run on the server
			// Only run if they're a Ring of Gathering minion
			return;
		}
		
		// Get valid minion data
		final RingOfGatheringMinionData minionData = MinionHelper.getMinionData(minion);
		
		if (minionData != null) {
			// Get the owner's ring of gathering data
			RingOfGatheringData ownerData = getExistingPlayerData(level, minionData.ownerUuid());
			
			// Remove the minion holder from this owner, if it exists
			if (ownerData != null && ownerData.removeMinionHolder(minionData.minionUuid()) != null) {
				// We removed something that existed
				ownerData.markDirty();
			}
		}
		
		// Remove the minion data from the minion entity
		minion.removeData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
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
		
	}

	
	/**
	 * Registers the entity {@code minion} as a minion of the player with uuid {@code playerUuid}
	 * @param level
	 * @param minion
	 * @param playerUuid
	 * 
	 * @requires !level.isClientSide()
	 */
	public static void becomeMinion(Level level, Entity minion, UUID playerUuid) {
		
	}

	// #endregion adding/removing a minion
}
