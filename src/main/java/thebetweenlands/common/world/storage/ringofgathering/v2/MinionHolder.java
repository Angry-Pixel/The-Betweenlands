package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import thebetweenlands.common.world.storage.ringofgathering.instance.MinionInstance;

public final class MinionHolder {

	// #region fields
	/**
	 * Minion UUID (which is not necessarily the same as the minion's entity UUID)
	 */
	private final UUID uuid;

	/**
	 * Minion data instance
	 */
	private MinionInstance minionInstance;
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
	private boolean isValid() {
		Objects.requireNonNull(this.uuid);
		
		if (this.isInitialized()) {
			Objects.requireNonNull(this.minionInstance);
			
			assert Objects.equals(this.uuid, this.minionInstance.getMinionUUID());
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
	public void initialize(MinionInstance minionInstance) {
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
	public MinionInstance getInstance() {
		return this.minionInstance;
	}
	// #endregion
}
