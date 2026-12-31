package thebetweenlands.api.minion;

import com.mojang.serialization.Codec;

/**
 * Used for summoning dead minions back to the player using the Ring of Gathering.
 * @param <T> the config for this summon type
 */
public interface IMinionResurrectionType<T> {

	/**
	 * Can this minion be resurrected through a regular ring activation?
	 * @param config the resurrection config stored with the minion entry
	 * @return
	 */
	public boolean activateOnSummon(T config);
	
	// TODO
	
	/**
	 * {@return a codec for the config that this {@link IMinionResurrectionType} uses}
	 */
	public Codec<T> codec();

}
