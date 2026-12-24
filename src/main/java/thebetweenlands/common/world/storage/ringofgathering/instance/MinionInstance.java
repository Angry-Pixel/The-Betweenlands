package thebetweenlands.common.world.storage.ringofgathering.instance;

import javax.annotation.Nonnull;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

/**
 * Dedicated class for dealing with a <i>loaded</i> minion.
 */
public class MinionInstance {

	// #region fields
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	private MinionStatus status;
	
	/**
	 * The minion's "generation".<br>
	 * The generation is incremented every time the minion is recreated from NBT,
	 * and can be used to identify and remove duplicate minions.
	 * 
	 * <p>
	 * I'm not planning on adding integer overflow handling because there's no way one minion gets
	 * resummoned more than 9 quintillion times
	 * </p>
	 */
	private long minionGeneration;


	/**
	 * The minion's entity type.
	 */
	private Holder<EntityType<?>> entityType;
	
	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 */
	private CompoundTag entityNBT;


	/**
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 */
	private ResourceKey<Level> dimension;
	
	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 */
	private ChunkPos chunkPos;
	
	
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
	// #endregion fields

	public MinionInstance() {
		// TODO Auto-generated constructor stub
	}
	
	public MinionInstance(Provider registries, UnloadedMinionData unloadedData) {
		this.status = unloadedData.getStatus();
		this.minionGeneration = unloadedData.getMinionGeneration();
		
		this.entityType = registries.holderOrThrow(unloadedData.getEntityTypeKey());
		this.entityNBT = unloadedData.getEntityNBT().copy();
	}
	
	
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
	
	// #region generic getters
	@Nonnull
	public MinionStatus getStatus() {
		return this.status;
	}
	
	@Nonnull
	public Holder<EntityType<?>> getEntityType() {
		return this.entityType;
	}

	public long getMinionGeneration() {
		return this.minionGeneration;
	}

	@Nonnull
	public ResourceKey<Level> getDimension() {
		return this.dimension;
	}

	@Nonnull
	public ChunkPos getChunkPos() {
		return this.chunkPos;
	}

	@Nonnull
	public CompoundTag getEntityNBT() {
		return this.entityNBT;
	}
	// #endregion generic getters
}
