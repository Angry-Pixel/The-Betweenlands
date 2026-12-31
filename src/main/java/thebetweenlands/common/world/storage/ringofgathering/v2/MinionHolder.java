package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.api.minion.entry.IMinionEntry;
import thebetweenlands.api.minion.entry.IMinionInstance;

public final class MinionHolder implements INBTSerializable<CompoundTag>, IMinionEntry {
	public static final String MINION_UUID_KEY = "uuid";

	// #region fields
	/**
	 * Minion UUID (which is not necessarily the same as the minion's entity UUID)
	 */
	private final UUID uuid;

	/**
	 * Minion data instance
	 */
	@Nullable
	private MinionInstance minionInstance;
	
	/**
	 * Current minion entity being tracked.
	 * Set if {@link #isInitialized()} and the minion is {@link MinionStatus#ALIVE}.
	 * 
	 * @invariant (this.isInitialized() && this.minionInstance.getMinionState().getStatus() == MinionStatus.ALIVE) ==> (this.activeMinionEntity != null)
	 */
	@Nullable
	private Entity activeMinionEntity;
	// #endregion

	// #region construction
	/**
	 * Creates a new <b>uninitialized</b> minion holder with the specified uuid
	 * @param uuid
	 */
	private MinionHolder(UUID uuid) {
		this.uuid = Objects.requireNonNull(uuid);
		this.minionInstance = null;
		
		assert this.isValid();
	}
	
	/**
	 * Creates a new <b>uninitialized</b> minion holder with the specified uuid
	 * @param uuid
	 * @return
	 */
	public static MinionHolder uninitialized(UUID uuid) {
		return new MinionHolder(uuid);
	}
	// #endregion

	// #region class invariant
	/**
	 * Class invariant
	 * @return
	 */
	@VisibleForDebug
	public boolean isValid() {
		Objects.requireNonNull(this.uuid);
		
		if (this.isInitialized()) {
			Objects.requireNonNull(this.minionInstance);
			
			assert Objects.equals(this.uuid, this.minionInstance.getMinionState().getUUID());
			
			assert this.minionInstance.isValid();
			
			if (this.isAlive()) {
				assert this.activeMinionEntity != null;
			}
		} else {
			assert this.minionInstance == null;
			assert this.activeMinionEntity == null;
		}
		
		return true;
	}
	// #endregion
	
	// #region initialization
	/**
	 * Does this minion holder have an initialized instance?
	 * @return
	 */
	public boolean isInitialized() {
		return this.minionInstance != null;
	}
	
	/**
	 * Attempts to initialize this minion holder using the specified instance
	 * @param minionInstance
	 * 
	 * @requires minionInstance != null
	 * @requires !this.isInitialized()
	 * @requires this.isValid()
	 * @ensures this.isValid()
	 */
	public void initialize(MinionInstance minionInstance) {
		this.initialize(minionInstance, null);
	}
	
	/**
	 * Attempts to initialize this minion holder using the specified instance
	 * @param minionInstance
	 * @param entity the active minion entity that this entry is initialized with
	 * 
	 * @requires minionInstance != null
	 * @requires !this.isInitialized()
	 * @requires this.isValid()
	 * @ensures this.isValid()
	 */
	public void initialize(MinionInstance minionInstance, @Nullable Entity entity) {
		assert this.isValid();
		
		if (this.isInitialized()) {
			throw new IllegalStateException("initialize() called on an initialized minion instance");
		}
		
		this.minionInstance = Objects.requireNonNull(minionInstance);
		this.activeMinionEntity = entity;

		assert this.isValid();
	}
	// #endregion
	
	// #region accessors
	@Nonnull
	public UUID getUUID() {
		return this.uuid;
	}
	
	@Nullable
	public IMinionInstance getInstance() {
		return this.minionInstance;
	}
	// #endregion

	// #region active entity accessors
	/**
	 * Sets the active (loaded) entity associated with this minion entry
	 * @param activeEntity
	 * 
	 * @requires this.isValid()
	 * @requires activeEntity != null
	 * @requires this.isInitialized()
	 * @ensures this.getActiveEntity() == activeEntity
	 * @ensures this.isValid()
	 */
	public void setActiveEntity(@Nonnull Entity activeEntity) {
		this.activeMinionEntity = Objects.requireNonNull(activeEntity);
		
		assert this.isValid();
	}

	/**
	 * Removes the active (loaded) entity associated with this minion entry
	 * @param activeEntity
	 * 
	 * @requires this.isValid()
	 * @ensures this.getActiveEntity() == null
	 * @ensures this.isValid()
	 */
	public void removeActiveEntity() {
		this.activeMinionEntity = null;
		
		assert this.isValid();
	}
	
	/**
	 * {@return the active (loaded) entity associated with this minion entry}
	 * 
	 * @requires this.isValid()
	 * @ensures this.isAlive()        ==> \result != null
	 * @ensures !this.isInitialized() ==> \result == null
	 */
	@Nullable
	public Entity getActiveEntity() {
		assert this.isValid();
		
		return this.activeMinionEntity;
	}
	// #endregion active entity accessors
	
	// #region derived
	/**
	 * {@return whether this should have a loaded entity instance associated with it}
	 * 
	 * @ensures !this.isInitialized() ==> \result == false
	 * @ensures this.isInitialized()  ==> \result == (this.getInstance().getMinionState().getStatus() == MinionStatus.ALIVE)
	 */
	public boolean isAlive() {
		return this.isInitialized() && this.minionInstance.getStatus() == MinionStatus.ALIVE;
	}
	
	/**
	 * Determines whether this minion entry should be saved to file.
	 * For example, an uninitialized entry cannot be saved.
	 * 
	 * @return whether this minion entry should be written to NBT
	 */
	public boolean canSaveToFile() {
		return this.isInitialized() && this.minionInstance.canSaveToFile();
	}
	// #endregion

	// #region serialization
	@Override
	@Nonnull
	public CompoundTag serializeNBT(Provider provider) {
		if (this.isInitialized()) {
			return this.minionInstance.serializeNBT(provider);
		} else {
			throw new IllegalStateException("Attempt to serialize an unserializable minion holder");
		}
	}

	@Override
	public void deserializeNBT(Provider provider, CompoundTag nbt) {
		if (this.isInitialized()) {
			this.minionInstance.deserializeNBT(provider, nbt);
		} else {
			this.minionInstance = MinionInstance.deserialize(provider, nbt);
		}
	}
	
	public void onReloadRegistries(Provider provider) {
		if (this.isInitialized()) {
			this.minionInstance.reloadEntries(provider);
		}
	}
	// #endregion serialization

}
