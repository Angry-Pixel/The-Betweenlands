package thebetweenlands.common.world.storage.ringofgathering.v2;

import javax.annotation.Nonnull;

import org.jetbrains.annotations.UnknownNullability;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;

/**
 * Contains all the data necessary to reconstruct a minion from NBT
 */
public interface IMinionEntityData {

	/**
	 * Parsed entity type of the minion.
	 * 
	 * @return
	 */
	@Nonnull
	public abstract EntityType<?> getEntityType();

	/**
	 * Parsed entity type key of the minion.
	 * 
	 * @return
	 */
	@Nonnull
	public abstract ResourceKey<EntityType<?>> getEntityTypeKey();

	/**
	 * If the entity is alive, this is the minion's NBT as of the last autosave.
	 * Otherwise, this is the minion's nbt immediately before unloading or dying.
	 * 
	 * @return
	 */
	@Nonnull
	public CompoundTag getEntityNBT();
}
