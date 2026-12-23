package thebetweenlands.common.component.entity;

import java.util.Objects;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import thebetweenlands.common.world.storage.ringofgathering.instance.MinionInstance;
import thebetweenlands.common.world.storage.ringofgathering.instance.UnloadedMinionData;

/**
 * Minion data for the Ring of Gathering.
 * This data is attached to the <i>minion</i>, not the owner.
 * @see UnloadedMinionData
 * @see MinionInstance
 */
public record RingOfGatheringMinionData(UUID ownerUuid, UUID minionUuid, long minionGeneration) {
	
	public static final Codec<RingOfGatheringMinionData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("owner").forGetter(RingOfGatheringMinionData::ownerUuid),
			UUIDUtil.CODEC.fieldOf("uuid").orElseGet(UUID::randomUUID).forGetter(RingOfGatheringMinionData::minionUuid),
			Codec.LONG.fieldOf("generation").forGetter(RingOfGatheringMinionData::minionGeneration)
	).apply(instance, RingOfGatheringMinionData::new));
	
	public RingOfGatheringMinionData {
		Objects.requireNonNull(ownerUuid);
		Objects.requireNonNull(minionUuid);
	}
	
}
