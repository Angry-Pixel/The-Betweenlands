package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.UUID;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectList;

/**
 * Loaded ring of gathering data
 */
public class RingOfGatheringData {

	/**
	 * The player's UUID
	 */
	public final UUID playerUUID;
	
	private boolean playerIsLoaded = false;
	
	private boolean hasRingEquipped = false;
	
	private ObjectList<UUID> minionUuids;
	private Object2ObjectMap<UUID, MinionHolder> minionData;
	
	public RingOfGatheringData(UUID playerUUID) {
		this.playerUUID = playerUUID;
	}
	
	
	
}
