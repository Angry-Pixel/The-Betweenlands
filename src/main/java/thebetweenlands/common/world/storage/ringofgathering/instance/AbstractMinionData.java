package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;

import org.jetbrains.annotations.UnknownNullability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

public abstract class AbstractMinionData {

	// #region fields

	// #region minion info fields
	// These fields are critical for identifying a minion
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	@Nonnull
	protected MinionStatus status = MinionStatus.UNINITIALIZED;

	/**
	 * The minion's UUID. This is different to an entity's UUID.
	 * 
	 * <p>
	 * A minion that gets resummoned <i>may</i> have a different Entity UUID,
	 * but the Minion UUID will always be the same.
	 * </p>
	 */
	@Nonnull
	protected UUID uuid;
	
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
	// #endregion minion info fields


	// #region entity info fields
	// These fields are critical for reconstructing a minion from NBT
//	/**
//	 * Parsed entity type of the minion
//	 */
//	protected ResourceKey<EntityType<?>> entityTypeKey = null;
	
	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 * 
	 * @invariant this.isInitialized() ==> this.entityNBT != null
	 */
	protected CompoundTag entityNBT;
	// #endregion entity info fields
	
	
	// #region position fields
	// These fields are critical for locating an unloaded minion
//	/**
//	 * Parsed dimension key for the minion.
//	 * 
//	 * <p>
//	 * If the entity is alive, this is the entity's dimension as of the last autosave.
//	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
//	 * </p>
//	 */
//	protected ResourceKey<Level> dimensionKey = null;
	
	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 * 
	 * @invariant this.isInitialized() ==> this.chunkPos != null
	 */
	protected ChunkPos chunkPos;
	// #endregion position fields
	
	// #endregion fields

//	protected final void copyBaseMinionFields(AbstractMinionData other) {
//		Objects.requireNonNull(other);
//		
//		this.status     = other.status;
//		this.uuid       = other.uuid;
//		this.generation = other.generation;
//		
//		this.entityTypeKey = other.entityTypeKey;
//		this.entityNBT     = other.entityNBT;
//		
//		this.dimensionKey = other.dimensionKey;
//		this.chunkPos     = other.chunkPos;
//	}

	/**
	 * {@return whether this minion data has been initialized}
	 * 
	 * @ensures  \result ==> (this.getStatus() != MinionStatus.UNINITALIZED)
	 * @ensures !\result ==> (this.getStatus() == MinionStatus.UNINITALIZED)
	 */
	public boolean isInitialized() {
		return Objects.requireNonNull(this.status) != MinionStatus.UNINITIALIZED;
	}

	// #region getters
	// #region minion info
	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 * 
	 * @return
	 */
	@Nonnull
	public final MinionStatus getStatus() {
		return this.status;
	}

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
	public UUID getMinionUUID() {
		return this.uuid;
	}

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
	public long getMinionGeneration() {
		return this.generation;
	}
	// #endregion minion info

	// #region entity info
	/**
	 * Parsed entity type of the minion.
	 * 
	 * <p>Nullability is determined by implementation.</p>
	 * 
	 * @return
	 */
	@UnknownNullability
	public abstract ResourceKey<EntityType<?>> getEntityTypeKey();

	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 * 
	 * @return
	 * 
	 * @ensures this.isInitialized() ==> \result != null
	 */
	public CompoundTag getEntityNBT() {
		return this.entityNBT;
	}
	// #endregion entity info

	// #region position info
	/**
	 * Parsed dimension key for the minion.
	 * 
	 * <p>
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 * </p>
	 * 
	 * <p>Nullability is determined by implementation.</p>
	 * 
	 * @return
	 */
	@UnknownNullability
	public abstract ResourceKey<Level> getDimensionKey();

	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 * 
	 * @return
	 * 
	 * @ensures this.isInitialized() ==> \result != null
	 */
	public ChunkPos getChunkPos() {
		return this.chunkPos;
	}
	// #endregion position info
	// #endregion getters
}
