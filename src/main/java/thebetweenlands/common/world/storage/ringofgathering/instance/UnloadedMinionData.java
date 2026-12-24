package thebetweenlands.common.world.storage.ringofgathering.instance;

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
public class UnloadedMinionData extends AbstractMinionData implements INBTSerializable<CompoundTag> {

	public static final String MINION_UUID_KEY = "uuid";
	
	// #region fields
	/**
	 * Entity type of the minion
	 */
	private String entityTypeId;
	
	/**
	 * Parsed entity type of the minion
	 */
	@Nullable
	private ResourceKey<EntityType<?>> entityTypeKey = null;

	/**
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 */
	private String dimensionId;
	
	/**
	 * Parsed dimension key for the minion.
	 * 
	 * <p>
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 * </p>
	 */
	@Nullable
	private ResourceKey<Level> dimensionKey = null;
	// #endregion fields

	// #region constructors
	public UnloadedMinionData() {
		super();
		// Everything is the default
	}

	/**
	 * Creates a new {@link MinionStatus#UNINITIALIZED uninitialized} minion entry.
	 * @param uuid
	 * @param sig
	 */
	private UnloadedMinionData(UUID uuid, Void sig) {
		super();
		this.status = MinionStatus.UNINITIALIZED;
		this.uuid   = uuid;
		this.generation = 0;

		this.entityTypeId  = null;
		this.entityTypeKey = null;
		this.entityNBT     = null;

		this.dimensionId  = null;
		this.dimensionKey = null;
		this.chunkPos     = null;
	}

	/**
	 * Creates a new {@link MinionStatus#UNINITIALIZED uninitialized} minion data holder.
	 * @param uuid
	 * @return
	 * @ensures \result != null
	 * @ensures !(\result.isInitialized())
	 */
	@Nonnull
	public static UnloadedMinionData createUninitialized(UUID uuid) {
		return new UnloadedMinionData(uuid, null);
	}
	// #endregion constructors
	
	/**
	 * Updates serialized data from loaded data
	 * @param loadedInstance the loaded minion data to update the data here for
	 */
	public void updateData(MinionInstance loadedInstance) {
		if (!loadedInstance.isInitialized()) {
			assert loadedInstance.getStatus() == MinionStatus.UNINITIALIZED;
			
			// loadedInstance is UNINITIALIZED: we cannot be sure anything else exists
			this.status = MinionStatus.UNINITIALIZED;
			return;
		}
		
		// Update minion status
		MinionStatus status = loadedInstance.getStatus();
		if (status == MinionStatus.ALIVE) {
			// ALIVE gets serialized as UNLOADED
			status = MinionStatus.UNLOADED;
		}
		this.status = status;
		
		this.generation = loadedInstance.generation;
		
		// Get and serialize entity type
		final ResourceKey<EntityType<?>> entityTypeKey = loadedInstance.getEntityTypeKey();
		this.entityTypeKey = entityTypeKey;
		this.entityTypeId  = entityTypeKey.location().toString();
		// Get a copy of the entity nbt
		this.entityNBT = loadedInstance.getEntityNBT().copy();
		
		// Get and serialize dimension
		final ResourceKey<Level> dimensionKey = loadedInstance.getDimensionKey();
		this.dimensionKey = dimensionKey;
		this.dimensionId = dimensionKey.location().toString();
		// Save chunk pos
		this.chunkPos = loadedInstance.getChunkPos();
	}

	@Override
	public CompoundTag serializeNBT(Provider provider) {
		CompoundTag tag = new CompoundTag(6);
		
		tag.putString("status", this.status.name());
		tag.putUUID(MINION_UUID_KEY, this.uuid);
		tag.putLong("generation", this.generation);
		
		tag.putString("entity_id", this.entityTypeId);
		tag.put("entity_tag", this.entityNBT);
		
		tag.putString("dimension", this.dimensionId);
		tag.putLong("chunk_pos", this.chunkPos.toLong());
		
		return tag;
	}

	@Override
	public void deserializeNBT(Provider provider, CompoundTag tag) {
		this.status = MinionStatus.deserialized(tag.getString("status"), MinionStatus.MISSING);
		this.uuid = tag.getUUID(MINION_UUID_KEY);
		this.generation = tag.getLong("generation");
		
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
		// TODO call this upon data reload
		// TODO AddReloadListenerEvent doesn't include the MinecraftServer instance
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
	public String getEntityTypeId() {
		return this.entityTypeId;
	}
	
	@Override
	@Nullable
	public ResourceKey<EntityType<?>> getEntityTypeKey() {
		return this.entityTypeKey;
	}
	
	public String getDimensionId() {
		return this.dimensionId;
	}
	
	@Override
	@Nullable
	public ResourceKey<Level> getDimensionKey() {
		return this.dimensionKey;
	}
	// #endregion getters
}
