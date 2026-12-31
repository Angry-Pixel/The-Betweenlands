package thebetweenlands.common.world.storage.ringofgathering.v2;

import static thebetweenlands.common.world.storage.ringofgathering.v2.MinionHolder.MINION_UUID_KEY;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.api.minion.entry.IMinionEntityData;
import thebetweenlands.api.minion.entry.IMinionPosition;
import thebetweenlands.api.minion.entry.IMinionState;
import thebetweenlands.api.minion.entry.MinionResurrectionData;
import thebetweenlands.api.minion.entry.MinionStatus;
import thebetweenlands.api.minion.entry.MinionSummonData;
import thebetweenlands.common.TheBetweenlands;

public final class MinionInstance implements INBTSerializable<CompoundTag>, IMinionInstance, IMinionState {

	// #region fields

	// #region minion info fields
	// These fields are critical for identifying a minion
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	@Nonnull
	private MinionStatus status;

	/**
	 * The minion's UUID. This is different to an entity's UUID.
	 * 
	 * <p>
	 * A minion that gets resummoned <i>may</i> have a different Entity UUID,
	 * but the Minion UUID will always be the same.
	 * </p>
	 */
	@Nonnull
	private final UUID uuid;
	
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
	private long generation;
	// #endregion minion info fields


	// #region entity info fields
	// These fields are critical for reconstructing a minion from NBT
	/**
	 * Parsed entity type of the minion
	 */
	private ResourceKey<EntityType<?>> entityTypeKey = null;

	/**
	 * Actual entity type of the minion
	 */
	private EntityType<?> entityType = null;
	
	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 * 
	 * @invariant this.isInitialized() ==> this.entityNBT != null
	 */
	private CompoundTag entityNBT;
	// #endregion entity info fields
	
	
	// #region position fields
	// These fields are critical for locating an unloaded minion
	/**
	 * Parsed dimension key for the minion.
	 * 
	 * <p>
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 * </p>
	 */
	private ResourceKey<Level> dimensionKey = null;
	
	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 * 
	 * @invariant this.isInitialized() ==> this.chunkPos != null
	 */
	private ChunkPos chunkPos;
	// #endregion position fields
	
	/**
	 * If a field couldn't be deserialized then the original value is stored here,
	 * so no information is lost if a minion entry is just deserialized and then reserialized
	 */
	private final Serialized serialized = new Serialized();

	// Accessor that JIT annihilates
	// Exists because keeping track of how things were in one big class became a nightmare
	private final IMinionEntityData entityDataAccessor = new IMinionEntityData() {
		@Override
		public ResourceKey<EntityType<?>> getEntityTypeKey() {
			return MinionInstance.this.entityTypeKey;
		}
		
		@Override
		public EntityType<?> getEntityType() {
			return MinionInstance.this.entityType;
		}
		
		@Override
		public CompoundTag getEntityNBT() {
			return MinionInstance.this.entityNBT;
		}
	};

	// Accessor that JIT annihilates
	// Exists because keeping track of how things were in one big class became a nightmare
	private final IMinionPosition positionAccessor = new IMinionPosition() {
		@Override
		public ResourceKey<Level> getDimensionKey() {
			return MinionInstance.this.dimensionKey;
		}
		
		@Override
		public ChunkPos getChunkPosition() {
			return MinionInstance.this.chunkPos;
		}
	};
	
	// #endregion fields



	// #region constructor
	/**
	 * Attempts to deserialize a new minion instance from NBT
	 * @param provider
	 * @param tag
	 */
	private MinionInstance(Provider provider, CompoundTag tag) {
		this.uuid = Objects.requireNonNull(tag.getUUID(MINION_UUID_KEY));
		
		this.deserializeNBT(provider, tag);
		
		assert this.isValid();
	}
	
	/**
	 * Constructs a new initialized minion instance
	 * @param uuid
	 */
	private MinionInstance(
		@Nonnull MinionStatus status, @Nonnull UUID uuid, long generation,
		@Nullable ResourceKey<EntityType<?>> entityTypeKey, @Nullable EntityType<?> entityType, @Nullable CompoundTag entityNBT,
		@Nullable ResourceKey<Level> dimension, @Nullable ChunkPos chunkPos
	) {
		// Set minion data fields
		this.status = status;
		this.uuid   = uuid;
		this.generation = generation;

		// Set entity fields
		this.entityTypeKey = entityTypeKey;
		this.entityType    = entityType;
		this.entityNBT     = entityNBT;

		// Set position fields
		this.dimensionKey = dimension;
		this.chunkPos     = chunkPos;
		
		// Update serialized data
		this.serialized.reset();
		this.serialized.updateStatus(status);
		this.serialized.updateEntityType(entityTypeKey);
		this.serialized.updateDimension(dimension);
		
		assert this.isValid();
	}

