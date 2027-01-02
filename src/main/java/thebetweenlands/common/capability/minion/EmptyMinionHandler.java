package thebetweenlands.common.capability.minion;

import thebetweenlands.api.capability.minion.IRingOfGatheringMinion;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.common.registries.RingOfGatheringRegistry;

public class EmptyMinionHandler implements IRingOfGatheringMinion {
	public static final EmptyMinionHandler INSTANCE = new EmptyMinionHandler();

	public static EmptyMinionHandler instance() {
		return INSTANCE;
	}
	
	@Override
	public IMinionSummonType<?> getSummonType() {
		return RingOfGatheringRegistry.Summon.INVALID.value();
	}

	@Override
	public IMinionResurrectionType<?> getResurrectionType() {
		return RingOfGatheringRegistry.Resurrect.INVALID.value();
	}

	@Override
	public <T> T createSummonConfig(IMinionSummonType<T> summonType) {
		return null; // INVALID is not checked
	}

	@Override
	public <T> T createResurrectionConfig(IMinionResurrectionType<T> resurrectionType) {
		return null; // INVALID is not checked
	}
}
