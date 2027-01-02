package thebetweenlands.common.world.storage.ringofgathering.resurrect;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.Tag;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.util.ExtraCodecs;

/**
 * This is a fallback type that preserves the old config if we cannot parse the serialized summon type
 */
public class DefaultResurrectionType implements IMinionResurrectionType<Tag> {
	
	@Override
	public boolean activateOnSummon(Tag config) {
		return false;
	}

	@Override
	public Codec<Tag> codec() {
		return ExtraCodecs.NBT;
	}

}
