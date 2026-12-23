package thebetweenlands.common.component.entity;

import java.util.Objects;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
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
	
	public static final StreamCodec<FriendlyByteBuf, RingOfGatheringMinionData> STREAM_CODEC = StreamCodec.composite(
		UUIDUtil.STREAM_CODEC, RingOfGatheringMinionData::ownerUuid,
		UUIDUtil.STREAM_CODEC, RingOfGatheringMinionData::minionUuid,
		ByteBufCodecs.VAR_LONG, RingOfGatheringMinionData::minionGeneration,
		RingOfGatheringMinionData::new
	);
	
	public static final RingOfGatheringMinionData INVALID;
	private static final boolean INITIALIZED;
	
	static {
		INVALID = new RingOfGatheringMinionData(null, null, 0);
		INITIALIZED = true;
	}
	
	public static RingOfGatheringMinionData invalid() {
		return INVALID;
	}
	
	public RingOfGatheringMinionData {
		if (INITIALIZED) {
			Objects.requireNonNull(ownerUuid);
			Objects.requireNonNull(minionUuid);
		}
	}
	
	public boolean isValid() {
		return this != INVALID;
	}
}
