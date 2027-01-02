package thebetweenlands.api.minion;

import java.util.Set;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.entry.IMinionEntry;
import thebetweenlands.api.minion.entry.data.IMinionEntityData;

/**
 * Used for summoning non-dead minions back to the player when the Ring of Gathering is activated.
 * @param <T> the config for this summon type
 */
public interface IMinionSummonType<T> {
	
	/**
	 * Teleports an alive (i.e. currently loaded) minion to their owner (summoner).
	 * @param config      the summon config stored with this minion entry
	 * @param minionEntry the minion entry for the minion being summoned
	 * @param summoner    the minion's owner, summoning the minion to their position
	 * @param minion      the alive minion entity that is being summoned
	 * 
	 * @requires minionEntry.getInstance().getMinionState().getStatus() == MinionStatus.ALIVE
	 * @requires minionEntry.getActiveEntity() == minion
	 */
	public default void teleportAliveMinion(T config, IMinionEntryAccess minionEntry, ServerPlayer summoner, Entity minion) {
		teleportAliveMinionDefault(minionEntry, summoner, minion);
	}

	/**
	 * Teleports an unloaded minion to their owner (summoner), potentially reconstructing the entity.
	 * 
	 * <p>
	 * Any fresh minion entities <b>must</b> be updated via {@code minionUpdater} before they can
	 * be added to a level, to ensure the attached minion data is valid.<br>
	 * If a minion entity is successfully added to the level, then {@link IMinionEntryAccess#setAlive(Entity)}
	 * should be called on {@code minionEntry}.
	 * </p>
	 * 
	 * @param config        the summon config stored with this minion entry
	 * @param minionEntry   the minion entry for the minion being summoned
	 * @param summoner      the minion's owner, summoning the minion to their position
	 * @param entityData    the entity data associated with this minion
	 * @param minionUpdater the minion updater, used to make minion entities valid
	 * 
	 * @requires minionEntry.getInstance().getMinionState().getStatus() == MinionStatus.UNLOADED
	 * @requires minionEntry.getInstance().hasEntityData()
	 * @requires minionEntry.getInstance().getEntityData() == entityData
	 */
	public void teleportUnloadedMinion(T config, IMinionEntryAccess minionEntry, ServerPlayer summoner, IMinionEntityData entityData, Consumer<Entity> minionUpdater);
	
	/**
	 * {@return a codec for the config that this {@link IMinionSummonType} uses}
	 */
	public Codec<T> codec();

	/**
	 * Default implementation of {@link #teleportAliveMinion(Object, ServerPlayer, IMinionEntry, Entity)}.
	 * @param minionEntry the minion entry for the minion being summoned
	 * @param summoner    the minion's owner, summoning the minion to their position
	 * @param minion      the alive minion entity that is being teleported
	 * 
	 * @requires minionEntry.getInstance().getMinionState().getStatus() == MinionStatus.ALIVE
	 * @requires minionEntry.getActiveEntity() == minion
	 */
	public static void teleportAliveMinionDefault(IMinionEntryAccess minionEntry, ServerPlayer summoner, Entity minion) {
		minion.teleportTo(summoner.serverLevel(), summoner.getX(), summoner.getY(), summoner.getZ(), Set.of(), minion.getYRot(), minion.getXRot());
	}
	
	/**
	 * Default implementation of {@link #teleportUnloadedMinion(Object, IMinionEntryAccess, ServerPlayer, IMinionEntityData, Consumer)}.
	 * @param minionEntry   the minion entry for the minion being summoned
	 * @param summoner      the minion's owner, summoning the minion to their position
	 * @param entityData    the entity data associated with this minion
	 * @param minionUpdater the minion updater, used to make minion entities valid
	 */
	public static void teleportUnloadedMinionDefault(IMinionEntryAccess minionEntry, ServerPlayer summoner, IMinionEntityData entityData, Consumer<Entity> minionUpdater) {
		final ServerLevel level = summoner.serverLevel();
		
		// Reconstruct entity
		Entity entity = MinionHelperApi.reconstructEntity(level, entityData);
		if (entity == null) {
			// We failed to reconstruct the minion for some reason
			return;
		}
		
		// Minion was successfully reconstructed,
		// but it's not added to the level or anything yet
		
		// Move to the player's position
		entity.moveTo(summoner.getX(), summoner.getY(), summoner.getZ(), summoner.getYRot(), summoner.getXRot());
		
		// Make the minion valid
		minionUpdater.accept(entity);
		
		// Try to add our minion to the level
		if (level.addFreshEntity(entity)) {
			// It was successfully added
			minionEntry.setAlive(entity);
		}
	}
	
}
