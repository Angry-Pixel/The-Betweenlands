package thebetweenlands.common.world.storage.ringofgathering.instance;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

/**
 * Dedicated class for dealing with a <i>loaded</i> minion
 */
public class MinionInstance {

	/**
	 * The minion's current status.<br>
	 * {@link MinionStatus#ALIVE} is serialized as {@link MinionStatus#UNLOADED}.
	 * 
	 * <p>Additionally: If any minion is alive, then the owner's recruitment data is kept in memory even if they aren't online</p>
	 */
	private MinionStatus status;

	/**
	 * The minion's "generation".<br>
	 * The generation is incremented every time the minion is recreated from NBT,
	 * and can be used to identify and remove duplicate minions.
	 */
	private long minionGeneration;
	
	/**
	 * If the entity is alive, this is the entity's dimension as of the last autosave.
	 * Otherwise, this is the dimension that the minion was in immediately before unloading or dying.
	 */
	private ResourceKey<Level> dimension;
	
	/**
	 * If the entity is alive, this is the entity's chunk position as of the last autosave.
	 * Otherwise, this is the position of the minion's chunk immediately before unloading or dying.
	 */
	private ChunkPos chunkPos;
	
	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 */
	private CompoundTag entityNBT;
	
	/**
	 * Does the saved data need updating?
	 * 
	 * <p>Used to make sure the owner's recruitment data is kept in memory until all changes are written to file</p>
	 */
	private boolean isDirty = false;
	
}
