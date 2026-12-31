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
import thebetweenlands.api.minion.entry.IMinionAccessor;
import thebetweenlands.api.minion.entry.IMinionEntityData;
import thebetweenlands.api.minion.entry.IMinionPosition;
import thebetweenlands.api.minion.entry.IMinionState;
import thebetweenlands.api.minion.entry.MinionStatus;

/**
 * Mutable version of {@link IMinionAccessor}
 */
public interface IMinionInstance extends IMinionAccessor {
	// The old version was becoming a bit of a nightmare,
	// so I'm breaking up the fields to make it easier to reason about

	// #region minion id
	/**
	 * Gets a minion's identifying data
	 * @return
	 */
	@Nonnull
	public IMinionState getMinionState();

	/**
	 * Set the minion's status and generation
	 * @param status
	 * @param generation
	 * 
	 * @throws IllegalStateException if the current status is not {@link MinionStatus#INVALID}
	 *                               {@code status} is {@link MinionStatus#INVALID}
	 */
	public void setStatus(MinionStatus status, long generation);

	/**
	 * Sets the generation
	 * @param generation
	 */
	public void setGeneration(long generation);
	// #endregion minion id
	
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
	 * @ensures  \result ==> (this.getEntityData() != null)
	 * @ensures !\result ==> (this.getEntityData() == null)
	 */
	public boolean hasEntityData();
	
	/**
	 * Gets the entity data that is held by this minion entry
	 * 
	 * <p>Nonnull only when {@link #hasEntityData()} is {@code true}</p>
	 * @return
	 * 
	 * @ensures this.hasEntityData() == \old(this.hasEntityData())
	 * @ensures this.hasEntityData() <==> (\result != null)
	 */
	@Nullable
	public IMinionEntityData getEntityData();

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
	 * Returns whether this minion entry contains fully parsed position data
	 * 
	 * <p>
	 * If the position is only partially parsed (e.g. the dimension key
	 * is {@code "aether:the_aether"}, but the mod/datapack adding that
	 * dimension isn't loaded), then this will return {@code false}
	 * </p>
	 * @return
	 * 
	 * @ensures  \result ==> (this.getPosition() != null)
	 * @ensures !\result ==> (this.getPosition() == null)
	 */
	public boolean hasPosition();

	/**
	 * Gets the position data that is held by this minion entry
	 * 
	 * <p>Nonnull only when {@link #hasPosition()} is {@code true}</p>
	 * @return
	 * 
	 * @ensures this.hasPosition() == \old(this.hasPosition())
	 * @ensures this.hasPosition() <==> (\result != null)
	 */
	@Nullable
	public IMinionPosition getPosition();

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
