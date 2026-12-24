package thebetweenlands.common.world.storage.ringofgathering.instance;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.entity.RingOfGatheringMinionData;

/**
 * Loaded ring of gathering data
 */
public class RingOfGatheringData implements INBTSerializable<CompoundTag> {

	/**
	 * The player's UUID
	 */
	public final UUID playerUUID;
	
	/**
	 * The owner's player entity, if the owner is logged in
	 */
	private ServerPlayer player = null;

	/**
	 * Do any of the loaded minion instances require an immediate recheck?
	 * If this is set, then there should be a recheck at the start of the next game tick,
	 * doing things like removing minions with outdated generations.
	 */
	private boolean requiresRecheck = false;
	
	/**
	 * Does the owner have the ring equipped (as of the last time we checked)?
	 * Used when the owner is not logged in, or the owner's player is dead.
	 */
	private boolean hasRingEquipped = false;
	
	private boolean dirty = false;
	
	private Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> minionData;
	
	public RingOfGatheringData(UUID playerUUID) {
		this.playerUUID = Objects.requireNonNull(playerUUID);
	}

	// #region dirtiness
	public boolean isDirty() {
		return this.dirty;
	}

	public void markDirty() {
		this.setDirty(true);
	}
	
	public void setDirty(boolean dirty) {
		this.dirty = dirty;
	}
	// #endregion
	
	// #region server player
	/**
	 * {@return whether the owner is logged in}
	 */
	public boolean isOwnerLoggedIn() {
		return this.player != null;
	}

	/**
	 * Sets the server player that owns this data
	 * @param player
	 */
	public void setOwnerPlayer(ServerPlayer player) {
		this.player = Objects.requireNonNull(player);
	}

	/**
	 * Gets the owner player entity
	 * @return
	 */
	@Nullable
	public ServerPlayer getOwnerPlayer() {
		return player;
	}

	/**
	 * Removes the owner player
	 */
	public void removeOwnerPlayer() {
		this.player = null;
	}
	// #endregion

	// #region is ring equipped
	public boolean hasRingEquipped() {
		return hasRingEquipped;
	}

	public void setHasRingEquipped(boolean hasRingEquipped) {
		this.hasRingEquipped = hasRingEquipped;
	}
	// #endregion
	
	// #region adding new minions
	@Nullable
	public MinionHolder getMinionHolderOrNull(UUID minionUUID) {
		return this.minionData.get(minionUUID);
	}
	
	public void setMinionHolder(UUID minionUUID, MinionHolder minionHolder) {
		this.minionData.put(minionUUID, minionHolder);
	}

	public MinionHolder getOrCreateMinionHolder(RingOfGatheringMinionData minion) {
		if (!minion.isValid() || !Objects.equals(minion.ownerUuid(), this.playerUUID)) {
			throw new IllegalArgumentException("Attempt to access minion of player " + minion.ownerUuid() + " from the minion list of player " + this.playerUUID);
		}

		return this.getOrCreateMinionHolder(minion.minionUuid());
	}

	public MinionHolder getOrCreateMinionHolder(UUID minionUUID) {
		MinionHolder minionHolder = this.getMinionHolderOrNull(minionUUID);

		if (minionHolder == null) {
			// Create a new uninitialized minion holder
			minionHolder = MinionHolder.createUninitialized(minionUUID);
			this.minionData.put(minionUUID, minionHolder);
		}
		
		return minionHolder;
	}
	
	// #endregion adding new minions
	
	
	// #region serialization
	@Override
	@Nonnull
	public CompoundTag serializeNBT(Provider provider) {
		CompoundTag tag = new CompoundTag(3);
		
		// Save player info
		tag.putUUID("player_uuid", this.playerUUID);
		tag.putBoolean("has_ring_equipped", this.hasRingEquipped);

		// Save minion info
		ListTag listTag;
		if (this.minionData == null) {
			listTag = new ListTag(0);
		} else {
			final int size = this.minionData.size();
			
			listTag = new ListTag(size);
			
			// Minion holders are ordered correctly because MinionData is an ordered map
			for (MinionHolder minionHolder : this.minionData.values()) {
				if (minionHolder.canSaveToFile()) {
					listTag.add(minionHolder.serializeNBT(provider));
				}
			}
		}
		
		tag.put("minions", listTag);
		
		return tag;
	}
	
	@Override
	public void deserializeNBT(Provider provider, CompoundTag nbt) {
		// #region read player info
		UUID storedUUID = nbt.getUUID("player_uuid");
		if (!Objects.equals(storedUUID, this.playerUUID)) {
			TheBetweenlands.LOGGER.warn("Attempt to deserialize minion data for player {}, but nbt contains player uuid {}", this.playerUUID, storedUUID);
			throw new NbtException("Expected UUID " + this.playerUUID + ", got UUID " + storedUUID);
		}
		
		this.hasRingEquipped = nbt.getBoolean("has_ring_equipped");
		// #endregion read player info

		// #region read minion info
		ListTag minionDataList = nbt.getList("minions", Tag.TAG_COMPOUND);
		final int minionCount = minionDataList.size();
		
		// New minion data to replace the old minion data
		final Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> newMinionData = new Object2ObjectLinkedOpenHashMap<UUID, MinionHolder>(minionCount);
		final Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> oldMinionData = this.minionData;
		
		boolean requiresRecheck = this.requiresRecheck;
		
		for (int i = 0; i < minionCount; ++i) {
			CompoundTag minionNbt = minionDataList.getCompound(i);
			
			final MinionHolder minionHolder = deserializeOrUpdateMinionHolder(provider, minionNbt, oldMinionData);
			
			newMinionData.putAndMoveToLast(minionHolder.getUUID(), minionHolder);
			
			requiresRecheck = requiresRecheck || minionHolder.requiresImmediateRecheck();
		}
		
		this.minionData = newMinionData;
		// #endregion read minion info
		
		this.requiresRecheck = requiresRecheck;
	}
	
	private static MinionHolder deserializeOrUpdateMinionHolder(Provider provider, CompoundTag nbt, Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> oldMinionData) {
		final UUID uuid = nbt.getUUID(UnloadedMinionData.MINION_UUID_KEY);
		
		if (oldMinionData != null) {
			MinionHolder oldMinionHolder = oldMinionData.get(uuid);
			
			if (oldMinionHolder != null) {
				oldMinionHolder.deserializeNBT(provider, nbt);

				assert Objects.equals(oldMinionHolder.getUUID(), uuid);
				
				
				return oldMinionHolder;
			}
		}
		
		return MinionHolder.deserializeFromData(provider, nbt);
	}
	// #endregion serialization
}
