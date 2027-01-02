package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.util.VisibleForDebug;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.MinionStatus;
import thebetweenlands.api.minion.entry.data.IMinionState;
import thebetweenlands.api.minion.entry.data.MinionResurrectionData;
import thebetweenlands.api.minion.entry.data.MinionSummonData;

/**
 * Base class for handling all the state management around {@link #status}
 */
public abstract class MinionInstanceBase implements IMinionState, IMinionInstance {

	// #region fields
	
	// #region IMinionUUID field
	/**
	 * The minion's UUID. This is different to an entity's UUID.
	 * 
	 * <p>
	 * A minion that gets resummoned <i>may</i> have a different Entity UUID,
	 * but the Minion UUID will always be the same.
	 * </p>
	 */
	@Nonnull
	protected final UUID uuid;
	// #endregion IMinionUUID field
	

	// #region IMinionState fields
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	@Nonnull
	protected MinionStatus status;
	
	/**
	 * The minion's "generation".<br>
	 * The generation is incremented every time the minion is recreated from NBT,
	 * and can be used to identify and remove duplicate minions.
	 * 
	 * <p>
	 * I'm not planning on adding integer overflow handling because there's no way one minion gets
	 * resummoned more than 9 quintillion times
	 * </p>
	 */
	protected long generation;
	// #endregion IMinionState fields
	
	
	/**
	 * Current minion entity being tracked.
	 * Set if {@link #status} is {@link MinionStatus#ALIVE}.
	 * 
	 * @invariant (this.status == MinionStatus.ALIVE) ==> (this.activeMinionEntity != null)
	 */
	@Nullable
	protected Entity activeMinionEntity = null;

	/**
	 * @invariant (this.status == MinionStatus.UNLOADED) ==> (this.summonHandler != null)
	 */
	protected MinionSummonData<?> summonHandler = null;

	/**
	 * @invariant (this.status == MinionStatus.DEAD) ==> (this.resurrectHandler != null)
	 */
	protected MinionResurrectionData<?> resurrectHandler = null;
	
	// #endregion fields
	
	
	// #region constructor
	public MinionInstanceBase(UUID uuid) {
		this.uuid = Objects.requireNonNull(uuid);
	}
	// #endregion constructor
	

	// #region class invariant
	@VisibleForDebug
	public boolean isValid() {
		Objects.requireNonNull(this.uuid);
		Objects.requireNonNull(this.status);
		
		switch (this.status) {
			case ALIVE -> {
				Objects.requireNonNull(this.activeMinionEntity);
			}
			case UNLOADED -> {
				Objects.requireNonNull(this.summonHandler);
			}
			case DEAD -> {
				Objects.requireNonNull(this.resurrectHandler);
			}
			default -> {}
		}
		
		return true;
	}
	// #endregion class invariant
	
	// TODO javadoc comments
	
	// #region IMinionUUID implementation
	@Nonnull
	@Override
	public UUID getUUID() {
		return this.uuid;
	}
	// #endregion IMinionUUID implementation
	
	
	// #region IMinionState implementation
	@Nonnull
	@Override
	public MinionStatus getStatus() {
		return this.status;
	}
	
	@Override
	public long getGeneration() {
		return this.generation;
	}
	// #endregion IMinionState implementation

	
	// #region status setters
	@Override
	public void setAlive(Entity entity, long generation) {
		this.setActiveEntity(entity);
		this.status = MinionStatus.ALIVE;
		
		assert this.isValid() : "postcondition";
	}
	
	@Override
	public <T> void setUnloaded(IMinionSummonType<T> type, T config, long generation) {
		this.setSummonHandler(type, config);
		this.status = MinionStatus.UNLOADED;
		
		assert this.isValid() : "postcondition";
	}
	
