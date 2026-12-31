package thebetweenlands.common.world.storage.ringofgathering.v2;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import thebetweenlands.api.capability.minion.IRingOfGatheringMinion;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.IMinionAccessor;
import thebetweenlands.api.minion.entry.MinionStatus;

/**
 * Mutable version of {@link IMinionAccessor}
 */
public interface IMinionInstance extends IMinionAccessor {
	// The old version was becoming a bit of a nightmare,
	// so I'm breaking up the fields to make it easier to reason about

	// #region minion id
	/**
	 * Set the minion's status and generation
	 * @param status
	 * @param generation
	 * 
	 * @throws IllegalStateException if the current status is not {@link MinionStatus#INVALID}
	 *                               {@code status} is {@link MinionStatus#INVALID}
	 */
	@Deprecated(forRemoval = true) // TODO remove in favour of the other ones
	public void setStatus(MinionStatus status, long generation);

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

	// #region status setters
	public void setAlive(Entity entity, long generation);

	public <T> void setUnloaded(IMinionSummonType<T> type, T config, long generation);

	public <T> void setDead(IMinionResurrectionType<T> type, T config, long generation);

	public default void setUnloaded(IRingOfGatheringMinion minion, long generation) {
		setUnloadedGenericsFtw(this, minion, minion.getSummonType(), generation);
	}

	public default void setDead(IRingOfGatheringMinion minion, long generation) {
		setDeadGenericsFtw(this, minion, minion.getResurrectionType(), generation);
	}

	private static <T> void setUnloadedGenericsFtw(IMinionInstance obj, IRingOfGatheringMinion minion, IMinionSummonType<T> type, long generation) {
		obj.setUnloaded(type, minion.createSummonConfig(type), generation);
	}
	
	private static <T> void setDeadGenericsFtw(IMinionInstance obj, IRingOfGatheringMinion minion, IMinionResurrectionType<T> type, long generation) {
		obj.setDead(type, minion.createResurrectionConfig(type), generation);
	}
	// #endregion status setters

	// #region summon/resurrect setters
	public <T> void setSummonHandler(IMinionSummonType<T> type, T config);

	public <T> void setResurrectHandler(IMinionResurrectionType<T> type, T config);
	// #endregion summon/resurrect setters
	
	/**
	 * Sets the generation
	 * @param generation
	 */
	public void setGeneration(long generation);
	// #endregion minion id
	
	// #region entity data
	/**
	 * Updates the entity type and entity NBT from an existing entity
	 * 
	 * @param entity the entity to load the data from
	 * 
	 * @requires entity != null
	 * @ensures this.hasEntityData() == true
	 */
	public void setEntityData(@Nonnull Entity entity);

	/**
	 * Updates the entity type and entity NBT from a holder and data
	 * 
	 * <p><b>Warning!</b> This method <b>does not copy</b> the value of {@code entityNBT}</p>
	 * 
	 * @param entityType the new entity type
	 * @param entityNBT  the new entity nbt
	 * 
	 * @requires entityType != null && entityNBT != null
	 * @requires entityType.value() != null && entityType.getKey() != null
	 * @ensures this.hasEntityData() == true
	 */
	public void setEntityData(@Nonnull Holder<EntityType<?>> entityType, @Nonnull CompoundTag entityNBT);
	// #endregion

	// #region entity data
	/**
	 * Updates the position data that is held by this minion entry
	 * 
	 * @param dimension the new dimension key
	 * @param chunkPos  the new chunk position
	 * 
	 * @requires dimension != null && chunkPos != null
	 * @ensures this.hasPosition() == true
	 */
	public void setPosition(@Nonnull ResourceKey<Level> dimension, @Nonnull ChunkPos chunkPos);
	// #endregion
}
