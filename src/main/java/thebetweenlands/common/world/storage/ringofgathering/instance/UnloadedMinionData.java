package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

/**
 * Mutable class that deserializes and serializes the minion data.
 * 
 * Designed to be durable against things like id changes or mod removals/readditions,
 * because we're dealing with player's pets here and we really don't want to accidentally lose track of them or something.
 */
public class UnloadedMinionData implements INBTSerializable<CompoundTag> {

	public static final String MINION_UUID_KEY = "uuid";
	
	// #region fields
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	private MinionStatus status;
	
	/**
	 * The minion's UUID. This is different to an entity's UUID.
	 * 
	 * <p>
	 * A minion that gets resummoned <i>may</i> have a different Entity UUID,
	 * but the Minion UUID will always be the same.
	 * </p>
	 */
	private UUID uuid;
	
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
	 * Entity type of the minion
	 */
	private String entityTypeId;
	
	/**
	 * Parsed entity type of the minion
	 */
	private ResourceKey<EntityType<?>> entityTypeKey = null;
	
	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 */
	private CompoundTag entityNBT;


	/**
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 */
	private String dimensionId;
	
	/**
	 * Parsed dimension key for the minion
	 */
	private ResourceKey<Level> dimensionKey = null;
	
	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 */
	private ChunkPos chunkPos;
	// #endregion fields
	
	
	/**
	 * Updates serialized data from loaded data
	 * @param loadedInstance the loaded minion data to update the data here for
	 */
	public void updateData(MinionInstance loadedInstance) {
		// Update minion status
		MinionStatus status = loadedInstance.getStatus();
		if (status == MinionStatus.ALIVE) {
			// ALIVE gets serialized as UNLOADED
			status = MinionStatus.UNLOADED;
		}
		this.status = status;
		this.minionGeneration = loadedInstance.getMinionGeneration();
		
		// Get and serialize entity type
		final Holder<EntityType<?>> entityType = loadedInstance.getEntityType();
		final ResourceKey<EntityType<?>> entityTypeKey = entityType.getKey();
		this.entityTypeId = entityTypeKey.location().toString();
		this.entityTypeKey = entityTypeKey;
		// Get a copy of the entity nbt
		this.entityNBT = loadedInstance.getEntityNBT().copy();
		
		// Get and serialize dimension
		final ResourceKey<Level> dimensionKey = loadedInstance.getDimension();
		this.dimensionId = dimensionKey.location().toString();
		this.dimensionKey = dimensionKey;
		// Save chunk pos
		this.chunkPos = loadedInstance.getChunkPos();
	}

	@Override
	public CompoundTag serializeNBT(Provider provider) {
		CompoundTag tag = new CompoundTag(6);
		
		tag.putString("status", this.status.name());
		tag.putUUID(MINION_UUID_KEY, this.uuid);
		tag.putLong("generation", this.minionGeneration);
		
		tag.putString("entity_id", this.entityTypeId);
		tag.put("entity_tag", this.entityNBT);
		
		tag.putString("dimension", this.dimensionId);
		tag.putLong("chunk_pos", this.chunkPos.toLong());
		
		return tag;
	}

	@Override
	public void deserializeNBT(Provider provider, CompoundTag tag) {
		this.status = MinionStatus.byNameOrElse(tag.getString("status"), MinionStatus.MISSING);
		this.uuid = tag.getUUID(MINION_UUID_KEY);
		this.minionGeneration = tag.getLong("generation");
		
		this.entityTypeId = tag.getString("entity_id");
		this.entityNBT = tag.getCompound("entity_tag");

		this.dimensionId = tag.getString("dimension");
		this.chunkPos = new ChunkPos(tag.getLong("chunk_pos"));

		// Parse the dimension and entity type
		this.reparseKeys(provider);
	}
	
	/**
	 * Attempts to re-parse the keys using the specified registry provider.
	 * Call this upon data reload.
	 * @param provider
	 */
	public void reparseKeys(Provider provider) {
		// Parse the dimension and entity type
		this.entityTypeKey = getKey(provider, Registries.ENTITY_TYPE, this.entityTypeId);
		this.dimensionKey  = getKey(provider, Registries.DIMENSION,   this.dimensionId);
	}
	
	/**
	 * Reads a string into a registry key if there's something registered to that key.
	 * If the string is invalid or doesn't reference a valid holder, then no registry key is returned.
	 * @param <T>
	 * @param provider
	 * @param registryKey
	 * @param string
	 * @return
	 */
	@Nullable
	public static <T> ResourceKey<T> getKey(Provider provider, ResourceKey<? extends Registry<T>> registryKey, String string) {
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
			
			if (holder.isPresent()) {
				// holder.get().key() in case the name has changed
				return holder.get().key();
			} else {
				return null;
			}
		} catch (Exception e) {
			TheBetweenlands.LOGGER.error("Error while parsing key {} in {}", string, registryKey, e);
			return null;
		}
	}

	// #region getters
	// #region minion info
	public MinionStatus getStatus() {
		return this.status;
	}
	
	public UUID getMinionUUID() {
		return this.uuid;
	}
	
	public long getMinionGeneration() {
		return this.minionGeneration;
	}
	// #endregion minion info

	// #region entity info
	public String getEntityTypeId() {
		return this.entityTypeId;
	}

	@Nullable
	public ResourceKey<EntityType<?>> getEntityTypeKey() {
		return this.entityTypeKey;
	}

	public CompoundTag getEntityNBT() {
		return this.entityNBT;
	}
	// #endregion entity info

	// #region position info
	public String getDimensionId() {
		return this.dimensionId;
	}
	
	@Nullable
	public ResourceKey<Level> getDimensionKey() {
		return this.dimensionKey;
	}

	public ChunkPos getChunkPos() {
		return this.chunkPos;
	}
	// #endregion position info
	// #endregion getters
}