	/**
	 * Attempts to deserialize a new minion instance from NBT
	 * @param provider
	 * @param tag
	 * @returns a new Minion Instance
	 */
	public static MinionInstance deserialize(Provider provider, CompoundTag tag) {
		return new MinionInstance(provider, tag);
	}
	// #endregion constructor

	// #region class invariant
	@VisibleForDebug
	public boolean isValid() {
		Objects.requireNonNull(this.status);
		Objects.requireNonNull(this.uuid);
		
		// Assert that serialized data is up-to-date
		String statusStr     = this.serialized.statusStr;
		String entityTypeStr = this.serialized.entityTypeStr;
		String dimensionStr  = this.serialized.dimensionStr;
		
		assert Objects.equals(statusStr,     this.serialized.updateStatus(this.status))            : "status must be up-to-date";
		assert Objects.equals(entityTypeStr, this.serialized.updateEntityType(this.entityTypeKey)) : "entity type must be up-to-date";
		assert Objects.equals(dimensionStr,  this.serialized.updateDimension(this.dimensionKey))   : "dimension must be up-to-date";
		
		// Entity type is present --> entity data is all present
		if (this.entityType != null || this.entityTypeKey != null) {
			Objects.requireNonNull(this.entityType);
			Objects.requireNonNull(this.entityTypeKey);
			Objects.requireNonNull(this.entityNBT);
		}
		
		// Dimension key is present --> position data is all present
		if (this.dimensionKey != null) {
			Objects.requireNonNull(this.dimensionKey);
			Objects.requireNonNull(this.chunkPos);
		}
		
		return true;
	}
	// #endregion class invariant


	// #region IMinionState implementation
	@Nonnull
	@Override
	public MinionStatus getStatus() {
		return this.status;
	}

	@Nonnull
	@Override
	public UUID getUUID() {
		return this.uuid;
	}

	@Override
	public long getGeneration() {
		return this.generation;
	}
	// #endregion IMinionState implementation



	// #region IMinionInstance implementation
	
	// #region instance: minion id region
	@Override
	public IMinionState getMinionState() {
		return this;
	}

	@Override
	public void setStatus(MinionStatus status, long generation) {
		Objects.requireNonNull(status);
		
		// Prevent illegal status updates
		if (this.status != MinionStatus.INVALID && status == MinionStatus.INVALID) {
			throw new IllegalStateException("Cannot set the status of a valid minion entry to INVALID");
		}
		
		// Update status and generation
		this.status     = status;
		this.generation = generation;
		
		// Update serialized data
		this.serialized.updateStatus(status);
		
		// Make sure we're still valid
		assert isValid() : "class invariant";
	}

	@Override
	public void setGeneration(long generation) {
		this.generation = generation;

		// Make sure we're still valid
		assert isValid() : "class invariant";
	}
	// #endregion instance: minion id region

	// #region instance: entity data region
	@Override
	public boolean hasEntityData() {
		assert this.isValid() : "class invariant";
		// Ensures if entityTypeKey is not null, then entityType and entityNBT is also not null
		return this.entityTypeKey != null;
	}

	@Override
	public IMinionEntityData getEntityData() {
		return this.hasEntityData() ? this.entityDataAccessor : null;
	}

	@Override
	public void setEntityData(Entity entity) {
		// Update entity type and entity type key
		final EntityType<?> entityType = entity.getType();
		if (entityType != this.entityType) {
			this.entityType = entityType;

			// Update entity type key
			ResourceLocation entityTypeId = EntityType.getKey(entityType);
			final ResourceKey<EntityType<?>> entityTypeKey = ResourceKey.create(Registries.ENTITY_TYPE, entityTypeId);
			this.entityTypeKey = entityTypeKey;
			
			// Update serialized data
			this.serialized.updateEntityType(entityTypeKey);
		}

		// Update entity NBT
		this.entityNBT = Objects.requireNonNull(entity.saveWithoutId(new CompoundTag()));

		// Make sure we're still valid
		assert isValid() : "class invariant";
	}
	
