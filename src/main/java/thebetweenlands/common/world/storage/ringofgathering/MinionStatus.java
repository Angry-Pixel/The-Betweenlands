package thebetweenlands.common.world.storage.ringofgathering;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

public enum MinionStatus implements StringRepresentable {
	/**
	 * Minion is currently alive in the world.
	 * This is serialized as "unloaded".
	 */
	ALIVE("alive", false),
	/**
	 * Minion is currently dead
	 */
	DEAD("dead", true),
	/**
	 * Minion went into unloaded chunks
	 */
	UNLOADED("unloaded", true),
	/**
	 * Minion could not be found when we looked up their last chunk and dimension.
	 * Also: the fallback when we can't parse a {@link MinionStatus} from name.
	 */
	MISSING("missing", true),
	/**
	 * A minion entry has been created (i.e. a new minion), but it hasn't finished being set up.
	 * UNINITIALIZED entries are not saved to file.
	 * 
	 * <p>Note: could've maybe gone with a builder instead, maybe look into that for any future reworks</p>
	 */
	UNINITIALIZED("uninitialized", false);
	
	public static final Codec<MinionStatus> CODEC = StringRepresentable.fromEnum(MinionStatus::values).orElse(MISSING);
	
	private final String name;
	private final boolean serializable;
	
	private MinionStatus(String name, boolean serializable) {
		this.name = name;
		this.serializable = serializable;
	}
	
	public boolean isSerializable() {
		return this.serializable;
	}
	
	@Override
	public String getSerializedName() {
		return this.name;
	}
	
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
			if (minionStatus.getSerializedName().equals(name)) {
				switch (minionStatus) {
					case ALIVE:
						return UNLOADED;
					case UNINITIALIZED:
						return fallback;
					default:
						return minionStatus;
				}
			}
		}
		
		return fallback;
	}
}
