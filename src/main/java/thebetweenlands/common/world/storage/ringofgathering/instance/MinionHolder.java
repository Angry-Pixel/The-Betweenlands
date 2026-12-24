package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.jetbrains.annotations.VisibleForTesting;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.util.INBTSerializable;

public class MinionHolder implements INBTSerializable<CompoundTag> {

	/**
	 * Minion UUID (which is not necessarily the same as the minion's entity UUID)
	 */
	private final UUID uuid;
	
	/**
	 * Mutable unloaded instance data.
	 */
	private final UnloadedMinionData unloadedInstance;

	/**
	 * Loaded instance when the entity is loaded
	 */
	private MinionInstance loadedInstance;
	
	// #region constructors
	/**
	 * Constructs a new unloaded minion holder from parsed minion save data.
	 * @param savedData
	 * 
	 * @requires savedData != null
	 * @requires savedData.isInitialized()
	 */
	public MinionHolder(UnloadedMinionData savedData) {
		Objects.requireNonNull(savedData);	
		assert savedData.isInitialized() : "precondition";

		this.uuid             = Objects.requireNonNull(savedData.getMinionUUID());
		this.unloadedInstance = savedData;
		this.loadedInstance   = null;
		
		assert this.isValid();
	}
	
	private MinionHolder(
			UUID uuid,
			UnloadedMinionData savedData,
			MinionInstance loadedInstance
	) {
		this.uuid             = Objects.requireNonNull(uuid);
		this.unloadedInstance = Objects.requireNonNull(savedData);
		this.loadedInstance   = Objects.requireNonNull(loadedInstance);

		assert this.isValid();
	}

	/**
	 * Creates a new uninitialized minion holder with UUID {@code uuid}.
	 * 
	 * <p>Contains an uninitalized {@link UnloadedMinionData} and {@link MinionInstance}</p>
	 * 
	 * @param uuid
	 * @return
	 * @ensures \result != null
	 * @ensures \result.getSavedData() != null && \result.getLoadedData() != null
	 * @ensures !(\result.getSavedData().isInitialized())
	 * @ensures !(\result.getLoadedData().isInitialized())
	 */
	@Nonnull
	public static MinionHolder createUninitialized(UUID uuid) {
		UnloadedMinionData savedData = UnloadedMinionData.createUninitialized(uuid);
		MinionInstance loadedInstance = MinionInstance.createUninitialized(uuid);
		loadedInstance.setDirty(true);
		
		return new MinionHolder(uuid, savedData, loadedInstance);
	}
	// #endregion constructors

	// #region class invariant (so I don't go insane)
	@VisibleForTesting
	public boolean isValid() {
		Objects.requireNonNull(this.uuid);
		Objects.requireNonNull(this.unloadedInstance);
		
		assert Objects.equals(this.uuid, this.unloadedInstance.uuid);
		
		if (this.loadedInstance != null) {
			// We're loaded
			assert Objects.equals(this.uuid, this.loadedInstance.uuid);
		}
		
		if (!this.unloadedInstance.isInitialized()) {
			// Saved data is only uninitialized if the entire thing is uninitialized
			// If we're uninitialzed, then we're constructing new minion data from
			//    an entity that exists in the world
			// So, we always have a loadedInstance
			Objects.requireNonNull(this.loadedInstance);

			// The loaded instance must also be uninitialized
			// As soon as the loaded instance is initialized, the save data must be updated accordingly
			assert !this.loadedInstance.isInitialized();
			assert this.loadedInstance.isDirty();
		} else if (this.loadedInstance != null) {
			// We've got initialized save data and a loaded instance
			
			// Our loaded instance must be initialized if our save data is initialized
			assert this.loadedInstance.isInitialized();
			
			// Saved data must have parsed keys
			Objects.requireNonNull(this.unloadedInstance.getEntityTypeKey());
			Objects.requireNonNull(this.unloadedInstance.getDimensionKey());
		}

		if (this.loadedInstance != null) {
			assert this.loadedInstance.isValid();
		}
		// assert this.unloadedInstance.isValid();
		
		return true;
	}
	// #endregion
	
