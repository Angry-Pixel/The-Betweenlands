package thebetweenlands.common.world.storage.ringofgathering.summon;

import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import thebetweenlands.api.minion.IMinionEntryAccess;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.minion.entry.data.IMinionEntityData;
import thebetweenlands.util.ExtraCodecs;

/**
 * This is a fallback type that preserves the old config if we cannot parse the serialized summon type
 */
public class InvalidSummonType implements IMinionSummonType<Tag> {
	public static final InvalidSummonType INSTANCE = new InvalidSummonType();

	/**
	 * {@return the invalid summon type instance}
	 */
	public static InvalidSummonType instance() {
		return INSTANCE;
	}
	
	/**
	 * {@return if {@code type} is the invalid summon type}
	 * @param type
	 */
	public static boolean isInvalid(IMinionSummonType<?> type) {
		return type == INSTANCE;
	}
	
	private InvalidSummonType() {
		// Only one instance
	}
	
	@Override
	public void teleportAliveMinion(Tag config, IMinionEntryAccess minionEntry, ServerPlayer summoner, Entity minion) {
		// NO-OP
	}
	
	@Override
	public void teleportUnloadedMinion(Tag config, IMinionEntryAccess minionEntry, ServerPlayer summoner, IMinionEntityData entityData, Consumer<Entity> minionUpdater) {
		// NO-OP
	}

	@Override
	public Codec<Tag> codec() {
		// The config is arbitrary nbt data
		return ExtraCodecs.NBT;
	}

}
