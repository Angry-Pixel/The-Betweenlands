package thebetweenlands.common.world.storage.ringofgathering.v2;

import javax.annotation.Nonnull;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import thebetweenlands.api.minion.entry.IMinionAccessor;
import thebetweenlands.api.minion.entry.IMinionUpdater;
import thebetweenlands.api.minion.entry.MinionStatus;

/**
 * Mutable version of {@link IMinionAccessor} that also lets protected info (entity data, position data) be edited.
 */
public interface IMinionInstance extends IMinionAccessor, IMinionUpdater {
	// #region minion id
	@Override
	public default IMinionAccessor getInstance() {
		return this;
	}
	
	/**
	 * Set the minion's status and generation
	 * @param status
	 * @param generation
	 * 
	 * @throws IllegalStateException if the current status is not {@link MinionStatus#INVALID}
	 *                               {@code status} is {@link MinionStatus#INVALID}
	 */
	@Deprecated(forRemoval = true) // TODO remove in favour of the specific setters
	public void setStatus(MinionStatus status, long generation);
	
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
