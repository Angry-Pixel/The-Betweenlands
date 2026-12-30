package thebetweenlands.common.item.equipment;

import java.util.Set;
import java.util.UUID;

import com.machinezoo.noexception.optional.OptionalBoolean;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.entity.minion.MinionHelper;
import thebetweenlands.common.handler.OfflinePlayerDataHandler;
import thebetweenlands.common.registries.DataComponentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.v2.IMinionState;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.v2.MinionStatus;
import thebetweenlands.common.world.storage.ringofgathering.v2.RingOfGatheringData;

public class RingOfGatheringItem extends RingItem {

	// OfflinePlayerData entry for whether a player has the ring equipped or not
	public static final String NBT_OFFLINE_PLAYER_DATA_EQUIPMENT_KEY = "GatheringRingEquipped";
	
	public RingOfGatheringItem(Properties properties) {
		super(properties);
	}

	@Override
	MutableComponent getUsageTooltip() {
		return Component.empty();
	}

	public static OptionalBoolean isRingEquippedOffline(MinecraftServer server, UUID uuid) {
		IOfflinePlayerDataManager manager = OfflinePlayerDataHandler.getHandler(server);
		
		if (manager != null) {
			// Get offline playerdata tag
			CompoundTag tag = manager.getOfflinePlayerData(uuid);
			
			if (tag != null && tag.contains(NBT_OFFLINE_PLAYER_DATA_EQUIPMENT_KEY, Tag.TAG_BYTE)) {
				// Read GatheringRingEquipped
				boolean isEquipped = tag.getBoolean(NBT_OFFLINE_PLAYER_DATA_EQUIPMENT_KEY);
				// Return result
				return OptionalBoolean.of(isEquipped);
			}
		}
		
		return OptionalBoolean.empty();
	}

	public static void setRingEquippedOffline(MinecraftServer server, UUID uuid, boolean isEquipped) {
		IOfflinePlayerDataManager manager = OfflinePlayerDataHandler.getHandler(server);
		
		if (manager != null) {
			// Get offline playerdata tag
			CompoundTag tag = manager.getOfflinePlayerData(uuid);
			if (tag == null) tag = new CompoundTag(1);
			
			// Set GatheringRingEquipped
			tag.putBoolean(NBT_OFFLINE_PLAYER_DATA_EQUIPMENT_KEY, isEquipped);
			
			// Update offline playerdata tag
			manager.setOfflinePlayerData(uuid, tag);
		}
	}

	public static void setRingEquippedOffline(Entity entity, boolean isEquipped) {
		if (entity instanceof ServerPlayer serverplayer && !(entity instanceof FakePlayer)) {
			setRingEquippedOffline(serverplayer.getServer(), entity.getUUID(), isEquipped);
		}
	}
	
	@Override
	public void onEquip(ItemStack stack, Entity entity, Container inventory) {
		setRingEquippedOffline(entity, true);
	}
	
	@Override
	public void onEquipmentTick(ItemStack stack, Entity entity, Container inventory) {
		RingOfGatheringData ownerData = MinionHelper.getPlayerData(entity.level(), entity);
		
		if (ownerData != null) {
			ownerData.setHasRingEquipped(true);
		}
	}
	
	@Override
	public void postUnequip(ItemStack stack, Entity entity, Container inventory) {
		// Has to be in postUnequip because they might have a second ring equipped
		boolean isEquipped = RingOfGatheringData.hasRingEquipped(entity);
		
		// Update minion data
		RingOfGatheringData ownerData = MinionHelper.getPlayerData(entity.level(), entity);
		if (ownerData != null) {
			ownerData.setHasRingEquipped(isEquipped);
		}
		
		// Update offline playerdata
		setRingEquippedOffline(entity, isEquipped);
	}
	
	@Override
	public boolean isFoil(ItemStack stack) {
		return stack.has(DataComponentRegistry.RING_ACTIVE) && stack.get(DataComponentRegistry.RING_ACTIVE);
	}

	@Override
	public void onKeybindState(Player player, ItemStack stack, Container inventory, boolean active) {
		if (!player.level().isClientSide() && active) {

			// Try to teleport all minions
			RingOfGatheringData ownerData = MinionHelper.getPlayerData(player.level(), player);
			
			if (ownerData != null) {
				assert player instanceof ServerPlayer : "getPlayerData postcondition";
				
				locateAndTeleportAllMinions((ServerPlayer) player, ownerData);
			}
		}
	}
	
	/**
	 * Locates and teleports all possible minions that a player owns
	 * @param player
	 * @param ownerData
	 */
	private static void locateAndTeleportAllMinions(ServerPlayer player, RingOfGatheringData ownerData) {
		ServerLevel level = player.serverLevel();

		// Go through all minions
		for (MinionHolder minion : ownerData.getAllMinionEntries()) {
			teleportMinionTo(level, player, minion);
		}
	}
	
	/**
	 * Attempts to teleport or reconstruct a minion and teleport it to the player
	 * @param targetLevel
	 * @param player
	 * @param minionEntry
	 */
	private static void teleportMinionTo(ServerLevel targetLevel, ServerPlayer player, MinionHolder minionEntry) {
		if (minionEntry.isAlive()) {
			// If the minion is alive (i.e. currently loaded as an entity) then teleport it to the player
			Entity minion = minionEntry.getActiveEntity();
			
			minion.teleportTo(targetLevel, player.getX(), player.getY(), player.getZ(), Set.of(), minion.getYRot(), minion.getXRot());
		} else if (minionEntry.isInitialized()) {
			// The minion is unloaded or dead
			IMinionInstance instance = minionEntry.getInstance();
			
			final IMinionState state = instance.getMinionState();
			
			if (state.getStatus() != MinionStatus.UNLOADED) {
				// The minion is dead, do not teleport it
				return;
			}

			// TODO if hasPosition(), try to load the chunk(s) and teleport the alive entity
			//      only reconstruct the entity if it cannot be found from its position
			
			// Reconstruct entity
			Entity entity = MinionHelper.reconstructEntity(targetLevel, player, minionEntry);
			if (entity != null) {
				// Minion was successfully reconstructed,
				// but it's not added to the level or anything yet
				
				// Move to the player's position
				entity.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
				
				// Add to level
				targetLevel.addFreshEntity(entity);
			}
		}
	}
}
