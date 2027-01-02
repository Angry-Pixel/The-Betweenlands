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
	 * @param summoner    the minion's owner, summoning the minion to their position
	 * @param minionEntry the minion entry for the minion being summoned
	 * @param minion      the alive minion entity that is being summoned
	 */
	public default void teleportAliveMinion(T config, ServerPlayer summoner, IMinionEntry minionEntry, Entity minion) {
		teleportAliveMinionDefault(summoner, minionEntry, minion);
	}

	/**
	 * Teleports an unloaded minion to their owner (summoner), potentially reconstructing the entity.
	 * 
	 * <p>
	 * Any fresh entities <b>must</b> be updated via {@code minionUpdater} before they can
	 * be added to a level. This will update the minion data attached to the entity, and
	 * make the entity the active entity associated with the minion entry.
	 * </p>
	 * 
	 * @param config        the summon config stored with this minion entry
	 * @param summoner      the minion's owner, summoning the minion to their position
	 * @param minionEntry   the minion entry for the minion being summoned
	 * @param entityData    the entity data associated with this minion
	 * @param minionUpdater the minion updater, used to make minion entities valid
	 * @return {@code true} iff a minion was successfully added to the summoner's level
	 * 
	 * @requires minionEntry.isInitialized()
	 * @requires minionEntry.getInstance().hasEntityData()
	 * @requires minionEntry.getInstance().getEntityData() == entityData
	 */
	public boolean teleportUnloadedMinion(T config, ServerPlayer summoner, IMinionEntry minionEntry, IMinionEntityData entityData, Consumer<Entity> minionUpdater);
	
	/**
	 * {@return a codec for the config that this {@link IMinionSummonType} uses}
	 */
	public Codec<T> codec();

	/**
	 * Default implementation of {@link #teleportAliveMinion(Object, ServerPlayer, IMinionEntry, Entity)}.
	 * @param summoner    the minion's owner, summoning the minion to their position
	 * @param minionEntry the minion entry for the minion being summoned
	 * @param minion      the alive minion entity that is being teleported
	 */
	public static void teleportAliveMinionDefault(ServerPlayer summoner, IMinionEntry minionEntry, Entity minion) {
		minion.teleportTo(summoner.serverLevel(), summoner.getX(), summoner.getY(), summoner.getZ(), Set.of(), minion.getYRot(), minion.getXRot());
	}
	
	/**
	 * Default implementation of {@link #teleportUnloadedMinion(Object, ServerPlayer, IMinionEntry, IMinionEntityData, Consumer)}.
	 * @param summoner      the minion's owner, summoning the minion to their position
	 * @param minionEntry   the minion entry for the minion being summoned
	 * @param entityData    the entity data associated with this minion
	 * @param minionUpdater the minion updater, used to make minion entities valid
	 * @return {@code true} iff a minion was successfully added to the summoner's level
	 * @return
	 */
	public static boolean teleportUnloadedMinionDefault(ServerPlayer summoner, IMinionEntry minionEntry, IMinionEntityData entityData, Consumer<Entity> minionUpdater) {
		final ServerLevel level = summoner.serverLevel();
		
		// Reconstruct entity
		Entity entity = MinionHelperApi.reconstructEntity(level, entityData);
		if (entity == null) {
			// We failed to reconstruct the minion for some reason
			return false;
		}
		
		// Minion was successfully reconstructed,
		// but it's not added to the level or anything yet
		
		// Move to the player's position
		entity.moveTo(summoner.getX(), summoner.getY(), summoner.getZ(), summoner.getYRot(), summoner.getXRot());
		
		// Make the minion valid
		minionUpdater.accept(entity);
		
		// Add to level
		return level.addFreshEntity(entity);
	}
	
}
