package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.UUID;

import javax.annotation.Nonnull;

import org.jetbrains.annotations.UnknownNullability;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

public class MinionInstanceV2 implements INBTSerializable<CompoundTag>, IMinionInstance, IMinionId {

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
	private MinionStatus status = MinionStatus.UNINITIALIZED;

	/**
	 * The minion's UUID. This is different to an entity's UUID.
	 * 
	 * <p>
	 * A minion that gets resummoned <i>may</i> have a different Entity UUID,
	 * but the Minion UUID will always be the same.
	 * </p>
	 */
	@Nonnull
	private final UUID uuid;
	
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
	private long generation;
	// #endregion minion info fields


	// #region entity info fields
	// These fields are critical for reconstructing a minion from NBT
	/**
	 * Parsed entity type of the minion
	 */
	private ResourceKey<EntityType<?>> entityTypeKey = null;
	
	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 * 
	 * @invariant this.isInitialized() ==> this.entityNBT != null
	 */
	private CompoundTag entityNBT;
	// #endregion entity info fields
	
	
	// #region position fields
	// These fields are critical for locating an unloaded minion
	/**
	 * Parsed dimension key for the minion.
	 * 
	 * <p>
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 * </p>
	 */
	private ResourceKey<Level> dimensionKey = null;
	
	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 * 
	 * @invariant this.isInitialized() ==> this.chunkPos != null
	 */
	private ChunkPos chunkPos;
	// #endregion position fields
	
	// #endregion fields

	// #region constructor
	public MinionInstanceV2(UUID uuid) {
		this.uuid = uuid;
	}
	// #endregion constructor

	// #region IMinionId implementation
	@Nonnull
	@Override
	public MinionStatus getStatus() {
		return this.status;
	}

	@Nonnull
	@Override
	public UUID getUUID() {
		return this.uuid;
	}

	@Override
	public long getGeneration() {
		return this.generation;
	}
	// #endregion IMinionId implementation



	// #region IMinionInstance implementation
	
	// #region instance: minion id region
	@Override
	public IMinionId getMinionId() {
		return this;
	}

	@Override
	public void setStatus(MinionStatus status, long generation) {
		this.status = status;
		this.generation = generation;
	}

	@Override
	public void setGeneration(long generation) {
		this.generation = generation;
	}
	// #endregion instance: minion id region

	// #region instance: entity data region
	@Override
	public boolean hasEntityData() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public IMinionEntityData getEntityData() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setEntityData(Entity entity) {
		// TODO Auto-generated method stub
		
	}
	// #endregion instance: entity data region

	// #region instance: position region
	@Override
	public boolean hasPosition() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public IMinionPosition getPosition() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setPosition(ResourceKey<Level> dimension, ChunkPos chunkPos) {
		// TODO Auto-generated method stub
		
	}
	// #endregion instance: position region
	
	// #endregion IMinionInstance implementation

	// #region serialization
	@Nonnull
	@Override
	public CompoundTag serializeNBT(Provider provider) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void deserializeNBT(Provider provider, CompoundTag nbt) {
		// TODO Auto-generated method stub
		
	}
	
	/**
	 * Re-parses registry data (e.g. entity type, dimension key) after a data reload
	 * @param provider
	 */
	public void reloadEntries(Provider provider) {
		// TODO
		
	}
	// #endregion serialization
}