	@Override
	public void setEntityData(Holder<EntityType<?>> entityType, CompoundTag entityNBT) {
		// Update entity type
		this.entityType = Objects.requireNonNull(entityType.value());
		
		// Update entity type key
		final ResourceKey<EntityType<?>> entityTypeKey = Objects.requireNonNull(entityType.getKey());
		if (entityTypeKey != this.entityTypeKey) {
			this.entityTypeKey = entityTypeKey;
			
			// Update serialized data
			this.serialized.updateEntityType(entityTypeKey);
		}
		
		// Update entity NBT
		this.entityNBT = Objects.requireNonNull(entityNBT);
		
		// Make sure we're still valid
		assert isValid() : "class invariant";
	}
	// #endregion instance: entity data region

	// #region instance: position region
	@Override
	public boolean hasPosition() {
		return this.dimensionKey != null;
	}

	@Override
	public IMinionPosition getPosition() {
		return this.hasPosition() ? this.positionAccessor : null;
	}

	@Override
	public void setPosition(ResourceKey<Level> dimension, ChunkPos chunkPos) {
		Objects.requireNonNull(dimension);
		Objects.requireNonNull(chunkPos);

		// Update dimension and position
		this.dimensionKey = dimension;
		this.chunkPos = chunkPos;

		// Update serialized data
		this.serialized.updateDimension(dimension);
		
		// Make sure we're still valid
		assert isValid() : "class invariant";
	}
	// #endregion instance: position region
	
	// #region instance: resummon handler
	@Override
	public boolean hasSummonHandler() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public MinionSummonData<?> getSummonHandler() {
		// TODO Auto-generated method stub
		return null;
	}
	// #endregion instance: resummon handler

	// #region instance: resurrection handler
	@Override
	public boolean hasResurrectHandler() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public MinionResurrectionData<?> getResurrectHandler() {
		// TODO Auto-generated method stub
		return null;
	}
	// #endregion instance: resurrection handler
	
	// #endregion IMinionInstance implementation

	// #region serialization
	@Nonnull
	@Override
	public CompoundTag serializeNBT(Provider provider) {
		assert this.isValid() : "valid before serialization";
		// this.serialized being up-to-date is a requirement of isValid()
		
		// Get status string
		String statusStr = this.serialized.statusStr;
		if (statusStr == null) {
			throw new IllegalStateException("Attempt to serialize unserializable minion entry");
		}
		
		// Create the tag
		CompoundTag tag = new CompoundTag(8);
		
		// Minion id tags
		tag.putString("status", statusStr);
		tag.putUUID(MINION_UUID_KEY, this.uuid);
		tag.putLong("generation", this.generation);
		
		// Entity data tags
		tag.putString("entity_id", this.serialized.entityTypeStr);
		tag.put("entity_tag", this.entityNBT);
		
		// Position tags
		tag.putString("dimension", this.serialized.dimensionStr);
		tag.putLong("chunk_pos", this.chunkPos.toLong());
		
		return tag;
	}

	@Override
	public void deserializeNBT(Provider provider, CompoundTag tag) {
		UUID uuid = tag.getUUID(MINION_UUID_KEY);
		
		if (!Objects.equals(this.uuid, uuid)) {
			throw new IllegalArgumentException("Attempt to deserialize data for minion entry " + uuid + " into minion entry " + this.uuid);
		}
		
		// Reset the contents of the serialized state,
		// so pre-deserialization values do not persist
		this.serialized.reset();
		// These will be parsed again in reloadEntries
		this.entityTypeKey = null;
		this.entityType    = null;
		this.dimensionKey  = null;
		
		// Deserialize status
		String statusStr = tag.getString("status");
		this.status = MinionStatus.deserialized(statusStr, MinionStatus.INVALID);
		this.serialized.statusStr = statusStr;
		
		// Deserialize generation
		this.generation = tag.getLong("generation");

		// Deserialize entity type data
		this.serialized.entityTypeStr = tag.getString("entity_id");
		this.entityNBT = tag.getCompound("entity_tag");

		// Deserialize position data
		this.serialized.dimensionStr = tag.getString("dimension");
		this.chunkPos = new ChunkPos(tag.getLong("chunk_pos"));
		
		// Parse the dimension and entity type
		this.reloadEntries(provider);
		
		assert this.isValid() : "valid after deserialization";
	}
	