	@Override
	public <T> void setDead(IMinionResurrectionType<T> type, T config, long generation) {
		this.setResurrectHandler(type, config);
		this.status = MinionStatus.DEAD;
		
		assert this.isValid() : "postcondition";
	}
	// #endregion status setters
	
	
	// #region active entity accessors
	/**
	 * Sets the active (loaded) entity associated with this minion entry
	 * @param activeEntity
	 * 
	 * @requires this.isValid()
	 * @requires activeEntity != null
	 * @ensures this.getActiveEntity() == activeEntity
	 * @ensures this.isValid()
	 */
	@Override
	public void setActiveEntity(@Nonnull Entity activeEntity) {
		this.activeMinionEntity = Objects.requireNonNull(activeEntity);
		
		assert this.isValid() : "postcondition";
	}

	/**
	 * Removes the active (loaded) entity associated with this minion entry
	 * @param activeEntity
	 * 
	 * @requires this.isValid()
	 * @ensures this.getActiveEntity() == null
	 * @ensures this.isValid()
	 */
	@Override
	public void removeActiveEntity() {
		this.activeMinionEntity = null;
		
		assert this.isValid() : "postcondition";
	}
	
	/**
	 * {@return the active (loaded) entity associated with this minion entry}
	 * 
	 * @requires this.isValid()
	 * @ensures (this.getStatus() == MinionStatus.ALIVE) ==> \result != null
	 */
	@Override
	@Nullable
	public Entity getActiveEntity() {
		assert this.isValid() : "precondition";
		
		return this.activeMinionEntity;
	}
	// #endregion active entity accessors
	
	
	// #region summon handler
	/**
	 * {@return whether this minion entry contains a fully parsed summon handler}
	 * 
	 * @pure
	 * @requires this.isValid()
	 * @ensures (this.getMinionState().getStatus() == MinionStatus.UNLOADED) ==> (\result == true)
	 * @ensures \result <==> (this.getSummonHandler() != null)
	 */
	@Override
	public boolean hasSummonHandler() {
		assert this.isValid() : "precondition";
		
		return this.summonHandler != null;
	}
	
	/**
	 * {@return this minion entry's summon data}
	 * 
	 * @pure
	 * @requires this.isValid()
	 * @ensures this.hasSummonHandler() <==> (\result != null)
	 */
	@Override
	@Nullable
	public MinionSummonData<?> getSummonHandler() {
		assert this.isValid() : "precondition";
		
		return this.summonHandler;
	}
	
	@Override
	public <T> void setSummonHandler(IMinionSummonType<T> type, T config) {
		Objects.requireNonNull(type);
		Objects.requireNonNull(config);
		
		this.summonHandler = new MinionSummonData<T>(type, config);
		
		assert this.isValid() : "postcondition";
	}
	// #endregion summon handler

	// #region resurrect handler
	/**
	 * {@return whether this minion entry contains a fully parsed resurrection handler}
	 * 
	 * @pure
	 * @requires this.isValid()
	 * @ensures (this.getMinionState().getStatus() == MinionStatus.DEAD) ==> (\result == true)
	 * @ensures \result <==> (this.getResurrectHandler() != null)
	 */
	@Override
	public boolean hasResurrectHandler() {
		assert this.isValid() : "precondition";
		
		return this.resurrectHandler != null;
	}
	
	/**
	 * {@return this minion entry's resurrection data}
	 * 
	 * @pure
	 * @requires this.isValid()
	 * @ensures this.hasResurrectHandler() <==> (\result != null)
	 */
	@Override
	@Nullable
	public MinionResurrectionData<?> getResurrectHandler() {
		assert this.isValid() : "precondition";
		
		return this.resurrectHandler;
	}

	@Override
	public <T> void setResurrectHandler(IMinionResurrectionType<T> type, T config) {
		Objects.requireNonNull(type);
		Objects.requireNonNull(config);
		
		this.resurrectHandler = new MinionResurrectionData<T>(type, config);
		
		assert this.isValid() : "postcondition";
	}
	// #endregion resurrect handlers
}
