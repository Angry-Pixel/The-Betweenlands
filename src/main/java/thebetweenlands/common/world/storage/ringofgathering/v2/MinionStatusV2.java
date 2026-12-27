package thebetweenlands.common.world.storage.ringofgathering.v2;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

public enum MinionStatusV2 implements StringRepresentable {
	/**
	 * Minion is currently alive in the world.
	 * This is serialized as {@link MinionStatusV2#UNLOADED}.
	 */
	ALIVE(   "alive",    true,  false),
	/**
	 * Minion is currently dead
	 */
	DEAD(    "dead",     true,  true),
	/**
	 * Minion is currently in unloaded chunks
	 */
	UNLOADED("unloaded", true,  true),
	/**
	 * Invalid. Should never show up.
	 */
	INVALID( "invalid",  false, false);
	
	public static final Codec<MinionStatusV2> CODEC = StringRepresentable.fromEnum(MinionStatusV2::values).orElse(INVALID);
	
	private final String name;
	private final boolean serializable;
	private final boolean deserializable;
	
	private MinionStatusV2(String name, boolean serializable, boolean deserializable) {
		this.name = name;
		this.serializable = serializable;
		this.deserializable = deserializable;
	}

	// #region accessors
	public boolean isSerializable() {
		return this.serializable;
	}

	public boolean isDeserializable() {
		return this.deserializable;
	}
	
	@Override
	public String getSerializedName() {
		return this.name;
	}
	// #endregion
	
	// #region parsing by name
	public static MinionStatusV2 byNameOrElse(String name, MinionStatusV2 fallback) {
		for (MinionStatusV2 minionStatus : MinionStatusV2.values()) {
			if (minionStatus.getSerializedName().equals(name)) {
				return minionStatus;
			}
		}
		
		return fallback;
	}
	
	public static MinionStatusV2 deserialized(String name, MinionStatusV2 fallback) {
		for (MinionStatusV2 minionStatus : MinionStatusV2.values()) {
			if (minionStatus.isDeserializable() && minionStatus.getSerializedName().equals(name)) {
				return minionStatus;
			}
		}
		
		return fallback;
	}
	// #endregion
}
