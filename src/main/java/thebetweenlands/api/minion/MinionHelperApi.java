package thebetweenlands.api.minion;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import thebetweenlands.api.capability.BLCapabilities;
import thebetweenlands.api.capability.minion.IRingOfGatheringMinion;
import thebetweenlands.api.minion.entry.IMinionEntry;
import thebetweenlands.api.minion.entry.data.IMinionEntityData;

public class MinionHelperApi {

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
	 * Returns whether the generation {@code generation} is outdated on minion holder {@code minionEntry}
	 * @param minionEntry
	 * @param generation
	 * @return
	 */
	public static boolean isOutdatedMinion(IMinionEntry minionEntry, long generation) {
		if (minionEntry.isInitialized()) {
			return generation < minionEntry.getInstance().getMinionState().getGeneration();
		}
		return false;
	}
	// #endregion minion checks

	// #region reconstruct a minion
	/**
	 * Attempts to reconstruct a minion's entity from its entity data.
	 * The reconstructed entity is not moved from its default position or added to {@code level}.
	 * 
	 * @param level      the level that the entity is created with respect to
	 * @param entityData the entity data to reconstruct the minion from
	 * @return the reconstructed entity, or {@code null} if reconstruction failed
	 */
	@Nullable
	public static Entity reconstructEntity(Level level, IMinionEntityData entityData) {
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
		
		return entity;
	}
	// #endregion minion checks
	
	/**
	 * Gets the minion capability provided by the entity.
	 * @param level
	 * @param entity
	 * @return
	 */
	@Nullable
	public static IRingOfGatheringMinion getMinionCapability(@Nonnull Level level, @Nonnull Entity entity) {
		return BLCapabilities.RingOfGatheringMinion.ENTITY.getCapability(entity, null);
	}
}
