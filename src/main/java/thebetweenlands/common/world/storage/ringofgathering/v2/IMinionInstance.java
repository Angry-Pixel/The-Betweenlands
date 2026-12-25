package thebetweenlands.common.world.storage.ringofgathering.v2;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

public interface IMinionInstance {
	// The old version was becoming a bit of a nightmare,
	// so I'm breaking up the fields to make it easier to reason about

	// #region minion id
	/**
	 * Gets a minion id
	 * @return
	 */
	@Nonnull
	public IMinionId getMinionId();

	/**
	 * Sets status and generation
	 * @param status
	 * @param generation
	 */
	public void setStatus(MinionStatus status, long generation);

	/**
	 * Sets the generation
	 * @param generation
	 */
	public void setGeneration(long generation);
	// #endregion minion id
	
	// #region entity data
	// True when entity type is parsed
	public boolean hasEntityData();
	
	// Nonnull only when hasEntityData() is true
	@Nullable
	public IMinionEntityData getEntityData();
	
	// Sets entity type and nbt from an entity
	public void setEntityData(Entity entity);
	// #endregion

	// #region entity data
	// True when dimension key is parsed
	public boolean hasPosition();

	// Nonnull only when getPosition() is true
	@Nullable
	public IMinionPosition getPosition();
	
	public void setPosition(ResourceKey<Level> dimension, ChunkPos chunkPos);
	// #endregion
}
