package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.UUID;

import javax.annotation.Nonnull;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

/**
 * Dedicated class for dealing with a <i>loaded</i> minion.
 */
public class MinionInstance extends AbstractMinionData {

	// #region minion fields
	/**
	 * The minion's entity type.
	 * 
	 * @invariant this.isInitialized() ==> this.entityType != null
	 */
	private Holder<EntityType<?>> entityType;

	/**
	 * Parsed dimension key for the minion.
	 * 
	 * <p>
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 * </p>
	 * 
	 * @invariant this.isInitialized() ==> this.dimensionKey != null
	 */
	private ResourceKey<Level> dimensionKey;
	// #endregion minion fields

	// #region dirtiness fields
	/**
	 * Does the saved data need updating?
	 * 
	 * <p>Used to make sure the owner's recruitment data is kept in memory until all changes are written to file</p>
	 */
	private boolean isDirty = false;
	
	/**
	 * Do we need to recheck existing entities?
	 * This is set whenever data is reloaded from file, and results in every minion with this uuid and owner getting a recheck on the next gametick.
	 */
	private boolean requiresRecheck = false;
	// #endregion dirtiness fields

	// #region constructors
	/**
	 * Creates a new {@link MinionStatus#UNINITALIZED uninitialized} minion instance.
	 * @param uuid
	 */
	private MinionInstance(UUID uuid) {
		this.status     = MinionStatus.UNINITALIZED;
		this.uuid       = uuid;
		this.generation = 0;
		
		this.entityType = null;
		this.entityNBT  = null;
		
		this.dimensionKey = null;
		this.chunkPos     = null;
	}
	
	/**
	 * Creates a new initialized minion instance from a valid saved data instance
	 * @param registries
	 * @param unloadedData
	 * 
	 * @requires unloadedData.isInitialized()
	 * @requires unloadedData.getEntityTypeKey() != null
	 */
	public MinionInstance(Provider registries, UnloadedMinionData unloadedData) {
		assert unloadedData.isInitialized() : "precondition";
		assert unloadedData.getEntityTypeKey() != null : "precondition";
		
		// Load minion data fields
		this.status     = unloadedData.getStatus();
		this.uuid       = unloadedData.getMinionUUID();
		this.generation = unloadedData.getMinionGeneration();

		// Load entity fields
		this.entityType = registries.holderOrThrow(unloadedData.getEntityTypeKey());
		this.entityNBT  = unloadedData.getEntityNBT().copy();

		// Load position fields
		this.dimensionKey = unloadedData.getDimensionKey();
		this.chunkPos     = unloadedData.getChunkPos();
	}

	/**
	 * Creates a new {@link MinionStatus#UNINITALIZED uninitialized} minion instance.
	 * @param uuid
	 * @return
	 * @ensures \result != null
	 * @ensures !(\result.isInitialized())
	 */
	@Nonnull
	public static MinionInstance createUninitialized(UUID uuid) {
		return new MinionInstance(uuid);
	}
	// #endregion constructors
	
	
	// #region update from entity
	public void updateFrom(Entity entity) {
		
	}
	// #endregion update from entity
	
	// #region update from saved data
	public void updateFromSavedData(UnloadedMinionData entity) {
		
		
		this.requiresRecheck = true;
	}
	// #endregion update from saved data
	
	
	// #region dirtiness getters/setters
	public boolean isDirty() {
		return this.isDirty;
	}

	public void markDirty() {
		this.setDirty(true);
	}

	public void setDirty(boolean isDirty) {
		this.isDirty = isDirty;
	}

	public boolean requiresImmediateRecheck() {
		return this.requiresRecheck;
	}

	public void setShouldRecheck(boolean requiresRecheck) {
		this.requiresRecheck = requiresRecheck;
	}
	// #endregion dirtiness getters/setters


	// #region getters
	/**
	 * Parsed entity type of the minion.
	 * 
	 * @return
	 * 
	 * @ensures this.isInitialized() ==> \result != null
	 */
	@Override
	public ResourceKey<EntityType<?>> getEntityTypeKey() {
		return this.entityType.getKey();
	}

	/**
	 * Parsed entity type of the minion.
	 * 
	 * @return
	 * 
	 * @ensures this.isInitialized() ==> \result != null
	 */
	public Holder<EntityType<?>> getEntityType() {
		return this.entityType;
	}

	/**
	 * Parsed dimension key for the minion.
	 * 
	 * <p>
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 * </p>
	 * 
	 * @return
	 * 
	 * @ensures this.isInitialized() ==> \result != null
	 */
	@Override
	public ResourceKey<Level> getDimensionKey() {
		return this.dimensionKey;
	}
	// #endregion getters
}