	/**
	 * Re-parses registry data (e.g. entity type, dimension key) after a data reload
	 * @param provider
	 */
	public void reloadEntries(Provider provider) {
		// Status is not reloaded here, because it is an enum and not in the registry
		this.entityTypeKey = null;
		this.entityType    = null;
		this.dimensionKey  = null;

		// Update dimension
		Holder<Level> dimensionRef = getHolder(provider, Registries.DIMENSION, this.serialized.dimensionStr);
		if (dimensionRef != null) {
			final ResourceKey<Level> dimensionKey = dimensionRef.getKey();
			this.dimensionKey = dimensionKey;
			
			// Ensure serialized state is up-to-date (in case of registry aliases)
			this.serialized.updateDimension(dimensionKey);
		}
		
		// Update entity type
		Holder<EntityType<?>> entityTypeRef = getHolder(provider, Registries.ENTITY_TYPE, this.serialized.entityTypeStr);
		if (entityTypeRef != null) {
			final ResourceKey<EntityType<?>> entityTypeKey = entityTypeRef.getKey();
			this.entityTypeKey = entityTypeKey;
			this.entityType = entityTypeRef.value();

			// Ensure serialized state is up-to-date (in case of registry aliases)
			this.serialized.updateEntityType(entityTypeKey);
		}
	}
	
	public boolean canSaveToFile() {
		if (this.status == MinionStatus.INVALID && this.serialized.statusStr == null) {
			// There is no way status can be serialized
			return false;
		}
		return true;
	}
	// #endregion serialization
	
	
	// #region builder
	/**
	 * Creates a builder for a new <i>loaded</i> minion instance
	 * @param status
	 * @param uuid
	 * @param generation
	 * @return
	 * 
	 * @requires status != MinionStatusV2.INVALID
	 */
	public static Builder builder(MinionStatus status, UUID uuid, long generation) {
		return new Builder(status, uuid, generation);
	}
	
	public static final class Builder {

		private final MinionStatus status;
		private final UUID uuid;
		private final long generation;

		private ResourceKey<EntityType<?>> entityTypeKey = null;
		private EntityType<?> entityType = null;
		private CompoundTag entityNBT = null;
		
		private ResourceKey<Level> dimensionKey = null;
		private ChunkPos chunkPos = null;
		
		private boolean completed = false;
		
		private Builder(MinionStatus status, UUID uuid, long generation) {
			if (status == MinionStatus.INVALID) {
				throw new IllegalArgumentException("Cannot build a loaded minion entry with a status of INVALID");
			}
			this.status = Objects.requireNonNull(status);
			this.uuid   = Objects.requireNonNull(uuid);
			this.generation = generation;
		}

		/**
		 * Sets the entity type and entity NBT from an existing entity
		 * 
		 * @param entity the entity to load the data from
		 * @return {@code this}
		 */
		public Builder setEntityData(@Nonnull Entity entity) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to update a completed builder");
			}
			
			// Update entity type
			final EntityType<?> entityType = entity.getType();
			this.entityType = entityType;
			
			// Update entity type key
			ResourceLocation entityTypeId = EntityType.getKey(entityType);
			this.entityTypeKey = ResourceKey.create(Registries.ENTITY_TYPE, entityTypeId);
			
			// Update entity NBT
			this.entityNBT = Objects.requireNonNull(entity.saveWithoutId(new CompoundTag()));
			
