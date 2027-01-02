package thebetweenlands.common.registries;

import net.minecraft.nbt.Tag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thebetweenlands.api.BLRegistries;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.world.storage.ringofgathering.resurrect.InvalidResurrectionType;
import thebetweenlands.common.world.storage.ringofgathering.summon.InvalidSummonType;
import thebetweenlands.common.world.storage.ringofgathering.summon.ReconstructMinionSummonType;

public class RingOfGatheringRegistry {

	public static final class Summon {
		public static final DeferredRegister<IMinionSummonType<?>> SUMMON_TYPES = DeferredRegister.create(BLRegistries.MINION_SUMMON_TYPE, TheBetweenlands.ID);
		
		// INVALID. Preserves the existing config in the case that we couldn't parse the summon type from NBT
		public static final DeferredHolder<IMinionSummonType<?>, IMinionSummonType<Tag>> INVALID = SUMMON_TYPES.register("invalid", InvalidSummonType::instance);
		
		// Reconstructs the entity from entity data, and teleports it to the player
		public static final DeferredHolder<IMinionSummonType<?>, IMinionSummonType<?>> RECONSTRUCTION = SUMMON_TYPES.register("entity", ReconstructMinionSummonType::new);
		
	}

	public static final class Resurrect {
		public static final DeferredRegister<IMinionResurrectionType<?>> RESURRECTION_TYPES = DeferredRegister.create(BLRegistries.MINION_RESURRECTION_TYPE, TheBetweenlands.ID);

		// INVALID. Preserves the existing config in the case that we couldn't parse the resurrection type from NBT
		public static final DeferredHolder<IMinionResurrectionType<?>, IMinionResurrectionType<Tag>> INVALID = RESURRECTION_TYPES.register("invalid", InvalidResurrectionType::instance);
		
		// Reconstructs the entity from entity data, and teleports it to the animator. Config is the animator repair cost.
		
		// Gives the player an item (e.g. inanimate tarminion). Can be activated through a normal ring activation. Config is an ItemStack.
		
	}

	public static void register(IEventBus eventbus) {
		Summon.SUMMON_TYPES.register(eventbus);
		Resurrect.RESURRECTION_TYPES.register(eventbus);
	}
	
}
