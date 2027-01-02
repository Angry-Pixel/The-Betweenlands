package thebetweenlands.common.world.storage.ringofgathering.behaviours;

import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.IMinionEntry;
import thebetweenlands.api.minion.entry.data.IMinionEntityData;
import thebetweenlands.util.ExtraCodecs;

/**
 * This is a fallback type that preserves the old config if we cannot parse the serialized summon type
 */
public class DefaultSummonType implements IMinionSummonType<Tag> {
	
	@Override
	public boolean teleportUnloadedMinion(Tag config, ServerPlayer summoner, IMinionEntry minionEntry, IMinionEntityData entityData, Consumer<Entity> minionUpdater) {
		return IMinionSummonType.teleportUnloadedMinionDefault(summoner, minionEntry, entityData, minionUpdater);
	}

	@Override
	public Codec<Tag> codec() {
		// The config is arbitrary nbt data
		return ExtraCodecs.NBT;
	}

}