			return this;
		}

		/**
		 * Sets the entity type and entity NBT from a holder and data
		 * 
		 * <p>This method copies the value of {@code entityNBT}</p>
		 * 
		 * @param entityType the new entity type
		 * @param entityNBT  the new entity nbt
		 * @return {@code this}
		 * 
		 * @requires entityType.value() != null && entityType.getKey() != null
		 */
		public Builder setEntityData(@Nonnull Holder<EntityType<?>> entityType, @Nonnull CompoundTag entityNBT) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to update a completed builder");
			}
			
			this.entityType = entityType.value();
			this.entityTypeKey = entityType.getKey();
			
			this.entityNBT = entityNBT.copy();
			
			return this;
		}

		/**
		 * Sets the minion position from a holder and data
		 * 
		 * @param dimension the new dimension key
		 * @param chunkPos  the new chunk position
		 * @return {@code this}
		 */
		public Builder setPosition(@Nonnull ResourceKey<Level> dimension, @Nonnull ChunkPos chunkPos) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to update a completed builder");
			}
			
			this.dimensionKey = dimension;
			this.chunkPos     = chunkPos;
			
			return this;
		}

		/**
		 * Builds a minion instance from this builder.
		 * <p>After this is called, this builder cannot be reused</p>
		 * @return
		 */
		public MinionInstance build() {
			return this.build(false);
		}

		/**
		 * Builds a minion instance from this builder.
		 * 
		 * <p>If this is called without {@code reuse == true}, this builder cannot be reused</p>
		 * @return
		 */
		public MinionInstance build(boolean reuse) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to build a MinionInstance from a completed builder");
			}
			
			final CompoundTag entityNBT = this.entityNBT;
			
			if (reuse) {
				this.entityNBT = entityNBT.copy();
			} else {
				this.completed = true;
			}
			
			return new MinionInstance(
				this.status, this.uuid, this.generation,
				this.entityTypeKey, this.entityType, entityNBT,
				this.dimensionKey, this.chunkPos
			);
		}
	}
	// #endregion
	
	/**
	 * Serialized backup for when something can't be deserialized to an existing value
	 */
	private static final class Serialized {
		
		private String statusStr     = null;
		private String entityTypeStr = null;
		private String dimensionStr  = null;

		private static String getStatusString(@Nonnull MinionStatus status) {
			Objects.requireNonNull(status);

			switch (status) {
				case ALIVE -> {
					// ALIVE is serialized as UNLOADED
					return MinionStatus.UNLOADED.getSerializedName();
				}
				case INVALID -> {
					// INVALID means we tried deserializing a status string that we do not recognize,
					// which will be contained in statusStr already
					return null;
				}
				default -> {
					// UNLOADED and DEAD are just serialized as themselves
					return status.getSerializedName();
				}
			}
		}
		
		/**
		 * Resets the contents of this serialization state,
		 * and prepares it for deserialization
		 */
		private void reset() {
			this.statusStr     = null;
			this.entityTypeStr = null;
			this.dimensionStr  = null;
		}
		
		private String updateStatus(@Nonnull MinionStatus status) {
			String statusString = getStatusString(status);
			
			if (statusString != null) {
				this.statusStr = statusString;
			} else if (this.statusStr != null) {
				// INVALID means we tried deserializing a status string that we do not recognize,
				// which should be contained in this.statusStr
				// However, it is illegal to become INVALID outside of deserialization (which calls reset())
				// so the previous string cannot be a known status (i.e. "unloaded" or "dead")
				assert MinionStatus.deserialized(this.statusStr, null) == null;
			}
			
			return statusString;
		}

		public String updateEntityType(@Nullable ResourceKey<EntityType<?>> entityType) {
			if (entityType != null) {
				this.entityTypeStr = entityType.location().toString();
			}
			
			return this.entityTypeStr;
		}
		
		public String updateDimension(@Nullable ResourceKey<Level> dimension) {
			if (dimension != null) {
				this.dimensionStr = dimension.location().toString();
			}

			return this.dimensionStr;
		}
	}

	/**
	 * Reads a string into a holder if there's something registered to that key.
	 * If the string is invalid or doesn't reference a valid holder, then no registry key is returned.
	 * @param <T>
	 * @param provider
	 * @param registryKey
	 * @param string
	 * @return
	 */
	@Nullable
	public static <T> Holder.Reference<T> getHolder(Provider provider, ResourceKey<? extends Registry<T>> registryKey, String string) {
		try {
			// Try to parse the string as a ResourceLocation
			ResourceLocation location = ResourceLocation.tryParse(string);
			if (location == null) {
				return null;
			}
			
			// Try to lookup the relevant registry
			Optional<RegistryLookup<T>> entityRegistry = provider.lookup(registryKey);
			if (entityRegistry.isEmpty()) {
				return null;
			}
			
			RegistryLookup<T> lookup = entityRegistry.get();
			
			// Check if there's a holder associated with this key
			ResourceKey<T> key = ResourceKey.create(registryKey, location);
			
			Optional<Holder.Reference<T>> holder = lookup.get(key);
			
			return holder.orElse(null);
		} catch (Exception e) {
			TheBetweenlands.LOGGER.error("Error while finding holder for {} in {}", string, registryKey, e);
			return null;
		}
	}
}
