package thebetweenlands.common.world.storage.ringofgathering.v2;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

public enum MinionStatus implements StringRepresentable {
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
	
	public static final Codec<MinionStatus> CODEC = StringRepresentable.fromEnum(MinionStatus::values).orElse(INVALID);
	
	private final String name;
	private final boolean serializable;
	private final boolean deserializable;
	
	private MinionStatus(String name, boolean serializable, boolean deserializable) {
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
	public static MinionStatus byNameOrElse(String name, MinionStatus fallback) {
		for (MinionStatus minionStatus : MinionStatus.values()) {
			if (minionStatus.getSerializedName().equals(name)) {
				return minionStatus;
			}
		}
		
		return fallback;
	}
	
	public static MinionStatus deserialized(String name, MinionStatus fallback) {
		for (MinionStatus minionStatus : MinionStatus.values()) {
			if (minionStatus.isDeserializable() && minionStatus.getSerializedName().equals(name)) {
				return minionStatus;
			}
		}
		
		return fallback;
	}
	// #endregion
}
