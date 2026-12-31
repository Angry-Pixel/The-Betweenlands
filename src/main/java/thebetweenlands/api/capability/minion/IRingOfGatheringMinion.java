package thebetweenlands.api.capability.minion;

import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;

/**
 * Supplies a minion summon type and a minion resurrection type, as well as creating the config for them
 */
public interface IRingOfGatheringMinion {

	/**
	 * {@return the summon type for this entity}
	 */
	public IMinionSummonType<?> getSummonType();
	
	/**
	 * {@return the resurrection type for this entity}
	 */
	public IMinionResurrectionType<?> getResurrectionType();
	
	/**
	 * Creates a summoning config for this entity.
	 * 
	 * <p><b>Note:</b> Entity data is provided in {@link IMinionSummonType}, so do not store the entity's data in the config</p>
	 * 
	 * @param <T>
	 * @param summonType
	 * @return a config that can be used to resummon this entity
	 * @throws IllegalArgumentException if {@code summonType} != {@link #getSummonType() this.getSummonType()}
	 * 
	 * @requires summonType == this.getSummonType();
	 */
	public <T> T createSummonConfig(IMinionSummonType<T> summonType);
	
	/**
	 * Creates a resurrection config for this entity.
	 * 
	 * <p><b>Note:</b> Entity data is provided in {@link IMinionResurrectionType}, so do not store the entity's data in the config</p>
	 * 
	 * @param <T>
	 * @param resurrectionType
	 * @return a config that can be used to resurrect this entity
	 * @throws IllegalArgumentException if {@code resurrectionType} != {@link #getResurrectionType() this.getResurrectionType()}
	 * 
	 * @requires resurrectionType == this.getResurrectionType();
	 */
	public <T> T createResurrectionConfig(IMinionResurrectionType<T> resurrectionType);
	
}
