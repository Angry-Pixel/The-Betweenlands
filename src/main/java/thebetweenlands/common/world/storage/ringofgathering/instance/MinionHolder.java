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
	 * Mutable unloaded instance data.
	 */
	private final UnloadedMinionData unloadedInstance;

	/**
	 * Loaded instance when the entity is loaded
	 */
	private MinionInstance loadedInstance = null;
	
	public MinionHolder(UnloadedMinionData unloadedMinion) {
		this.minionUuid       = unloadedMinion.getMinionUUID();
		this.unloadedInstance = unloadedMinion;
	}
	
	// #region getters
	public UUID getUUID() {
		return this.minionUuid;
	}
	
	public UnloadedMinionData getSavedData() {
		return this.unloadedInstance;
	}
	
	@Nullable
	public MinionInstance getLoadedData() {
		return this.loadedInstance;
	}
	// #endregion getters

	public MinionInstance getOrLoad() {
		// TODO
		return this.loadedInstance;
	}
	
	/**
	 * Can this 
	 * @return
	 */
	public boolean canLoad() {
		return this.unloadedInstance.getEntityTypeKey() != null && this.unloadedInstance.getDimensionKey() != null;
	}
	
	public boolean isLoaded() {
		return this.loadedInstance != null;
	}
}
