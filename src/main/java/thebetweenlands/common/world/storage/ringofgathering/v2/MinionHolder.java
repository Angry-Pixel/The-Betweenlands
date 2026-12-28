package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.VisibleForDebug;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class MinionHolder implements INBTSerializable<CompoundTag> {
	public static final String MINION_UUID_KEY = "uuid";

	// #region fields
	/**
	 * Minion UUID (which is not necessarily the same as the minion's entity UUID)
	 */
	private final UUID uuid;

	/**
	 * Minion data instance
	 */
	private MinionInstanceV2 minionInstance;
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
			
			assert Objects.equals(this.uuid, this.minionInstance.getMinionId().getUUID());
			
			assert this.minionInstance.isValid();
		} else {
			assert this.minionInstance == null;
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
	public void initialize(MinionInstanceV2 minionInstance) {
		assert this.isValid();
		
		if (this.isInitialized()) {
			throw new IllegalStateException("initialize() called on an initialized minion instance");
		}
		
		this.minionInstance = Objects.requireNonNull(minionInstance);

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

	// #region derived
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
			this.minionInstance = MinionInstanceV2.deserialize(provider, nbt);
		}
	}
	// #endregion serialization
}
