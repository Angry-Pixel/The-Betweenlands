package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;

import org.jetbrains.annotations.VisibleForTesting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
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
	private EntityType<?> entityType;

	/**
	 * Parsed key for the minion's entity type.
	 * 
	 * @invariant this.isInitialized() ==> this.entityTypeKey != null
	 */
	private ResourceKey<EntityType<?>> entityTypeKey;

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
	 * Creates a new {@link MinionStatus#UNINITIALIZED uninitialized} minion instance.
	 * @param uuid
	 */
	private MinionInstance(UUID uuid) {
		this.status     = MinionStatus.UNINITIALIZED;
		this.uuid       = uuid;
		this.generation = 0;
		
		this.entityType = null;
		this.entityNBT  = null;
		
		this.dimensionKey = null;
		this.chunkPos     = null;

		this.isDirty = true;
		this.requiresRecheck = false;
		
		assert this.isValid();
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
		this.entityType    = registries.holderOrThrow(unloadedData.getEntityTypeKey()).value();
		this.entityTypeKey = unloadedData.getEntityTypeKey();
		this.entityNBT     = unloadedData.getEntityNBT().copy();

		// Load position fields
		this.dimensionKey = unloadedData.getDimensionKey();
		this.chunkPos     = unloadedData.getChunkPos();
		
		this.isDirty = false;
		this.requiresRecheck = false;
		
		assert this.isValid();
	}

	/**
	 * Creates a new {@link MinionStatus#UNINITIALIZED uninitialized} minion instance.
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

	// #region class invariant (so I don't go insane)
	@VisibleForTesting
	public boolean isValid() {
		// UUID is always nonnull for us
		Objects.requireNonNull(this.uuid);
		
		if (!this.isInitialized()) {
			// Uninitialized
			
			assert this.entityType == null;
			assert this.entityNBT  == null;
			
			assert this.dimensionKey == null;
			assert this.chunkPos     == null;
		} else {
			// We've got initialized data

			Objects.requireNonNull(this.entityType);
			Objects.requireNonNull(this.entityNBT);
			Objects.requireNonNull(this.dimensionKey);
			Objects.requireNonNull(this.chunkPos);
		}
		
		return true;
	}
	// #endregion
	
	// #region initialization
	// TODO maybe sometime in the future this will be moved to a proper builder
	/**
	 * Initializes the entity type and nbt from 
	 * @param registries
	 * @param entity
	 * 
	 * @requires !this.isInitialized()
	 * @ensures this.getEntityTypeKey() != null
	 * @ensures this.getEntityType() != null
	 * @ensures this.getEntityNBT() != null
	 */
	public void initializeEntityData(HolderLookup.Provider registries, Entity entity) {
		assert !this.isInitialized() : "precondition";
		
		// Get entity type and entity type key
		final EntityType<?> entityType = entity.getType();
		ResourceLocation entityTypeId = EntityType.getKey(entityType);
		ResourceKey<EntityType<?>> entityTypeKey = ResourceKey.create(Registries.ENTITY_TYPE, entityTypeId);

		this.entityType    = entityType;
		this.entityTypeKey = entityTypeKey;
		this.entityNBT     = entity.saveWithoutId(new CompoundTag());
	}
	
	/**
	 * Initializes the entity's position
	 * @param dimension
	 * @param chunkPosition
	 * 
	 * @requires !this.isInitialized()
	 */
	public void initializePosition(ResourceKey<Level> dimension, ChunkPos chunkPosition) {
		assert !this.isInitialized() : "precondition";
		
		this.dimensionKey = dimension;
		this.chunkPos = chunkPosition;
	}
	
	/**
	 * Sets the value of {@link #getMinionGeneration()}
	 * @param generation
	 * @ensures this.getMinionGeneration() == generation
	 */
	public void setMinionGeneration(long generation) {
		this.generation = generation;
	}
	
	/**
	 * Finishes the initialization process.
	 * 
	 * <p>
	 * Before initialization is finalized, the methods
	 * {@link #initializeEntityData(Provider, Entity)}, {@link #initializePosition(ResourceKey, BlockPos)},
	 * and {@link #setGeneration(long)} should be called.
	 * </p>
	 * 
	 * @param status
	 * 
	 * @requires status != null && status != MinionStatus.UNINITALIZED
	 * @requires !this.isInitialized()
	 * @requires this.getEntityTypeKey() != null && this.getEntityType() != null && this.getEntityNBT() != null
	 * 
	 * @ensures  this.getStatus() == status
	 * @ensures  this.isDirty()
	 * @ensures  this.isValid()
	 */
	public void finalizeInitialization(MinionStatus status) {
		assert status != null && status != MinionStatus.UNINITIALIZED : "precondition";
		assert !this.isInitialized() : "precondition";
		
		this.status = status;
		
		this.markDirty();
		assert this.isValid() : "postcondition";
	}
	
	// #endregion
	
	// #region update from entity
	public void setStatus(MinionStatus status) {
		this.status = Objects.requireNonNull(status);
	}
	
	public void updateFrom(Level level, Entity entity) {
		// Update entity type and entity type key
		final EntityType<?> entityType = entity.getType();
		if (entityType != this.entityType) {
			this.entityType = entityType;

			ResourceLocation entityTypeId = EntityType.getKey(entityType);
			this.entityTypeKey = ResourceKey.create(Registries.ENTITY_TYPE, entityTypeId);
		}

		// Update entity NBT
		this.entityNBT = entity.saveWithoutId(new CompoundTag());
		
		// Update dimension and position
		this.dimensionKey = level.dimension();
		this.chunkPos = entity.chunkPosition();
		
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
		return this.entityTypeKey;
	}

	/**
	 * Parsed entity type of the minion.
	 * 
	 * @return
	 * 
	 * @ensures this.isInitialized() ==> \result != null
	 */
	public EntityType<?> getEntityType() {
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
