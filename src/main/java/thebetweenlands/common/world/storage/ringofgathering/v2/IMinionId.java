package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.UUID;

import javax.annotation.Nonnull;

import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

/**
 * Getters for fields necessary to identify a minion
 */
public interface IMinionId {

	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 * 
	 * @return
	 */
	@Nonnull
	public MinionStatus getStatus();

	/**
	 * The minion's UUID. This is different to an entity's UUID.
	 * 
	 * <p>
	 * A minion that gets resummoned <i>may</i> have a different Entity UUID,
	 * but the Minion UUID will always be the same.
	 * </p>
	 * 
	 * @return
	 */
	@Nonnull
	public UUID getMinionUUID();

	/**
	 * The minion's "generation".<br>
	 * The generation is incremented every time the minion is recreated from NBT,
	 * and can be used to identify and remove duplicate minions.
	 * 
	 * <p>
	 * I'm not planning on adding integer overflow handling because there's no way one minion gets
	 * resummoned more than 9 quintillion times
	 * </p>
	 * 
	 * @return
	 */
	public long getMinionGeneration();

}
