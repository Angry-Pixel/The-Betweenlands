package thebetweenlands.common.handler;

import javax.annotation.Nullable;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.component.level.BetweenlandsServer;

public class OfflinePlayerDataHandler {

	/**
	 * Gets the offline player data handler for a server level
	 * @param level
	 * @return
	 */
	@Nullable
	public static IOfflinePlayerDataManager getHandler(LevelAccessor level) {
		BetweenlandsServer blServer = BetweenlandsServer.getServer(level);
		
		if (blServer != null) {
			return blServer.getOfflinePlayerDataManager();
		} else {
			return null;
		}
	}
	
	public static void init() {
		// Player login / logout events
		NeoForge.EVENT_BUS.addListener(OfflinePlayerDataHandler::onPlayerJoin);
		NeoForge.EVENT_BUS.addListener(OfflinePlayerDataHandler::onPlayerLeave);

		NeoForge.EVENT_BUS.addListener(OfflinePlayerDataHandler::onPlayerSave);
	}

	private static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			return;
		}
		
		// TODO
	}

	private static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			return;
		}
		
		// TODO
	}

	private static void onPlayerSave(PlayerEvent.SaveToFile event) {
		final Player player = event.getEntity();
		final Level level = player.level();

		// Get the Offline Player Data handler for this server
		IOfflinePlayerDataManager handler = getHandler(level);
		
		if (handler == null) {
			return;
		}
		
		// TODO
	}
}
