package thebetweenlands.common.world.storage.ringofgathering.resurrect;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.Tag;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.util.ExtraCodecs;

/**
 * This is a fallback type that preserves the old config if we cannot parse the serialized summon type
 */
public class InvalidResurrectionType implements IMinionResurrectionType<Tag> {
	public static final InvalidResurrectionType INSTANCE = new InvalidResurrectionType();
	
	/**
	 * {@return the invalid resurrection type instance}
	 */
	public static InvalidResurrectionType instance() {
		return INSTANCE;
	}
	
	/**
	 * {@return if {@code type} is the invalid resurrection type}
	 * @param type
	 */
	public static boolean isInvalid(IMinionResurrectionType<?> type) {
		return type == INSTANCE;
	}
	
	private InvalidResurrectionType() {
		// Only one instance
	}
	
	@Override
	public boolean activateOnSummon(Tag config) {
		return false;
	}

	@Override
	public Codec<Tag> codec() {
		return ExtraCodecs.NBT;
	}

}
