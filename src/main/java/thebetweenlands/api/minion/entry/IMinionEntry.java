package thebetweenlands.api.minion.entry;

import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionInstance;

public interface IMinionEntry {
	
	/**
	 * Does this minion entry have an initialized instance?
	 * @return {@code true} if and only if this entry has an initialized instance
	 * 
	 * @pure
	 * @ensures \result <==> this.getInstance() != null
	 */
	public boolean isInitialized();

	/**
	 * Get the Minion UUID (which is not necessarily the same as the minion's Entity UUID).
	 * @return the minion uuid
	 * @pure
	 */
	@Nonnull
	public UUID getUUID();
	
	/**
	 * {@return the initialized minion instance associated with this entry,
	 *          or {@code null} if this entry is not initialized}
	 * 
	 * @pure
	 * @ensures this.isInitialized() <==> \result != null
	 */
	@Nullable
	public IMinionInstance getInstance();
	
}
