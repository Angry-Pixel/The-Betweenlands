package thebetweenlands.common.world.storage.ringofgathering.behaviours;

import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.IMinionEntry;
import thebetweenlands.api.minion.entry.data.IMinionEntityData;

/**
 * Reconstructs the minion from NBT and teleports it to the player
 */
public class ReconstructMinionSummonType implements IMinionSummonType<Unit> {
	
	@Override
	public boolean teleportUnloadedMinion(Unit config, ServerPlayer summoner, IMinionEntry minionEntry, IMinionEntityData entityData, Consumer<Entity> minionUpdater) {
		return IMinionSummonType.teleportUnloadedMinionDefault(summoner, minionEntry, entityData, minionUpdater);
	}

	@Override
	public Codec<Unit> codec() {
		return Unit.CODEC; // No config
	}

}
