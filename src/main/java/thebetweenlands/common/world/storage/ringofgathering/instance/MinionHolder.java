package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;

public class MinionHolder implements INBTSerializable<CompoundTag> {

	/**
	 * Minion UUID (which is not necessarily the same as the minion's entity UUID)
	 */
	private final UUID minionUuid;
	
	/**
	 * Mutable unloaded instance data.
	 */
	private final UnloadedMinionData unloadedInstance;

	/**
	 * Loaded instance when the entity is loaded
	 */
	private MinionInstance loadedInstance = null;
	
	public MinionHolder(UnloadedMinionData unloadedMinion) {
		this.minionUuid       = unloadedMinion.getMinionUUID();
		this.unloadedInstance = unloadedMinion;
	}
	
	// #region getters
	public UUID getUUID() {
		return this.minionUuid;
	}
	
	public UnloadedMinionData getSavedData() {
		return this.unloadedInstance;
	}
	
	@Nullable
	public MinionInstance getLoadedData() {
		return this.loadedInstance;
	}
	
	/**
	 * @return whether the loaded data is dirty and the saved data needs updating
	 */
	public boolean isLoadedDirty() {
		return this.isLoaded() && this.loadedInstance.isDirty();
	}
	
	/**
	 * Determines whether this minion entry should be saved to file.
	 * This is only false when a new entry was partially initialized but failed before completing.
	 * @return whether this minion entry should be written to NBT
	 */
	public boolean canSaveToFile() {
		if (this.isLoadedDirty()) {
			return this.getLoadedData().getStatus() != MinionStatus.UNINITALIZED;
		} else {
			return this.getSavedData().getStatus() != MinionStatus.UNINITALIZED;
		}
	}
	
	/**
	 * Does there need to be an immediate recheck at the start of the next game tick?
	 * This recheck will do things like remove entities with outdated generations.
	 * @return
	 */
	public boolean requiresImmediateRecheck() {
		return this.isLoaded() && this.loadedInstance.requiresImmediateRecheck();
	}
	// #endregion getters

	/**
	 * Attempts to update the data in {@link #getSavedData()} to match the data in {@link #getLoadedData()}, if {@link #isLoaded()}
	 */
	public void updateSavedData() {
		if (this.isLoadedDirty()) {
			this.unloadedInstance.updateData(this.loadedInstance);
			this.loadedInstance.setDirty(false);
		}
	}
	
	/**
	 * Gets the loaded instance, or loads a new one if currently unloaded.
	 * @param registries
	 * @return
	 */
	public MinionInstance getOrLoad(Provider registries) {
		if (!this.isLoaded() && this.canLoad()) {
			this.loadedInstance = new MinionInstance(registries, this.unloadedInstance);
		}
		
		return this.loadedInstance;
	}
	
	/**
	 * Can a loaded instance be created, or are the resource keys in the saved data invalid?
	 * @return
	 */
	public boolean canLoad() {
		return this.unloadedInstance.getEntityTypeKey() != null && this.unloadedInstance.getDimensionKey() != null;
	}
	
	public boolean isLoaded() {
		return this.loadedInstance != null;
	}
	
	// #region nbt handling
	@Override
	public void deserializeNBT(Provider provider, CompoundTag tag) {
		this.unloadedInstance.deserializeNBT(provider, tag);
		
		if (this.isLoaded()) {
			// TODO maybe more?
			this.loadedInstance.markDirty();
			this.loadedInstance.setShouldRecheck(true);
		}
	}
	
	@Override
	@Nonnull
	public CompoundTag serializeNBT(Provider provider) {
		this.updateSavedData();
		
		return this.unloadedInstance.serializeNBT(provider);
	}
	
	public static MinionHolder deserializeFromData(Provider provider, CompoundTag nbt) {
		UnloadedMinionData minionData = new UnloadedMinionData();
		
		minionData.deserializeNBT(provider, nbt);
		
		return new MinionHolder(minionData);
	}
	// #endregion nbt handling
}
