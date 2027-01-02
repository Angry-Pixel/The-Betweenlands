package thebetweenlands.api.minion.entry;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.world.entity.Entity;
import thebetweenlands.api.capability.minion.IRingOfGatheringMinion;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.data.IMinionState;

public interface IMinionUpdater {

	// #region instance access
	/**
	 * {@return the minion instance that is updated}
	 * 
	 * @pure
	 * @ensures \result != null
	 */
	@Nonnull
	public IMinionAccessor getInstance();
	// #endregion instance access
	
	
	
	// #region status setters
	/**
	 * Sets this minion as {@link MinionStatus#ALIVE ALIVE},
	 * and makes {@code entity} the active minion entity.
	 * @param entity the new active minion entity
	 * 
	 * @requires entity != null
	 * @ensures this.getActiveEntity() == entity
	 * @ensures this.getInstance().getMinionState().getStatus() == MinionStatus.ALIVE
	 */
	public void setAlive(@Nonnull Entity entity);

	/**
	 * Sets this minion as {@link MinionStatus#UNLOADED UNLOADED},
	 * and updates the summon handler.
	 * 
	 * @param <T>
	 * @param type   the handler type
	 * @param config the handler config
	 * @see #setSummonHandler(IMinionSummonType, Object)
	 * 
	 * @requires type != null && config != null
	 * @ensures this.getInstance().hasSummonHandler() == true
	 * @ensures this.getInstance().getMinionState().getStatus() == MinionStatus.UNLOADED
	 */
	public <T> void setUnloaded(IMinionSummonType<T> type, T config);

	/**
	 * Sets this minion as {@link MinionStatus#DEAD DEAD},
	 * and updates the resurrection handler.
	 * 
	 * @param <T>
	 * @param type   the handler type
	 * @param config the handler config
	 * @see #setResurrectHandler(IMinionSummonType, Object)
	 * 
	 * @requires type != null && config != null
	 * @ensures this.getInstance().hasResurrectHandler() == true
	 * @ensures this.getInstance().getMinionState().getStatus() == MinionStatus.DEAD
	 */
	public <T> void setDead(IMinionResurrectionType<T> type, T config);
	
	/**
	 * Sets the minion's generation
	 * @param generation
	 * @see IMinionState#getGeneration()
	 * 
	 * @requires generation >= this.getInstance().getMinionState().getGeneration()
	 * @ensures this.getInstance().getMinionState().getGeneration() == generation
	 */
	public void setGeneration(long generation);
	// #endregion status setters
	
	
	
	// #region active entity accessors
	/**
	 * Sets the active (loaded) entity associated with this minion entry
	 * @param activeEntity
	 * 
	 * @requires activeEntity != null
	 * @ensures this.getActiveEntity() == activeEntity
	 */
	public void setActiveEntity(@Nonnull Entity entity);

	/**
	 * Removes the active (loaded) entity associated with this minion entry
	 * @param activeEntity
	 * 
	 * @requires this.getMinionState().getStatus() != MinionStatus.ALIVE
	 * @ensures this.getActiveEntity() == null
	 */
	public void removeActiveEntity();

	/**
	 * {@return the active (loaded) entity associated with this minion entry}
	 * 
	 * @pure
	 * @ensures (this.getStatus() == MinionStatus.ALIVE) ==> \result != null
	 */
	@Nullable
	public Entity getActiveEntity();
	// #endregion active entity accessors
	
	
	
	// #region summon/resurrect setters
	/**
	 * Sets the summon handler associated with this minion.
	 * This handler is used when minions are recalled using the ring.
	 * 
	 * @param <T>
	 * @param type   the handler type
	 * @param config the handler config
	 * 
	 * @requires type != null && config != null
	 * @ensures this.getInstance().hasSummonHandler() == true
	 */
	public <T> void setSummonHandler(IMinionSummonType<T> type, T config);
	
	/**
	 * Sets the resurrection handler associated with this minion.
	 * This handler will be used if the minion dies.
	 * 
	 * @param <T>
	 * @param type   the handler type
	 * @param config the handler config
	 * 
	 * @requires type != null && config != null
	 * @ensures this.getInstance().hasResurrectHandler() == true
	 */
	public <T> void setResurrectHandler(IMinionResurrectionType<T> type, T config);
	// #endregion summon/resurrect setters
	
	
	
	// #region alt. status setters
	/**
	 * Sets this minion as {@link MinionStatus#UNLOADED UNLOADED},
	 * and updates the summon handler from a capability.
	 * 
	 * @param minion the capability providing the summon handler
	 * @see #setSummonHandler(IMinionSummonType, Object)
	 * @see IRingOfGatheringMinion#getSummonType()
	 * @see IRingOfGatheringMinion#createSummonConfig(IMinionSummonType)
	 * 
	 * @requires minion != null
	 * @ensures this.getInstance().hasSummonHandler() == true
	 * @ensures this.getInstance().getMinionState().getStatus() == MinionStatus.UNLOADED
	 */
	public default void setUnloaded(IRingOfGatheringMinion minion) {
		setUnloadedGenericsFtw(this, minion, minion.getSummonType());
	}
	
	/**
	 * Sets this minion as {@link MinionStatus#DEAD DEAD},
	 * and updates the summon handler from a capability.
	 * 
	 * @param minion the capability providing the summon handler
	 * @see #setResurrectHandler(IMinionSummonType, Object)
	 * @see IRingOfGatheringMinion#getResurrectionType()()
	 * @see IRingOfGatheringMinion#createResurrectionConfig(IMinionResurrectionType)
	 * 
	 * @requires minion != null
	 * @ensures this.getInstance().hasResurrectHandler() == true
	 * @ensures this.getInstance().getMinionState().getStatus() == MinionStatus.DEAD
	 */
	public default void setDead(IRingOfGatheringMinion minion) {
		setDeadGenericsFtw(this, minion, minion.getResurrectionType());
	}
	
	private static <T> void setUnloadedGenericsFtw(IMinionUpdater obj, IRingOfGatheringMinion minion, IMinionSummonType<T> type) {
		obj.setUnloaded(type, minion.createSummonConfig(type));
	}
	
	private static <T> void setDeadGenericsFtw(IMinionUpdater obj, IRingOfGatheringMinion minion, IMinionResurrectionType<T> type) {
		obj.setDead(type, minion.createResurrectionConfig(type));
	}
	// #endregion alt. status setters
}
