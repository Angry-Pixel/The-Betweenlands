package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class MinionInstanceV2 implements INBTSerializable<CompoundTag>, IMinionInstance, IMinionId {

	// #region fields

	// #region minion info fields
	// These fields are critical for identifying a minion
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatusV2#ALIVE} is serialized as {@link MinionStatusV2#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	@Nonnull
	private MinionStatusV2 status;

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
	
	// #endregion fields



	// #region constructor
	/**
	 * Constructs a new initialized minion instance
	 * @param uuid
	 */
	private MinionInstanceV2(
		@Nonnull MinionStatusV2 status, @Nonnull UUID uuid, long generation,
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
		this.serialized.setStatus(status);
		this.serialized.setEntityType(entityTypeKey);
		this.serialized.setDimension(dimension);
	}
	// #endregion constructor



	// #region IMinionId implementation
	@Nonnull
	@Override
	public MinionStatusV2 getStatus() {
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
	// #endregion IMinionId implementation



	// #region IMinionInstance implementation
	
	// #region instance: minion id region
	@Override
	public IMinionId getMinionId() {
		return this;
	}

	@Override
	public void setStatus(MinionStatusV2 status, long generation) {
		this.status     = Objects.requireNonNull(status);
		this.generation = generation;
		
		// Update serialized data
		this.serialized.setStatus(status);
	}

	@Override
	public void setGeneration(long generation) {
		this.generation = generation;
	}
	// #endregion instance: minion id region

	// #region instance: entity data region
	@Override
	public boolean hasEntityData() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public IMinionEntityData getEntityData() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setEntityData(Entity entity) {
		// TODO Auto-generated method stub
		
	}
	
	@Override
	public void setEntityData(Holder<EntityType<?>> entityType, CompoundTag entityNBT) {
		// TODO Auto-generated method stub
		
	}
	// #endregion instance: entity data region

	// #region instance: position region
	@Override
	public boolean hasPosition() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public IMinionPosition getPosition() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setPosition(ResourceKey<Level> dimension, ChunkPos chunkPos) {
		// TODO Auto-generated method stub
		
	}
	// #endregion instance: position region
	
	// #endregion IMinionInstance implementation

	// #region serialization
	@Nonnull
	@Override
	public CompoundTag serializeNBT(Provider provider) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void deserializeNBT(Provider provider, CompoundTag nbt) {
		// TODO Auto-generated method stub
		
	}
	
	/**
	 * Re-parses registry data (e.g. entity type, dimension key) after a data reload
	 * @param provider
	 */
	public void reloadEntries(Provider provider) {
		// TODO
		
	}
	
	public boolean canSaveToFile() {
		if (this.status == MinionStatusV2.INVALID && this.serialized.statusStr == null) {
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
	public static Builder builder(MinionStatusV2 status, UUID uuid, long generation) {
		return new Builder(status, uuid, generation);
	}
	
	public static final class Builder {

		private final MinionStatusV2 status;
		private final UUID uuid;
		private final long generation;

		private ResourceKey<EntityType<?>> entityTypeKey = null;
		private EntityType<?> entityType = null;
		private CompoundTag entityNBT = null;
		
		private ResourceKey<Level> dimensionKey = null;
		private ChunkPos chunkPos = null;
		
		private boolean completed = false;
		
		private Builder(MinionStatusV2 status, UUID uuid, long generation) {
			if (status == MinionStatusV2.INVALID) {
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
		 */
		public void setEntityData(@Nonnull Entity entity) {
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
			this.entityNBT = entity.saveWithoutId(new CompoundTag());
		}

		/**
		 * Sets the entity type and entity NBT from a holder and data
		 * 
		 * <p>This method copies the value of {@code entityNBT}</p>
		 * 
		 * @param entityType the new entity type
		 * @param entityNBT  the new entity nbt
		 * 
		 * @requires entityType.value() != null && entityType.getKey() != null
		 */
		public void setEntityData(@Nonnull Holder<EntityType<?>> entityType, @Nonnull CompoundTag entityNBT) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to update a completed builder");
			}
			
			this.entityType = entityType.value();
			this.entityTypeKey = entityType.getKey();
			
			this.entityNBT = entityNBT.copy();
		}

		/**
		 * Sets the minion position from a holder and data
		 * 
		 * @param dimension the new dimension key
		 * @param chunkPos  the new chunk position
		 */
		public void setPosition(@Nonnull ResourceKey<Level> dimension, @Nonnull ChunkPos chunkPos) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to update a completed builder");
			}
			
			this.dimensionKey = dimension;
			this.chunkPos     = chunkPos;
		}

		/**
		 * Builds a minion instance from this builder.
		 * <p>After this is called, this builder cannot be reused</p>
		 * @return
		 */
		public MinionInstanceV2 build() {
			return this.build(false);
		}

		/**
		 * Builds a minion instance from this builder.
		 * 
		 * <p>If this is called without {@code reuse == true}, this builder cannot be reused</p>
		 * @return
		 */
		public MinionInstanceV2 build(boolean reuse) {
			if (this.completed) {
				throw new IllegalStateException("Attempt to build a MinionInstance from a completed builder");
			}
			
			final CompoundTag entityNBT = this.entityNBT;
			
			if (reuse) {
				this.entityNBT = entityNBT.copy();
			} else {
				this.completed = true;
			}
			
			return new MinionInstanceV2(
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
		
		private String statusStr  = null;
		private String entityType = null;
		private String dimension  = null;

		private void setStatus(@Nonnull MinionStatusV2 status) {
			Objects.requireNonNull(status);
			switch (status) {
				case ALIVE -> {
					// ALIVE is serialized as UNLOADED
					this.statusStr = MinionStatusV2.UNLOADED.getSerializedName();
				}
				case INVALID -> {
					// INVALID means we tried deserializing a status string that we do not recognize,
					// which should be contained in this.statusStr
					// However, if the previous string is for a known status (i.e. "unloaded" or "dead"),
					// we need to update it to null
					if (
						this.statusStr != null &&
						MinionStatusV2.deserialized(this.statusStr, MinionStatusV2.INVALID) != MinionStatusV2.INVALID
					) {
						this.statusStr = null;
					}
				}
				default -> {
					// UNLOADED and DEAD are just serialized as themselves
					this.statusStr = status.getSerializedName();
				}
			}
			
		}

		public void setEntityType(@Nullable ResourceKey<EntityType<?>> entityType) {
			if (entityType != null) {
				this.entityType = entityType.location().toString();
			}
		}
		
		public void setDimension(@Nullable ResourceKey<Level> dimension) {
			if (dimension != null) {
				this.dimension = dimension.location().toString();
			}
		}
	}
}
