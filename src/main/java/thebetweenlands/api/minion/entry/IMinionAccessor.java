package thebetweenlands.api.minion.entry;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import thebetweenlands.api.minion.entry.data.IMinionEntityData;
import thebetweenlands.api.minion.entry.data.IMinionPosition;
import thebetweenlands.api.minion.entry.data.IMinionState;
import thebetweenlands.api.minion.entry.data.MinionResurrectionData;
import thebetweenlands.api.minion.entry.data.MinionSummonData;

/**
 * Read-only minion data contained by a minion entry.
 */
public interface IMinionAccessor extends IMinionUUID {
	/**
	 * {@return the minion's status and generation}
	 * @pure
	 */
	@Nonnull
	public IMinionState getMinionState();
	
	// #region entity data
	/**
	 * Returns whether this minion entry contains fully parsed entity data
	 * 
	 * <p>
	 * If the entity data is only partially parsed (e.g. entity type is {@code "erebus:grasshopper"},
	 * but the mod adding that entity isn't loaded), then this will return {@code false}
	 * </p>
	 * @return
	 * 
	 * @pure
	 * @ensures \result <==> (this.getEntityData() != null)
	 */
	public boolean hasEntityData();
	
	/**
	 * Gets the entity data that is held by this minion entry
	 * 
	 * <p>Nonnull only when {@link #hasEntityData()} is {@code true}</p>
	 * @return
	 * 
	 * @pure
	 * @ensures this.hasEntityData() <==> (\result != null)
	 */
	@Nullable
	public IMinionEntityData getEntityData();
	// #endregion

	// #region entity data
	/**
	 * Returns whether this minion entry contains fully parsed position data
	 * 
	 * <p>
	 * If the position is only partially parsed (e.g. the dimension key
	 * is {@code "aether:the_aether"}, but the mod/datapack adding that
	 * dimension isn't loaded), then this will return {@code false}
	 * </p>
	 * @return
	 * 
	 * @pure
	 * @ensures \result <==> (this.getPosition() != null)
	 */
	public boolean hasPosition();

	/**
	 * Gets the position data that is held by this minion entry
	 * 
	 * <p>Nonnull only when {@link #hasPosition()} is {@code true}</p>
	 * @return
	 * 
	 * @pure
	 * @ensures this.hasPosition() <==> (\result != null)
	 */
	@Nullable
	public IMinionPosition getPosition();
	// #endregion

	// #region resummon handler
	/**
	 * {@return whether this minion entry contains a fully parsed summon handler}
	 * 
	 * @pure
	 * @ensures (this.getMinionState().getStatus() == MinionStatus.UNLOADED) ==> (\result == true)
	 * @ensures \result <==> (this.getSummonHandler() != null)
	 */
	public boolean hasSummonHandler();
	
	/**
	 * {@return this minion entry's summon data}
	 * 
	 * @pure
	 * @ensures this.hasSummonHandler() <==> (\result != null)
	 */
	@Nullable
	public MinionSummonData<?> getSummonHandler();
	// #endregion

	// #region resurrection handler
	/**
	 * {@return whether this minion entry contains a fully parsed resurrection handler}
	 * 
	 * @pure
	 * @ensures (this.getMinionState().getStatus() == MinionStatus.DEAD) ==> (\result == true)
	 * @ensures \result <==> (this.getResurrectHandler() != null)
	 */
	public boolean hasResurrectHandler();
	
	/**
	 * {@return this minion entry's resurrection data}
	 * 
	 * @pure
	 * @ensures this.hasResurrectHandler() <==> (\result != null)
	 */
	@Nullable
	public MinionResurrectionData<?> getResurrectHandler();
	// #endregion
}
