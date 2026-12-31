package thebetweenlands.api.minion.entry;

import java.util.UUID;

import javax.annotation.Nonnull;

public interface IMinionUUID {
	
	/**
	 * Get the Minion UUID. 
	 * 
	 * <p>Note: a Minion UUID is not necessarily the same as the minion's Entity UUID.</p>
	 * 
	 * <p>
	 * A minion that gets resummoned/resurrected <i>may</i> get assigned
	 * a new Entity UUID, but its Minion UUID will remain the same.
	 * </p>
	 * 
	 * @return the minion uuid
	 * @pure
	 */
	@Nonnull
	public UUID getUUID();
	
}
