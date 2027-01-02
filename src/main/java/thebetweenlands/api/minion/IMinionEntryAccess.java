package thebetweenlands.api.minion;

import javax.annotation.Nonnull;

import thebetweenlands.api.minion.entry.IMinionAccessor;
import thebetweenlands.api.minion.entry.IMinionEntry;
import thebetweenlands.api.minion.entry.IMinionUpdater;

/**
 * Access handle on an initialized {@link IMinionEntry} that allows updating/removing the entry.
 */
public interface IMinionEntryAccess extends IMinionUpdater {
	
	// #region entry access
	/**
	 * {@return the current minion entry}
	 * 
	 * @pure
	 * @ensures \result.isInitialized()
	 */
	@Nonnull
	public IMinionEntry getEntry();

	/**
	 * {@return the minion instance}
	 * 
	 * @pure
	 * @ensures \result != null
	 * @ensures \result == this.getEntry().getInstance()
	 */
	@Override
	@Nonnull
	public default IMinionAccessor getInstance() {
		return this.getEntry().getInstance();
	}
	// #endregion entry access
	
	/**
	 * Deletes the {@link #getEntry() entry}
	 */
	public void removeEntry();
}
