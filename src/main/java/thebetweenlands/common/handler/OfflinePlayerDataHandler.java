package thebetweenlands.common.handler;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.component.level.BetweenlandsServer;

public class OfflinePlayerDataHandler {

	/**
	 * Returns the offline player data handler for a server level,
	 * or {@code null} if it isn't a server level
	 * @param level
	 * @return
	 */
	@Nullable
	public static IOfflinePlayerDataManager getHandler(LevelAccessor level) {
		if (level == null) {
			TheBetweenlands.LOGGER.warn("Attempt to get offline player data manager from null level");
			return null;
		}
		
		BetweenlandsServer blServer = BetweenlandsServer.getServer(level);
		
		if (blServer != null) {
			return blServer.getOfflinePlayerDataManager();
		} else {
			return null;
		}
	}

	/**
	 * Returns the offline player data handler for a server,
	 * @param server
	 * @return
	 */
	@Nullable
	public static IOfflinePlayerDataManager getHandler(MinecraftServer server) {
		return BetweenlandsServer.getServer(server).getOfflinePlayerDataManager();
	}
	
	public static void init() {
		// Player login / logout events
		// Event priorities are so that playerdata is loaded before  PlayerLoggedInEvent  at EventPriority.NORMAL,
		//                                            unloaded after PlayerLoggedOutEvent at EventPriority.NORMAL
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, OfflinePlayerDataHandler::onPlayerJoin);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW,  OfflinePlayerDataHandler::onPlayerLeave);

		// Save / load events
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW,  OfflinePlayerDataHandler::onPlayerSave);
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, OfflinePlayerDataHandler::onPlayerLoad);
		NeoForge.EVENT_BUS.addListener(OfflinePlayerDataHandler::onWorldSave);

		// Cache update
		NeoForge.EVENT_BUS.addListener(OfflinePlayerDataHandler::onServerTick);
	}

	/**
	 * Load a player's offline data when they join, and marks them online
	 * @param event
	 */
	private static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			// Do not run on the client side
			return;
		}
		
		final UUID uuid = Objects.requireNonNull(player.getUUID());
		
		try {
			// Check if it's the local player, and update the manager accordingly
			if (TheBetweenlands.isLocalPlayer(player)) {
				handler.setLocalPlayer(uuid);
			}
		} catch (RuntimeException e) {
			TheBetweenlands.LOGGER.error("Unable to check if player {} was the local player", uuid, e);
		}
		
		// Mark the player as loaded
		handler.setPersistent(uuid, true);
	}

	/**
	 * Marks a player offline when they leave
	 * @param event
	 */
	private static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			// Do not run on the client side
			return;
		}
		
		// Mark the player as unloaded
		handler.setPersistent(player.getUUID(), false);
	}

	/**
	 * Saves a player's data when the player is saved
	 * @param event
	 */
	private static void onPlayerSave(PlayerEvent.SaveToFile event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			// Do not run on the client side
			return;
		}

		// Save the offline player data when the player saves
		handler.saveOfflinePlayerData(player.getUUID(), true);
	}

	/**
	 * Loads a player's data when the player is loaded from file
	 * @param event
	 */
	private static void onPlayerLoad(PlayerEvent.LoadFromFile event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			// Do not run on the client side
			return;
		}

		final UUID uuid = Objects.requireNonNull(player.getUUID());

		try {
			// Check if it's the local player, and update the manager accordingly
			if (TheBetweenlands.isLocalPlayer(player)) {
				handler.setLocalPlayer(uuid);
			}
		} catch (RuntimeException e) {
			TheBetweenlands.LOGGER.error("Unable to check if player {} was the local player", uuid, e);
		}

		// Load the offline player data when the player loads
		handler.loadOfflinePlayerData(player.getUUID());
	}
	
	private static void onWorldSave(LevelEvent.Save event) {
		final LevelAccessor level = event.getLevel();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			// Do not run on the client side
			return;
		}
		
		// Save all dirty offline player data
		handler.saveAllOfflinePlayerData(true);
	}

	private static void onServerTick(ServerTickEvent.Post event) {
		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(event.getServer());

		if (handler != null) {
			// Update cache
			handler.updateCache();
		}
	}
}
