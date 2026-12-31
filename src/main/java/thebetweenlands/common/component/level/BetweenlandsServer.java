package thebetweenlands.common.component.level;

import java.util.Objects;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import thebetweenlands.api.storage.IOfflinePlayerDataManager;
import thebetweenlands.common.registries.AttachmentRegistry;
import thebetweenlands.common.world.storage.offline.OfflinePlayerManagerImpl;
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;

/**
 * Attached to the primary level of a {@link MinecraftServer} instance.
 * There is only one of this attachment per {@link MinecraftServer}, and
 * it is used to store global server information.
 * 
 * <p>
 * This is preferred over static variables to ensure data does not leak
 * across singleplayer worlds or get accessed from the client
 * </p>
 */
public final class BetweenlandsServer {
	private final ServerLevel level;
	private final MinecraftServer server;
	
	private final IOfflinePlayerDataManager offlinePlayerDataManager;
	private final RingOfGatheringStorageManager ringOfGatheringStorageManager;
	
	// #region construction
	private BetweenlandsServer(ServerLevel level) {
		Objects.requireNonNull(level);
		final MinecraftServer server = Objects.requireNonNull(level.getServer());
		
		this.level  = level;
		this.server = server;
		
		this.offlinePlayerDataManager = new OfflinePlayerManagerImpl(server);
		this.ringOfGatheringStorageManager = new RingOfGatheringStorageManager(level, server);
	}
	
	/**
	 * Creates a new Ring of Gathering Storage Manager for the target,
	 * if and only if it's the {@link MinecraftServer#overworld primary level} of a {@link MinecraftServer}
	 * @param level
	 * @return
	 */
	public static BetweenlandsServer create(IAttachmentHolder attachmentHolder) {
		// "If the holder is of the wrong type, the constructor should throw an exception."
		if (!(attachmentHolder instanceof ServerLevel level) || level != getPrimaryLevel(level)) {
			throw new IllegalArgumentException("The BetweenlandsServer attachment may only be attached to the primary world of a server");
		}
		
		return new BetweenlandsServer(level);
	}
	// #endregion construction
	
	// #region static accessors
	/**
	 * Gets the {@link BetweenlandsServer} instance associated with this level's {@link MinecraftServer}
	 * @param level
	 * @return {@code null} if the level is a client level; otherwise, returns the 
	 *         {@link BetweenlandsServer} instance attached to the server.
	 * @throws NullPointerException if a server level has a {@code null} {@link LevelAccessor#getServer() server}
	 * 
	 * @ensures  level.isClientSide() ==> \result == null
	 * @ensures !level.isClientSide() ==> \result != null
	 */
	public static BetweenlandsServer getServer(LevelAccessor level) {
		if (level.isClientSide()) {
			return null;
		}
		
		return getServer(level.getServer());
	}

	/**
	 * Gets the {@link BetweenlandsServer} instance associated with this {@link MinecraftServer}
	 * @param server the server to get the global server data for
	 * @return the {@link BetweenlandsServer} instance attached to {@code server}
	 * @throws NullPointerException if {@code server} is {@code null}
	 */
	public static BetweenlandsServer getServer(MinecraftServer server) {
		final ServerLevel level = getPrimaryLevel(Objects.requireNonNull(server));
		
		return level.getData(AttachmentRegistry.BETWEENLANDS_SERVER_DATA);
	}

	/**
	 * Gets the server's primary level from a regular server level
	 * @param level
	 * @return
	 * 
	 * @requires !level.isClientSide()
	 */
	private static ServerLevel getPrimaryLevel(LevelAccessor level) {
		return getPrimaryLevel(level.getServer());
	}

	/**
	 * Gets the server's primary level
	 * @param server
	 * @return
	 */
	private static ServerLevel getPrimaryLevel(MinecraftServer server) {
		return server.overworld();
	}
	// #endregion static accessors

	/**
	 * Returns whether a level is the level that this is attached to
	 * @param level
	 * @return
	 */
	public boolean isStorageLevel(LevelAccessor level) {
		return level == this.level;
	}

	/**
	 * {@return the server level that this is attached to}
	 */
	public ServerLevel getServerLevel() {
		return this.level;
	}
	
	/**
	 * {@return the Minecraft Server that this is attached to}
	 */
	public MinecraftServer getMinecraftServer() {
		return this.server;
	}
	
	/**
	 * Ensures that we are running on the correct server thread
	 */
	public void ensureOnServerThread() {
		if (!this.server.isSameThread()) {
			throw RunningOnDifferentThreadException.RUNNING_ON_DIFFERENT_THREAD;
		}
	}
	
	/**
	 * {@return the offline player data manager for this server}
	 */
	public IOfflinePlayerDataManager getOfflinePlayerDataManager() {
		return this.offlinePlayerDataManager;
	}
	
	/**
	 * {@return the ring of gathering storage manager for this server}
	 */
	public RingOfGatheringStorageManager getRingOfGatheringStorageManager() {
		return this.ringOfGatheringStorageManager;
	}
	
}
