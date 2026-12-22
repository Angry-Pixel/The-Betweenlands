package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.UUID;

import javax.annotation.Nullable;

import thebetweenlands.common.world.storage.ringofgathering.MinionData;

public class MinionHolder {

	/**
	 * Minion UUID (which is not necessarily the same as the minion's entity UUID)
	 */
	private final UUID minionUuid;
	
	/**
	 * Mutable unloaded instance
	 */
	private final MinionData unloadedInstance;

	/**
	 * Loaded instance when the entity is loaded
	 */
	private MinionInstance loadedInstance = null;
	
	public MinionHolder(UUID uuid, MinionData minionData) {
		this.minionUuid       = uuid;
		this.unloadedInstance = minionData;
	}
	
	public UUID getUUID() {
		return this.minionUuid;
	}
	
	public MinionData getSavedData() {
		return this.unloadedInstance;
	}
	
	@Nullable
	public MinionInstance getLoadedData() {
		return this.loadedInstance;
	}

	public MinionInstance getOrLoad() {
		// TODO
		return this.loadedInstance;
	}
	
	public boolean isValid() {
		return this.unloadedInstance.entityType().left().isPresent() && this.unloadedInstance.getLastSeenDimension().left().isPresent();
	}
	
	public boolean isLoaded() {
		return this.loadedInstance != null;
	}
}