	// #region getters
	@Nonnull
	public UUID getUUID() {
		return this.uuid;
	}
	
	@Nonnull
	public UnloadedMinionData getSavedData() {
		return this.unloadedInstance;
	}
	
	@Nullable
	public MinionInstance getLoadedData() {
		return this.loadedInstance;
	}
	
	/**
	 * Determines whether this minion entry should be saved to file.
	 * This is only false when a new entry was partially initialized but failed before completing.
	 * @return whether this minion entry should be written to NBT
	 */
	public boolean canSaveToFile() {
		return this.getSerializedInstance().isInitialized();
	}
	
	/**
	 * Does there need to be an immediate recheck at the start of the next game tick?
	 * This recheck will do things like remove entities with outdated generations.
	 * @return
	 */
	public boolean requiresImmediateRecheck() {
		return this.isLoaded() && this.loadedInstance.requiresImmediateRecheck();
	}
	// #endregion getters

	/**
	 * @return whether the loaded data is dirty and the saved data needs updating
	 */
	public boolean isLoadedDirty() {
		return this.isLoaded() && this.loadedInstance.isDirty();
	}

	/**
	 * Gets the most up-to-date minion data instance.
	 * That is: returns {@link #getLoadedData()} if loaded; otherwise, returns {@link #getSavedData()}
	 * @return
	 */
	public AbstractMinionData getActiveInstance() {
		if (this.isLoaded()) {
			return this.getLoadedData();
		} else {
			return this.getSavedData();
		}
	}
	
	private AbstractMinionData getSerializedInstance() {
		if (this.isLoadedDirty()) {
			return this.getLoadedData();
		} else {
			return this.getSavedData();
		}
	}
	
	
	// #region initialization
	public boolean isInitialized() {
		assert this.isValid();
		
		if (this.loadedInstance != null) {
			return this.loadedInstance.isInitialized();
		} else {
			assert this.unloadedInstance.isInitialized() : "class invariant";
			return true;
		}
	}
	
//	public void initializeFrom(Entity entity) {
//		assert !this.isInitialized();
//	}
	// #endregion initialization
	
	/**
	 * Attempts to update the data in {@link #getSavedData()} to match the data in {@link #getLoadedData()}, if {@link #isLoaded()}
	 */
	public void updateSavedData() {
		if (this.isLoadedDirty()) {
			this.unloadedInstance.updateData(this.loadedInstance);
			this.loadedInstance.setDirty(false);
		}
	}
	
	/**
	 * Gets the loaded instance, or loads a new one if currently unloaded.
	 * @param registries
	 * @return
	 */
	public MinionInstance getOrLoad(Provider registries) {
		if (!this.isLoaded() && this.canLoad()) {
			this.loadedInstance = new MinionInstance(registries, this.unloadedInstance);
		}
		
		return this.loadedInstance;
	}
	
	/**
	 * Can a loaded instance be created, or are the resource keys in the saved data invalid?
	 * @return
	 */
	public boolean canLoad() {
		return this.unloadedInstance.getEntityTypeKey() != null && this.unloadedInstance.getDimensionKey() != null;
	}
	
	public boolean isLoaded() {
		return this.loadedInstance != null;
	}
	
	// #region nbt handling
	@Override
	public void deserializeNBT(Provider provider, CompoundTag tag) {
		this.unloadedInstance.deserializeNBT(provider, tag);
		
		if (this.isLoaded()) {
			// TODO definitely more
			this.loadedInstance.markDirty();
			this.loadedInstance.setShouldRecheck(true);
		}
	}
	
	@Override
	@Nonnull
	public CompoundTag serializeNBT(Provider provider) {
		this.updateSavedData();
		
		return this.unloadedInstance.serializeNBT(provider);
	}
	
	public static MinionHolder deserializeFromData(Provider provider, CompoundTag nbt) {
		UnloadedMinionData minionData = new UnloadedMinionData();
		
		minionData.deserializeNBT(provider, nbt);
		
		return new MinionHolder(minionData);
	}
	// #endregion nbt handling
}
