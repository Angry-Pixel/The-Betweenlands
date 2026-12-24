package thebetweenlands.common.handler;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import thebetweenlands.common.component.entity.RingOfGatheringMinionData;
import thebetweenlands.common.registries.AttachmentRegistry;
import thebetweenlands.common.world.storage.ringofgathering.MinionStatus;
import thebetweenlands.common.world.storage.ringofgathering.RingOfGatheringStorageManager;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionHolder;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionInstance;

public class RingOfGatheringHandler {

	public static void init() {
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onWorldSave);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityLoad);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onEntityRemoval);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onChunkSave);
		NeoForge.EVENT_BUS.addListener(RingOfGatheringHandler::onPlayerSave);
		
		// Note: ChunkEvent.Load is called after that chunk's entities have been added to the world, so it's not super useful
	}
	
	/**
	 * Is the entity valid as a minion?
	 * @param entity
	 * @return
	 */
	public static boolean isValidMinion(Entity entity) {
		return entity != null && !(entity instanceof Player);
	}

	/**
	 * Is the entity a minion?
	 * @param entity
	 * @return
	 * 
	 * @ensures \result ==> isValidMinion(entity)
	 * @ensures \result ==> entity.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA)
	 * @ensures \result ==> entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA).isValid()
	 */
	public static boolean isMinion(Entity entity) {
		return isValidMinion(entity) && entity.hasData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA) && entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA).isValid();
	}
	
	
	public static void onWorldSave(LevelEvent.Save event) {
		final LevelAccessor level = event.getLevel();
		if (level.isClientSide()) {
			// Only run on the server
			return;
		}

		// This event is called after SavedData instances get their save() method called
		// So, this is after our data has been written
		// Therefore, now is the time to cleanup our storage

		RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(level);
		
		if (storageManager.isStorageLevel(level)) {
			storageManager.cleanupStorage();
		}
		
	}
	
//	private static void createNewMinionEntry(Level level, Entity entity, RingOfGatheringMinionData minionData) {
//		
//	}
	
	/**
	 * Initializes a minion holder
	 * @param level
	 * @param entity
	 * @param minionHolder
	 * @requires minionHolder != null && entity != null
	 * @requires !minionHolder.isInitialized()
	 * @requires isMinion(entity)
	 * @ensures  minionHolder.isInitialized()
	 * @ensures  minionHolder.isValid()
	 */
	private static void initializeMinionData(Level level, Entity entity, RingOfGatheringMinionData minionData, MinionHolder minionHolder) {
		// Get the uninitialized loaded minion instance
		MinionInstance minionInstance = minionHolder.getLoadedData();
		
		// Initialize minion instance
		minionInstance.initializeEntityData(level.registryAccess(), entity);
		minionInstance.initializePosition(level.dimension(), entity.blockPosition());
		minionInstance.setMinionGeneration(minionData.minionGeneration());
		minionInstance.finalizeInitialization(MinionStatus.ALIVE);
		
		// Update the saved data according to the requirements of MinionHolder
		minionHolder.updateSavedData();
		
		assert minionHolder.isValid();
	}

	public static void onEntityLoad(EntityJoinLevelEvent event) {
		final Level level = event.getLevel();
		if (level.isClientSide()) {
			// Only run on the server
			return;
		}

		Entity entity = event.getEntity();
		
		if (!isMinion(entity)) {
			return;
		}
		
		RingOfGatheringMinionData minionData = entity.getData(AttachmentRegistry.RING_OF_GATHERING_MINION_DATA);
		
		assert minionData.isValid() : "isMinion postcondition";
		
		RingOfGatheringStorageManager storageManager = RingOfGatheringStorageManager.getStorageManager(level);
		MinionHolder minionHolder = storageManager.getOrCreateMinionHolder(minionData);
		
		if (!minionHolder.isInitialized()) {
			// We are adding the minion to the owner's minion list for the first time
			initializeMinionData(level, entity, minionData, minionHolder);
			return;
		}
		
		
		if (event.loadedFromDisk()) {
			// Only run when an entity is set to be loaded from file
			// We need to:
			// 1. Prevent any minions with an outdated generation from spawning
			// 2. Update the status of any minions to ALIVE
			
		} else {
			// The entity is probably changing dimensions
			
		}
	}
	
	public static void onEntityRemoval(EntityLeaveLevelEvent event) {
		// Update minion data (e.g. mark minion as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
	}

	public static void onChunkUnload(ChunkEvent.Unload event) {
		// Update minion data (e.g. mark minions that were in this chunk as unloaded)... probably
		// Also, update minion last seen and minion NBT
		
	}
	
	public static void onChunkSave(ChunkEvent.Save event) {
		// Update minion data
		
	}

	public static void onPlayerSave(PlayerEvent.SaveToFile event) {
		// Save minion data to file
		
	}
}
