package thebetweenlands.common.world.storage.ringofgathering.behaviours;

import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.IMinionEntryAccess;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.data.IMinionEntityData;

/**
 * Reconstructs the minion from NBT and teleports it to the player
 */
public class ReconstructMinionSummonType implements IMinionSummonType<Unit> {
	
	@Override
	public void teleportUnloadedMinion(Unit config, IMinionEntryAccess minionEntry, ServerPlayer summoner, IMinionEntityData entityData, Consumer<Entity> minionUpdater) {
		IMinionSummonType.teleportUnloadedMinionDefault(minionEntry, summoner, entityData, minionUpdater);
	}

	@Override
	public Codec<Unit> codec() {
		return Unit.CODEC; // No config
	}

}
