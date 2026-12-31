package thebetweenlands.api;

import com.google.common.collect.BiMap;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegistryBuilder;
import thebetweenlands.api.aspect.registry.AspectCalculatorType;
import thebetweenlands.api.aspect.registry.AspectItem;
import thebetweenlands.api.aspect.registry.AspectType;
import thebetweenlands.api.block.SimulacrumEffect;
import thebetweenlands.api.environment.EnvironmentEvent;
import thebetweenlands.api.item.amphibious.AmphibiousArmorUpgrade;
import thebetweenlands.api.minion.IMinionResurrectionType;
import thebetweenlands.api.minion.IMinionSummonType;
import thebetweenlands.api.recipes.CenserRecipe;
import thebetweenlands.api.storage.IDeferredStorageOperation;
import thebetweenlands.api.world.biome.layer.BiomeLayer;
import thebetweenlands.api.world.generator.ConfiguredEarlyGenerator;
import thebetweenlands.api.world.generator.EarlyGenerator;
import thebetweenlands.common.TheBetweenlands;
import thebetweenlands.common.entity.creature.frog.FrogVariant;
import thebetweenlands.common.herblore.elixir.ElixirRecipe;
import thebetweenlands.common.herblore.elixir.effects.ElixirEffect;

public class BLRegistries {
	// Synced registries
	public static final Registry<AmphibiousArmorUpgrade> AMPHIBIOUS_ARMOR_UPGRADES = new RegistryBuilder<>(Keys.AMPHIBIOUS_ARMOR_UPGRADES).sync(true).create();
	public static final Registry<MapCodec<? extends AspectCalculatorType>> ASPECT_CALCULATOR_TYPE = new RegistryBuilder<>(Keys.ASPECT_CALCULATOR_TYPE).sync(true).create();
	public static final Registry<CenserRecipe<?>> CENSER_RECIPES = new RegistryBuilder<>(Keys.CENSER_RECIPES).sync(true).create();
	public static final Registry<ElixirEffect> ELIXIR_EFFECTS = new RegistryBuilder<>(Keys.ELIXIR_EFFECTS).sync(true).create();
	public static final Registry<EnvironmentEvent> ENVIRONMENT_EVENTS = new RegistryBuilder<>(Keys.ENVIRONMENT_EVENTS).sync(true).create();
	public static final Registry<SimulacrumEffect> SIMULACRUM_EFFECTS = new RegistryBuilder<>(Keys.SIMULACRUM_EFFECTS).sync(true).create();
	public static final Registry<BiMap<ResourceLocation, ? extends IDeferredStorageOperation>> WORLD_STORAGE = new RegistryBuilder<>(Keys.WORLD_STORAGE).sync(true).create();

	// Unsynced registries
	public static final Registry<EarlyGenerator<?>> EARLY_GENERATORS = new RegistryBuilder<>(Keys.EARLY_GENERATORS).sync(false).create();
	public static final Registry<MapCodec<? extends BiomeLayer>> BIOME_LAYER_TYPE = new RegistryBuilder<>(Keys.BIOME_LAYER_TYPE).sync(false).create();
	public static final Registry<IMinionSummonType<?>> MINION_SUMMON_TYPE = new RegistryBuilder<>(Keys.MINION_SUMMON_TYPE).sync(false).create();
	public static final Registry<IMinionResurrectionType<?>> MINION_RESURRECTION_TYPE = new RegistryBuilder<>(Keys.MINION_RESURRECTION_TYPE).sync(false).create();
	
	public static final class Keys {

		private static final String DATAPACK_PREFIX = "betweenlands";

		// Synced registries
		public static final ResourceKey<Registry<AmphibiousArmorUpgrade>> AMPHIBIOUS_ARMOR_UPGRADES = ResourceKey.createRegistryKey(TheBetweenlands.prefix("amphibious_armor_upgrades"));
		public static final ResourceKey<Registry<MapCodec<? extends AspectCalculatorType>>> ASPECT_CALCULATOR_TYPE = ResourceKey.createRegistryKey(TheBetweenlands.prefix("aspect_calculator_type"));
		public static final ResourceKey<Registry<AspectItem>> ASPECT_ITEMS = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(DATAPACK_PREFIX, "aspect/item"));
		public static final ResourceKey<Registry<AspectType>> ASPECT_TYPES = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(DATAPACK_PREFIX, "aspect/type"));
		public static final ResourceKey<Registry<CenserRecipe<?>>> CENSER_RECIPES = ResourceKey.createRegistryKey(TheBetweenlands.prefix("censer_recipe"));
		public static final ResourceKey<Registry<ElixirEffect>> ELIXIR_EFFECTS = ResourceKey.createRegistryKey(TheBetweenlands.prefix("elixir_effect"));
		public static final ResourceKey<Registry<ElixirRecipe>> ELIXIR_RECIPES = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(DATAPACK_PREFIX, "elixir_recipe"));
		public static final ResourceKey<Registry<EnvironmentEvent>> ENVIRONMENT_EVENTS = ResourceKey.createRegistryKey(TheBetweenlands.prefix("environment_event"));
		public static final ResourceKey<Registry<FrogVariant>> FROG_VARIANT = ResourceKey.createRegistryKey(TheBetweenlands.prefix("frog_variant"));
		public static final ResourceKey<Registry<SimulacrumEffect>> SIMULACRUM_EFFECTS = ResourceKey.createRegistryKey(TheBetweenlands.prefix("simulacrum_effect"));
		public static final ResourceKey<Registry<BiMap<ResourceLocation, ? extends IDeferredStorageOperation>>> WORLD_STORAGE = ResourceKey.createRegistryKey(TheBetweenlands.prefix("world_storage"));

		// Unsynced registries
		public static final ResourceKey<Registry<EarlyGenerator<?>>> EARLY_GENERATORS = ResourceKey.createRegistryKey(TheBetweenlands.prefix("generators"));
		public static final ResourceKey<Registry<ConfiguredEarlyGenerator<?, ?>>> CONFIGURED_GENERATORS = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(DATAPACK_PREFIX, "configured_generators"));
		public static final ResourceKey<Registry<MapCodec<? extends BiomeLayer>>> BIOME_LAYER_TYPE = ResourceKey.createRegistryKey(TheBetweenlands.prefix("biome_layer_type"));
		public static final ResourceKey<Registry<IMinionSummonType<?>>> MINION_SUMMON_TYPE = ResourceKey.createRegistryKey(TheBetweenlands.prefix("minion_summon_type"));
		public static final ResourceKey<Registry<IMinionResurrectionType<?>>> MINION_RESURRECTION_TYPE = ResourceKey.createRegistryKey(TheBetweenlands.prefix("minion_resurrection_type"));
	}
}
