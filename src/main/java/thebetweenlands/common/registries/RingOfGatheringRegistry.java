package thebetweenlands.common.registries;

import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thebetweenlands.api.BLRegistries;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.world.storage.ringofgathering.behaviours.DefaultSummonType;
import thebetweenlands.common.world.storage.ringofgathering.behaviours.ReconstructMinionSummonType;

public class RingOfGatheringRegistry {

	public static final class Summon {
		public static final DeferredRegister<IMinionSummonType<?>> SUMMON_TYPES = DeferredRegister.create(BLRegistries.MINION_SUMMON_TYPE, TheBetweenlands.ID);
		
		// INVALID. Preserves the existing config in the case that we couldn't parse the summon type from NBT
		public static final DeferredHolder<IMinionSummonType<?>, IMinionSummonType<Tag>> INVALID = SUMMON_TYPES.register("invalid", DefaultSummonType::new);
		
		public static final DeferredHolder<IMinionSummonType<?>, IMinionSummonType<?>> RECONSTRUCTION = SUMMON_TYPES.register("entity", ReconstructMinionSummonType::new);
		
	}

	public static final class Resurrect {
		public static final DeferredRegister<IMinionResurrectionType<?>> RESURRECTION_TYPES = DeferredRegister.create(BLRegistries.MINION_RESURRECTION_TYPE, TheBetweenlands.ID);

		// INVALID. Preserves the existing config in the case that we couldn't parse the resurrection type from NBT
		
	}
}
