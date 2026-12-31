package thebetweenlands.common.world.storage.ringofgathering.v2;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.machinezoo.noexception.optional.OptionalBoolean;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.entity.equipment.EquipmentHelper;
import thebetweenlands.common.component.entity.equipment.EquipmentInventoryType;
import thebetweenlands.common.component.entity.minion.RingOfGatheringMinionData;
import thebetweenlands.common.item.equipment.RingOfGatheringItem;
import thebetweenlands.common.registries.ItemRegistry;

/**
 * Loaded ring of gathering data
 */
public class RingOfGatheringData implements INBTSerializable<CompoundTag> {

	/**
	 * The player's UUID
	 */
	public final UUID playerUUID;

	// #region player
	/**
	 * The owner's player entity, if the owner is logged in
	 */
	private ServerPlayer player = null;

	/**
	 * Does the owner have the ring equipped? Used when the owner is not logged in.
	 * 
	 * After loading, we try to fetch this value from {@link IOfflinePlayerDataManager},
	 * as that is more likely to be up-to-date with the player's actual status.
	 */
	private boolean hasRingEquipped = false;
	
	/**
	 * Have we checked {@link #hasRingEquipped} using offline playerdata (or a real player) 
	 */
	private boolean hasCheckedRingEquipped = false;
	// #endregion
	
	/**
	 * Do we have updates that need to be written to file?
	 */
	private boolean dirty = false;
	
	/**
	 * Map of Minion UUID --> Minion Holder
	 */
	private Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> minionData;
	
	public RingOfGatheringData(UUID playerUUID) {
		this.playerUUID = Objects.requireNonNull(playerUUID);
		this.minionData = new Object2ObjectLinkedOpenHashMap<UUID, MinionHolder>();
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
		// Set the owner player
		this.player = Objects.requireNonNull(player);
		
		// Update hasRingEquipped as a fallback
		boolean hasRing = hasRingEquipped(player);
		this.setHasRingEquipped(hasRing);
		
		// We have checked if the ring is equipped
		this.hasCheckedRingEquipped = true;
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
		if (this.player != null) {
			// If we had a logged-in owner player previously, track whether they had the ring equipped
			boolean hasRing = hasRingEquipped(player);
			this.setHasRingEquipped(hasRing);
		}
		this.player = null;
	}
	// #endregion
	
	// #region is ring equipped
	public static boolean hasRingEquipped(Entity player) {
		ItemStack equippedRing = EquipmentHelper.getEquipment(EquipmentInventoryType.RING, player, ItemRegistry.RING_OF_GATHERING.asItem());
		return !equippedRing.isEmpty();
	}
	
	public boolean hasRingEquipped() {
		if (this.isOwnerLoggedIn()) {
			// Owner is logged in, check equipment inventory for ring of gathering
			return hasRingEquipped(this.player);
		} else {
			// Owner is logged out, use offline fallback
			return this.hasRingEquipped;
		}
	}

	public void setHasRingEquipped(boolean hasRingEquipped) {
		if (this.hasRingEquipped != hasRingEquipped) {
			this.hasRingEquipped = hasRingEquipped;
			this.markDirty();
		}
	}
	
	public boolean checkHasRingEquipped(MinecraftServer server) {
		if (!this.hasCheckedRingEquipped) {
			OptionalBoolean ringEquipped = RingOfGatheringItem.isRingEquippedOffline(server, this.playerUUID);
			
			if (ringEquipped.isPresent()) {
				this.hasRingEquipped = ringEquipped.getAsBoolean();
			}
			
			this.hasCheckedRingEquipped = true;
		}
		
		return this.hasRingEquipped;
	}
	// #endregion
	
	// #region minion access
	@Nullable
	public MinionHolder getMinionHolderOrNull(UUID minionUUID) {
		return this.minionData.get(minionUUID);
	}
	
	public void setMinionHolder(UUID minionUUID, MinionHolder minionHolder) {
		this.minionData.put(minionUUID, minionHolder);
	}
	
	@Nullable
	public MinionHolder removeMinionHolder(UUID minionUUID) {
		return this.minionData.remove(minionUUID);
	}

	public MinionHolder getOrCreateMinionHolder(RingOfGatheringMinionData minion) {
		if (!minion.isValid() || !Objects.equals(minion.ownerUuid(), this.playerUUID)) {
			throw new IllegalArgumentException("Attempt to access minion of player " + minion.ownerUuid() + " from the minion list of player " + this.playerUUID);
		}

		return this.getOrCreateMinionHolder(minion.minionUuid());
	}

	public MinionHolder getOrCreateMinionHolder(UUID minionUUID) {
		return this.minionData.computeIfAbsent(minionUUID, MinionHolder::uninitialized);
	}
	
	public ObjectCollection<MinionHolder> getAllMinionEntries() {
		return this.minionData.values();
	}
	// #endregion minion access
	
	
	// #region serialization
	/**
	 * Reloads all registry data in all existing minion entries
	 * @param provider
	 */
	public void onReloadRegistries(Provider provider) {
		for (MinionHolder minionEntry : this.minionData.values()) {
			minionEntry.onReloadRegistries(provider);
		}
	}
	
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
			throw new IllegalArgumentException("Expected UUID " + this.playerUUID + ", got UUID " + storedUUID);
		}
		
		this.hasRingEquipped = nbt.getBoolean("has_ring_equipped");
		// #endregion read player info

		// #region read minion info
		ListTag minionDataList = nbt.getList("minions", Tag.TAG_COMPOUND);
		final int minionCount = minionDataList.size();
		
		// New minion data to replace the old minion data
		final Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> newMinionData = new Object2ObjectLinkedOpenHashMap<UUID, MinionHolder>(minionCount);
		final Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> oldMinionData = this.minionData;
		
		for (int i = 0; i < minionCount; ++i) {
			CompoundTag minionNbt = minionDataList.getCompound(i);
			
			final MinionHolder minionHolder = deserializeOrUpdateMinionHolder(provider, minionNbt, oldMinionData);
			
			newMinionData.putAndMoveToLast(minionHolder.getUUID(), minionHolder);
		}
		
		this.minionData = newMinionData;
		// #endregion read minion info
	}
	
	private static MinionHolder deserializeOrUpdateMinionHolder(Provider provider, CompoundTag nbt, Object2ObjectLinkedOpenHashMap<UUID, MinionHolder> oldMinionData) {
		final UUID uuid = nbt.getUUID(MinionHolder.MINION_UUID_KEY);
		
		final MinionHolder minionHolder;
		final MinionHolder oldMinionHolder = oldMinionData.get(uuid);
		if (oldMinionHolder != null) {
			assert Objects.equals(oldMinionHolder.getUUID(), uuid);
			
			minionHolder = oldMinionHolder;
		} else {
			minionHolder = MinionHolder.uninitialized(uuid);
		}
		
		minionHolder.deserializeNBT(provider, nbt);
		
		return minionHolder;
	}
	// #endregion serialization
}
