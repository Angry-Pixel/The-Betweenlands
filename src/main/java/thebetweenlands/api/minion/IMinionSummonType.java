package thebetweenlands.api.minion;

import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.entry.IMinionEntityData;
import thebetweenlands.api.minion.entry.IMinionEntry;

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
	 * Teleports an unloaded minion to their owner (summoner), potentially reconstructing the entity and adding it to the player's level
	 * @param config      the summon config stored with this minion entry
	 * @param summoner    the minion's owner, summoning the minion to their position
	 * @param minionEntry the minion entry for the minion being summoned
	 * @param entityData  the entity data associated with this minion
	 * @return the minion entity that was teleported to the summoner, or {@code null} if the summon failed
	 * 
	 * @requires minionEntry.isInitialized()
	 * @requires minionEntry.getInstance().hasEntityData()
	 * @requires minionEntry.getInstance().getEntityData() == entityData
	 */
	@Nullable
	public Entity teleportUnloadedMinion(T config, ServerPlayer summoner, IMinionEntry minionEntry, IMinionEntityData entityData);
	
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
	
}
